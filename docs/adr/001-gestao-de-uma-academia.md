# 001. Produto: gestão de uma academia

- **Data:** 2026-12-17
- **Status:** aceita

## Contexto
O sistema antigo misturava dois produtos: planos com "máximo de alunos" (SaaS para personal trainer) e assinatura de alunos (mensalidade de academia).

## Decisão
O GymApp é o sistema de gestão de **uma** academia: alunos, planos de mensalidade, matrículas, cobranças, fichas de treino. Sem multi-tenant.

## Consequências
- Nenhuma tabela tem `gym_id`; o modelo fica mais simples.
- Vender para várias academias no futuro exigiria migração de dados e revisão de todas as consultas.
- Os dados do sistema antigo são descartados; as migrações recomeçam em V1.
