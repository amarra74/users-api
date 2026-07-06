package com.example.users.audit;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.example.users.observability.CorrelationId;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class AuditActorProvider {

    public AuditActor currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        String username = "anonymous";
        String subject = null;
        List<String> roles = List.of();

        if (authentication != null) {
            username = authentication.getName();
            roles = authentication.getAuthorities().stream()
                    .map(authority -> authority.getAuthority())
                    .sorted()
                    .toList();

            if (authentication instanceof JwtAuthenticationToken jwtAuthenticationToken) {
                Jwt jwt = jwtAuthenticationToken.getToken();
                subject = jwt.getSubject();
                String preferredUsername = jwt.getClaimAsString("preferred_username");
                if (preferredUsername != null && !preferredUsername.isBlank()) {
                    username = preferredUsername;
                }
            }
        }

        HttpRequestInfo requestInfo = currentRequestInfo();
        return new AuditActor(
                username,
                subject,
                roles,
                requestInfo.ipAddress(),
                requestInfo.httpMethod(),
                requestInfo.path(),
                CorrelationId.current()
        );
    }

    private HttpRequestInfo currentRequestInfo() {
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        if (!(requestAttributes instanceof ServletRequestAttributes servletRequestAttributes)) {
            return new HttpRequestInfo(null, null, null);
        }

        HttpServletRequest request = servletRequestAttributes.getRequest();
        return new HttpRequestInfo(
                resolveClientIp(request),
                request.getMethod(),
                request.getRequestURI()
        );
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    public record AuditActor(
            String username,
            String subject,
            List<String> roles,
            String ipAddress,
            String httpMethod,
            String path,
            String correlationId
    ) {}

    private record HttpRequestInfo(String ipAddress, String httpMethod, String path) {}
}
