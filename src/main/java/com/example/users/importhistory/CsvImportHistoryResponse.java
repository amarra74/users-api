package com.example.users.importhistory;

import java.time.Instant;
import java.util.List;

import com.example.users.config.LocalTimestampFormatter;

public record CsvImportHistoryResponse(
        String id,
        String status,
        String fileName,
        Long fileSizeBytes,
        String contentType,
        String executedBy,
        String executedBySubject,
        List<String> executedByRoles,
        Instant executedAt,
        String executedAtLocal,
        String correlationId,
        int totalRows,
        int insertedRows,
        int skippedRows,
        int duplicateRows,
        int invalidRows,
        List<RowIssueResponse> issues
) {
    public static CsvImportHistoryResponse from(CsvImportHistoryDocument document, LocalTimestampFormatter localTimestampFormatter) {
        return new CsvImportHistoryResponse(
                document.getId(),
                document.getStatus(),
                document.getFileName(),
                document.getFileSizeBytes(),
                document.getContentType(),
                document.getExecutedBy(),
                document.getExecutedBySubject(),
                document.getExecutedByRoles(),
                document.getExecutedAt(),
                document.getExecutedAtLocal() != null ? document.getExecutedAtLocal() : localTimestampFormatter.format(document.getExecutedAt()),
                document.getCorrelationId(),
                document.getTotalRows(),
                document.getInsertedRows(),
                document.getSkippedRows(),
                document.getDuplicateRows(),
                document.getInvalidRows(),
                document.getIssues() == null ? List.of() : document.getIssues().stream()
                        .map(issue -> new RowIssueResponse(
                                issue.getRowNumber(),
                                issue.getSeverity(),
                                issue.getCode(),
                                issue.getMessage()
                        ))
                        .toList()
        );
    }

    public record RowIssueResponse(int rowNumber, String severity, String code, String message) {}
}
