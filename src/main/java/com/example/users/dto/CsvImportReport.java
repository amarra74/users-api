package com.example.users.dto;

import java.util.List;

public record CsvImportReport(
        String importId,
        String status,
        int totalRows,
        int insertedRows,
        int skippedRows,
        int duplicateRows,
        int invalidRows,
        List<RowIssue> issues
) {
    public CsvImportReport(String status,
                           int totalRows,
                           int insertedRows,
                           int skippedRows,
                           int duplicateRows,
                           int invalidRows,
                           List<RowIssue> issues) {
        this(null, status, totalRows, insertedRows, skippedRows, duplicateRows, invalidRows, issues);
    }

    public CsvImportReport withImportId(String importId) {
        return new CsvImportReport(importId, status, totalRows, insertedRows, skippedRows, duplicateRows, invalidRows, issues);
    }

    public record RowIssue(int rowNumber, String severity, String code, String message) {}
}
