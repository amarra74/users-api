package com.example.users.importhistory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.users.audit.AuditActorProvider;
import com.example.users.audit.AuditActorProvider.AuditActor;
import com.example.users.audit.AuditEventService;
import com.example.users.config.LocalTimestampFormatter;
import com.example.users.dto.CsvImportReport;
import com.example.users.importhistory.CsvImportHistoryDocument.RowIssueDocument;

@Service
public class CsvImportHistoryService {

    private static final Logger log = LoggerFactory.getLogger(CsvImportHistoryService.class);

    private final CsvImportHistoryRepository repository;
    private final MongoTemplate mongoTemplate;
    private final AuditActorProvider actorProvider;
    private final AuditEventService auditEventService;
    private final LocalTimestampFormatter localTimestampFormatter;

    public CsvImportHistoryService(CsvImportHistoryRepository repository,
                                   MongoTemplate mongoTemplate,
                                   AuditActorProvider actorProvider,
                                   AuditEventService auditEventService,
                                   LocalTimestampFormatter localTimestampFormatter) {
        this.repository = repository;
        this.mongoTemplate = mongoTemplate;
        this.actorProvider = actorProvider;
        this.auditEventService = auditEventService;
        this.localTimestampFormatter = localTimestampFormatter;
    }

    public String saveHistory(MultipartFile file, CsvImportReport report) {
        try {
            CsvImportHistoryDocument saved = repository.save(toDocument(file, report));

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("fileName", saved.getFileName());
            details.put("status", saved.getStatus());
            details.put("totalRows", saved.getTotalRows());
            details.put("insertedRows", saved.getInsertedRows());
            details.put("skippedRows", saved.getSkippedRows());
            details.put("duplicateRows", saved.getDuplicateRows());
            details.put("invalidRows", saved.getInvalidRows());

            auditEventService.recordEvent("CSV_IMPORT_EXECUTED", "CSV_IMPORT", saved.getId(), details);

            return saved.getId();
        } catch (Exception ex) {
            log.warn("CSV import history not saved. fileName={}, status={}",
                    file == null ? null : file.getOriginalFilename(),
                    report == null ? null : report.status(),
                    ex);
            return null;
        }
    }

    public Page<CsvImportHistoryResponse> search(String status,
                                                 String executedBy,
                                                 Instant from,
                                                 Instant to,
                                                 Pageable pageable) {
        Pageable effectivePageable = withDefaultSort(pageable);
        Query query = new Query();
        var criteria = new ArrayList<Criteria>();

        if (status != null && !status.isBlank()) {
            criteria.add(Criteria.where("status").is(status.trim()));
        }
        if (executedBy != null && !executedBy.isBlank()) {
            criteria.add(Criteria.where("executedBy").is(executedBy.trim()));
        }
        if (from != null || to != null) {
            Criteria executedAt = Criteria.where("executedAt");
            if (from != null) {
                executedAt = executedAt.gte(from);
            }
            if (to != null) {
                executedAt = executedAt.lte(to);
            }
            criteria.add(executedAt);
        }
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(Criteria[]::new)));
        }

        long total = mongoTemplate.count(query, CsvImportHistoryDocument.class);
        query.with(effectivePageable);

        var content = mongoTemplate.find(query, CsvImportHistoryDocument.class).stream()
                .map(document -> CsvImportHistoryResponse.from(document, localTimestampFormatter))
                .toList();

        return new PageImpl<>(content, effectivePageable, total);
    }

    public CsvImportHistoryResponse getById(String id) {
        return repository.findById(id)
                .map(document -> CsvImportHistoryResponse.from(document, localTimestampFormatter))
                .orElseThrow(() -> new NoSuchElementException("Storico import CSV non trovato: " + id));
    }

    private CsvImportHistoryDocument toDocument(MultipartFile file, CsvImportReport report) {
        AuditActor actor = actorProvider.currentActor();

        CsvImportHistoryDocument document = new CsvImportHistoryDocument();
        document.setFileName(file == null ? null : file.getOriginalFilename());
        document.setFileSizeBytes(file == null ? null : file.getSize());
        document.setContentType(file == null ? null : file.getContentType());
        document.setExecutedBy(actor.username());
        document.setExecutedBySubject(actor.subject());
        document.setExecutedByRoles(actor.roles());
        Instant executedAt = Instant.now();
        document.setExecutedAt(executedAt);
        document.setExecutedAtLocal(localTimestampFormatter.format(executedAt));
        document.setCorrelationId(actor.correlationId());
        document.setStatus(report.status());
        document.setTotalRows(report.totalRows());
        document.setInsertedRows(report.insertedRows());
        document.setSkippedRows(report.skippedRows());
        document.setDuplicateRows(report.duplicateRows());
        document.setInvalidRows(report.invalidRows());
        document.setIssues(report.issues() == null ? List.of() : report.issues().stream()
                .map(this::toIssueDocument)
                .toList());
        return document;
    }

    private RowIssueDocument toIssueDocument(CsvImportReport.RowIssue issue) {
        RowIssueDocument document = new RowIssueDocument();
        document.setRowNumber(issue.rowNumber());
        document.setSeverity(issue.severity());
        document.setCode(issue.code());
        document.setMessage(issue.message());
        return document;
    }

    private Pageable withDefaultSort(Pageable pageable) {
        if (pageable == null || pageable.isUnpaged()) {
            return PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "executedAt"));
        }
        if (pageable.getSort().isSorted()) {
            return pageable;
        }
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "executedAt"));
    }
}
