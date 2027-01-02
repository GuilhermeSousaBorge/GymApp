-- Ficha de treino: um aluno tem uma ficha ativa, dividida em treinos (A, B, C), e cada treino
-- tem exercícios do catálogo. As três tabelas vêm juntas porque a ficha é gravada e lida inteira.
CREATE TABLE programs (
    id          UUID         PRIMARY KEY,
    student_id  UUID         NOT NULL REFERENCES students (id),
    -- o usuário que montou: o instrutor, o admin ou o próprio aluno
    created_by  UUID         NOT NULL REFERENCES users (id),
    name        VARCHAR(100) NOT NULL,
    goal        VARCHAR(200),
    status      VARCHAR(20)  NOT NULL,
    version     BIGINT       NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT programs_status_ck CHECK (status IN ('ACTIVE', 'ARCHIVED'))
);

-- Uma ficha ativa por aluno, e quantas arquivadas precisar: o mesmo índice parcial da matrícula.
CREATE UNIQUE INDEX programs_one_active_per_student_uk ON programs (student_id) WHERE status = 'ACTIVE';
CREATE INDEX programs_student_id_idx ON programs (student_id);

CREATE TABLE workouts (
    id          UUID        PRIMARY KEY,
    program_id  UUID        NOT NULL REFERENCES programs (id) ON DELETE CASCADE,
    name        VARCHAR(60) NOT NULL,
    notes       VARCHAR(500),
    position    INTEGER     NOT NULL,

    CONSTRAINT workouts_position_ck CHECK (position >= 0),
    -- DEFERRABLE: a conferência fica para o fim da transação. Trocar o Treino A de lugar com o B
    -- passa por um instante em que os dois têm a mesma posição.
    CONSTRAINT workouts_position_uk UNIQUE (program_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE TABLE workout_exercises (
    id            UUID        PRIMARY KEY,
    workout_id    UUID        NOT NULL REFERENCES workouts (id) ON DELETE CASCADE,
    exercise_id   UUID        NOT NULL REFERENCES exercises (id),
    sets          INTEGER     NOT NULL,
    -- texto, para caber "8-12", "até a falha" e "30 s"
    reps          VARCHAR(30) NOT NULL,
    rest_seconds  INTEGER,
    notes         VARCHAR(500),
    position      INTEGER     NOT NULL,

    CONSTRAINT workout_exercises_sets_ck         CHECK (sets BETWEEN 1 AND 20),
    CONSTRAINT workout_exercises_rest_seconds_ck CHECK (rest_seconds BETWEEN 0 AND 600),
    CONSTRAINT workout_exercises_position_ck     CHECK (position >= 0),
    CONSTRAINT workout_exercises_position_uk     UNIQUE (workout_id, position) DEFERRABLE INITIALLY DEFERRED
);

CREATE INDEX workout_exercises_exercise_id_idx ON workout_exercises (exercise_id);
