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
| Front jogador, core | Analista - Bússola (dispensado) | achados/FE-JOGADOR.md | entregue: 7 P0, 51 P1, 13 P2 |
| Back | Analista - Granito | achados/BE.md | em andamento |
| Contrato front x back | Analista - Ponte | achados/CONTRATO.md | em andamento |
| Passeio nas telas | QA - Vigia | achados/QA.md | em andamento |
| Fluxo e UI/UX (prioridade do dono) | Analista - Trilha | achados/FLUXO-UX.md | em andamento |

## Já feito
- Trabalho da Spec 027 que estava sem commit preservado nos dois repositórios.
- node_modules (1118 arquivos) fora do versionamento do back.
- Front voltou a compilar (severity "warning" não existe no PrimeNG 21).
- Proxy de dev não captura mais a rota /login do Angular.

## Construção
| Pacote | Agente | Branch | Estado |
|---|---|---|---|
| CVE (Angular 21.2.28, Boot 4.0.11, PrimeNG fixo em 21.1.1) | Orquestrador | fix/cves | testando |
| FE-1 sessão e navegação | Builder FE - Bilro | fix/fe-sessao | em andamento |
| FE-2 base de configuração e tema | a recrutar | fix/fe-config-base | aguardando máquina |
| FE-3 contratos da ficha | a recrutar | fix/fe-contratos | aguardando FE-1 |
| FE-4 a FE-8 | a recrutar | ver pacotes | aguardando FE-3 e BE-1 |
| BE-1 contrato | Builder BE - Bigorna | fix/be-contrato | em andamento |

## Decisões tomadas com a carta branca do dono (reversíveis)
- D01: jogador novo encontra jogos numa lista pública e pede entrada; o Mestre aprova.
- J07: classes Tailwind viram PrimeFlex, pacote a pacote.
