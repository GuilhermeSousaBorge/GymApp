# 005. DTOs e paginação padronizados desde o início

- **Data:** 2026-12-17
- **Status:** aceita

## Contexto
Sem um formato único, cada endpoint inventa o seu e o frontend precisa tratar casos diferentes.

## Decisão
Toda saída é `record` DTO. Recurso único sem envelope; listas sempre em `PageResponse<T>` (`content`, `page`, `size`, `totalElements`, `totalPages`); erros em `ProblemDetail` com `code`.

## Consequências
- Entidades JPA nunca são serializadas.
- Um componente de tabela paginada serve para todas as listas do frontend.
- Toda listagem precisa de `Pageable`, mesmo as pequenas.
