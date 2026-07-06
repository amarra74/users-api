package com.example.users.importhistory;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/imports")
@PreAuthorize("hasAuthority('ADMIN')")
public class CsvImportHistoryController {

    private final CsvImportHistoryService service;

    public CsvImportHistoryController(CsvImportHistoryService service) {
        this.service = service;
    }

    @GetMapping
    public Page<CsvImportHistoryResponse> search(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "executedBy", required = false) String executedBy,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return service.search(status, executedBy, from, to, pageable);
    }

    @GetMapping("/{id}")
    public CsvImportHistoryResponse getById(@PathVariable("id") String id) {
        return service.getById(id);
    }
}
