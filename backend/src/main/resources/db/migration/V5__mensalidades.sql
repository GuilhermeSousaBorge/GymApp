-- Mensalidade: a cobrança de um período de uma matrícula.
CREATE TABLE charges (
    id             UUID        PRIMARY KEY,
    membership_id  UUID        NOT NULL REFERENCES memberships (id),
    amount_cents   BIGINT      NOT NULL,
    due_date       DATE        NOT NULL,
    status         VARCHAR(20) NOT NULL,
    -- paid_on, method e version entram em uso no B18 (baixa)
    paid_on        DATE,
    method         VARCHAR(20),
    version        BIGINT      NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT charges_amount_cents_ck CHECK (amount_cents > 0),
    CONSTRAINT charges_status_ck       CHECK (status IN ('PENDING', 'OVERDUE', 'PAID', 'CANCELLED')),
    CONSTRAINT charges_method_ck       CHECK (method IN ('PIX', 'CARD', 'CASH', 'BOLETO')),
    -- só a paga tem data e forma de pagamento
    CONSTRAINT charges_paid_on_ck      CHECK ((status = 'PAID') = (paid_on IS NOT NULL)),
    CONSTRAINT charges_paid_method_ck  CHECK ((status = 'PAID') = (method IS NOT NULL)),
    -- uma mensalidade por matrícula e vencimento: é o que deixa o job diário (B19) rodar duas vezes sem duplicar
    CONSTRAINT charges_membership_due_date_uk UNIQUE (membership_id, due_date)
);
