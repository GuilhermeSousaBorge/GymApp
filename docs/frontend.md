# Frontend: telas e padrões visuais

As telas da Fase 1 e as de planos, matrícula e financeiro (Fase 2) estão funcionando e estilizadas, seguindo o desenho "Design do GymApp" (projeto no Claude Design).

## Telas

| Rota | Quem acessa | Componente (em `frontend/src/`) |
| --- | --- | --- |
| `/login` | público | `features/auth/components/login-form.tsx` |
| `/definir-senha?token=` | público (link do e-mail) | `features/auth/components/set-password-form.tsx` |
| `/esqueci-senha` | público | `features/auth/components/forgot-password-form.tsx` |
| `/` | logado (conteúdo muda por papel) | `features/home/components/home.tsx` |
| `/alunos` | ADMIN, INSTRUCTOR | `features/students/components/students-list.tsx` |
| `/alunos/novo` | ADMIN | `features/students/components/new-student-form.tsx` |
| `/alunos/[id]` | ADMIN edita, INSTRUCTOR só lê | `features/students/components/student-detail.tsx` (matrícula: `features/memberships/components/membership-section.tsx`, só ADMIN) |
| `/exercicios` | ADMIN, INSTRUCTOR | `features/exercises/components/exercises-list.tsx` |
| `/exercicios/novo` | ADMIN, INSTRUCTOR | `features/exercises/components/new-exercise-form.tsx` |
| `/exercicios/[id]` | ADMIN, INSTRUCTOR | `features/exercises/components/exercise-detail.tsx` |
| `/planos` | ADMIN | `features/plans/components/plans-list.tsx` |
| `/planos/novo` | ADMIN | `features/plans/components/new-plan-form.tsx` |
| `/planos/[id]` | ADMIN | `features/plans/components/plan-detail.tsx` |
| `/financeiro` | ADMIN | `features/billing/components/charges-page.tsx` |
| `/minha-matricula` | STUDENT | `features/memberships/components/my-membership.tsx`, `features/billing/components/next-charge-notice.tsx` e `my-charges.tsx` |
| `/instrutores` | ADMIN | `features/instructors/components/instructors-list.tsx` |
| `/instrutores/novo` | ADMIN | `features/instructors/components/new-instructor-form.tsx` |
| `/usuarios` | ADMIN | `features/users/components/users-list.tsx` |

A página de início mostra o resumo financeiro do mês, os totais e os atalhos de cadastro para o ADMIN, só o total dos próprios alunos para o INSTRUCTOR, e um aviso com o link da matrícula para o STUDENT.

## Cores e letras

As cores e o raio ficam em `app/globals.css`, como variáveis do tema.

| Variável | Cor | Uso |
| --- | --- | --- |
| `primary` | `#ffb900` | ação principal e item atual do menu |
| `foreground` | `#1c1917` | texto e anel de foco |
| `muted` | `#f5f5f4` | menu, cabeçalho da tabela e fundos de apoio |
| `muted-foreground` | `#57534e` | texto de apoio |
| `input` | `#8a827b` | borda de campo e de botão secundário |
| `destructive` | `#b91c1c` | erro e desativar |
| `success` | `#166534` | confirmação |

Títulos usam Barlow Condensed 700 (classe `font-heading`). O resto usa Geist.

## Peças compartilhadas

Use estas antes de criar uma nova (caminhos em `frontend/src/components/`).

| Peça | Para quê |
| --- | --- |
| `layout/app-shell.tsx` e `layout/sidebar-content.tsx` | menu lateral; no celular vira um painel aberto pelo botão "Menu" |
| `layout/page-header.tsx` | título da página e ação principal |
| `data-table/paginated-table.tsx` | busca, filtros, tabela, paginação, carregando, erro e vazio |
| `ui/field.tsx` | `Field`, `TextareaField` e `SelectField`, com rótulo e erro |
| `ui/message.tsx` | mensagem de erro, sucesso ou lista vazia |
| `ui/button.tsx` | botões; para um link com cara de botão, use `buttonVariants()` |
| `confirm-dialog.tsx` | confirmação antes de desativar |
| `status-badge.tsx` | etiqueta de ativo, pendente ou inativo |
| `admin-only.tsx`, `staff-only.tsx` e `student-only.tsx` | esconder a tela de quem não tem o papel (`staff` é ADMIN e INSTRUCTOR) |

As três telas públicas dividem o layout `app/(public)/layout.tsx`.

## Cuidados ao mexer

- Os testes acham elementos por **texto** de rótulo, botão e link. Mudar classes não quebra; mudar textos quebra.
- `Field`, `TextareaField` e `SelectField` já geram o `id` com `useId()`. Em um campo feito à mão, faça o mesmo: o Next (`cacheComponents`) mantém telas anteriores escondidas no DOM, e um `id` fixo se repetiria.
- Quem usa `useSearchParams` ou `useParams` precisa de `<Suspense>` na página, senão o build falha.
- Para os testes acharem um erro de campo, mantenha o atributo `data-field-error`, que o `Field` já coloca.

## Limitações conhecidas (dependem do backend)

- Não há **editar instrutor**, nem **reenviar convite** (para quem perdeu o link, o "Esqueci a senha" resolve).
- O detalhe do aluno não mostra o nome do instrutor para quem não é ADMIN, e a lista de alunos não mostra a coluna de instrutor.
- O seletor de instrutor, o de plano e o histórico de matrículas trazem até 100 itens (teto da API).
