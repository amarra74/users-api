package com.example.users.model;

import jakarta.persistence.*;

@Entity
@Table(name = "`user`")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "iduser", nullable = false)
    private Integer id;

    @Column(name = "cfuser", length = 45, nullable = false, unique = true)
    private String codiceFiscale;

    @Column(name = "nome", length = 45)
    private String nome;

    @Column(name = "cognome", length = 45)
    private String cognome;

    @Column(name = "mail", length = 65)
    private String mail;

    @Column(name = "indirizzo", length = 65)
    private String indirizzo;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getCodiceFiscale() { return codiceFiscale; }
    public void setCodiceFiscale(String codiceFiscale) { this.codiceFiscale = codiceFiscale; }

    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }

    public String getCognome() { return cognome; }
    public void setCognome(String cognome) { this.cognome = cognome; }

    public String getMail() { return mail; }
    public void setMail(String mail) { this.mail = mail; }

    public String getIndirizzo() { return indirizzo; }
    public void setIndirizzo(String indirizzo) { this.indirizzo = indirizzo; }
}
