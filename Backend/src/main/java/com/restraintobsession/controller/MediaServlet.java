package com.restraintobsession.controller;

import com.restraintobsession.dao.CounselorProfileDAO;
import com.restraintobsession.model.CounselorProfile;
import com.restraintobsession.security.SessionUtil;
import com.restraintobsession.util.FileUploadUtil;
import java.io.*;
import java.nio.file.Files;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * Enterprise Secure Media & Document Serving Servlet.
 * - Serves profile images with caching and fallback to default avatars.
 * - Serves counselor application documents with strict Role-Based Access Control
 *   (accessible ONLY by verified Administrators and the Counselor owner).
 */
@WebServlet(name = "MediaServlet", urlPatterns = {
    "/media/*",
    "/api/admin/documents/*",
    "/api/documents/*"
})
public class MediaServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(MediaServlet.class.getName());
    private final CounselorProfileDAO counselorProfileDAO = new CounselorProfileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String servletPath = request.getServletPath();
        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "";

        // Normalize path
        if (servletPath.contains("document") || pathInfo.startsWith("/document") || pathInfo.startsWith("/documents")) {
            handleDocumentDownload(request, response);
        } else if (pathInfo.startsWith("/profile") || pathInfo.startsWith("/profiles") || servletPath.contains("profile")) {
            handleProfileImageServing(request, response);
        } else {
            // General media resolution
            handleGeneralMedia(request, response, pathInfo);
        }
    }

    /**
     * Strict Authorization Check for Counselor Application Documents:
     * - ONLY ADMIN users or the COUNSELOR who owns the document can download/view it.
     */
    private void handleDocumentDownload(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        HttpSession session = request.getSession(false);
        Long sessionUserId = SessionUtil.getUserId(session);
        String sessionRole = SessionUtil.getUserRole(session);

        if (sessionUserId == null || sessionRole == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Authentication required to access submitted documents.");
            return;
        }

        sessionRole = sessionRole.toUpperCase();

        // 1. Identify which counselor document is requested (by userId parameter or path)
        String userIdParam = request.getParameter("userId");
        String counselorIdParam = request.getParameter("counselorId");
        String filePathParam = request.getParameter("path");

        CounselorProfile cp = null;
        if (userIdParam != null && !userIdParam.trim().isEmpty()) {
            try {
                long uid = Long.parseLong(userIdParam.trim());
                cp = counselorProfileDAO.getByUserId(uid);
            } catch (NumberFormatException ignored) {}
        } else if (counselorIdParam != null && !counselorIdParam.trim().isEmpty()) {
            try {
                long cid = Long.parseLong(counselorIdParam.trim());
                cp = counselorProfileDAO.getByUserId(cid);
            } catch (NumberFormatException ignored) {}
        }

        // 2. Authorization validation
        boolean isAdmin = SessionUtil.ROLE_ADMIN.equals(sessionRole);
        boolean isOwnerCounselor = (cp != null && cp.getUserId() == sessionUserId);

        if (!isAdmin && !isOwnerCounselor) {
            LOGGER.warning("Unauthorized document access attempt by user " + sessionUserId + " (role " + sessionRole + ")");
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied: You do not have permission to access this document.");
            return;
        }

        String documentRelPath = (cp != null && cp.getDocumentPath() != null) ? cp.getDocumentPath() : filePathParam;
        if (documentRelPath == null || documentRelPath.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "No document on file for this counselor application.");
            return;
        }

        File docFile = FileUploadUtil.resolveUploadedFile(getServletContext(), documentRelPath);
        if (docFile == null || !docFile.exists()) {
            LOGGER.warning("Document file not found on disk: " + documentRelPath);
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Document file not found on server.");
            return;
        }

        // Stream file safely
        String mimeType = getServletContext().getMimeType(docFile.getName());
        if (mimeType == null) {
            String ext = FileUploadUtil.getFileExtension(docFile.getName()).toLowerCase();
            if ("pdf".equals(ext)) mimeType = "application/pdf";
            else if ("png".equals(ext)) mimeType = "image/png";
            else if ("jpg".equals(ext) || "jpeg".equals(ext)) mimeType = "image/jpeg";
            else mimeType = "application/octet-stream";
        }

        boolean download = "1".equals(request.getParameter("download")) || "true".equalsIgnoreCase(request.getParameter("download"));
        String disposition = download ? "attachment; filename=\"" + docFile.getName() + "\"" : "inline; filename=\"" + docFile.getName() + "\"";

        response.setContentType(mimeType);
        response.setHeader("Content-Disposition", disposition);
        response.setHeader("Content-Length", String.valueOf(docFile.length()));
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("Cache-Control", "private, no-cache, no-store, must-revalidate");

        try (InputStream is = new FileInputStream(docFile);
             OutputStream os = response.getOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) != -1) {
                os.write(buf, 0, n);
            }
            os.flush();
        }
    }

    /**
     * Serves profile image with caching and fallback default avatar.
     */
    private void handleProfileImageServing(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String pathInfo = request.getPathInfo();
        if (pathInfo == null) pathInfo = "";

        // Remove prefixes
        String cleanPath = pathInfo;
        if (cleanPath.startsWith("/profiles/")) cleanPath = cleanPath.substring("/profiles/".length());
        else if (cleanPath.startsWith("/profile/")) cleanPath = cleanPath.substring("/profile/".length());
        else if (cleanPath.startsWith("/")) cleanPath = cleanPath.substring(1);

        String relPath = "uploads/profiles/" + cleanPath;
        File imgFile = FileUploadUtil.resolveUploadedFile(getServletContext(), relPath);

        if (imgFile != null && imgFile.exists()) {
            String mimeType = getServletContext().getMimeType(imgFile.getName());
            if (mimeType == null) mimeType = "image/jpeg";

            response.setContentType(mimeType);
            response.setHeader("Content-Length", String.valueOf(imgFile.length()));
            response.setHeader("Cache-Control", "public, max-age=86400"); // 1 day cache
            response.setHeader("X-Content-Type-Options", "nosniff");

            try (InputStream is = new FileInputStream(imgFile);
                 OutputStream os = response.getOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) {
                    os.write(buf, 0, n);
                }
                os.flush();
            }
            return;
        }

        // Fallback default avatar SVG
        serveDefaultAvatar(response);
    }

    private void handleGeneralMedia(HttpServletRequest request, HttpServletResponse response, String pathInfo)
            throws IOException {
        String cleanPath = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        File f = FileUploadUtil.resolveUploadedFile(getServletContext(), cleanPath);
        if (f != null && f.exists()) {
            String mime = getServletContext().getMimeType(f.getName());
            if (mime == null) mime = "application/octet-stream";
            response.setContentType(mime);
            response.setHeader("Content-Length", String.valueOf(f.length()));
            response.setHeader("X-Content-Type-Options", "nosniff");
            try (InputStream is = new FileInputStream(f);
                 OutputStream os = response.getOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = is.read(buf)) != -1) os.write(buf, 0, n);
                os.flush();
            }
        } else {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Media asset not found.");
        }
    }

    private void serveDefaultAvatar(HttpServletResponse response) throws IOException {
        response.setContentType("image/svg+xml");
        response.setHeader("Cache-Control", "public, max-age=604800"); // 7 days cache
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 120 120\" width=\"120\" height=\"120\">"
                + "<rect width=\"120\" height=\"120\" rx=\"60\" fill=\"#e2e8f0\"/>"
                + "<circle cx=\"60\" cy=\"45\" r=\"22\" fill=\"#94a3b8\"/>"
                + "<path d=\"M24 105 A38 38 0 0 1 96 105 Z\" fill=\"#94a3b8\"/>"
                + "</svg>";
        response.getOutputStream().write(svg.getBytes("UTF-8"));
    }
}
