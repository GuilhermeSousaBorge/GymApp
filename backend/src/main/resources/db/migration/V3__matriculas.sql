-- Matrícula: liga um aluno a um plano. Preço e período são copiados do plano (congelados),
-- para uma mudança no plano não alterar quem já está matriculado.
CREATE TABLE memberships (
    id             UUID        PRIMARY KEY,
    student_id     UUID        NOT NULL REFERENCES students (id),
    plan_id        UUID        NOT NULL REFERENCES plans (id),
    status         VARCHAR(20) NOT NULL,
    price_cents    BIGINT      NOT NULL,
    period_months  INTEGER     NOT NULL,
    starts_on      DATE        NOT NULL,
    -- nulo enquanto a matrícula está ativa: ela renova até alguém cancelar
    ends_on        DATE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT memberships_status_ck        CHECK (status IN ('ACTIVE', 'CANCELLED')),
    CONSTRAINT memberships_price_cents_ck   CHECK (price_cents > 0),
    CONSTRAINT memberships_period_months_ck CHECK (period_months IN (1, 3, 12)),
    -- só a cancelada tem data de fim
    CONSTRAINT memberships_ends_on_ck       CHECK ((status = 'CANCELLED') = (ends_on IS NOT NULL))
);

-- índice PARCIAL: vale só para as linhas ativas. Um aluno tem no máximo uma matrícula ativa,
-- e quantas canceladas precisar (histórico).
CREATE UNIQUE INDEX memberships_one_active_per_student_uk ON memberships (student_id) WHERE status = 'ACTIVE';

CREATE INDEX memberships_student_id_idx ON memberships (student_id);
CREATE INDEX memberships_plan_id_idx    ON memberships (plan_id);
