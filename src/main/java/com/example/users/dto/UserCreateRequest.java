package com.example.users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank @Size(max = 45) String codiceFiscale,
        @Size(max = 45) String nome,
        @Size(max = 45) String cognome,
        @Email @Size(max = 65) String mail,
        @Size(max = 65) String indirizzo
) {}
