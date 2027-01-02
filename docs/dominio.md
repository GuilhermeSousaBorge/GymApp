# Domínio

O GymApp atende **uma academia**. A academia é o cliente; alunos e instrutores usam o app como parte da rotina dela.

## Papéis

| Papel | Pode |
| --- | --- |
| `ADMIN` (dono, gerente, recepção) | Cadastrar alunos e instrutores, gerenciar planos, matricular, dar baixa em pagamentos, ver inadimplência e faturamento |
| `INSTRUCTOR` | Ver seus alunos, cuidar do catálogo de exercícios, montar fichas de treino, registrar avaliações físicas |
| `STUDENT` | Ver sua ficha, matrícula e mensalidades; montar a própria ficha; registrar o treino feito |

## Glossário

| Termo | Significado | Tabela |
| --- | --- | --- |
| Plano | Oferta de mensalidade (mensal, trimestral, anual) com preço | `plans` |
| Matrícula | Vínculo do aluno com um plano, com preço e período congelados; vence no dia em que começa | `memberships` |
| Mensalidade | Cobrança de um período da matrícula | `charges` |
| Exercício | Item do catálogo da academia, com grupo muscular, equipamento e vídeo | `exercises` |
| Ficha | Programa de treino de um aluno, montado pelo instrutor responsável, por um `ADMIN` ou pelo próprio aluno | `programs` |
| Treino | Uma divisão da ficha (Treino A, B, C) | `workouts` |
| Exercício do treino | Exercício do catálogo com séries, repetições e descanso | `workout_exercises` |
| Check-in | Registro de presença do aluno | `check_ins` |

## Regras de negócio

- O aluno não se cadastra sozinho: a recepção cadastra e o aluno recebe um e-mail para definir a senha.
- Um aluno tem no máximo uma matrícula ativa.
- A matrícula guarda o preço do dia; mudar o plano não altera matrículas existentes.
- Matricular já gera a primeira mensalidade, que vence no início da matrícula. As seguintes contam sempre a partir do início (`início + n períodos`), para quem começa no dia 31 não perder o dia.
- Um job diário gera a próxima mensalidade de cada matrícula ativa e marca como `OVERDUE` as vencidas sem pagamento. Cada mensalidade nasce 10 dias antes de vencer (`app.billing.days-ahead`), e o job também roda quando o backend sobe. O job é idempotente (uma mensalidade por matrícula e vencimento).
- Cancelar uma matrícula vale na hora e pede um motivo. Desativar o aluno cancela a matrícula dele junto. As mensalidades que ainda vão vencer são canceladas; a de hoje e as atrasadas continuam devidas.
- A baixa é sempre no valor cheio e nunca com data futura. Dá para desfazer: a mensalidade volta para pendente, ou para atrasada se já venceu.
- Duas pessoas mudando a mesma mensalidade ou matrícula ao mesmo tempo: vale a primeira, e a segunda recebe um aviso para atualizar a tela.
- Todo cancelamento de matrícula e toda baixa ou cancelamento de mensalidade registram quem fez (`audit_log`).
- CPF e observações de saúde só são lidos por `ADMIN` e pelo instrutor responsável (LGPD).
- O catálogo de exercícios já nasce com 29 itens. `ADMIN` e `INSTRUCTOR` criam, editam e desativam; ninguém apaga, porque fichas antigas apontam para eles. O nome não se repete.
- Um aluno tem no máximo uma ficha ativa, e não existe rascunho: criar uma ficha arquiva a anterior, seja de quem for. Ela tem de 1 a 7 treinos, com 1 a 20 exercícios cada, e guarda quem a criou.
- O aluno consulta o catálogo só para montar a própria ficha, e vê apenas os exercícios ativos.
