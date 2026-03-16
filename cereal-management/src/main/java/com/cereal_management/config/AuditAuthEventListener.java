package com.cereal_management.config;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.cereal_management.service.AuditLogService;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class AuditAuthEventListener {

    private final AuditLogService auditLogService;

    public AuditAuthEventListener(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @EventListener
    public void onLoginSuccess(AuthenticationSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        if (auth == null || auth.getName() == null) {
            return;
        }
        auditLogService.createForUsername(
                auth.getName(),
                "LOGIN",
                "AUTH",
                null,
                null,
                "status=SUCCESS",
                resolveIp()
        );
    }

    @EventListener
    public void onLoginFailure(AbstractAuthenticationFailureEvent event) {
        Authentication auth = event.getAuthentication();
        String username = auth == null ? null : auth.getName();
        if (username == null || username.isBlank() || "anonymousUser".equals(username)) {
            return;
        }
        auditLogService.createForUsername(
                username,
                "LOGIN_FAILED",
                "AUTH",
                null,
                null,
                "reason=" + event.getException().getClass().getSimpleName(),
                resolveIp()
        );
    }

    @EventListener
    public void onLogoutSuccess(LogoutSuccessEvent event) {
        Authentication auth = event.getAuthentication();
        if (auth == null || auth.getName() == null) {
            return;
        }
        auditLogService.createForUsername(
                auth.getName(),
                "LOGOUT",
                "AUTH",
                null,
                null,
                "status=SUCCESS",
                resolveIp()
        );
    }

    private String resolveIp() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return null;
        }
        HttpServletRequest request = attrs.getRequest();
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
