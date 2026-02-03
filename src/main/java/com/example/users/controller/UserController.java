package com.example.users.controller;

import com.example.users.dto.CsvImportReport;
import com.example.users.dto.UserCreateRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import com.example.users.service.UserService;
import jakarta.validation.Valid;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    // CREATE
    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserCreateRequest req) {
        UserResponse created = service.create(req);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    // READ by id
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable("id") Integer id) {
        return service.getById(id);
    }

    // SEARCH (filtri opzionali + pageable)
    @GetMapping
    public Page<UserResponse> search(
            @RequestParam(name = "nome", required = false) String nome,
            @RequestParam(name = "cognome", required = false) String cognome,
            Pageable pageable
    ) {
        return service.search(nome, cognome, pageable);
    }

    // UPDATE (partial)
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable("id") Integer id, @Valid @RequestBody UserUpdateRequest req) {
        return service.update(id, req);
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Integer id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // CSV IMPORT
    // Header consigliato:
    // cfuser,nome,cognome,mail,indirizzo
    // Accetta anche "codiceFiscale" al posto di "cfuser"
    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportReport importCsv(@RequestPart("file") MultipartFile file) throws Exception {
        if (file.isEmpty()) {
            return new CsvImportReport(0, 0, 0, List.of());
        }

        List<CsvImportReport.RowError> errors = new ArrayList<>();
        int total = 0;
        int upserted = 0;

        // Leggo tutto (max 10MB nel tuo config) per:
        // 1) rimuovere BOM
        // 2) capire se il CSV è separato da ';' o ','
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        if (!content.isEmpty() && content.charAt(0) == '\uFEFF') {
            content = content.substring(1); // rimuove BOM
        }

        String firstLine = content.lines().findFirst().orElse("");
        char delimiter = detectDelimiter(firstLine); // ';' oppure ','

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .setIgnoreHeaderCase(true)
                .build();

        try (CSVParser parser = new CSVParser(new java.io.StringReader(content), format)) {
            for (CSVRecord r : parser) {
                total++;
                int rowNumber = (int) r.getRecordNumber() + 1; // +1 per includere header come riga 1 (approssimazione)

                try {
                    String cf = firstNonBlank(r, "codiceFiscale", "cfuser");
                    String nome = getOptional(r, "nome");
                    String cognome = getOptional(r, "cognome");
                    String mail = getOptional(r, "mail");
                    String indirizzo = getOptional(r, "indirizzo");

                    service.upsertByCodiceFiscale(new UserCreateRequest(cf, nome, cognome, mail, indirizzo));
                    upserted++;
                } catch (Exception ex) {
                    errors.add(new CsvImportReport.RowError(rowNumber, ex.getMessage()));
                }
            }
        }

        return new CsvImportReport(total, upserted, errors.size(), errors);
    }

    private static char detectDelimiter(String headerLine) {
        long semicolons = headerLine.chars().filter(c -> c == ';').count();
        long commas = headerLine.chars().filter(c -> c == ',').count();
        return (semicolons > commas) ? ';' : ',';
    }

    private String getOptional(CSVRecord r, String header) {
        if (r.isMapped(header)) {
            String v = r.get(header);
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }

    private String firstNonBlank(CSVRecord r, String... headers) {
        for (String h : headers) {
            if (r.isMapped(h)) {
                String v = r.get(h);
                if (v != null && !v.isBlank()) return v;
            }
        }
        throw new IllegalArgumentException("Colonna mancante o vuota: " + String.join(" / ", headers));
    }
}
