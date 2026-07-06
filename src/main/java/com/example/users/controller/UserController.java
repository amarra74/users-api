package com.example.users.controller;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.example.users.dto.CsvImportReport;
import com.example.users.dto.UserCreateRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import com.example.users.exception.ConflictException;
import com.example.users.importhistory.CsvImportHistoryService;
import com.example.users.service.UserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final int MAX_CODICE_FISCALE_LENGTH = 45;
    private static final int MAX_NOME_LENGTH = 45;
    private static final int MAX_COGNOME_LENGTH = 45;
    private static final int MAX_MAIL_LENGTH = 65;
    private static final int MAX_INDIRIZZO_LENGTH = 65;
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
            Pattern.CASE_INSENSITIVE
    );

    private final UserService service;
    private final CsvImportHistoryService importHistoryService;

    public UserController(UserService service, CsvImportHistoryService importHistoryService) {
        this.service = service;
        this.importHistoryService = importHistoryService;
    }

    // CREATE
    @PreAuthorize("hasAnyAuthority('USER_WRITE', 'ADMIN')")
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

 
    @PreAuthorize("hasAnyAuthority('USER_READ', 'ADMIN')")
    @GetMapping("/{id}")
    public UserResponse get(@PathVariable("id") Integer id) {
        return service.getById(id);
    }

    @PreAuthorize("hasAnyAuthority('USER_READ', 'ADMIN')")
    @GetMapping
    public Page<UserResponse> search(
            @RequestParam(name = "nome", required = false) String nome,
            @RequestParam(name = "cognome", required = false) String cognome,
            Pageable pageable
    ) {
        return service.search(nome, cognome, pageable);
    }

    @PreAuthorize("hasAnyAuthority('USER_WRITE', 'ADMIN')")
    @PutMapping("/{id}")
    public UserResponse update(@PathVariable("id") Integer id, @Valid @RequestBody UserUpdateRequest req) {
        return service.update(id, req);
    }

    @PreAuthorize("hasAnyAuthority('USER_DELETE', 'ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Integer id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    // CSV IMPORT
    // Colonne obbligatorie: cfuser/codiceFiscale, nome, cognome, mail.
    // Colonna facoltativa: indirizzo.
    // Il metodo inserisce solo nuovi utenti: non aggiorna utenti esistenti e segnala sempre le righe scartate.
    @PreAuthorize("hasAnyAuthority('USER_IMPORT', 'ADMIN')")
    @PostMapping(value = "/import-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportReport importCsv(@RequestPart("file") MultipartFile file) throws Exception {
        if (file.isEmpty()) {
            CsvImportReport report = new CsvImportReport("EMPTY_FILE", 0, 0, 0, 0, 0, List.of());
            return report.withImportId(importHistoryService.saveHistory(file, report));
        }

        List<CsvImportReport.RowIssue> issues = new ArrayList<>();
        Set<String> codiciFiscaliNelFile = new HashSet<>();
        int total = 0;
        int inserted = 0;
        int duplicateRows = 0;
        int invalidRows = 0;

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
            validateRequiredHeaders(parser.getHeaderMap());

            for (CSVRecord r : parser) {
                total++;
                int rowNumber = (int) r.getRecordNumber() + 1; // +1 perché la riga 1 è l'header

                try {
                    String cf = getRequired(r, "codiceFiscale", "cfuser");
                    String nome = getRequired(r, "nome");
                    String cognome = getRequired(r, "cognome");
                    String mail = getRequired(r, "mail");
                    String indirizzo = getOptional(r, "indirizzo");

                    validateMaxLength("codiceFiscale/cfuser", cf, MAX_CODICE_FISCALE_LENGTH);
                    validateMaxLength("nome", nome, MAX_NOME_LENGTH);
                    validateMaxLength("cognome", cognome, MAX_COGNOME_LENGTH);
                    validateMaxLength("mail", mail, MAX_MAIL_LENGTH);
                    validateMaxLength("indirizzo", indirizzo, MAX_INDIRIZZO_LENGTH);
                    validateEmail(mail);

                    String cfKey = normalizeCodiceFiscale(cf);
                    if (!codiciFiscaliNelFile.add(cfKey)) {
                        issues.add(new CsvImportReport.RowIssue(
                                rowNumber,
                                "WARNING",
                                "DUPLICATE_IN_CSV",
                                "Riga non inserita: codice fiscale già presente in un'altra riga del CSV: " + cf
                        ));
                        duplicateRows++;
                        continue;
                    }

                    if (service.existsByCodiceFiscale(cf)) {
                        issues.add(new CsvImportReport.RowIssue(
                                rowNumber,
                                "WARNING",
                                "DUPLICATE_IN_DATABASE",
                                "Riga non inserita: utente già presente nel database con codice fiscale: " + cf
                        ));
                        duplicateRows++;
                        continue;
                    }

                    service.create(new UserCreateRequest(cf, nome, cognome, mail, indirizzo));
                    inserted++;
                } catch (IllegalArgumentException ex) {
                    issues.add(new CsvImportReport.RowIssue(rowNumber, "ERROR", "INVALID_ROW", ex.getMessage()));
                    invalidRows++;
                } catch (ConflictException ex) {
                    issues.add(new CsvImportReport.RowIssue(
                            rowNumber,
                            "WARNING",
                            "DUPLICATE_IN_DATABASE",
                            "Riga non inserita: " + ex.getMessage()
                    ));
                    duplicateRows++;
                } catch (DataIntegrityViolationException ex) {
                    issues.add(new CsvImportReport.RowIssue(rowNumber, "ERROR", "DATA_INTEGRITY_VIOLATION",
                            "Riga non inserita: vincolo sui dati violato, verifica duplicati e valori non validi"));
                    invalidRows++;
                }
            }
        }

        int skippedRows = duplicateRows + invalidRows;
        CsvImportReport report = new CsvImportReport(resolveImportStatus(total, inserted, duplicateRows, invalidRows),
                total, inserted, skippedRows, duplicateRows, invalidRows, issues);
        return report.withImportId(importHistoryService.saveHistory(file, report));
    }

    private static char detectDelimiter(String headerLine) {
        long semicolons = headerLine.chars().filter(c -> c == ';').count();
        long commas = headerLine.chars().filter(c -> c == ',').count();
        return (semicolons > commas) ? ';' : ',';
    }

    private void validateRequiredHeaders(Map<String, Integer> headers) {
        if (!hasAnyHeader(headers, "codiceFiscale", "cfuser")) {
            throw new IllegalArgumentException("CSV non valido: colonna obbligatoria mancante: codiceFiscale/cfuser");
        }
        validateRequiredHeader(headers, "nome");
        validateRequiredHeader(headers, "cognome");
        validateRequiredHeader(headers, "mail");
    }

    private void validateRequiredHeader(Map<String, Integer> headers, String header) {
        if (!hasAnyHeader(headers, header)) {
            throw new IllegalArgumentException("CSV non valido: colonna obbligatoria mancante: " + header);
        }
    }

    private boolean hasAnyHeader(Map<String, Integer> headers, String... aliases) {
        return headers.keySet().stream()
                .anyMatch(existing -> {
                    String normalizedExisting = normalizeHeader(existing);
                    for (String alias : aliases) {
                        if (normalizedExisting.equals(normalizeHeader(alias))) {
                            return true;
                        }
                    }
                    return false;
                });
    }

    private String getOptional(CSVRecord r, String header) {
        if (r.isMapped(header)) {
            String v = r.get(header);
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }

    private String getRequired(CSVRecord r, String... headers) {
        for (String h : headers) {
            if (r.isMapped(h)) {
                String v = r.get(h);
                if (v != null && !v.isBlank()) return v.trim();
            }
        }
        throw new IllegalArgumentException("Campo obbligatorio mancante o vuoto: " + String.join("/", headers));
    }

    private void validateMaxLength(String field, String value, int maxLength) {
        if (value != null && value.length() > maxLength) {
            throw new IllegalArgumentException("Campo '" + field + "' troppo lungo: massimo " + maxLength + " caratteri");
        }
    }

    private void validateEmail(String mail) {
        if (!EMAIL_PATTERN.matcher(mail).matches()) {
            throw new IllegalArgumentException("Campo 'mail' non valido: " + mail);
        }
    }

    private String normalizeCodiceFiscale(String codiceFiscale) {
        return codiceFiscale.trim().toUpperCase();
    }

    private String resolveImportStatus(int total, int inserted, int duplicateRows, int invalidRows) {
        if (total == 0) {
            return "NO_ROWS";
        }
        if (duplicateRows == 0 && invalidRows == 0) {
            return "COMPLETED";
        }
        if (inserted == 0) {
            return "COMPLETED_NO_ROWS_INSERTED";
        }
        return "COMPLETED_WITH_ISSUES";
    }

    private String normalizeHeader(String header) {
        return header == null ? "" : header.trim().toLowerCase();
    }
}
