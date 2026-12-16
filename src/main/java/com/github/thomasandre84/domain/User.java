package com.github.thomasandre84.domain;

import io.quarkus.security.jpa.Password;
import io.quarkus.security.jpa.Roles;
import io.quarkus.security.jpa.UserDefinition;
import io.quarkus.security.jpa.Username;
import jakarta.persistence.*;

import java.util.UUID;

/**
 * Login-fähiger Benutzer. Das Passwort wird als bcrypt-Hash (Modular Crypt Format) gespeichert
 * und von quarkus-security-jpa beim Login geprüft.
 */
@Entity
@Table(name = "app_user")
@UserDefinition
public class User {

    public static final String ROLE_USER = "user";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Username
    @Column(unique = true, nullable = false)
    private String username;

    @Password
    @Column(nullable = false)
    private String password;

    @Roles
    @Column(nullable = false)
    private String role = ROLE_USER;

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    /**
     * @param passwordHash bcrypt-Hash, niemals Klartext
     */
    public void setPassword(String passwordHash) {
        this.password = passwordHash;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
