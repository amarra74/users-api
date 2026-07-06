package com.example.users.audit;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Map;
import java.util.NoSuchElementException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import com.example.users.audit.AuditActorProvider.AuditActor;
import com.example.users.config.LocalTimestampFormatter;

@Service
public class AuditEventService {

    private static final Logger log = LoggerFactory.getLogger(AuditEventService.class);

    private final AuditEventRepository repository;
    private final AuditActorProvider actorProvider;
    private final MongoTemplate mongoTemplate;
    private final LocalTimestampFormatter localTimestampFormatter;
    private final boolean auditEnabled;

    public AuditEventService(AuditEventRepository repository,
                             AuditActorProvider actorProvider,
                             MongoTemplate mongoTemplate,
                             LocalTimestampFormatter localTimestampFormatter,
                             @Value("${app.audit.enabled:true}") boolean auditEnabled) {
        this.repository = repository;
        this.actorProvider = actorProvider;
        this.mongoTemplate = mongoTemplate;
        this.localTimestampFormatter = localTimestampFormatter;
        this.auditEnabled = auditEnabled;
    }

    public void recordEvent(String eventType, String targetType, String targetId, Map<String, Object> details) {
        if (!auditEnabled) {
            return;
        }

        try {
            repository.save(buildDocument(eventType, targetType, targetId, details));
        } catch (Exception ex) {
            log.warn("Audit event not saved. eventType={}, targetType={}, targetId={}", eventType, targetType, targetId, ex);
        }
    }

    public Page<AuditEventResponse> search(String eventType,
                                           String actor,
                                           Instant from,
                                           Instant to,
                                           Pageable pageable) {
        Pageable effectivePageable = withDefaultSort(pageable);
        Query query = new Query();
        var criteria = new ArrayList<Criteria>();

        if (eventType != null && !eventType.isBlank()) {
            criteria.add(Criteria.where("eventType").is(eventType.trim()));
        }
        if (actor != null && !actor.isBlank()) {
            criteria.add(Criteria.where("actor").is(actor.trim()));
        }
        if (from != null || to != null) {
            Criteria timestamp = Criteria.where("timestamp");
            if (from != null) {
                timestamp = timestamp.gte(from);
            }
            if (to != null) {
                timestamp = timestamp.lte(to);
            }
            criteria.add(timestamp);
        }
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(Criteria[]::new)));
        }

        long total = mongoTemplate.count(query, AuditEventDocument.class);
        query.with(effectivePageable);

        var content = mongoTemplate.find(query, AuditEventDocument.class).stream()
                .map(document -> AuditEventResponse.from(document, localTimestampFormatter))
                .toList();

        return new PageImpl<>(content, effectivePageable, total);
    }

    public AuditEventResponse getById(String id) {
        return repository.findById(id)
                .map(document -> AuditEventResponse.from(document, localTimestampFormatter))
                .orElseThrow(() -> new NoSuchElementException("Audit event non trovato: " + id));
    }

    private AuditEventDocument buildDocument(String eventType, String targetType, String targetId, Map<String, Object> details) {
        AuditActor actor = actorProvider.currentActor();

        AuditEventDocument document = new AuditEventDocument();
        document.setEventType(eventType);
        document.setActor(actor.username());
        document.setActorSubject(actor.subject());
        document.setActorRoles(actor.roles());
        document.setTargetType(targetType);
        document.setTargetId(targetId);
        Instant timestamp = Instant.now();
        document.setTimestamp(timestamp);
        document.setTimestampLocal(localTimestampFormatter.format(timestamp));
        document.setIpAddress(actor.ipAddress());
        document.setHttpMethod(actor.httpMethod());
        document.setPath(actor.path());
        document.setCorrelationId(actor.correlationId());
        document.setDetails(details == null ? Map.of() : details);
        return document;
    }

    private Pageable withDefaultSort(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "timestamp"));
        }
        if (pageable.getSort().isSorted()) {
            return pageable;
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "timestamp"));
    }
}
