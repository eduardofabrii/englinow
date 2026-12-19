# ADR 0002: Sem banco de dados, estado em JSON versionado

- Status: aceito (2026-12-10). Substitui o plano inicial com Neon/Postgres.

## Contexto

O pipeline roda 1 vez por dia, num único processo, e guarda pouco: as notícias dos últimos 90 dias e o status de cada uma.

## Decisão

O estado fica em arquivos JSON versionados no git e o pipeline é o único que escreve neles. Sem Postgres, JPA ou Flyway.

## Alternativas descartadas

- Neon/Postgres grátis: mais uma conta, um segredo e migrações, para um volume que cabe em arquivos.
- SQLite no repositório: um arquivo binário no git, com diff ilegível.

## Consequências

- O histórico de cada mudança de estado aparece no git.
- Voltar a considerar banco se o JSON ficar lento, se aparecer mais de um escritor ou se as consultas ficarem complexas.
