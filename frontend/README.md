# Frontend do GymApp

Next.js 16 (App Router) com TypeScript, Tailwind e shadcn/ui. O gerenciador de pacotes é o **pnpm**.

## Comandos

```bash
pnpm install      # instala as dependências
pnpm dev          # app em http://localhost:3000
pnpm lint         # ESLint (regras do Next e do TanStack Query)
pnpm test         # testes com Vitest (pnpm test:watch para modo contínuo)
pnpm build        # build de produção (o CI roda lint, test e build)
pnpm api:types    # gera src/lib/api/schema.d.ts a partir do OpenAPI do backend
```

O `api:types` precisa do backend rodando em `http://localhost:8080`. Rode de novo sempre que um endpoint ou DTO mudar e faça commit do `schema.d.ts` junto. Os tipos da API vêm desse arquivo, nunca escritos à mão.

## Como o front fala com a API

O navegador só chama `/api/*` no próprio domínio. O rewrite do `next.config.ts` repassa para o backend (`API_INTERNAL_URL`, padrão `http://localhost:8080`). A autenticação é só por cookies HttpOnly: nenhum código do front lê ou guarda token (ADR 004).

## Bibliotecas principais

| Biblioteca | Para quê |
| --- | --- |
| TanStack Query | chamadas à API, cache e estados de carregamento |
| react-hook-form + zod | formulários e validação (`@hookform/resolvers` liga os dois) |
| openapi-typescript | tipos TypeScript gerados do OpenAPI do backend |
