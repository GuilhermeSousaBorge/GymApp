package com.gymapp.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String tokenHash;

    @Column(nullable = false)
    private UUID familyId;

    @Column(nullable = false)
    private ZonedDateTime expiresAt;

    private ZonedDateTime revokedAt;

    @CreationTimestamp
    @Column(nullable = false)
    private ZonedDateTime createdAt;

    protected RefreshToken() {
    }

    private RefreshToken(UUID userId, String hash, ZonedDateTime expiresAt){

        this.id = UUID.randomUUID();
        this.userId = Objects.requireNonNull(userId, "userId");
        this.tokenHash = Objects.requireNonNull(hash, "token hash");
        this.familyId = UUID.randomUUID();
        this.expiresAt = Objects.requireNonNull(expiresAt, "expireAt");
        this.revokedAt = null;
    }

    private RefreshToken(UUID userId, String hash, ZonedDateTime expiresAt, UUID familyId){
        this(userId, hash, expiresAt);
        this.familyId = Objects.requireNonNull(familyId, "family id");
    }

    public static RefreshToken issue(UUID userId, String hash, ZonedDateTime expiresAt){
        return new RefreshToken(userId, hash, expiresAt);
    }

    public void revoke(){
        if(this.revokedAt != null) return;
        this.revokedAt = ZonedDateTime.now();
    }

    public RefreshToken rotate(String newHash, ZonedDateTime expiresAt){
        revoke();
        return new RefreshToken(this.userId, newHash, expiresAt, this.familyId);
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

    public UUID getFamilyId() {
        return familyId;
    }

    public boolean isRevoked(){
        return revokedAt != null;
    }

    public boolean isExpired(){
        return this.expiresAt.isBefore(ZonedDateTime.now());
    }

    public ZonedDateTime getExpiresAt() {
        return expiresAt;
    }

    public ZonedDateTime getRevokedAt() {
        return revokedAt;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }
}
