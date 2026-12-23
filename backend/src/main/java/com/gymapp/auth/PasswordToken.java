package com.gymapp.auth;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "password_tokens")
public class PasswordToken {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String tokenHash;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private PasswordTokenPurpose purpose;

    @Column(nullable = false)
    private ZonedDateTime expiresAt;

    private ZonedDateTime usedAt;

    @CreationTimestamp
    @Column(nullable = false)
    private ZonedDateTime createdAt;

    protected PasswordToken(){}

    private PasswordToken(UUID userId, String hash, PasswordTokenPurpose purpose, ZonedDateTime expiresAt){
        this.id = UUID.randomUUID();
        this.userId = Objects.requireNonNull(userId);
        this.tokenHash = Objects.requireNonNull(hash);
        this.purpose = Objects.requireNonNull(purpose);
        this.expiresAt = Objects.requireNonNull(expiresAt);
        this.usedAt = null;
    }

    public static PasswordToken issue(UUID userId, String hash, PasswordTokenPurpose purpose, ZonedDateTime expiresAt){
        return new PasswordToken(userId,hash, purpose, expiresAt);
    }

    public boolean isUsable(){
        return this.usedAt == null && ZonedDateTime.now().isBefore(this.expiresAt);
    }

    public void use(){
        if(!isUsable()) throw  new InvalidPasswordTokenException();
        this.usedAt = ZonedDateTime.now();
    }

    public void invalidate(){
        if(this.usedAt != null) return;
        this.usedAt = ZonedDateTime.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public PasswordTokenPurpose getPurpose() {
        return purpose;
    }

    public ZonedDateTime getExpiresAt() {
        return expiresAt;
    }

    public ZonedDateTime getUsedAt() {
        return usedAt;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }
}
