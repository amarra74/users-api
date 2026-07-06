package com.example.users.importhistory;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "csv_import_history")
@CompoundIndex(name = "executed_by_time_idx", def = "{'executedBy': 1, 'executedAt': -1}")
public class CsvImportHistoryDocument {

    @Id
    private String id;

    @Indexed
    private String status;

    private String fileName;
    private Long fileSizeBytes;
    private String contentType;

    @Indexed
    private String executedBy;

    private String executedBySubject;
    private List<String> executedByRoles;

    @Indexed
    private Instant executedAt;

    private String executedAtLocal;
    private String correlationId;

    private int totalRows;
    private int insertedRows;
    private int skippedRows;
    private int duplicateRows;
    private int invalidRows;
    private List<RowIssueDocument> issues;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public void setFileSizeBytes(Long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getExecutedBy() {
        return executedBy;
    }

    public void setExecutedBy(String executedBy) {
        this.executedBy = executedBy;
    }

    public String getExecutedBySubject() {
        return executedBySubject;
    }

    public void setExecutedBySubject(String executedBySubject) {
        this.executedBySubject = executedBySubject;
    }

    public List<String> getExecutedByRoles() {
        return executedByRoles;
    }

    public void setExecutedByRoles(List<String> executedByRoles) {
        this.executedByRoles = executedByRoles;
    }

    public Instant getExecutedAt() {
        return executedAt;
    }

    public void setExecutedAt(Instant executedAt) {
        this.executedAt = executedAt;
    }

    public String getExecutedAtLocal() {
        return executedAtLocal;
    }

    public void setExecutedAtLocal(String executedAtLocal) {
        this.executedAtLocal = executedAtLocal;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public int getTotalRows() {
        return totalRows;
    }

    public void setTotalRows(int totalRows) {
        this.totalRows = totalRows;
    }

    public int getInsertedRows() {
        return insertedRows;
    }

    public void setInsertedRows(int insertedRows) {
        this.insertedRows = insertedRows;
    }

    public int getSkippedRows() {
        return skippedRows;
    }

    public void setSkippedRows(int skippedRows) {
        this.skippedRows = skippedRows;
    }

    public int getDuplicateRows() {
        return duplicateRows;
    }

    public void setDuplicateRows(int duplicateRows) {
        this.duplicateRows = duplicateRows;
    }

    public int getInvalidRows() {
        return invalidRows;
    }

    public void setInvalidRows(int invalidRows) {
        this.invalidRows = invalidRows;
    }

    public List<RowIssueDocument> getIssues() {
        return issues;
    }

    public void setIssues(List<RowIssueDocument> issues) {
        this.issues = issues;
    }

    public static class RowIssueDocument {
        private int rowNumber;
        private String severity;
        private String code;
        private String message;

        public int getRowNumber() {
            return rowNumber;
        }

        public void setRowNumber(int rowNumber) {
            this.rowNumber = rowNumber;
        }

        public String getSeverity() {
            return severity;
        }

        public void setSeverity(String severity) {
            this.severity = severity;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }
}
