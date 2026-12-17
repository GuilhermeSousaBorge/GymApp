# 003. Arquitetura em camadas simples

- **Data:** 2026-12-17
- **Status:** aceita (substitui a arquitetura hexagonal do código legado)

## Contexto
O código legado tinha controller, usecase, três tipos de port, adapter, repository, mapper e dto por módulo, para CRUDs simples.

## Decisão
`Controller → Service → Repository`, pacote por módulo. SOLID aplicado onde paga e três regras de Object Calisthenics: tipos para primitivos com significado, sem `else`, entidades sem setters.

## Consequências
- Menos arquivos e menos indireção; mais fácil de aprender e depurar.
- Menos desacoplamento: trocar o banco ou o framework seria mais trabalhoso. Aceitamos esse risco.
- Interfaces só nas bordas externas (e-mail, gateway de pagamento, arquivos).
