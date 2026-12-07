package com.restraintobsession.util;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletContext;
import javax.servlet.http.Part;

/**
 * Enterprise Secure File Upload Utility.
 * Enforces server-side file extension, MIME type, file size, and magic byte validation
 * to prevent malicious file uploads (e.g., web shells, executables, oversized payloads).
 */
public class FileUploadUtil {

    private static final Logger LOGGER = Logger.getLogger(FileUploadUtil.class.getName());

    // Size Limits
    public static final long MAX_DOCUMENT_SIZE = 5L * 1024L * 1024L; // 5 MB
    public static final long MAX_PROFILE_IMAGE_SIZE = 2L * 1024L * 1024L; // 2 MB

    // Magic Bytes Signatures
    private static final byte[] PDF_MAGIC = new byte[]{0x25, 0x50, 0x44, 0x46}; // %PDF
    private static final byte[] PNG_MAGIC = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_MAGIC = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

    public static class FileConfig {
        public final long maxSize;
        public final String[] allowedExtensions;
        public final String[] allowedMimes;
        public final String subDir;

        public FileConfig(long maxSize, String[] allowedExtensions, String[] allowedMimes, String subDir) {
            this.maxSize = maxSize;
            this.allowedExtensions = allowedExtensions;
            this.allowedMimes = allowedMimes;
            this.subDir = subDir;
        }
    }

    public static final FileConfig DOCUMENT_CONFIG = new FileConfig(
            MAX_DOCUMENT_SIZE,
            new String[]{"pdf", "jpg", "jpeg", "png"},
            new String[]{"application/pdf", "image/jpeg", "image/pjpeg", "image/png"},
            "documents"
    );

    public static final FileConfig IMAGE_CONFIG = new FileConfig(
            MAX_PROFILE_IMAGE_SIZE,
            new String[]{"jpg", "jpeg", "png"},
            new String[]{"image/jpeg", "image/pjpeg", "image/png"},
            "profiles"
    );

    public static class FileValidationResult {
        public final boolean valid;
        public final String errorMessage;
        public final String savedRelativePath;

        public FileValidationResult(boolean valid, String errorMessage, String savedRelativePath) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.savedRelativePath = savedRelativePath;
        }
    }

    public static FileValidationResult validateAndSaveFile(InputStream inputStream, String originalName, long fileSize, String mimeType, FileConfig config) {
        if (inputStream == null || fileSize <= 0) {
            return new FileValidationResult(false, "Empty file stream", null);
        }
        if (fileSize > config.maxSize) {
            return new FileValidationResult(false, "File size exceeds limit (" + config.maxSize + " bytes)", null);
        }
        String ext = getFileExtension(originalName).toLowerCase();
        boolean extMatch = false;
        for (String allowed : config.allowedExtensions) {
            if (allowed.equalsIgnoreCase(ext)) { extMatch = true; break; }
        }
        if (!extMatch) {
            return new FileValidationResult(false, "File extension ." + ext + " not allowed", null);
        }

        boolean mimeMatch = false;
        if (mimeType != null) {
            String cleanMime = mimeType.toLowerCase().trim();
            for (String allowedMime : config.allowedMimes) {
                if (allowedMime.equalsIgnoreCase(cleanMime)) { mimeMatch = true; break; }
            }
        }
        if (!mimeMatch) {
            return new FileValidationResult(false, "MIME type not allowed: " + mimeType, null);
        }

        // Magic byte validation
        try {
            byte[] header = new byte[8];
            int read = inputStream.read(header);
            if (read < 3) {
                return new FileValidationResult(false, "File too small or corrupted", null);
            }
            if ("pdf".equals(ext) && !matchesHeader(header, PDF_MAGIC)) {
                return new FileValidationResult(false, "Invalid PDF magic header", null);
            } else if ("png".equals(ext) && !matchesHeader(header, PNG_MAGIC)) {
                return new FileValidationResult(false, "Invalid PNG magic header", null);
            } else if (("jpg".equals(ext) || "jpeg".equals(ext)) && !matchesHeader(header, JPEG_MAGIC)) {
                return new FileValidationResult(false, "Invalid JPEG magic header", null);
            }
            String path = "uploads/" + config.subDir + "/" + UUID.randomUUID().toString() + "." + ext;
            return new FileValidationResult(true, null, path);
        } catch (IOException e) {
            return new FileValidationResult(false, "Error reading header: " + e.getMessage(), null);
        }
    }

    public static class ValidationResult {
        private final boolean valid;
        private final String errorMessage;
        private final String sanitizedExtension;

        public ValidationResult(boolean valid, String errorMessage, String sanitizedExtension) {
            this.valid = valid;
            this.errorMessage = errorMessage;
            this.sanitizedExtension = sanitizedExtension;
        }

        public boolean isValid() { return valid; }
        public String getErrorMessage() { return errorMessage; }
        public String getSanitizedExtension() { return sanitizedExtension; }

        public static ValidationResult ok(String ext) {
            return new ValidationResult(true, null, ext);
        }

        public static ValidationResult fail(String msg) {
            return new ValidationResult(false, msg, null);
        }
    }

    /**
     * Validates counselor application document (PDF, JPG, JPEG, PNG).
     */
    public static ValidationResult validateDocument(Part part) {
        if (part == null || part.getSize() <= 0) {
            return ValidationResult.fail("Please select a document file to upload.");
        }
        if (part.getSize() > MAX_DOCUMENT_SIZE) {
            return ValidationResult.fail("Document file size exceeds the 5 MB limit.");
        }

        String submittedName = extractFileName(part);
        String ext = getFileExtension(submittedName).toLowerCase();
        if (!Arrays.asList("pdf", "jpg", "jpeg", "png").contains(ext)) {
            return ValidationResult.fail("Invalid document format. Only PDF, JPG, JPEG, and PNG files are allowed.");
        }

        String mimeType = part.getContentType();
        if (mimeType == null) {
            return ValidationResult.fail("Unable to determine file MIME type.");
        }
        String cleanMime = mimeType.toLowerCase().trim();
        if (!cleanMime.equals("application/pdf") && !cleanMime.equals("image/jpeg")
                && !cleanMime.equals("image/pjpeg") && !cleanMime.equals("image/png")) {
            return ValidationResult.fail("Document MIME type is not permitted: " + cleanMime);
        }

        // Magic byte verification
        try (InputStream is = part.getInputStream()) {
            byte[] header = new byte[8];
            int read = is.read(header);
            if (read < 4) {
                return ValidationResult.fail("Corrupted or empty file.");
            }
            if ("pdf".equals(ext)) {
                if (!matchesHeader(header, PDF_MAGIC)) {
                    return ValidationResult.fail("File content does not match a valid PDF structure.");
                }
            } else if ("png".equals(ext)) {
                if (!matchesHeader(header, PNG_MAGIC)) {
                    return ValidationResult.fail("File content does not match a valid PNG image.");
                }
            } else { // jpg / jpeg
                if (!matchesHeader(header, JPEG_MAGIC)) {
                    return ValidationResult.fail("File content does not match a valid JPEG image.");
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to read document header for validation", e);
            return ValidationResult.fail("Could not verify file integrity.");
        }

        return ValidationResult.ok(ext);
    }

    /**
     * Validates profile image (JPG, JPEG, PNG).
     */
    public static ValidationResult validateProfileImage(Part part) {
        if (part == null || part.getSize() <= 0) {
            return ValidationResult.fail("Please select an image file to upload.");
        }
        if (part.getSize() > MAX_PROFILE_IMAGE_SIZE) {
            return ValidationResult.fail("Image file size exceeds the 2 MB limit.");
        }

        String submittedName = extractFileName(part);
        String ext = getFileExtension(submittedName).toLowerCase();
        if (!Arrays.asList("jpg", "jpeg", "png").contains(ext)) {
            return ValidationResult.fail("Invalid image format. Only JPG, JPEG, and PNG are allowed.");
        }

        String mimeType = part.getContentType();
        if (mimeType == null) {
            return ValidationResult.fail("Unable to determine image MIME type.");
        }
        String cleanMime = mimeType.toLowerCase().trim();
        if (!cleanMime.equals("image/jpeg") && !cleanMime.equals("image/pjpeg") && !cleanMime.equals("image/png")) {
            return ValidationResult.fail("Image MIME type is not permitted: " + cleanMime);
        }

        // Magic bytes check
        try (InputStream is = part.getInputStream()) {
            byte[] header = new byte[8];
            int read = is.read(header);
            if (read < 3) {
                return ValidationResult.fail("Corrupted or empty file.");
            }
            if ("png".equals(ext)) {
                if (!matchesHeader(header, PNG_MAGIC)) {
                    return ValidationResult.fail("File content does not match a valid PNG image.");
                }
            } else { // jpg / jpeg
                if (!matchesHeader(header, JPEG_MAGIC)) {
                    return ValidationResult.fail("File content does not match a valid JPEG image.");
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to read image header for validation", e);
            return ValidationResult.fail("Could not verify image integrity.");
        }

        return ValidationResult.ok(ext);
    }

    /**
     * Saves uploaded document safely and returns relative path (e.g. uploads/documents/doc_...).
     */
    public static String saveDocument(Part part, ServletContext context, long userId, String ext) throws IOException {
        String baseDir = getUploadBaseDir(context);
        Path targetDir = Paths.get(baseDir, "uploads", "documents");
        Files.createDirectories(targetDir);

        String uniqueName = "doc_" + userId + "_" + System.currentTimeMillis() + "_"
                + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
        Path targetPath = targetDir.resolve(uniqueName);

        try (InputStream is = part.getInputStream()) {
            Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }

        LOGGER.info("Document saved securely at: " + targetPath.toAbsolutePath());
        return "uploads/documents/" + uniqueName;
    }

    /**
     * Saves uploaded profile image safely and returns relative path (e.g. uploads/profiles/profile_...).
     */
    public static String saveProfileImage(Part part, ServletContext context, String role, long userId, String ext) throws IOException {
        String baseDir = getUploadBaseDir(context);
        Path targetDir = Paths.get(baseDir, "uploads", "profiles");
        Files.createDirectories(targetDir);

        String cleanRole = (role != null ? role.toLowerCase() : "user");
        String uniqueName = "profile_" + cleanRole + "_" + userId + "_" + System.currentTimeMillis() + "." + ext;
        Path targetPath = targetDir.resolve(uniqueName);

        try (InputStream is = part.getInputStream()) {
            Files.copy(is, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }

        LOGGER.info("Profile image saved securely at: " + targetPath.toAbsolutePath());
        return "uploads/profiles/" + uniqueName;
    }

    /**
     * Resolves the root upload directory on the server file system.
     */
    public static String getUploadBaseDir(ServletContext context) {
        String customDir = System.getProperty("restraint.uploads.dir");
        if (customDir != null && !customDir.trim().isEmpty()) {
            return customDir.trim();
        }

        if (context != null) {
            String realPath = context.getRealPath("/");
            if (realPath != null) {
                return realPath;
            }
        }

        // Fallback to user home directory
        String userHome = System.getProperty("user.home");
        Path defaultDir = Paths.get(userHome, ".restraint_obsession");
        try {
            Files.createDirectories(defaultDir);
        } catch (IOException ignored) {}
        return defaultDir.toAbsolutePath().toString();
    }

    /**
     * Resolves an existing uploaded file from relative path.
     */
    public static File resolveUploadedFile(ServletContext context, String relativePath) {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            return null;
        }
        // Prevent path traversal
        String cleanPath = relativePath.replace('\\', '/').trim();
        if (cleanPath.contains("..")) {
            LOGGER.warning("Path traversal attempt detected: " + relativePath);
            return null;
        }

        String baseDir = getUploadBaseDir(context);
        File file = new File(baseDir, cleanPath);
        if (file.exists() && file.isFile()) {
            return file;
        }

        // Fallback check in web directory
        if (context != null) {
            String webRealPath = context.getRealPath("/" + cleanPath);
            if (webRealPath != null) {
                File webFile = new File(webRealPath);
                if (webFile.exists() && webFile.isFile()) {
                    return webFile;
                }
            }
        }

        // Secondary fallback to user home directory
        String userHome = System.getProperty("user.home");
        File homeFile = Paths.get(userHome, ".restraint_obsession", cleanPath).toFile();
        if (homeFile.exists() && homeFile.isFile()) {
            return homeFile;
        }

        return null;
    }

    private static boolean matchesHeader(byte[] header, byte[] magic) {
        if (header.length < magic.length) return false;
        for (int i = 0; i < magic.length; i++) {
            if (header[i] != magic[i]) return false;
        }
        return true;
    }

    public static String extractFileName(Part part) {
        String contentDisp = part.getHeader("content-disposition");
        if (contentDisp != null) {
            String[] items = contentDisp.split(";");
            for (String s : items) {
                if (s.trim().startsWith("filename")) {
                    String fileName = s.substring(s.indexOf("=") + 2, s.length() - 1);
                    return new File(fileName).getName(); // Remove path prefixes
                }
            }
        }
        return part.getName();
    }

    public static String getFileExtension(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        if (dot >= 0 && dot < fileName.length() - 1) {
            return fileName.substring(dot + 1).trim();
        }
        return "";
    }
}
