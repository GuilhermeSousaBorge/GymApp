package com.gymapp.auth;

import com.gymapp.shared.domain.Email;
import com.gymapp.shared.error.InvalidDataException;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 254)
    private Email email;

    private String passwordHash;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Role role;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private UserStatus status;

    @CreationTimestamp
    private ZonedDateTime createdAt;

    @UpdateTimestamp
    private ZonedDateTime updatedAt;

    protected User() {
    }

    private User(String name, Email email, Role role){

        if(name == null || name.isBlank()) throw new InvalidDataException("O nome nao pode ser vazio", "INVALID_USER_NAME");
        if(name.trim().length() > 120) throw new InvalidDataException("O nome nao pode ter mais que 120 caracteres", "INVALID_USER_NAME");
        if(email == null) throw new InvalidDataException("O email nao pode ser vazio", "INVALID_EMAIL");
        if(role == null) throw new InvalidDataException("O cargo nao pode ser vazio", "INVALID_ROLE");
        this.id = UUID.randomUUID();
        this.name = name.trim();
        this.email = email;
        this.passwordHash = null;
        this.role = role;
        this.status = UserStatus.PENDING;
    }


    public static User invite(String name, Email email, Role role){
        return new User(name, email, role);
    }

    public void definePassword(String hash){
        if(this.status == UserStatus.INACTIVE) throw new InactiveUserException("Usuário inativo", "USER_INACTIVE");
        if(hash == null || hash.isBlank()) throw new InvalidDataException("A senha nao pode ser vazia", "INVALID_PASSWORD");
        this.passwordHash = hash;
        this.status = UserStatus.ACTIVE;
    }

    public void rename(String name){
        if(name == null || name.isBlank()) throw new InvalidDataException("O nome nao pode ser vazio", "INVALID_USER_NAME");
        this.name = name;
    }

    public void deactivate(){
        this.status = UserStatus.INACTIVE;
    }

    public void reactivate(){
        if(this.status != UserStatus.INACTIVE) return;
        this.status = this.passwordHash == null ? UserStatus.PENDING : UserStatus.ACTIVE;
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Email getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public boolean isActive(){
        return this.status == UserStatus.ACTIVE;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }
}
