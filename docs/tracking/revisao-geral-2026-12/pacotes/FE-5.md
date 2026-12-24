# PACOTE FE-5 · Wizard de criação
Worktree: a criar pelo Orquestrador (branch fix/fe-wizard). Depende de: FE-3 e FE-9.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

JD = features/jogador/pages/ficha-detail; WZ = features/jogador/pages/ficha-form. Detalhe e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-JOGADOR.md.

Arquivos do pacote (não toque em outros): WZ/ficha-wizard.component.ts, WZ/ficha-wizard.types.ts, WZ/steps/*.

Itens: J01, J10, J11, J12 (front), J15 a J21, J22 (front), J62, J63.
Em todos os arquivos do pacote: J07 (classes Tailwind viram PrimeFlex), J70 (toast duplicado), J73 (acentos).

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
FX-12, FX-14, FX-15, seção 4.7; step-vantagens utilizável fora do wizard (entradas fichaId, jogoId, saldo; saída comprada).

## Acréscimos do contrato (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/CONTRATO.md)
- **Jogo sem níveis** (`ficha-wizard.component.ts` `carregarDadosPasso3` e `steps/step-atributos`). Hoje, sem níveis, o teto vira 20 fixo e os pontos são só os de classe e raça, sem explicação. Quando `listNiveis` vier vazia, mostrar no topo do passo: "Este jogo ainda não tem níveis configurados, por isso não há pontos de nível para distribuir." Mestre vê também o link "Configurar níveis" (`/mestre/config/niveis`); jogador vê "Fale com o Mestre". Não bloquear o avanço nem mostrar teto: sem nível, o back não valida teto.
  Continua valendo mesmo depois do FE-15, que avisa antes de entrar no wizard.
  Teste primeiro: dado `listNiveis` vazia, então o aviso aparece, "Próximo" segue ativo e não há "/ 20" na tela.
- **DP-3, texto vazio apaga** (`steps/step-descricao/step-descricao.component.ts`). Emitir o texto como está, inclusive `''`. Hoje `valor || null` faz a descrição antiga voltar, porque nulo mantém o valor. Nome do personagem não entra: é obrigatório.
  Teste primeiro: dada descrição preenchida, quando apaga tudo, então emite `''` e o PUT leva `descricao: ''`.

Reescrever os specs do wizard hoje 100% comentados (ficha-wizard e ficha-wizard-passo4; 74 de 75 falham ao reativar), cobrindo o fluxo novo.

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- Arquivo que ENTRA no pacote: `shared/components/wizard-rodape/*` (não era de ninguém).
- MB-20 (P0): `p-stepper` com números e só o nome do passo atual; nenhum passo fora de 360 px.
- MB-21 (P0): rodapé fixo (`sticky`, `bottom: 0`, `env(safe-area-inset-bottom)`), com o aviso de salvamento em linha própria.
- MB-22 a MB-25: saldo fixo no topo dos passos 3 a 5, aptidões em duas linhas, "Ver mais" na vantagem, `autocapitalize="words"` no nome.
- `step-vantagens` é reusado em diálogo na ficha (FX-13): precisa funcionar em 360 px nos dois lugares.

## Achados do QA
Detalhe de cada ID em ../achados/QA.md. Teste primeiro para cada um.
- **QA-48 (P0, pedido do dono: redesenhar):** vale o desenho de ../achados/TELAS.md, se houver, com FLUXO 4.7 e MOBILE. Aceite: passos clicáveis e marcados como feitos; saldo e Voltar/Próximo sempre visíveis; atributos e aptidões em grade compacta no desktop (nome junto do +/-) com entrada numérica direta; resumo ao vivo de vida, essência e bônus; vantagens separando o que dá para comprar; título "Editar" ou NPC quando for o caso; textos acentuados.
- **QA-54 (P1):** `step-atributos` diz "Outros bônus", não "Bonus de raca" (o campo `outros` soma vantagens também).
- **QA-75 (P0):** ficha cuja raça, classe, gênero, índole ou presença foi excluída abre o passo 1 dizendo qual foi excluído e deixa escolher outro.
- **QA-77 (P0):** com alguma dessas listas vazia, o passo 1 diz qual falta; Mestre ganha link para a configuração, jogador lê "Fale com o Mestre".
- **QA-97 (P2):** cartões de atributo com a cor de borda do tema, nos dois temas.

## Desenho (Analista - Croqui)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/TELAS.md. Onde ele divergir das seções acima, vale o desenho.
- Parte 1 inteira: o wizard passa a 5 passos (a Descrição entra no passo 1), com preview ao vivo por `POST /fichas/{id}/preview`. Aceites em 1.9. Isto substitui "6 passos" e a seção 4.7 da FLUXO-UX.
- **Dividir este pacote em FE-5A a FE-5D** (6.1: um dono por arquivo, ordem 5A, 5B e 5C em paralelo, 5D).
- O passo de vantagens depende de `GET /fichas/{id}/vantagens/disponiveis`, que ainda não está em nenhum pacote de back (6.2).
