package com.example.users.service;

import com.example.users.dto.UserCreateRequest;
import com.example.users.dto.UserResponse;
import com.example.users.dto.UserUpdateRequest;
import com.example.users.exception.ConflictException;
import com.example.users.model.UserEntity;
import com.example.users.repository.UserRepository;
import com.example.users.repository.UserSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class UserService {

    private final UserRepository repo;

    public UserService(UserRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public UserResponse create(UserCreateRequest req) {
        String cf = req.codiceFiscale().trim();
        if (repo.existsByCodiceFiscale(cf)) {
            throw new ConflictException("User con codice fiscale già presente: " + cf);
        }

        UserEntity e = new UserEntity();
        e.setCodiceFiscale(cf);
        e.setNome(trimOrNull(req.nome()));
        e.setCognome(trimOrNull(req.cognome()));
        e.setMail(trimOrNull(req.mail()));
        e.setIndirizzo(trimOrNull(req.indirizzo()));

        return toResponse(repo.save(e));
    }

    public UserResponse getById(Integer id) {
        return repo.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new NoSuchElementException("User not found: " + id));
    }

    public Page<UserResponse> search(String nome, String cognome, Pageable pageable) {
        Specification<UserEntity> spec = Specification
                .where(UserSpecifications.nomeContainsIgnoreCase(nome))
                .and(UserSpecifications.cognomeContainsIgnoreCase(cognome));

        return repo.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional
    public UserResponse update(Integer id, UserUpdateRequest req) {
        UserEntity e = repo.findById(id)
                .orElseThrow(() -> new NoSuchElementException("User not found: " + id));

        if (req.codiceFiscale() != null) {
            String newCf = req.codiceFiscale().trim();
            if (!newCf.equalsIgnoreCase(e.getCodiceFiscale()) && repo.existsByCodiceFiscale(newCf)) {
                throw new ConflictException("User con codice fiscale già presente: " + newCf);
            }
            e.setCodiceFiscale(newCf);
        }
        if (req.nome() != null) e.setNome(trimOrNull(req.nome()));
        if (req.cognome() != null) e.setCognome(trimOrNull(req.cognome()));
        if (req.mail() != null) e.setMail(trimOrNull(req.mail()));
        if (req.indirizzo() != null) e.setIndirizzo(trimOrNull(req.indirizzo()));

        return toResponse(repo.save(e));
    }

    @Transactional
    public void delete(Integer id) {
        if (!repo.existsById(id)) {
            throw new NoSuchElementException("User not found: " + id);
        }
        repo.deleteById(id);
    }

    /**
     * Upsert per CSV import: usa cf come chiave naturale.
     */
    @Transactional
    public UserResponse upsertByCodiceFiscale(UserCreateRequest req) {
        String cf = req.codiceFiscale().trim();
        UserEntity e = repo.findByCodiceFiscale(cf).orElseGet(UserEntity::new);

        e.setCodiceFiscale(cf);
        e.setNome(trimOrNull(req.nome()));
        e.setCognome(trimOrNull(req.cognome()));
        e.setMail(trimOrNull(req.mail()));
        e.setIndirizzo(trimOrNull(req.indirizzo()));

        return toResponse(repo.save(e));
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

    private String trimOrNull(String s) {
        return (s == null) ? null : s.trim();
    }
}
