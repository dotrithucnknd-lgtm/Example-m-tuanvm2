package com.cereal_management.config;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.stereotype.Component;

import com.cereal_management.service.AuditLogService;
import com.cereal_management.util.ClientIpResolver;

@Component
public class AuditAuthEventListener {

    private final AuditLogService auditLogService;
    private final ClientIpResolver clientIpResolver;

    public AuditAuthEventListener(AuditLogService auditLogService, ClientIpResolver clientIpResolver) {
        this.auditLogService = auditLogService;
        this.clientIpResolver = clientIpResolver;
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
                clientIpResolver.resolveCurrentRequest()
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
                clientIpResolver.resolveCurrentRequest()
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
                clientIpResolver.resolveCurrentRequest()
        );
    }
}
