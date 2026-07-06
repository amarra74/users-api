package com.example.users.exception;

import com.example.users.observability.CorrelationId;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String PROBLEM_TYPE_BASE = "urn:problem-type:users-api:";

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ProblemDetail> userNotFound(UserNotFoundException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                ex.getMessage(),
                "USER_NOT_FOUND",
                "user-not-found",
                req
        );
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<ProblemDetail> notFound(NoSuchElementException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.NOT_FOUND,
                "Resource not found",
                ex.getMessage(),
                "RESOURCE_NOT_FOUND",
                "resource-not-found",
                req
        );
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> conflict(ConflictException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.CONFLICT,
                "Conflict",
                ex.getMessage(),
                "CONFLICT",
                "conflict",
                req
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> dataIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        log.warn("Data integrity violation on {} {}: {}", req.getMethod(), req.getRequestURI(),
                ex.getMostSpecificCause().getMessage());

        return problem(
                HttpStatus.CONFLICT,
                "Data integrity violation",
                "Vincolo sui dati violato. Verifica che i valori siano validi e non duplicati.",
                "DATA_INTEGRITY_VIOLATION",
                "data-integrity-violation",
                req
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<Map<String, String>> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();

        ResponseEntity<ProblemDetail> response = problem(
                HttpStatus.BAD_REQUEST,
                "Validation error",
                "Uno o più campi della richiesta non sono validi.",
                "VALIDATION_ERROR",
                "validation-error",
                req
        );
        response.getBody().setProperty("errors", errors);
        return response;
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> constraintViolation(ConstraintViolationException ex, HttpServletRequest req) {
        List<Map<String, String>> errors = ex.getConstraintViolations().stream()
                .map(violation -> Map.of(
                        "field", violation.getPropertyPath().toString(),
                        "message", violation.getMessage()
                ))
                .toList();

        ResponseEntity<ProblemDetail> response = problem(
                HttpStatus.BAD_REQUEST,
                "Validation error",
                "Uno o più parametri della richiesta non sono validi.",
                "VALIDATION_ERROR",
                "validation-error",
                req
        );
        response.getBody().setProperty("errors", errors);
        return response;
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemDetail> missingRequestParameter(MissingServletRequestParameterException ex,
                                                                 HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Missing request parameter",
                "Parametro obbligatorio mancante: " + ex.getParameterName(),
                "MISSING_REQUEST_PARAMETER",
                "missing-request-parameter",
                req
        );
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ProblemDetail> missingRequestPart(MissingServletRequestPartException ex,
                                                            HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Missing request part",
                "Parte multipart obbligatoria mancante: " + ex.getRequestPartName(),
                "MISSING_REQUEST_PART",
                "missing-request-part",
                req
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> typeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Invalid request parameter",
                "Il parametro '" + ex.getName() + "' non è valido.",
                "INVALID_REQUEST_PARAMETER",
                "invalid-request-parameter",
                req
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> malformedJson(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Malformed request body",
                "Il corpo della richiesta non è valido o non è leggibile.",
                "MALFORMED_REQUEST_BODY",
                "malformed-request-body",
                req
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ProblemDetail> maxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "File too large",
                "Il file caricato supera la dimensione massima consentita.",
                "FILE_TOO_LARGE",
                "file-too-large",
                req
        );
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ProblemDetail> multipart(MultipartException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Invalid multipart request",
                "La richiesta multipart non è valida.",
                "INVALID_MULTIPART_REQUEST",
                "invalid-multipart-request",
                req
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> badRequest(IllegalArgumentException ex, HttpServletRequest req) {
        return problem(
                HttpStatus.BAD_REQUEST,
                "Bad request",
                ex.getMessage(),
                "BAD_REQUEST",
                "bad-request",
                req
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> generic(Exception ex, HttpServletRequest req) {
        log.error("Unexpected error on {} {}", req.getMethod(), req.getRequestURI(), ex);

        return problem(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal server error",
                "Errore interno inatteso. Riprova più tardi o contatta il supporto.",
                "INTERNAL_ERROR",
                "internal-error",
                req
        );
    }

    private Map<String, String> toFieldError(FieldError fieldError) {
        return Map.of(
                "field", fieldError.getField(),
                "message", fieldError.getDefaultMessage() == null ? "Campo non valido" : fieldError.getDefaultMessage()
        );
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status,
                                                  String title,
                                                  String detail,
                                                  String code,
                                                  String type,
                                                  HttpServletRequest req) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setType(URI.create(PROBLEM_TYPE_BASE + type));
        problem.setInstance(URI.create(req.getRequestURI()));
        problem.setProperty("code", code);
        problem.setProperty("timestamp", OffsetDateTime.now().toString());
        problem.setProperty("correlationId", CorrelationId.current());

        return ResponseEntity.status(status).body(problem);
    }
}
