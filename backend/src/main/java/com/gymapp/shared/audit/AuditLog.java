package com.gymapp.shared.audit;

import jakarta.persistence.*;

import java.time.ZonedDateTime;
import java.util.UUID;

/** Uma linha da auditoria. Não tem nenhum método que mude dados: o que foi registrado não se altera. */
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID actorId;

    @Column(nullable = false, length = 40)
    @Enumerated(EnumType.STRING)
    private AuditAction action;

    @Column(nullable = false, length = 40)
    private String entity;

    @Column(nullable = false)
    private UUID entityId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false)
    private ZonedDateTime at;

    protected AuditLog(){}

    AuditLog(UUID actorId, AuditAction action, UUID entityId, String reason, ZonedDateTime at) {
        this.id = UUID.randomUUID();
        this.actorId = actorId;
        this.action = action;
        this.entity = action.entity();
        this.entityId = entityId;
        this.reason = reason;
        this.at = at;
    }

    public UUID getId() {
        return id;
    }

    public UUID getActorId() {
        return actorId;
    }

    public AuditAction getAction() {
        return action;
    }

    public String getEntity() {
        return entity;
    }

    public UUID getEntityId() {
        return entityId;
    }

    public String getReason() {
        return reason;
    }

    public ZonedDateTime getAt() {
        return at;
    }
}
