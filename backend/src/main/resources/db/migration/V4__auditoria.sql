-- Auditoria: quem fez o quê, quando e por quê. Só recebe INSERT; ninguém edita nem apaga.
CREATE TABLE audit_log (
    id         UUID         PRIMARY KEY,
    actor_id   UUID         NOT NULL REFERENCES users (id),
    action     VARCHAR(40)  NOT NULL,
    -- entity_id não tem chave estrangeira: a mesma tabela aponta para matrículas e, depois, mensalidades
    entity     VARCHAR(40)  NOT NULL,
    entity_id  UUID         NOT NULL,
    reason     VARCHAR(500) NOT NULL,
    at         TIMESTAMPTZ  NOT NULL
);

CREATE INDEX audit_log_entity_idx ON audit_log (entity, entity_id);
