package com.example.users.repository;

import com.example.users.model.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Integer>, JpaSpecificationExecutor<UserEntity> {

    Optional<UserEntity> findByCodiceFiscale(String codiceFiscale);

    boolean existsByCodiceFiscale(String codiceFiscale);

    boolean existsByCodiceFiscaleIgnoreCase(String codiceFiscale);
}
