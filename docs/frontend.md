# Frontend: telas e o que falta estilizar

As telas da Fase 1 funcionam, mas estão **sem estilo**: só HTML semântico. Este documento é o mapa para estilizar depois.

## Telas

| Rota | Quem acessa | Componente (em `frontend/src/`) |
| --- | --- | --- |
| `/login` | público | `features/auth/components/login-form.tsx` |
| `/definir-senha?token=` | público (link do e-mail) | `features/auth/components/set-password-form.tsx` |
| `/esqueci-senha` | público | `features/auth/components/forgot-password-form.tsx` |
| `/` | logado | `app/(app)/page.tsx` (só o título, falta conteúdo) |
| `/alunos` | ADMIN, INSTRUCTOR | `features/students/components/students-list.tsx` |
| `/alunos/novo` | ADMIN | `features/students/components/new-student-form.tsx` |
| `/alunos/[id]` | ADMIN edita, INSTRUCTOR só lê | `features/students/components/student-detail.tsx` |
| `/instrutores` | ADMIN | `features/instructors/components/instructors-list.tsx` |
| `/instrutores/novo` | ADMIN | `features/instructors/components/new-instructor-form.tsx` |
| `/usuarios` | ADMIN | `features/users/components/users-list.tsx` |

## Por onde começar a estilizar

A ordem abaixo dá mais resultado com menos trabalho.

1. **Layout** (`components/layout/app-shell.tsx`): cabeçalho, menu (marcar o item atual com `usePathname`), nome e botão Sair, largura do `<main>`.
2. **Tabela** (`components/data-table/paginated-table.tsx`): um só lugar estiliza as três listas (busca, tabela, paginação, vazio, carregando).
3. **Formulários**: todos seguem o mesmo desenho (`label`, `input`, erro). Vale criar um componente `Field` em `components/ui/` e usar em todos. `features/students/components/profile-fields.tsx` já é compartilhado entre cadastro e edição.
4. **Telas públicas** (login, definir senha, esqueci a senha): um layout centralizado em `app/(public)/layout.tsx` resolve as três.
5. **Confirmações**: desativar usa `window.confirm`. Dá para trocar por um diálogo (o `@base-ui/react` já está instalado).

Ganchos que já existem no HTML:

- `p[data-field-error]`: erro de um campo.
- `[role="alert"]`: erro geral. `[role="status"]`: sucesso.
- `components/ui/button.tsx` (shadcn) está pronto e ainda não é usado.

## Cuidados ao mexer

- Os testes acham elementos por **texto** de label, botão e link. Mudar classes e estrutura não quebra; mudar os textos quebra.
- Use `useId()` para o `id` dos campos. O Next (`cacheComponents`) mantém telas anteriores escondidas no DOM, e um `id` fixo se repetiria.
- Quem usa `useSearchParams` ou `useParams` precisa de `<Suspense>` na página, senão o build falha.

## Limitações conhecidas (dependem do backend)

- A API não devolve o **status** (ativo, pendente, inativo) do aluno nem do instrutor. Depois de desativar, a linha continua igual na lista. Próximo passo sugerido: incluir `status` em `UserResponse`, `StudentResponse` e `StudentSummaryResponse`.
- Não há **reativar**, nem **editar instrutor**, nem **reenviar convite** (para quem perdeu o link, o "Esqueci a senha" resolve).
- O detalhe do aluno não mostra o nome do instrutor para quem não é ADMIN, e a lista de alunos não mostra a coluna de instrutor.
- O seletor de instrutor traz até 100 nomes (teto da API).
