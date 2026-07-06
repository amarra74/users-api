package com.example.users.audit;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.example.users.config.LocalTimestampFormatter;

public record AuditEventResponse(
        String id,
        String eventType,
        String actor,
        String actorSubject,
        List<String> actorRoles,
        String targetType,
        String targetId,
        Instant timestamp,
        String timestampLocal,
        String ipAddress,
        String httpMethod,
        String path,
        String correlationId,
        Map<String, Object> details
) {
    public static AuditEventResponse from(AuditEventDocument document, LocalTimestampFormatter localTimestampFormatter) {
        return new AuditEventResponse(
                document.getId(),
                document.getEventType(),
                document.getActor(),
                document.getActorSubject(),
                document.getActorRoles(),
                document.getTargetType(),
                document.getTargetId(),
                document.getTimestamp(),
                document.getTimestampLocal() != null ? document.getTimestampLocal() : localTimestampFormatter.format(document.getTimestamp()),
                document.getIpAddress(),
                document.getHttpMethod(),
                document.getPath(),
                document.getCorrelationId(),
                document.getDetails()
        );
    }
}
