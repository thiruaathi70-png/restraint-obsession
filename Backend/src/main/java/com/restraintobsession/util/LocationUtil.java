package com.restraintobsession.util;

import com.restraintobsession.model.MemberProfile;
import com.restraintobsession.model.RehabilitationCenter;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Location normalization, Tamil Nadu district adjacency, Haversine distance,
 * and safe phone/tel: URI utilities.
 */
public final class LocationUtil {

    public static final String TIER_SAME_DISTRICT = "SAME_DISTRICT";
    public static final String TIER_NEARBY_DISTRICT = "NEARBY_DISTRICT";
    public static final String TIER_OTHER = "OTHER";

    public static final double NEARBY_DISTANCE_KM_THRESHOLD = 120.0;

    public static final List<String> TAMIL_NADU_DISTRICTS = Collections.unmodifiableList(Arrays.asList(
        "Ariyalur", "Chengalpattu", "Chennai", "Coimbatore", "Cuddalore",
        "Dharmapuri", "Dindigul", "Erode", "Kallakurichi", "Kancheepuram",
        "Kanniyakumari", "Karur", "Krishnagiri", "Madurai", "Mayiladuthurai",
        "Nagapattinam", "Namakkal", "Perambalur", "Pudukkottai", "Ramanathapuram",
        "Ranipet", "Salem", "Sivaganga", "Tenkasi", "Thanjavur",
        "The Nilgiris", "Theni", "Thoothukudi", "Tiruchirappalli", "Tirunelveli",
        "Tirupathur", "Tiruppur", "Tiruvallur", "Tiruvannamalai", "Tiruvarur",
        "Vellore", "Viluppuram", "Virudhunagar"
    ));

    private static final Map<String, String> DISTRICT_ALIASES = new HashMap<>();
    private static final Map<String, Set<String>> NEARBY_DISTRICTS = new HashMap<>();

    static {
        // Common spelling aliases -> canonical district key (lowercase)
        DISTRICT_ALIASES.put("nilgiris", "the nilgiris");
        DISTRICT_ALIASES.put("ooty", "the nilgiris");
        DISTRICT_ALIASES.put("udhagamandalam", "the nilgiris");
        DISTRICT_ALIASES.put("trichy", "tiruchirappalli");
        DISTRICT_ALIASES.put("tiruchy", "tiruchirappalli");
        DISTRICT_ALIASES.put("kanchipuram", "kancheepuram");
        DISTRICT_ALIASES.put("kanyakumari", "kanniyakumari");
        DISTRICT_ALIASES.put("nagercoil", "kanniyakumari");
        DISTRICT_ALIASES.put("thiruvallur", "tiruvallur");
        DISTRICT_ALIASES.put("thiruvannamalai", "tiruvannamalai");
        DISTRICT_ALIASES.put("thiruvarur", "tiruvarur");
        DISTRICT_ALIASES.put("tuticorin", "thoothukudi");
        DISTRICT_ALIASES.put("villupuram", "viluppuram");
        DISTRICT_ALIASES.put("sivagangai", "sivaganga");
        DISTRICT_ALIASES.put("tirupattur", "tirupathur");

        // Tamil Nadu district adjacency graph (bidirectional)
        link("Chennai", "Chengalpattu", "Tiruvallur", "Kancheepuram");
        link("Chengalpattu", "Tiruvallur", "Kancheepuram", "Tiruvannamalai", "Viluppuram");
        link("Tiruvallur", "Kancheepuram", "Ranipet");
        link("Kancheepuram", "Ranipet", "Tiruvannamalai");
        link("Ranipet", "Vellore", "Tiruvannamalai");
        link("Vellore", "Tirupathur", "Tiruvannamalai");
        link("Tirupathur", "Krishnagiri", "Tiruvannamalai", "Dharmapuri", "Salem");
        link("Krishnagiri", "Dharmapuri");
        link("Dharmapuri", "Salem", "Tiruvannamalai", "Kallakurichi", "Erode");
        link("Tiruvannamalai", "Viluppuram", "Kallakurichi");
        link("Viluppuram", "Cuddalore", "Kallakurichi");
        link("Kallakurichi", "Cuddalore", "Salem", "Perambalur");
        link("Cuddalore", "Perambalur", "Ariyalur", "Mayiladuthurai");
        link("Mayiladuthurai", "Tiruvarur", "Nagapattinam", "Thanjavur", "Ariyalur");
        link("Nagapattinam", "Tiruvarur");
        link("Tiruvarur", "Thanjavur");
        link("Thanjavur", "Ariyalur", "Tiruchirappalli", "Pudukkottai");
        link("Ariyalur", "Perambalur", "Tiruchirappalli");
        link("Perambalur", "Salem", "Namakkal", "Tiruchirappalli");
        link("Salem", "Namakkal", "Erode", "Tiruchirappalli");
        link("Namakkal", "Erode", "Karur", "Tiruchirappalli");
        link("Erode", "The Nilgiris", "Coimbatore", "Tiruppur", "Karur");
        link("The Nilgiris", "Coimbatore");
        link("Coimbatore", "Tiruppur");
        link("Tiruppur", "Karur", "Dindigul");
        link("Karur", "Dindigul", "Tiruchirappalli");
        link("Tiruchirappalli", "Dindigul", "Pudukkottai", "Sivaganga", "Madurai");
        link("Pudukkottai", "Sivaganga", "Ramanathapuram");
        link("Dindigul", "Theni", "Madurai", "Sivaganga");
        link("Madurai", "Theni", "Virudhunagar", "Sivaganga");
        link("Theni", "Virudhunagar");
        link("Sivaganga", "Virudhunagar", "Ramanathapuram");
        link("Ramanathapuram", "Virudhunagar", "Thoothukudi");
        link("Virudhunagar", "Tenkasi", "Tirunelveli", "Thoothukudi");
        link("Thoothukudi", "Tirunelveli", "Kanniyakumari");
        link("Tirunelveli", "Tenkasi", "Kanniyakumari");
    }

    private LocationUtil() {}

    private static void link(String a, String... neighbors) {
        String keyA = normalizeDistrict(a);
        for (String b : neighbors) {
            String keyB = normalizeDistrict(b);
            NEARBY_DISTRICTS.computeIfAbsent(keyA, k -> new HashSet<>()).add(keyB);
            NEARBY_DISTRICTS.computeIfAbsent(keyB, k -> new HashSet<>()).add(keyA);
        }
    }

    public static String normalizeDistrict(String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim().toLowerCase(Locale.ENGLISH).replaceAll("\\s+", " ");
        if (cleaned.isEmpty()) return "";
        return DISTRICT_ALIASES.getOrDefault(cleaned, cleaned);
    }

    public static String normalizeText(String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.ENGLISH).replaceAll("\\s+", " ");
    }

    public static boolean hasMemberLocation(MemberProfile mp) {
        if (mp == null) return false;
        return !normalizeText(mp.getDistrict()).isEmpty()
            || !normalizeText(mp.getCity()).isEmpty()
            || !normalizeText(mp.getState()).isEmpty();
    }

    public static boolean isNearbyDistrict(String districtA, String districtB) {
        String a = normalizeDistrict(districtA);
        String b = normalizeDistrict(districtB);
        if (a.isEmpty() || b.isEmpty() || a.equals(b)) return false;
        Set<String> adj = NEARBY_DISTRICTS.get(a);
        return adj != null && adj.contains(b);
    }

    /**
     * Calculates Haversine great-circle distance in kilometers.
     * Returns null if either coordinate pair is missing or out of valid Earth bounds.
     */
    public static Double haversineDistanceKm(Double lat1, Double lon1, Double lat2, Double lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return null;
        }
        if (Math.abs(lat1) > 90.0 || Math.abs(lat2) > 90.0 || Math.abs(lon1) > 180.0 || Math.abs(lon2) > 180.0) {
            return null;
        }
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double km = R * c;
        return Math.round(km * 10.0) / 10.0;
    }

    /**
     * Classifies a rehabilitation center relative to the authenticated member's saved location.
     * Never fabricates proximity when location fields are absent.
     */
    public static String classifyMatch(MemberProfile member, RehabilitationCenter center, Double distanceKm) {
        if (member == null || center == null || !hasMemberLocation(member)) {
            return TIER_OTHER;
        }

        String mDistrict = normalizeDistrict(member.getDistrict());
        String cDistrict = normalizeDistrict(center.getDistrict());
        String mCity = normalizeText(member.getCity());
        String cCity = normalizeText(center.getCity());
        String mState = normalizeText(member.getState());
        String cState = normalizeText(center.getState());

        // Require matching state if both states are specified
        boolean stateCompatible = mState.isEmpty() || cState.isEmpty() || mState.equals(cState);

        if (stateCompatible && !mDistrict.isEmpty()) {
            if (!cDistrict.isEmpty() && mDistrict.equals(cDistrict)) {
                return TIER_SAME_DISTRICT;
            }
            if (cDistrict.isEmpty() && !cCity.isEmpty() && mDistrict.equals(normalizeDistrict(cCity))) {
                return TIER_SAME_DISTRICT;
            }
            if (!cDistrict.isEmpty() && isNearbyDistrict(mDistrict, cDistrict)) {
                return TIER_NEARBY_DISTRICT;
            }
            if (cDistrict.isEmpty() && !cCity.isEmpty() && isNearbyDistrict(mDistrict, cCity)) {
                return TIER_NEARBY_DISTRICT;
            }
        }

        // Fallback if district was missing on older member records but city matches
        if (stateCompatible && mDistrict.isEmpty() && !mCity.isEmpty() && !cCity.isEmpty()) {
            if (mCity.equals(cCity)) {
                return TIER_SAME_DISTRICT;
            }
            if (isNearbyDistrict(mCity, cCity)) {
                return TIER_NEARBY_DISTRICT;
            }
        }

        // Coordinate proximity fallback only if real coordinates exist on both sides
        if (distanceKm != null && distanceKm <= NEARBY_DISTANCE_KM_THRESHOLD) {
            return TIER_NEARBY_DISTRICT;
        }

        return TIER_OTHER;
    }

    public static String getTierLabel(String tier) {
        if (TIER_SAME_DISTRICT.equals(tier)) return "Same District";
        if (TIER_NEARBY_DISTRICT.equals(tier)) return "Nearby District";
        return "Other Locations";
    }

    /**
     * Validates that a phone number is a real contact number (not empty, placeholder, or all-zeros).
     */
    public static boolean isValidPhone(String rawPhone) {
        if (rawPhone == null) return false;
        String trimmed = rawPhone.trim();
        if (trimmed.isEmpty()) return false;
        String lower = trimmed.toLowerCase(Locale.ENGLISH);
        if ("na".equals(lower) || "n/a".equals(lower) || "unavailable".equals(lower) || "none".equals(lower)) {
            return false;
        }
        String digitsOnly = trimmed.replaceAll("[^0-9]", "");
        if (digitsOnly.length() < 7 || digitsOnly.length() > 15) {
            return false;
        }
        // Reject dummy repeated zeros
        if (digitsOnly.matches("^0+$")) {
            return false;
        }
        return true;
    }

    /**
     * Formats a stored center phone number into a safe RFC-3966 tel: URI (e.g., tel:+919876543210).
     * Returns null if the number is missing or invalid.
     */
    public static String formatTelUri(String rawPhone) {
        if (!isValidPhone(rawPhone)) {
            return null;
        }
        String trimmed = rawPhone.trim();
        String digits = trimmed.replaceAll("[^0-9]", "");
        if (trimmed.startsWith("+")) {
            return "tel:+" + digits;
        }
        // Standard 10-digit Indian mobile number without country code
        if (digits.length() == 10 && digits.matches("^[6-9]\\d{9}$")) {
            return "tel:+91" + digits;
        }
        // 12-digit starting with 91
        if (digits.length() == 12 && digits.startsWith("91")) {
            return "tel:+" + digits;
        }
        return "tel:" + digits;
    }
}
