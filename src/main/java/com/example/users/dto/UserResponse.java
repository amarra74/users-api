package com.example.users.dto;

public record UserResponse(
        Integer id,
        String codiceFiscale,
        String nome,
        String cognome,
        String mail,
        String indirizzo
) {}
