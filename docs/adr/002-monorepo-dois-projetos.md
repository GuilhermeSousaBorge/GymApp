# 002. Um repositório com backend e frontend separados

- **Data:** 2026-12-17
- **Status:** aceita

## Contexto
A alternativa era gerar o Next como site estático e servir pelo Spring, com um deploy só.

## Decisão
Um repositório, com `backend/` e `frontend/` lado a lado, cada um com seu build e seu deploy.

## Consequências
- O Next mantém renderização no servidor, `proxy.ts` e deploy na Vercel.
- Mudanças que tocam API e tela podem ir no mesmo PR.
- O problema de cookie entre domínios é resolvido pelo rewrite `/api` (ADR 004), não juntando os projetos.
