package com.restraintobsession.controller;

import com.restraintobsession.dao.MemberProfileDAO;
import com.restraintobsession.dao.RehabilitationCenterDAO;
import com.restraintobsession.model.MemberProfile;
import com.restraintobsession.model.RehabilitationCenter;
import com.restraintobsession.util.LocationUtil;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@WebServlet(name = "RehabCenterServlet", urlPatterns = {"/api/rehab-centers/*"})
public class RehabCenterServlet extends BaseServlet {

    private final RehabilitationCenterDAO rehabCenterDAO = new RehabilitationCenterDAO();
    private final MemberProfileDAO memberProfileDAO = new MemberProfileDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getPathInfo();
        if (path == null) path = "";

        if ("/filters".equalsIgnoreCase(path)) {
            try {
                Map<String, Object> filters = new LinkedHashMap<>();
                filters.put("districts", rehabCenterDAO.listDistinctDistrictsOrThrow());
                filters.put("cities", rehabCenterDAO.listDistinctCitiesOrThrow());
                filters.put("tnDistricts", LocationUtil.TAMIL_NADU_DISTRICTS);
                sendSuccess(response, "Filter options retrieved", filters);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading rehab filters", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load filter options from database.");
            }
            return;
        }

        if ("/recommendations".equalsIgnoreCase(path)) {
            handleRecommendations(request, response);
            return;
        }

        if (path.isEmpty() || "/".equals(path)) {
            try {
                String role = getSessionUserRole(request);
                String search = request.getParameter("search");
                String status = request.getParameter("status");
                String district = request.getParameter("district");
                String city = request.getParameter("city");
                String category = request.getParameter("category");

                List<RehabilitationCenter> list;
                if ("ADMIN".equalsIgnoreCase(role) && status != null) {
                    list = rehabCenterDAO.listAllOrThrow(search, status);
                } else if ("ADMIN".equalsIgnoreCase(role) && district == null && city == null && category == null) {
                    list = rehabCenterDAO.listAllOrThrow(search, status);
                } else {
                    list = rehabCenterDAO.listActiveFilteredOrThrow(search, district, city, category);
                    Long userId = getSessionUserId(request);
                    if (userId != null && "MEMBER".equalsIgnoreCase(role)) {
                        MemberProfile mp = memberProfileDAO.getByUserId(userId);
                        if (mp != null) {
                            enrichAndSortForMember(list, mp);
                        }
                    }
                }
                sendSuccess(response, "Rehabilitation centers retrieved", list);
            } catch (java.sql.SQLException e) {
                getServletContext().log("Database error loading rehabilitation centers", e);
                sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load rehabilitation centers from database.");
            }

        } else {
            try {
                long centerId = Long.parseLong(path.substring(1));
                RehabilitationCenter center = rehabCenterDAO.getById(centerId);
                String role = getSessionUserRole(request);
                if (center != null && ("ACTIVE".equalsIgnoreCase(center.getStatus()) || "ADMIN".equalsIgnoreCase(role))) {
                    Long userId = getSessionUserId(request);
                    if (userId != null && "MEMBER".equalsIgnoreCase(role)) {
                        MemberProfile mp = memberProfileDAO.getByUserId(userId);
                        if (mp != null) {
                            Double km = LocationUtil.haversineDistanceKm(
                                    mp.getLatitude(), mp.getLongitude(), center.getLatitude(), center.getLongitude());
                            String tier = LocationUtil.classifyMatch(mp, center, km);
                            center.setDistanceKm(km);
                            center.setMatchTier(tier);
                            center.setMatchLabel(LocationUtil.getTierLabel(tier));
                        }
                    }
                    sendSuccess(response, "Center details retrieved", center);
                } else {
                    sendError(response, HttpServletResponse.SC_NOT_FOUND, "Rehabilitation center not found");
                }
            } catch (NumberFormatException e) {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid center ID");
            }
        }
    }

    private void handleRecommendations(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = getSessionUserId(request);
        if (userId == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required for location recommendations");
            return;
        }

        String search = request.getParameter("search");
        String district = request.getParameter("district");
        String city = request.getParameter("city");
        String category = request.getParameter("category");
        String mode = request.getParameter("mode"); // nearby | all

        MemberProfile mp = memberProfileDAO.getByUserId(userId);
        boolean hasLocation = LocationUtil.hasMemberLocation(mp);

        List<RehabilitationCenter> allMatched = rehabCenterDAO.listActiveFiltered(search, district, city, category);
        int sameCount = 0;
        int nearbyCount = 0;
        int otherCount = 0;

        if (hasLocation) {
            enrichAndSortForMember(allMatched, mp);
            for (RehabilitationCenter c : allMatched) {
                if (LocationUtil.TIER_SAME_DISTRICT.equals(c.getMatchTier())) {
                    sameCount++;
                } else if (LocationUtil.TIER_NEARBY_DISTRICT.equals(c.getMatchTier())) {
                    nearbyCount++;
                } else {
                    otherCount++;
                }
            }
        } else {
            otherCount = allMatched.size();
            for (RehabilitationCenter c : allMatched) {
                c.setMatchTier(LocationUtil.TIER_OTHER);
                c.setMatchLabel(LocationUtil.getTierLabel(LocationUtil.TIER_OTHER));
            }
        }

        List<RehabilitationCenter> resultCenters;
        if ("nearby".equalsIgnoreCase(mode)) {
            resultCenters = new ArrayList<>();
            if (hasLocation) {
                for (RehabilitationCenter c : allMatched) {
                    if (LocationUtil.TIER_SAME_DISTRICT.equals(c.getMatchTier())
                            || LocationUtil.TIER_NEARBY_DISTRICT.equals(c.getMatchTier())) {
                        resultCenters.add(c);
                    }
                }
            }
        } else {
            resultCenters = allMatched;
        }

        Map<String, Object> memberLoc = new LinkedHashMap<>();
        if (mp != null) {
            memberLoc.put("state", mp.getState());
            memberLoc.put("district", mp.getDistrict());
            memberLoc.put("city", mp.getCity());
            memberLoc.put("area", mp.getArea());
            memberLoc.put("pincode", mp.getPincode());
            memberLoc.put("latitude", mp.getLatitude());
            memberLoc.put("longitude", mp.getLongitude());
        }

        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("sameDistrict", sameCount);
        counts.put("nearbyDistrict", nearbyCount);
        counts.put("other", otherCount);
        counts.put("total", allMatched.size());

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("hasLocation", hasLocation);
        payload.put("memberLocation", memberLoc);
        payload.put("districts", rehabCenterDAO.listDistinctDistricts());
        payload.put("cities", rehabCenterDAO.listDistinctCities());
        payload.put("counts", counts);
        payload.put("mode", mode != null ? mode : "all");
        payload.put("centers", resultCenters);

        sendSuccess(response, "Recommended rehabilitation centers retrieved", payload);
    }

    private void enrichAndSortForMember(List<RehabilitationCenter> list, MemberProfile mp) {
        for (RehabilitationCenter c : list) {
            Double km = LocationUtil.haversineDistanceKm(
                    mp.getLatitude(), mp.getLongitude(), c.getLatitude(), c.getLongitude());
            String tier = LocationUtil.classifyMatch(mp, c, km);
            c.setDistanceKm(km);
            c.setMatchTier(tier);
            c.setMatchLabel(LocationUtil.getTierLabel(tier));
        }

        list.sort(new Comparator<RehabilitationCenter>() {
            @Override
            public int compare(RehabilitationCenter a, RehabilitationCenter b) {
                int rankCompare = Integer.compare(tierRank(a.getMatchTier()), tierRank(b.getMatchTier()));
                if (rankCompare != 0) return rankCompare;

                Double dA = a.getDistanceKm();
                Double dB = b.getDistanceKm();
                if (dA != null && dB != null) {
                    int distCompare = Double.compare(dA, dB);
                    if (distCompare != 0) return distCompare;
                } else if (dA != null) {
                    return -1;
                } else if (dB != null) {
                    return 1;
                }

                String nA = a.getCenterName() != null ? a.getCenterName() : "";
                String nB = b.getCenterName() != null ? b.getCenterName() : "";
                return nA.compareToIgnoreCase(nB);
            }
        });
    }

    private int tierRank(String tier) {
        if (LocationUtil.TIER_SAME_DISTRICT.equals(tier)) return 0;
        if (LocationUtil.TIER_NEARBY_DISTRICT.equals(tier)) return 1;
        return 2;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = getSessionUserRole(request);
        if (!"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
            return;
        }

        Long adminId = getSessionUserId(request);
        Map<String, Object> body = readJsonBody(request);
        RehabilitationCenter c = new RehabilitationCenter();
        populateCenterFromBody(c, body, true);

        if (c.getCenterName() == null || c.getCenterName().trim().isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Center name is required");
            return;
        }
        String status = c.getStatus() != null ? c.getStatus().trim().toUpperCase() : "";
        if (!"ACTIVE".equals(status) && !"INACTIVE".equals(status)) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid status (ACTIVE or INACTIVE) is required");
            return;
        }
        c.setStatus(status);

        long id = rehabCenterDAO.create(c, adminId);
        if (id > 0) {
            sendSuccess(response, "Rehabilitation center created successfully", id);
        } else {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to create rehabilitation center");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = getSessionUserRole(request);
        if (!"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
            return;
        }

        Long adminId = getSessionUserId(request);
        String path = request.getPathInfo();
        if (path == null || path.length() <= 1) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Missing center ID in path");
            return;
        }

        try {
            long centerId = Long.parseLong(path.substring(1));
            RehabilitationCenter existing = rehabCenterDAO.getById(centerId);
            if (existing == null) {
                sendError(response, HttpServletResponse.SC_NOT_FOUND, "Rehabilitation center not found");
                return;
            }
            Map<String, Object> body = readJsonBody(request);
            populateCenterFromBody(existing, body, false);
            if (body != null && body.containsKey("status")) {
                String st = existing.getStatus() != null ? existing.getStatus().trim().toUpperCase() : "";
                if (!"ACTIVE".equals(st) && !"INACTIVE".equals(st)) {
                    sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Valid status (ACTIVE or INACTIVE) is required");
                    return;
                }
                existing.setStatus(st);
            }

            boolean ok = rehabCenterDAO.update(existing, adminId);
            if (ok) {
                sendSuccess(response, "Rehabilitation center updated successfully", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to update rehabilitation center");
            }
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid center ID");
        }
    }

    private void populateCenterFromBody(RehabilitationCenter c, Map<String, Object> body, boolean isCreate) {
        if (body == null) return;
        if (isCreate || body.containsKey("centerName")) c.setCenterName(getStr(body, "centerName"));
        if (isCreate || body.containsKey("description")) c.setDescription(getStr(body, "description"));
        if (isCreate || body.containsKey("address")) c.setAddress(getStr(body, "address"));
        if (isCreate || body.containsKey("city")) c.setCity(getStr(body, "city"));
        if (isCreate || body.containsKey("district")) c.setDistrict(getStr(body, "district"));
        if (isCreate || body.containsKey("area")) c.setArea(getStr(body, "area"));
        if (isCreate || body.containsKey("category")) c.setCategory(getStr(body, "category"));
        if (isCreate || body.containsKey("state")) c.setState(getStr(body, "state"));
        if (isCreate || body.containsKey("postalCode")) c.setPostalCode(getStr(body, "postalCode"));
        if (isCreate || body.containsKey("latitude")) c.setLatitude(getDouble(body, "latitude"));
        if (isCreate || body.containsKey("longitude")) c.setLongitude(getDouble(body, "longitude"));
        if (isCreate || body.containsKey("contactNumber")) c.setContactNumber(getStr(body, "contactNumber"));
        if (isCreate || body.containsKey("contactPerson")) c.setContactPerson(getStr(body, "contactPerson"));
        if (isCreate || body.containsKey("email")) c.setEmail(getStr(body, "email"));
        if (isCreate || body.containsKey("website")) c.setWebsite(getStr(body, "website"));
        if (isCreate || body.containsKey("servicesOffered")) c.setServicesOffered(getStr(body, "servicesOffered"));
        if (isCreate || body.containsKey("facilities")) c.setFacilities(getStr(body, "facilities"));
        if (isCreate || body.containsKey("treatmentPrograms")) c.setTreatmentPrograms(getStr(body, "treatmentPrograms"));
        if (isCreate || body.containsKey("operatingHours")) c.setOperatingHours(getStr(body, "operatingHours"));
        if (isCreate || body.containsKey("imageUrl")) c.setImageUrl(getStr(body, "imageUrl"));
        if (isCreate || body.containsKey("galleryImages")) c.setGalleryImages(getStr(body, "galleryImages"));
        if (isCreate || body.containsKey("status")) {
            String status = getStr(body, "status");
            c.setStatus(status != null ? status.toUpperCase() : null);
        }
    }

    private String getStr(Map<String, Object> body, String key) {
        Object val = body.get(key);
        if (val == null) return null;
        String s = String.valueOf(val).trim();
        return s.isEmpty() ? null : s;
    }

    private Double getDouble(Map<String, Object> body, String key) {
        Object val = body.get(key);
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).doubleValue();
        String s = String.valueOf(val).trim();
        if (s.isEmpty()) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String role = getSessionUserRole(request);
        if (!"ADMIN".equalsIgnoreCase(role)) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN, "Administrative privileges required");
            return;
        }

        String path = request.getPathInfo();
        if (path == null || path.length() <= 1) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Missing center ID");
            return;
        }

        try {
            long centerId = Long.parseLong(path.substring(1));
            boolean ok = rehabCenterDAO.delete(centerId);
            if (ok) {
                sendSuccess(response, "Rehabilitation center deleted successfully", null);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Failed to delete rehabilitation center");
            }
        } catch (NumberFormatException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Invalid center ID");
        }
    }
}
