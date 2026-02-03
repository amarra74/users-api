package com.example.users.dto;

import java.util.List;

public record CsvImportReport(
        int totalRows,
        int upsertedRows,
        int failedRows,
        List<RowError> errors
) {
    public record RowError(int rowNumber, String message) {}
}
