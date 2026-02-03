package com.example.users.repository;

import com.example.users.model.UserEntity;
import org.springframework.data.jpa.domain.Specification;

public final class UserSpecifications {

    private UserSpecifications() {}

    public static Specification<UserEntity> nomeContainsIgnoreCase(String nome) {
        return (root, query, cb) ->
                (nome == null || nome.isBlank())
                        ? cb.conjunction()
                        : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    public static Specification<UserEntity> cognomeContainsIgnoreCase(String cognome) {
        return (root, query, cb) ->
                (cognome == null || cognome.isBlank())
                        ? cb.conjunction()
                        : cb.like(cb.lower(root.get("cognome")), "%" + cognome.toLowerCase() + "%");
    }
}
