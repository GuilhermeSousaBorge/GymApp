-- Catálogo de exercícios, usado para montar as fichas de treino.
-- Exercício não é apagado, é desativado: fichas antigas continuam apontando para ele.
CREATE TABLE exercises (
    id            UUID         PRIMARY KEY,
    name          VARCHAR(120) NOT NULL,
    muscle_group  VARCHAR(20)  NOT NULL,
    equipment     VARCHAR(80),
    instructions  TEXT,
    video_url     VARCHAR(500),
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT exercises_muscle_group_ck CHECK (muscle_group IN (
        'CHEST', 'BACK', 'SHOULDERS', 'BICEPS', 'TRICEPS', 'QUADRICEPS',
        'HAMSTRINGS', 'GLUTES', 'CALVES', 'CORE', 'CARDIO')),
    CONSTRAINT exercises_video_url_ck CHECK (video_url LIKE 'https://%')
);

-- "Supino Reto" e "supino reto" são o mesmo exercício
CREATE UNIQUE INDEX exercises_name_uk ON exercises (lower(name));

-- Catálogo inicial: a academia já começa com o básico e edita o que quiser depois.
INSERT INTO exercises (id, name, muscle_group, equipment, instructions)
SELECT gen_random_uuid(), e.name, e.muscle_group, e.equipment, e.instructions
FROM (VALUES
    ('Supino Reto',                     'CHEST',      'Barra',         'Exercício clássico para desenvolvimento do peitoral maior'),
    ('Supino Inclinado',                'CHEST',      'Barra',         'Foco na parte superior do peitoral'),
    ('Crucifixo',                       'CHEST',      'Halteres',      'Exercício de isolamento para o peitoral'),
    ('Puxada na Frente',                'BACK',       'Máquina',       'Exercício para dorsais com pegada aberta'),
    ('Remada Curvada',                  'BACK',       'Barra',         'Exercício composto para desenvolvimento das costas'),
    ('Remada Unilateral',               'BACK',       'Halter',        'Remada com foco em dorsal e estabilidade'),
    ('Desenvolvimento Militar',         'SHOULDERS',  'Barra',         'Exercício composto para deltoides'),
    ('Elevação Lateral',                'SHOULDERS',  'Halteres',      'Isolamento para deltoide lateral'),
    ('Elevação Frontal',                'SHOULDERS',  'Halteres',      'Foco no deltoide anterior'),
    ('Rosca Direta',                    'BICEPS',     'Barra',         'Exercício clássico para bíceps'),
    ('Rosca Alternada',                 'BICEPS',     'Halteres',      'Rosca unilateral para bíceps'),
    ('Rosca Scott',                     'BICEPS',     'Banco Scott',   'Isolamento máximo do bíceps'),
    ('Tríceps Corda',                   'TRICEPS',    'Polia',         'Extensão de tríceps na polia com corda'),
    ('Tríceps Testa',                   'TRICEPS',    'Barra W',       'Exercício focado na cabeça longa do tríceps'),
    ('Mergulho',                        'TRICEPS',    'Peso corporal', 'Exercício composto para tríceps'),
    ('Agachamento Livre',               'QUADRICEPS', 'Barra',         'Exercício composto para membros inferiores'),
    ('Leg Press',                       'QUADRICEPS', 'Máquina',       'Exercício para quadríceps e glúteos'),
    ('Cadeira Extensora',               'QUADRICEPS', 'Máquina',       'Isolamento do quadríceps'),
    ('Hack Machine',                    'QUADRICEPS', 'Máquina',       'Foco em quadríceps com suporte lombar'),
    ('Mesa Flexora',                    'HAMSTRINGS', 'Máquina',       'Isolamento dos posteriores de coxa'),
    ('Stiff',                           'HAMSTRINGS', 'Barra',         'Exercício para posterior e glúteos'),
    ('Elevação Pélvica',                'GLUTES',     'Barra',         'Exercício principal para glúteos'),
    ('Glúteo no Cabo',                  'GLUTES',     'Polia',         'Extensão de quadril focada em glúteo'),
    ('Elevação de Panturrilha em Pé',   'CALVES',     'Máquina',       'Trabalho do gastrocnêmio'),
    ('Elevação de Panturrilha Sentado', 'CALVES',     'Máquina',       'Foco no sóleo'),
    ('Abdominal Tradicional',           'CORE',       'Peso corporal', 'Flexão de tronco para abdômen'),
    ('Prancha',                         'CORE',       'Peso corporal', 'Exercício isométrico para core'),
    ('Esteira',                         'CARDIO',     'Esteira',       'Corrida ou caminhada em esteira'),
    ('Bicicleta Ergométrica',           'CARDIO',     'Bicicleta',     'Exercício cardiovascular em bicicleta')
) AS e (name, muscle_group, equipment, instructions);
