# PACOTE FE-9 · Vantagens
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe9 (branch fix/fe-vantagens, já com o FE-19 e node_modules). Depende de: FE-2.
Regras comuns: leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md. Trabalhe só na sua worktree, por caminho absoluto. PrimeNG 21.1.1: confira toda API em node_modules/primeng/types. Teste primeiro. A máquina está carregada: rode um arquivo de spec por vez com `node node_modules/vitest/vitest.mjs run <arquivo> --maxWorkers=1`; não rode a suíte inteira (o Orquestrador roda). No fim: `node node_modules/@angular/cli/bin/ng.js build` e eslint nos arquivos alterados. Um commit por item, em português, semântico, git add por caminho, sem Co-Authored-By, sem push. Se algo não bater, PARE e reporte. Entrega: hashes, diff --stat, saída dos testes e do build, veredito do jev-decide gate.

CFG = features/mestre/pages/config/configs. Detalhe, linha e correção exata de cada ID em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FE-MESTRE.md.

Arquivos do pacote e seus specs (não toque em outros): CFG/vantagens-config/** e core/models/vantagem-config.model.ts.

Itens: FM-03, FM-60, FM-61, FM-62, FM-66, FM-67, FM-68, FM-81, CT-10 (requisitoId/requisitoNome, ver CONTRATO.md).
Em todos os arquivos do pacote: classes Tailwind viram PrimeFlex; sem toast duplicado; textos com acento; excluir mostra a mensagem 409 do back; estado vazio diz o que falta, para que serve e leva até lá; erro de carga oferece Tentar novamente e nunca parece lista vazia.

## Acréscimos do relatório de fluxo (/Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/FLUXO-UX.md)
CT-25 (Insólitus sem fórmula de custo), QA-23.

Aviso com link quando faltar a configuração anterior; botões do dialog no #footer; tirar app-page-header onde houver (FX-06).

## Celular (achados/MOBILE.md, Analista - Bolso)
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/MOBILE.md: "Tradução de classes", "Regras para todo pacote" e os IDs abaixo (linha, efeito e correção). Aceite em 390x844, depois 360x800 e 1440, sem rolagem horizontal.
- MB-62 e MB-66: botões no `#footer`; formulário e linhas de efeito em `col-12 md:col-6`; largura do diálogo definida (a tela cheia vem do FE-18).

Da entrega do FE-2, nas telas deste pacote: remover o override de loadData onde houver (habilidades, raridades, tipos de item, itens), para herdar "Tentar novamente" e o cancelamento da resposta do jogo anterior; listas auxiliares carregadas só no ngOnInit (classes, raças, vantagens, aptidões) precisam recarregar ao trocar de jogo.

Gancho pronto na base (FE-2) para os dados de apoio; apague o carregamento auxiliar do ngOnInit e não trate erro na tela:
`protected override dadosDeApoio(jogoId: number) { return forkJoin({ tipos: this.configApi.listTiposAptidao(jogoId) }).pipe(tap(r => this.tipos.set(r.tipos))); }`
`protected override limparDadosDeApoio() { this.tipos.set([]); }`
A tabela hoje percebe a recusa da reordenação pelo toast de título "Reordenação": não mude esse título enquanto isso não for trocado por um sinal explícito.

Primeiro item deste pacote (é o dono de shared/components/base-config a partir de agora):
- Trocar a detecção da recusa por título de toast por sinal explícito que saiba o jogo (interceptor de PUT */reordenar avisando um serviço lido pela tabela). Hoje, em dois reordenamentos seguidos, ou com erro atrasado de outro jogo, a tela pode mostrar ordem diferente da gravada.
- Falha só nos dados de apoio mantém a lista visível, com aviso e "Tentar novamente".
Regra do gancho: um único Observable (forkJoin + tap), sem subscribe dentro, e limparDadosDeApoio implementado.


## Desenho (Analista - Nanquim)
Leia [achados/TELAS-2.md](../achados/TELAS-2.md). Onde divergir das seções acima, vale o desenho.
- Partes 7.2 e 7.3. Custo da vantagem com `app-formula-editor` (FE-12B, sem editá-lo), com a tabela por nível de 7.4. Depende do FE-12B.
- Dano por membro desligado no jogo (`usaDanoPorMembro`, BE-6): o efeito de vantagem não oferece "vida de membro"; os já gravados ficam, marcados "sem efeito: dano por membro desligado".

Regra do dono (24/12): vantagem pode ser exclusiva de uma classe, de uma raça, ou de raça + classe. Já é representada por pré-requisitos RACA e CLASSE (OU dentro do tipo, E entre tipos: Elfo + Mago exige os dois).
No formulário da vantagem, seção própria "Quem pode ter": Todos (padrão), ou seleção múltipla de raças e de classes, com a frase do resultado ("Só Elfo que também seja Mago"). Grava como pré-requisito RACA e CLASSE; os demais pré-requisitos ficam em outra seção, sem repetir esses dois. Na lista, etiqueta "Elfo + Mago" e filtro por raça e por classe.

Do editor de fórmulas (FE-12B): passar fraseResultado, textoVazio e as variáveis; escrever o motivo do Salvar desabilitado. Ímpeto recebe só `total` (o desenho 7.4 dizia também nível: não vale). Em custo de vantagem, a tabela por nível arredonda para cima como o back, por entrada opcional nova no editor se preciso.

Custo de vantagem: passar [arredondarParaCima]="true" ao editor de fórmulas (o padrão é false).

## Ajuda (FE-19)
Colocar `<app-ajuda>` com estas chaves, conforme [achados/AJUDA.md](../achados/AJUDA.md); regras de encaixe em [FE-19](FE-19.md). Não editar `ajuda.textos.ts`. Se o FE-19 ainda não estiver integrado, pular esta seção e avisar.
- Tela: `config.vantagem.tela` (entrada `ajuda` do base-config-table). Campos: `config.sigla`, `config.ordemExibicao`, `config.vantagem.nivelMaximo`, `.formulaCusto`, `.custoBase` (só com o campo, FE-15), `.efeitos`, `.tipoEfeito`, `.dadoUp`, `.formulaCustomizada` (FE-15), `.preRequisitos`, `.quemPode`, `.insolitus`.

## Tempo real e cálculo (achados/TEMPO-REAL.md)
- Depois do FE-20 (dono do `base-config`): evento `regras` relê a lista; com formulário aberto, `app-aviso-mudou-fora`. Vale para todas as telas de configuração. Tabela de custo por nível usa `custoVantagem` (FE-21).

Enquanto o BE-6 não entra: não ler `usaDanoPorMembro` nem mostrar custo base; quem liga é o FE-15. Tempo real: nada agora (FE-20).

## Roteiro do QA (revisão 3a do Verso; 390x844, 360x800, 1440; claro e escuro)
1. Criar vantagem: Todos; só raça; só classe; raça + classe. Conferir frase, etiqueta, filtros por raça e classe, e arraste desligado com filtro.
2. Editar, trocar raça, voltar para Todos, reabrir e recarregar.
3. Rede lenta: Salvar, Fechar e abrir outra: a segunda não perde nada. "Salvar e criar outro" + Cancelar ou trocar de jogo.
4. Efeito e pré-requisito preenchidos sem adicionar: Salvar, Fechar, X e Esc avisam e mantêm.
5. Exigir como requisito uma vantagem com "Quem pode ter": dá 500 até o BE-3 (BE-23, conhecido); testar só depois dele.
6. Bloquear o segundo POST de pré-requisitos e salvar de novo; bloquear GET raças e usar Tentar novamente.
7. Insólitus sem fórmula; custo com divisão arredonda para cima na tabela e na lista.
8. No celular: abrir e fechar as seções (44 px), "x" das etiquetas, rodapé alcançável com teclado, sem rolagem lateral.
9. Reordenação recusada em outra tela (ex.: Classes): a lista volta ao que o servidor tem.
