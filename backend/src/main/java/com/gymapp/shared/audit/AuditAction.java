package com.gymapp.shared.audit;

/** O que pode ser auditado, e em que tipo de registro. */
public enum AuditAction {
    MEMBERSHIP_CANCELLED("MEMBERSHIP"),
    CHARGE_PAID("CHARGE"),
    CHARGE_CANCELLED("CHARGE"),
    CHARGE_REOPENED("CHARGE");

    private final String entity;

    AuditAction(String entity) {
        this.entity = entity;
    }

    public String entity() {
        return entity;
    }
}
