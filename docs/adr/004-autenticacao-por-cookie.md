# 004. Autenticação 100% por cookie HttpOnly

- **Data:** 2026-12-17
- **Status:** aceita

## Contexto
No legado, o backend usava cookie HttpOnly e o frontend guardava token no localStorage e mandava `Authorization: Bearer`. O deploy com front e API em domínios diferentes gerou várias correções.

## Decisão
Access token (JWT, 15 min) e refresh token (opaco, rotativo, 30 dias) em cookies HttpOnly. CSRF ligado com `XSRF-TOKEN` / `X-XSRF-TOKEN`. O Next repassa `/api/*` ao backend, então os cookies são first-party.

## Consequências
- Nenhum token acessível por JavaScript (protege contra roubo via XSS).
- Mais configuração: CSRF no Spring Security, rewrite no Next, repasse de cookies nos Server Components.
