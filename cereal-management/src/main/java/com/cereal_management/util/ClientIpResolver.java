package com.cereal_management.util;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class ClientIpResolver {

    private static final List<String> IP_HEADER_CANDIDATES = List.of(
            "X-Forwarded-For",
            "X-Real-IP",
            "Forwarded",
            "CF-Connecting-IP",
            "True-Client-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP",
            "HTTP_X_FORWARDED_FOR",
            "HTTP_X_REAL_IP"
    );

    public String resolve(HttpServletRequest request) {
        if (request == null) {
            return null;
        }

        for (String headerName : IP_HEADER_CANDIDATES) {
            String resolved = extractFromHeader(headerName, request.getHeader(headerName));
            if (resolved != null) {
                return resolved;
            }
        }

        return cleanCandidate(request.getRemoteAddr());
    }

    public String resolveCurrentRequest() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        return resolve(attrs.getRequest());
    }

    private String extractFromHeader(String headerName, String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }

        if ("Forwarded".equalsIgnoreCase(headerName)) {
            return extractFromForwarded(rawValue);
        }

        for (String token : rawValue.split(",")) {
            String candidate = cleanCandidate(token);
            if (candidate != null) {
                return candidate;
            }
        }

        return null;
    }

    private String extractFromForwarded(String forwardedHeader) {
        for (String entry : forwardedHeader.split(",")) {
            for (String part : entry.split(";")) {
                String trimmed = part.trim();
                if (!trimmed.regionMatches(true, 0, "for=", 0, 4)) {
                    continue;
                }
                String candidate = cleanCandidate(trimmed.substring(4));
                if (candidate != null) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private String cleanCandidate(String rawValue) {
        if (rawValue == null) {
            return null;
        }

        String candidate = rawValue.trim();
        if (candidate.isEmpty()) {
            return null;
        }

        if (candidate.startsWith("\"") && candidate.endsWith("\"") && candidate.length() > 1) {
            candidate = candidate.substring(1, candidate.length() - 1).trim();
        }

        if (candidate.regionMatches(true, 0, "for=", 0, 4)) {
            candidate = candidate.substring(4).trim();
        }

        if (candidate.startsWith("[")) {
            int closingBracket = candidate.indexOf(']');
            if (closingBracket > 0) {
                candidate = candidate.substring(1, closingBracket);
            }
        }

        int zoneIdIndex = candidate.indexOf('%');
        if (zoneIdIndex > 0) {
            candidate = candidate.substring(0, zoneIdIndex);
        }

        if (candidate.startsWith("::ffff:")) {
            candidate = candidate.substring(7);
        }

        if (looksLikeIpv4WithPort(candidate)) {
            candidate = candidate.substring(0, candidate.lastIndexOf(':'));
        }

        if ("unknown".equalsIgnoreCase(candidate) || "_hidden".equalsIgnoreCase(candidate)) {
            return null;
        }

        if ("::1".equals(candidate) || "0:0:0:0:0:0:0:1".equals(candidate)) {
            return "127.0.0.1";
        }

        return candidate;
    }

    private boolean looksLikeIpv4WithPort(String candidate) {
        int firstColon = candidate.indexOf(':');
        int lastColon = candidate.lastIndexOf(':');
        return firstColon > 0 && firstColon == lastColon && candidate.contains(".");
    }
}
