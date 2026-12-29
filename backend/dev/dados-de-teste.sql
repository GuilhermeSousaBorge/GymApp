-- Dados fictícios para testar na mão. SÓ para o banco local: todos usam a mesma senha.
--
-- Como rodar (na raiz do projeto, com o Docker de pé e o backend já iniciado uma vez):
--   docker compose cp backend/dev/dados-de-teste.sql postgres:dados-de-teste.sql
--   docker compose exec postgres psql -U gymapp -d gymapp -v ON_ERROR_STOP=1 -f dados-de-teste.sql
--
-- Senha de todos: teste12345
--   instrutor@gymapp.test   instrutor com alunos
--   aluno@gymapp.test       aluna com matrícula ativa e histórico de mensalidades
--   (o admin continua sendo o admin@gymapp.local, com a senha do .env)
--
-- Rodar de novo devolve estes registros ao estado inicial, com as datas recalculadas a partir
-- de hoje. O que você cadastrou pela tela, em outros alunos e planos, não é alterado.
--
-- Fica fora de db/migration de propósito: o Flyway não pode rodar isto em produção.

BEGIN;
SET LOCAL client_encoding = 'UTF8';

-- Trava: o admin@gymapp.local só existe onde o perfil dev já subiu.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin@gymapp.local') THEN
        RAISE EXCEPTION 'admin@gymapp.local não existe. Suba o backend uma vez no perfil dev e rode de novo.';
    END IF;
END $$;

-- ---------------------------------------------------------------------------
-- O que será criado. Para mudar os cenários, mexa só nesta parte.
-- ---------------------------------------------------------------------------

-- "Hoje" é o dia em São Paulo, igual ao Clock do backend.
CREATE TEMP TABLE t_config ON COMMIT DROP AS
SELECT (now() AT TIME ZONE 'America/Sao_Paulo')::date AS hoje,
       '{bcrypt}$2a$10$0UQsONSQ..znvU0fWqF6l.OcGeeIISq7dZl0IUGnTpRWtrbFQOhGq'::text AS senha,
       (SELECT id FROM users WHERE email = 'admin@gymapp.local') AS admin_id;

-- O id sai de um texto fixo: é o que permite rodar de novo sem duplicar.
CREATE OR REPLACE FUNCTION pg_temp.id_de(tipo text, chave text) RETURNS uuid
    LANGUAGE sql IMMUTABLE AS $$ SELECT md5('gymapp-teste:' || tipo || ':' || chave)::uuid $$;

CREATE TEMP TABLE t_planos ON COMMIT DROP AS
SELECT * FROM (VALUES
    (1, 'Mensal',             12990, 1,  true),
    (2, 'Trimestral',         34990, 3,  true),
    (3, 'Anual',             119900, 12, true),
    (4, 'Mensal Estudante',    8990, 1,  true),
    (5, 'Promoção de Verão',   7990, 1,  false)
) AS p (n, nome, preco, periodo, ativo);

CREATE TEMP TABLE t_instrutores ON COMMIT DROP AS
SELECT * FROM (VALUES
    (1, 'Igor Instrutor',    'instrutor@gymapp.test',         'ACTIVE'),
    (2, 'Renata Figueiredo', 'renata.figueiredo@gymapp.test', 'ACTIVE'),
    (3, 'Otávio Desligado',  'otavio.desligado@gymapp.test',  'INACTIVE'),
    (4, 'Lívia Convidada',   'livia.convidada@gymapp.test',   'PENDING')
) AS i (n, nome, email, status);

-- CPFs fictícios, com dígito verificador válido.
CREATE TEMP TABLE t_alunos ON COMMIT DROP AS
SELECT * FROM (VALUES
    ( 1, 'Ana Beatriz Souza', 'aluno@gymapp.test', '90000111163', date '1996-04-12', '(11) 98888-0001', 'Asma leve. Usa bombinha antes do treino.', 1, 'ACTIVE'),
    ( 2, 'Bruno Carvalho', 'bruno.carvalho@gymapp.test', '90000222232', date '1989-09-30', '(11) 98888-0002', null, 1, 'ACTIVE'),
    ( 3, 'Carla Mendes', 'carla.mendes@gymapp.test', '90000333301', date '2001-01-25', '(11) 98888-0003', null, 1, 'ACTIVE'),
    ( 4, 'Daniel Rocha', 'daniel.rocha@gymapp.test', '90000444480', date '1978-11-08', '(11) 98888-0004', 'Hérnia de disco L4-L5. Evitar carga axial.', 2, 'ACTIVE'),
    ( 5, 'Eduarda Lima', 'eduarda.lima@gymapp.test', '90000555550', date '1993-06-17', '(11) 98888-0005', null, 2, 'ACTIVE'),
    ( 6, 'Felipe Araújo', 'felipe.araujo@gymapp.test', '90000666629', date '1985-03-03', '(11) 98888-0006', null, 2, 'ACTIVE'),
    ( 7, 'Gabriela Nunes', 'gabriela.nunes@gymapp.test', '90000777706', date '1999-12-31', '(11) 98888-0007', null, 1, 'ACTIVE'),
    ( 8, 'Henrique Dias', 'henrique.dias@gymapp.test', '90000888877', date '1990-07-21', '(11) 98888-0008', null, null, 'ACTIVE'),
    ( 9, 'Isabela Martins', 'isabela.martins@gymapp.test', '90000999946', date '2004-02-29', '(11) 98888-0009', null, 1, 'ACTIVE'),
    (10, 'João Pedro Ferreira', 'joao.ferreira@gymapp.test', '90001111027', date '1997-10-10', '(11) 98888-0010', 'Cirurgia no joelho direito em 2024.', 2, 'ACTIVE'),
    (11, 'Karina Lopes', 'karina.lopes@gymapp.test', '90001222104', date '1982-05-05', '(11) 98888-0011', null, null, 'ACTIVE'),
    (12, 'Leonardo Pinto', 'leonardo.pinto@gymapp.test', '90001333275', date '1995-08-14', '(11) 98888-0012', null, 1, 'ACTIVE'),
    (13, 'Mariana Conceição', 'mariana.conceicao@gymapp.test', '90001444344', date '1988-04-01', '(11) 98888-0013', null, 2, 'ACTIVE'),
    (14, 'Nicolas Teixeira', 'nicolas.teixeira@gymapp.test', '90001555413', date '2000-09-09', '(11) 98888-0014', null, 3, 'ACTIVE'),
    (15, 'Olívia Barbosa', 'olivia.barbosa@gymapp.test', '90001666592', date '1973-01-19', '(11) 98888-0015', 'Hipertensa, medicação controlada.', 1, 'ACTIVE'),
    (16, 'Paulo Henrique Ramos', 'paulo.ramos@gymapp.test', '90001777661', date '1991-03-27', '(11) 98888-0016', null, 2, 'ACTIVE'),
    (17, 'Quitéria Alves', 'quiteria.alves@gymapp.test', '90001888730', date '1965-06-06', '(11) 98888-0017', 'Artrose no quadril.', 1, 'ACTIVE'),
    (18, 'Rafael Moreira', 'rafael.moreira@gymapp.test', '90001999800', date '1998-11-23', '(11) 98888-0018', null, null, 'INACTIVE'),
    (19, 'Sabrina Freitas', 'sabrina.freitas@gymapp.test', '90002110938', date '1994-02-02', '(11) 98888-0019', null, 2, 'INACTIVE'),
    (20, 'Thiago Correia', 'thiago.correia@gymapp.test', '90002222060', date '1987-07-07', '(11) 98888-0020', null, 1, 'ACTIVE'),
    (21, 'Úrsula Campos', 'ursula.campos@gymapp.test', '90002333139', date '1992-10-28', '(11) 98888-0021', null, null, 'PENDING'),
    (22, 'Vinícius Azevedo', 'vinicius.azevedo@gymapp.test', '90002444208', null::date, null, null, null, 'PENDING'),
    (23, 'Wesley Santana', 'wesley.santana@gymapp.test', '90002555387', date '2002-12-12', '(11) 98888-0023', null, 2, 'PENDING'),
    (24, 'Yasmin Oliveira', 'yasmin.oliveira@gymapp.test', '90002666456', date '1996-08-30', '(11) 98888-0024', null, 1, 'ACTIVE'),
    (25, 'Maria Aparecida do Nascimento Albuquerque de Vasconcelos', 'maria.vasconcelos@gymapp.test', '90002777525', date '1970-05-15', '(11) 98888-0025', 'Texto longo de propósito, para ver a quebra na tela: relata dor lombar ao ficar muito tempo sentada, já fez fisioterapia por seis meses, tem liberação médica para musculação e deve evitar corrida e saltos até a próxima consulta.', 2, 'ACTIVE'),
    (26, 'Zeca Prado', 'zeca.prado@gymapp.test', '90002888602', date '1984-04-24', '(11) 98888-0026', null, null, 'ACTIVE')
) AS a (n, nome, email, cpf, nascimento, telefone, observacoes, instrutor, status);

-- Cada linha é uma matrícula. O início é calculado: (hoje + dia) menos "periodos" períodos do plano.
--   dia        quando cai um dos vencimentos, em dias a partir de hoje (-5 = venceu há 5 dias)
--   periodos   quantos períodos a matrícula já tinha nesse vencimento
--   fim        dia do cancelamento, em dias a partir de hoje; nulo = ativa
--   vencidas   quantas das últimas mensalidades vencidas ficaram sem pagar
--   adiantada  true = já pagou, hoje, a que ainda vai vencer
--   preco      preço congelado diferente do preço atual do plano; nulo = o do plano
CREATE TEMP TABLE t_matriculas ON COMMIT DROP AS
SELECT * FROM (VALUES
    ( 1, 1, 1,    5,  8, null::int, 0, false, null::int), -- em dia, com uma a vencer
    ( 2, 1, 1,   -3,  5, null, 1, false, null),   -- uma atrasada, recente
    ( 3, 1, 4,   -8,  6, null, 3, false, null),   -- três atrasadas
    ( 4, 1, 2,  -20,  2, null, 1, false, null),   -- trimestral atrasada
    ( 5, 1, 3,    7,  1, null, 0, false, null),   -- anual que renova na semana que vem
    ( 6, 1, 1,    0,  0, null, 0, false, null),   -- começou hoje, vence hoje
    ( 7, 1, 1,    0,  0, null, 0, true,  null),   -- começou hoje e já pagou
    ( 8, 1, 1,   15,  0, null, 0, false, null),   -- só começa daqui a 15 dias
    ( 9, 1, 4,    3,  4, null, 0, true,  null),   -- pagou adiantado
    (10, 1, 1,  -12, 14, null, 0, false, 9990),   -- preço antigo, congelado
    (11, 1, 2,   -1,  3, null, 0, false, null),   -- trimestral em dia
    (12, 1, 5, -420,  3, -400, 0, false, null),   -- histórico: duas canceladas e uma ativa
    (12, 2, 1, -200,  4, -190, 0, false, 10990),
    (12, 3, 2,  -60,  0, null, 0, false, null),
    (13, 1, 5,   -6,  7, null, 0, false, null),   -- ativa num plano que foi desativado
    (14, 1, 1,   -2,  2, null, 1, false, null),   -- atrasada, com instrutor desligado
    (15, 1, 3, -100,  0, null, 0, false, null),   -- anual paga
    (16, 1, 1,  -25,  3,  -15, 1, false, null),   -- cancelou devendo uma
    (17, 1, 1,    6,  3,   -1, 0, false, null),   -- cancelou antes de vencer: a próxima caiu junto
    (18, 1, 1,  -50,  6,  -30, 0, false, null),   -- aluno desativado, sem dívida
    (19, 1, 4,  -45,  2,  -40, 2, false, null),   -- aluna desativada, devendo duas
    (20, 1, 1,   -4,  3, null, 1, false, null),   -- baixa desfeita (veja o fim do script)
    (22, 1, 1,    2,  0, null, 0, false, null),   -- ainda não aceitou o convite, mas já matriculado
    (24, 1, 1,   -5,  4, null, 0, false, null),   -- uma mensalidade antiga cancelada (veja o fim)
    (25, 1, 3,  -15,  2, null, 1, false, 99900)   -- anual atrasada: valor alto
    -- 21, 23 e 26 ficam sem matrícula, para testar o "matricular"
) AS m (aluno, seq, plano, dia, periodos, fim, vencidas, adiantada, preco);

-- ---------------------------------------------------------------------------
-- Limpeza: matrículas, mensalidades, auditoria e links só dos alunos e instrutores daqui
-- ---------------------------------------------------------------------------
CREATE TEMP TABLE t_apagar ON COMMIT DROP AS
SELECT m.id FROM memberships m JOIN t_alunos a ON m.student_id = pg_temp.id_de('aluno', a.n::text);

DELETE FROM audit_log WHERE entity = 'CHARGE'
    AND entity_id IN (SELECT id FROM charges WHERE membership_id IN (SELECT id FROM t_apagar));
DELETE FROM audit_log WHERE entity = 'MEMBERSHIP' AND entity_id IN (SELECT id FROM t_apagar);
DELETE FROM charges WHERE membership_id IN (SELECT id FROM t_apagar);
DELETE FROM memberships WHERE id IN (SELECT id FROM t_apagar);
DELETE FROM password_tokens WHERE user_id IN (
    SELECT pg_temp.id_de('usuario', email) FROM t_alunos
    UNION ALL SELECT pg_temp.id_de('usuario', email) FROM t_instrutores);

-- ---------------------------------------------------------------------------
-- Pessoas e planos: cria, ou devolve ao estado inicial
-- ---------------------------------------------------------------------------
INSERT INTO users (id, name, email, password_hash, role, status)
SELECT pg_temp.id_de('usuario', p.email), p.nome, p.email,
       CASE WHEN p.status <> 'PENDING' THEN c.senha END, p.papel, p.status
FROM (SELECT nome, email, status, 'INSTRUCTOR' AS papel FROM t_instrutores
      UNION ALL
      SELECT nome, email, status, 'STUDENT' FROM t_alunos) p, t_config c
ON CONFLICT (id) DO UPDATE SET name = excluded.name, password_hash = excluded.password_hash,
    status = excluded.status, updated_at = now();

INSERT INTO students (id, user_id, cpf, birth_date, phone, health_notes, instructor_id)
SELECT pg_temp.id_de('aluno', a.n::text), pg_temp.id_de('usuario', a.email), a.cpf, a.nascimento,
       a.telefone, a.observacoes, pg_temp.id_de('usuario', i.email)
FROM t_alunos a LEFT JOIN t_instrutores i ON i.n = a.instrutor
ON CONFLICT (id) DO UPDATE SET cpf = excluded.cpf, birth_date = excluded.birth_date, phone = excluded.phone,
    health_notes = excluded.health_notes, instructor_id = excluded.instructor_id, updated_at = now();

INSERT INTO plans (id, name, price_cents, period_months, active)
SELECT pg_temp.id_de('plano', n::text), nome, preco, periodo, ativo FROM t_planos
ON CONFLICT (id) DO UPDATE SET name = excluded.name, price_cents = excluded.price_cents,
    period_months = excluded.period_months, active = excluded.active, updated_at = now();

-- ---------------------------------------------------------------------------
-- Matrículas e mensalidades, com as mesmas regras do backend
-- ---------------------------------------------------------------------------
INSERT INTO memberships (id, student_id, plan_id, status, price_cents, period_months, starts_on, ends_on, created_at)
SELECT pg_temp.id_de('matricula', m.aluno || '-' || m.seq),
       pg_temp.id_de('aluno', m.aluno::text),
       pg_temp.id_de('plano', m.plano::text),
       CASE WHEN m.fim IS NULL THEN 'ACTIVE' ELSE 'CANCELLED' END,
       coalesce(m.preco, p.preco), p.periodo, d.inicio, c.hoje + m.fim,
       least(d.inicio::timestamptz, now())
FROM t_matriculas m
JOIN t_planos p ON p.n = m.plano
CROSS JOIN t_config c
CROSS JOIN LATERAL (
    SELECT (c.hoje + m.dia - make_interval(months => m.periodos * p.periodo))::date AS inicio
) d;

-- Vencimento n = início + n períodos. Existem a primeira e todas até 10 dias à frente (days-ahead);
-- na matrícula cancelada, até 10 dias depois do cancelamento.
CREATE TEMP TABLE t_mensalidades ON COMMIT DROP AS
SELECT ms.id AS matricula_id, ms.price_cents, m.aluno, m.vencidas, m.adiantada, ms.ends_on, v.vencimento,
       row_number() OVER (PARTITION BY ms.id, v.vencimento < c.hoje ORDER BY v.vencimento DESC) AS da_ultima
FROM t_matriculas m
JOIN memberships ms ON ms.id = pg_temp.id_de('matricula', m.aluno || '-' || m.seq)
CROSS JOIN t_config c
CROSS JOIN generate_series(0, 60) AS n
CROSS JOIN LATERAL (
    SELECT (ms.starts_on + make_interval(months => n * ms.period_months))::date AS vencimento
) v
WHERE n = 0 OR v.vencimento <= coalesce(ms.ends_on, c.hoje) + 10;

INSERT INTO charges (id, membership_id, amount_cents, due_date, status, paid_on, method, created_at)
SELECT pg_temp.id_de('mensalidade', x.matricula_id || ':' || x.vencimento), x.matricula_id, x.price_cents,
       x.vencimento, x.situacao,
       -- uns pagam na véspera, outros com até dois dias de atraso
       CASE WHEN x.situacao = 'PAID' THEN least(x.vencimento + x.aluno % 4 - 1, x.hoje) END,
       CASE WHEN x.situacao = 'PAID' THEN (ARRAY['PIX', 'CARD', 'CASH', 'BOLETO'])[1 + x.aluno % 4] END,
       least((x.vencimento - 10)::timestamptz, now())
FROM (
    SELECT t.*, c.hoje,
           CASE
               WHEN t.vencimento > t.ends_on THEN 'CANCELLED'
               WHEN t.vencimento < c.hoje AND t.da_ultima <= t.vencidas THEN 'OVERDUE'
               WHEN t.vencimento < c.hoje OR t.adiantada THEN 'PAID'
               ELSE 'PENDING'
           END AS situacao
    FROM t_mensalidades t CROSS JOIN t_config c
) x;

-- Cancelada na mão: a mensalidade mais antiga da Yasmin (24).
UPDATE charges SET status = 'CANCELLED', paid_on = null, method = null
WHERE id = (SELECT id FROM charges WHERE membership_id = pg_temp.id_de('matricula', '24-1') ORDER BY due_date LIMIT 1);

-- ---------------------------------------------------------------------------
-- Auditoria: o que o backend teria registrado
-- ---------------------------------------------------------------------------
INSERT INTO audit_log (id, actor_id, action, entity, entity_id, reason, at)
SELECT gen_random_uuid(), c.admin_id, 'CHARGE_PAID', 'CHARGE', ch.id, ch.method || ' em ' || ch.paid_on,
       least((ch.paid_on + time '10:00') AT TIME ZONE 'America/Sao_Paulo', now())
FROM charges ch JOIN t_mensalidades t ON t.matricula_id = ch.membership_id AND t.vencimento = ch.due_date, t_config c
WHERE ch.status = 'PAID'
UNION ALL
SELECT gen_random_uuid(), c.admin_id, 'MEMBERSHIP_CANCELLED', 'MEMBERSHIP', ms.id,
       CASE a.status WHEN 'INACTIVE' THEN 'Aluno desativado' ELSE 'Pediu para cancelar' END,
       least((ms.ends_on + time '10:00') AT TIME ZONE 'America/Sao_Paulo', now())
FROM memberships ms JOIN t_alunos a ON ms.student_id = pg_temp.id_de('aluno', a.n::text), t_config c
WHERE ms.status = 'CANCELLED'
UNION ALL
SELECT gen_random_uuid(), c.admin_id, 'CHARGE_CANCELLED', 'CHARGE', ch.id, 'Cortesia do primeiro mês',
       (ch.due_date + time '10:00') AT TIME ZONE 'America/Sao_Paulo'
FROM charges ch, t_config c
WHERE ch.membership_id = pg_temp.id_de('matricula', '24-1') AND ch.status = 'CANCELLED'
UNION ALL
-- Baixa desfeita: a atrasada do Thiago (20) foi paga por engano e reaberta.
SELECT gen_random_uuid(), c.admin_id, e.acao, 'CHARGE', ch.id, e.motivo,
       (ch.due_date + e.hora) AT TIME ZONE 'America/Sao_Paulo'
FROM charges ch, t_config c,
     LATERAL (VALUES ('CHARGE_PAID', 'PIX em ' || ch.due_date, time '10:00'),
                     ('CHARGE_REOPENED', 'Baixa feita no aluno errado', time '10:05')) AS e (acao, motivo, hora)
WHERE ch.membership_id = pg_temp.id_de('matricula', '20-1') AND ch.status = 'OVERDUE';

-- Convite da Úrsula (21), para testar o "definir senha" sem passar pelo e-mail:
--   http://localhost:3000/definir-senha?token=convite-de-teste
INSERT INTO password_tokens (id, user_id, token_hash, purpose, expires_at)
VALUES (gen_random_uuid(), pg_temp.id_de('usuario', 'ursula.campos@gymapp.test'),
        encode(sha256('convite-de-teste'), 'hex'), 'INVITE', now() + interval '7 days');

COMMIT;

-- Conferência
SELECT 'alunos' AS o_que, u.status AS situacao, count(*) AS total
FROM users u WHERE u.role = 'STUDENT' GROUP BY u.status
UNION ALL SELECT 'matrículas', status, count(*) FROM memberships GROUP BY status
UNION ALL SELECT 'mensalidades', status, count(*) FROM charges GROUP BY status
ORDER BY 1, 2;
