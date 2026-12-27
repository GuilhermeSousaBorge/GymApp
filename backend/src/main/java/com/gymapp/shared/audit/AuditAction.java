package com.gymapp.shared.audit;

/** O que pode ser auditado, e em que tipo de registro. As ações das mensalidades entram no B18. */
public enum AuditAction {
    MEMBERSHIP_CANCELLED("MEMBERSHIP");

    private final String entity;

    AuditAction(String entity) {
        this.entity = entity;
    }

    public String entity() {
        return entity;
    }
}
