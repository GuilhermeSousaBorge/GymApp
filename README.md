# GymApp

Sistema de gestão de **uma academia**: cadastro de alunos, planos de mensalidade, matrículas, controle de pagamentos e inadimplência, e fichas de treino que o aluno acompanha pelo celular.

> **Status:** reescrita em andamento (Fases 1 e 2 prontas: acesso, alunos, instrutores, planos, matrículas e financeiro). O código antigo está em [`legacy/`](legacy/) apenas como referência e será removido quando os módulos novos o substituírem.

## Stack

| Parte | Tecnologia |
| --- | --- |
| Backend | Java 25, Spring Boot 4.1, Spring Data JPA, Flyway, PostgreSQL 16 |
| Frontend | Next.js 16 (App Router), React 19, TypeScript, Tailwind 4, shadcn/ui, TanStack Query |
| Local | Docker Compose (Postgres + Mailpit) |

## Rodando localmente

Pré-requisitos: Docker, Java 25 e Node 22.

```bash
cp .env.example .env          # variáveis de desenvolvimento
docker compose up -d          # Postgres (porta 5433) e Mailpit (http://localhost:8025)

cd backend && ./mvnw spring-boot:run     # API em http://localhost:8080 (Swagger em /swagger-ui)
cd frontend && pnpm install && pnpm dev     # App em http://localhost:3000
```

### Dados para testar na mão

Com o backend já iniciado uma vez (é ele que cria as tabelas e o admin), na raiz do projeto:

```bash
docker compose cp backend/dev/dados-de-teste.sql postgres:dados-de-teste.sql
docker compose exec postgres psql -U gymapp -d gymapp -v ON_ERROR_STOP=1 -f dados-de-teste.sql
```

Entre com `aluno@gymapp.test` ou `instrutor@gymapp.test`, senha `teste12345`. Rodar de novo devolve esses dados ao estado inicial, com as datas a partir de hoje, sem mexer no que você cadastrou em outros alunos e planos.

## Documentação

| Documento | Conteúdo |
| --- | --- |
| [docs/arquitetura.md](docs/arquitetura.md) | Módulos, camadas, regras de código, autenticação e padrão da API |
| [docs/dominio.md](docs/dominio.md) | Glossário, papéis e regras de negócio |
| [docs/frontend.md](docs/frontend.md) | Telas, o que falta estilizar e limitações |
| [docs/adr/](docs/adr/) | Decisões de arquitetura, uma por arquivo |
| [AGENTS.md](AGENTS.md) | Como assistentes de IA devem trabalhar neste repositório |

A documentação é atualizada no mesmo PR que muda o comportamento descrito.
