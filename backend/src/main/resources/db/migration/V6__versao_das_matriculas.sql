-- Lock otimista: cada UPDATE confere e soma a versão. Se outra pessoa mudou a linha no meio do
-- caminho, a versão não bate e a segunda gravação é recusada. A charges já nasceu com a coluna (V5).
ALTER TABLE memberships ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
