-- Fase 1: autenticação (módulo auth) e cadastro de pessoas (módulo people).
-- Enums são texto com CHECK; datas com fuso (timestamptz); ids UUID gerados pela aplicação.

-- ---------------------------------------------------------------------------
-- auth: quem pode entrar no sistema
-- ---------------------------------------------------------------------------
CREATE TABLE users (
    id             UUID         PRIMARY KEY,
    name           VARCHAR(120) NOT NULL,
    email          VARCHAR(254) NOT NULL,
    -- nulo até a pessoa aceitar o convite e definir a senha
    password_hash  VARCHAR(255),
    role           VARCHAR(20)  NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT users_role_ck   CHECK (role IN ('ADMIN', 'INSTRUCTOR', 'STUDENT')),
    CONSTRAINT users_status_ck CHECK (status IN ('PENDING', 'ACTIVE', 'INACTIVE')),
    -- usuário ativo sempre tem senha
    CONSTRAINT users_active_has_password_ck CHECK (status <> 'ACTIVE' OR password_hash IS NOT NULL)
);

-- e-mail único sem diferenciar maiúsculas (o tipo Email já normaliza, isto é a garantia do banco)
CREATE UNIQUE INDEX users_email_uk ON users (lower(email));

-- Refresh token opaco e rotativo: só o hash SHA-256 (hex) fica no banco.
-- Todos os tokens de uma mesma sessão compartilham family_id; reuso revoga a família.
CREATE TABLE refresh_tokens (
    id          UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  CHAR(64)    NOT NULL,
    family_id   UUID        NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    revoked_at  TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT refresh_tokens_token_hash_uk UNIQUE (token_hash)
);

CREATE INDEX refresh_tokens_user_id_idx   ON refresh_tokens (user_id);
CREATE INDEX refresh_tokens_family_id_idx ON refresh_tokens (family_id);

-- Token de uso único enviado por e-mail: convite (definir a primeira senha) ou recuperação.
CREATE TABLE password_tokens (
    id          UUID        PRIMARY KEY,
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  CHAR(64)    NOT NULL,
    purpose     VARCHAR(20) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT password_tokens_token_hash_uk UNIQUE (token_hash),
    CONSTRAINT password_tokens_purpose_ck    CHECK (purpose IN ('INVITE', 'RESET'))
);

CREATE INDEX password_tokens_user_id_idx ON password_tokens (user_id);

-- ---------------------------------------------------------------------------
-- people: cadastro do aluno (dados pessoais e sensíveis ficam fora de users)
-- Instrutor não tem tabela própria por enquanto: é um user com role INSTRUCTOR.
-- ---------------------------------------------------------------------------
CREATE TABLE students (
    id             UUID        PRIMARY KEY,
    user_id        UUID        NOT NULL REFERENCES users (id),
    -- só dígitos; a validação dos dígitos verificadores fica no tipo Cpf
    cpf            CHAR(11)    NOT NULL,
    birth_date     DATE,
    phone          VARCHAR(20),
    -- dado sensível (LGPD): lido só por ADMIN e pelo instrutor responsável
    health_notes   TEXT,
    -- instrutor responsável; nulo enquanto ninguém foi atribuído
    instructor_id  UUID        REFERENCES users (id) ON DELETE SET NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT students_user_id_uk UNIQUE (user_id),
    CONSTRAINT students_cpf_uk     UNIQUE (cpf),
    CONSTRAINT students_cpf_ck     CHECK (cpf ~ '^[0-9]{11}$')
);

CREATE INDEX students_instructor_id_idx ON students (instructor_id);
