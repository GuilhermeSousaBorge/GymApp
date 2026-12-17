# Arquitetura

Monolito em camadas, num repositório com dois projetos: `backend/` (Spring Boot) e `frontend/` (Next.js). O motivo de cada escolha está em [`adr/`](adr/).

## Repositório

```text
backend/     API Spring Boot
frontend/    App Next.js
docs/        esta documentação
legacy/      código antigo, só referência (sai ao fim da reescrita)
docker-compose.yml, .env.example, AGENTS.md, README.md
```

## Backend

Fluxo de toda requisição: `Controller → Service → Repository`.

| Camada | Faz | Não faz |
| --- | --- | --- |
| Controller | Rotas, `@Valid`, status HTTP, monta DTO de saída | Regra de negócio |
| Service | Regras de negócio, checagem de posse, `@Transactional` | Conhecer HTTP |
| Entidade | Regras de estado (`membership.cancel()`) | Ter setters públicos |
| Repository | Consultas (Spring Data) | Regra de negócio |

Módulos (`com.gymapp.<modulo>`): `shared`, `auth`, `people`, `memberships`, `billing`, `exercises`, `training`, e depois `attendance`, `tracking`, `assessments`. Um módulo só chama outro pelo Service público dele.

### Regras de código

- **SOLID onde paga:** responsabilidade única por camada; interface só nas bordas externas (`EmailSender`, `PaymentGateway`, `FileStorage`); aberto/fechado só com variação real.
- **Object Calisthenics (3 regras):** primitivos com significado viram tipos (`Money`, `Email`, `Cpf`); sem `else`, com cláusulas de guarda; entidades sem setters.
- **Desempenho e segurança:** entidade nunca sai do Service; `spring.jpa.open-in-view=false`; `@Transactional(readOnly = true)` em leitura; `@EntityGraph`/`JOIN FETCH` contra N+1; listas sempre paginadas; teste de integração (Testcontainers) para cada regra de negócio e de acesso.

### Padrão da API

| Caso | Formato |
| --- | --- |
| Um recurso | O próprio DTO (`record`), sem envelope |
| Lista | `PageResponse<T>`: `content`, `page` (começa em 0), `size`, `totalElements`, `totalPages` |
| Erro | `ProblemDetail` (RFC 9457) + `code` estável + `errors` por campo |

- `size` padrão 20, máximo 100; `sort` só em campos permitidos por endpoint.
- Nunca devolver `Page` do Spring direto.
- Datas ISO 8601 com fuso; dinheiro em centavos (`priceCents`); enums como texto.

## Autenticação

Toda a sessão vive em cookies HttpOnly. O JavaScript nunca vê token.

| Cookie | Conteúdo | Validade | Atributos |
| --- | --- | --- | --- |
| `access_token` | JWT (id, papel) | 15 min | HttpOnly, Secure, SameSite=Lax, Path=/ |
| `refresh_token` | Opaco, hash no banco, rotativo | 30 dias | HttpOnly, Secure, SameSite=Lax, Path=/api/auth |
| `XSRF-TOKEN` | Token CSRF | sessão | Legível pelo JS, Secure, SameSite=Lax |

- O frontend chama `/api/*` no próprio domínio e o Next repassa ao backend (rewrite), então os cookies são first-party.
- Requisições que alteram dados enviam `X-XSRF-TOKEN`.
- Em 401, o cliente chama `POST /api/auth/refresh` uma vez e repete. Refresh reutilizado revoga a sessão.
- Usuário logado vem de `GET /api/me`.

## Frontend

```text
src/app/(public)/     login, definir senha, esqueci a senha
src/app/(app)/        área logada
src/features/<x>/     api.ts, hooks.ts, schemas.ts, components/
src/components/ui/    shadcn
src/lib/api/          cliente e tipos gerados do OpenAPI (npm run api:types)
src/proxy.ts          redireciona se não houver cookie de sessão
```

Tipos da API nunca são escritos à mão. Esconder botão por papel é conveniência; quem garante o acesso é o backend.
