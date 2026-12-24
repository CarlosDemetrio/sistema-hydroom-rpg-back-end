# Registro da revisão geral

Orquestrador: Claude Code (Maestro). Branch nos dois repositórios: `fix/revisao-geral`. Sem push.

## Ambiente de teste
- Back: `./mvnw -q package -DskipTests && scripts/qa/subir-backend.sh` (8091, Postgres descartável `rpg-qa-postgres` em 5463)
- Google falso: `node scripts/qa/google-falso.mjs` (8099; mestre, jogador, jogador2, admin)
- Front: `node node_modules/@angular/cli/bin/ng.js serve --configuration qa` (4211)
- Papel MESTRE só existe via banco: `update usuarios set role='MESTRE' where email='mestre@qa.local.test'`

## Etapas
| Frente | Agente | Relatório | Estado |
|---|---|---|---|
| Front mestre, shared, PrimeNG | Analista - Prisma | achados/FE-MESTRE.md | em andamento |
| Front jogador, core | Analista - Bússola | achados/FE-JOGADOR.md | em andamento |
| Back | Analista - Granito | achados/BE.md | em andamento |
| Contrato front x back | Analista - Ponte | achados/CONTRATO.md | em andamento |
| Passeio nas telas | QA - Vigia | achados/QA.md | em andamento |

## Já feito
- Trabalho da Spec 027 que estava sem commit preservado nos dois repositórios.
- node_modules (1118 arquivos) fora do versionamento do back.
- Front voltou a compilar (severity "warning" não existe no PrimeNG 21).
- Proxy de dev não captura mais a rota /login do Angular.
