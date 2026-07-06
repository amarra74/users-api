package com.example.users.service;

import java.util.Map;

import com.example.users.audit.AuditEventService;
import com.example.users.dto.UserCreateRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import com.example.users.exception.ConflictException;
import com.example.users.exception.UserNotFoundException;
import com.example.users.model.UserEntity;
import com.example.users.repository.UserRepository;
import com.example.users.repository.UserSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
public class UserService {

    private final UserRepository repo;
    private final AuditEventService auditEventService;

    public UserService(UserRepository repo, AuditEventService auditEventService) {
        this.repo = repo;
        this.auditEventService = auditEventService;
    }

    @Transactional
    public UserResponse create(UserCreateRequest req) {
        String cf = req.codiceFiscale().trim();
        if (repo.existsByCodiceFiscaleIgnoreCase(cf)) {
            throw new ConflictException("User con codice fiscale già presente: " + cf);
        }

        UserEntity e = new UserEntity();
        e.setCodiceFiscale(cf);
        e.setNome(trimOrNull(req.nome()));
        e.setCognome(trimOrNull(req.cognome()));
        e.setMail(trimOrNull(req.mail()));
        e.setIndirizzo(trimOrNull(req.indirizzo()));

        UserEntity saved = repo.save(e);
        UserResponse response = toResponse(saved);
        auditEventService.recordEvent("USER_CREATED", "USER", String.valueOf(saved.getId()), userDetails(response));
        return response;
    }

    public UserResponse getById(Integer id) {
        return repo.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public Page<UserResponse> search(String nome, String cognome, Pageable pageable) {
        Specification<UserEntity> spec = Specification
                .where(UserSpecifications.nomeContainsIgnoreCase(nome))
                .and(UserSpecifications.cognomeContainsIgnoreCase(cognome));

        return repo.findAll(spec, pageable).map(this::toResponse);
    }


    public boolean existsByCodiceFiscale(String codiceFiscale) {
        return codiceFiscale != null && repo.existsByCodiceFiscaleIgnoreCase(codiceFiscale.trim());
    }

    @Transactional
    public UserResponse update(Integer id, UserUpdateRequest req) {
        UserEntity e = repo.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        UserResponse before = toResponse(e);

        if (req.codiceFiscale() != null) {
            String newCf = req.codiceFiscale().trim();
            if (!newCf.equalsIgnoreCase(e.getCodiceFiscale()) && repo.existsByCodiceFiscaleIgnoreCase(newCf)) {
                throw new ConflictException("User con codice fiscale già presente: " + newCf);
            }
            e.setCodiceFiscale(newCf);
        }
        if (req.nome() != null) e.setNome(trimOrNull(req.nome()));
        if (req.cognome() != null) e.setCognome(trimOrNull(req.cognome()));
        if (req.mail() != null) e.setMail(trimOrNull(req.mail()));
        if (req.indirizzo() != null) e.setIndirizzo(trimOrNull(req.indirizzo()));

        UserEntity saved = repo.save(e);
        UserResponse after = toResponse(saved);
        auditEventService.recordEvent("USER_UPDATED", "USER", String.valueOf(saved.getId()), Map.of(
                "before", userDetails(before),
                "after", userDetails(after)
        ));
        return after;
    }

    @Transactional
    public void delete(Integer id) {
        UserEntity e = repo.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        UserResponse deleted = toResponse(e);
        repo.delete(e);
        auditEventService.recordEvent("USER_DELETED", "USER", String.valueOf(id), userDetails(deleted));
    }


    private UserResponse toResponse(UserEntity e) {
        return new UserResponse(
                e.getId(),
                e.getCodiceFiscale(),
                e.getNome(),
                e.getCognome(),
                e.getMail(),
                e.getIndirizzo()
        );
    }

    private Map<String, Object> userDetails(UserResponse user) {
        return Map.of(
                "id", user.id(),
                "codiceFiscale", user.codiceFiscale(),
                "nome", nullToEmpty(user.nome()),
                "cognome", nullToEmpty(user.cognome()),
                "mail", nullToEmpty(user.mail()),
                "indirizzo", nullToEmpty(user.indirizzo())
        );
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String trimOrNull(String s) {
        return (s == null) ? null : s.trim();
    }
}
