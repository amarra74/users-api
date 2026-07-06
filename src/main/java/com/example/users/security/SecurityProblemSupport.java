package com.example.users.security;

import java.io.IOException;
import java.net.URI;
import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.example.users.audit.AuditEventService;
import com.example.users.observability.CorrelationId;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class SecurityProblemSupport implements AuthenticationEntryPoint, AccessDeniedHandler {

    private static final String PROBLEM_TYPE_BASE = "urn:problem-type:users-api:";

    private final ObjectMapper objectMapper;
    private final AuditEventService auditEventService;

    public SecurityProblemSupport(ObjectMapper objectMapper, AuditEventService auditEventService) {
        this.objectMapper = objectMapper;
        this.auditEventService = auditEventService;
    }

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        auditEventService.recordEvent("UNAUTHORIZED_ACCESS", "HTTP_REQUEST", request.getRequestURI(), Map.of(
                "method", request.getMethod(),
                "path", request.getRequestURI(),
                "reason", authException.getClass().getSimpleName()
        ));

        writeProblem(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "Unauthorized",
                "Autenticazione richiesta: fornisci un Bearer token valido.",
                "UNAUTHORIZED",
                "unauthorized"
        );
    }

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        auditEventService.recordEvent("ACCESS_DENIED", "HTTP_REQUEST", request.getRequestURI(), Map.of(
                "method", request.getMethod(),
                "path", request.getRequestURI(),
                "reason", accessDeniedException.getClass().getSimpleName()
        ));

        writeProblem(
                request,
                response,
                HttpStatus.FORBIDDEN,
                "Access denied",
                "Non hai i permessi necessari per accedere a questa risorsa.",
                "ACCESS_DENIED",
                "access-denied"
        );
    }

    private void writeProblem(HttpServletRequest request,
                              HttpServletResponse response,
                              HttpStatus status,
                              String title,
                              String detail,
                              String code,
                              String type) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create(PROBLEM_TYPE_BASE + type));
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("code", code);
        problem.setProperty("timestamp", OffsetDateTime.now().toString());
        problem.setProperty("correlationId", CorrelationId.current());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), problem);
    }
}
