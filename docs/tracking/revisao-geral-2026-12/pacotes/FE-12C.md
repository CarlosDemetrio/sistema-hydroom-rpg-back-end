# PACOTE FE-12C · Uma base só para as 13 telas simples de configuração
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe12c (branch fix/fe-configs, com FE-12A e FE-12B2 juntos e a fix/revisao-geral).
Origem: revisão 3a do Bruma sobre fe9abdc (A) e 7ee7678 (B2). CFG = src/app/features/mestre/pages/config/configs.
Objetivo: as 13 telas parecem e se comportam como o mesmo sistema, e resposta atrasada nunca mexe no diálogo errado.
Não mudar: classes, raças, itens, raridades, tipos de item (FE-19C), vantagens (FE-9), shared/ajuda, styles.css, base-config além do necessário.

## 1. Base única em shared/components/config-dialogo/
Mover CFG/generos-config/{config-simples.base.ts, dialogo.components.ts} para lá, juntar CFG/atributos-config/{formulario-config.ts, tela.spec-helper.ts} e apagar os originais. Prevalece:
- Rodapé: o componente do B2, com o visual do A (compacto, à direita no desktop) e o motivo do bloqueio do A.
- Mensagem de campo: erroDoCampo, do A. Contagem sem zero falso: A (tipos).
- Trava de envio, "criar outro" (põe o item na lista, foca pelo ViewChild), Mais opções e aviso sem jogo: B2.
- Ordem: sugestão do B2, mas sem sugerir quando a lista não carregou (habilidade é exceção: o DTO exige ordem). Coluna Ordem sai de todas, como no A.
- Textos: "Confirmar exclusão" e um só padrão para "Esta ação não pode ser desfeita".

## 2. ALTA · resposta amarrada à abertura e ao jogo
config-simples.base.ts:104-134 e o save() das sete do A. Guardar no envio um número de abertura (muda ao abrir e ao fechar) e o jogoId; a resposta e o erro só mexem no diálogo se os dois forem os mesmos. A lista só recebe item do jogo atual. Trava contra segundo envio (Enter duas vezes). Testes com Subject: cancelar; trocar de jogo; abrir outro antes da resposta; Salvar comum e "criar outro".

## 3. Níveis
- CFG/niveis-config:126: o número do nível não muda na edição (o back ignora); travar o campo e explicar.
- :181 e :303: "Limite por atributo" mínimo 1.

## 4. Campos
- maxlength e mensagem dizendo onde está o erro: atributos:197,230; bonus:214; aptidoes:165; tipos:117; fórmula do ímpeto 100 e do bônus 200.
- Erro em campo dentro de "Mais opções" abre a seção. Ordem tem mensagem.
- dialogo.components.ts:54: "Sem número, o item vai para o fim" só na criação.
- Nome só com espaços não passa; tirar minLength(2), que o back não tem.
- Valor mínimo e máximo do atributo: apagar envia null; o BE-3 passa a aceitar. Até lá o valor antigo volta: na resposta, mostrar o que o servidor devolveu.

## 5. Bônus e aptidões
- Bônus: `nivel` como parâmetro único e fácil de ligar (o BE-2 passa a calcular). Enquanto os atributos carregam, o editor não acusa sigla. Na lista, bônus com problema mostra a fórmula E a etiqueta.
- aptidoes:145,248: tipo excluído aparece no select como "(excluído)", com mensagem para escolher outro.

## 6. Categorias e habilidades
- categorias:181-182 e 254: contagem vazia até as vantagens carregarem, e a exclusão espera ou avisa que não sabe.
- categorias:257: "Só é possível excluir categoria sem vantagens." O BE-3 passa a recusar com 409; mostrar o motivo do servidor.
- habilidades:98: exemplo com sigla do jogo; sem atributos, sem exemplo.

## 7. Aparência e testes
- Erro no tema claro com contraste de pelo menos 4,5:1 (text-red-500 dá cerca de 3,8:1).
- p-input-number: setas de pelo menos 44 px (buttonLayout horizontal) ou sem setas.
- Testes fracos: habilidades usa TEMPLATE_STUB (~117); rodapé (~570) aceita "Salvar" contido em "Salvar e criar outro"; Enter clica em botão escondido; faltam "criar outro" e troca de jogo em habilidades e categorias.

Pronto quando: specs alterados verdes, um por vez pela fila; eslint nos arquivos tocados; ng build; jev-gate sem RETRY.
Se algo não bater: PARE e reporte.

## Roteiro do QA (390x844, depois 360x800 e 1440; claro e escuro)
1. As 13 telas: criar, editar, reabrir e conferir todos os campos; apagar a descrição e reabrir.
2. Rede lenta: "Salvar e criar outro" + Cancelar; + trocar de jogo; + abrir outro antes da resposta. Nada reabre nem some.
3. Enter duas vezes rápido: 1 registro. Criar 5 gêneros seguidos: ordem 1 a 5.
4. Jogo sem atributos, sem tipos, listas vazias, API fora (Tentar novamente).
5. Fórmulas: "total +", "min(total/20,3)", vazia, sigla apagada; bônus salvo com sigla excluída.
6. Atributo mín 50 e máx 5; apagar o mínimo. Nível 36; número do nível na edição; limite 0; descrição com 600 letras.
7. Reordenar e editar em seguida; reordenação recusada.
8. Categoria: cor, apagar, excluir com vantagens, depois abrir Vantagens.
9. Rodapé visível com teclado, sem rolagem lateral, Mais opções, setas de número, checkbox de renascimento, cada "?".
10. Trocar de jogo com o diálogo aberto: fecha, e a lista é a do jogo novo.

## Ações fixas no celular (FE-22)
O "Novo X" das listas vai para a barra pelo `base-config-table` (FE-22): não criar barra nem botão fixo nestas telas. Diálogos seguem com o `#footer`. Componente e regras em [FE-22](FE-22.md), sem editá-lo; se ainda não estiver integrado, pular e avisar.

## Ajustes da revisão 3a (Bruma, sobre 57570d3)
1. ALTA atributos-config:251 e 255: mínimo e máximo aceitam negativo e perderam as setas; botões dos lados (showButtons, buttonLayout horizontal, pi-plus e pi-minus, 44px).
2. BAIXA pontos-vantagem-config:~212: feminino = true ("Configuração criada").
3. MÉDIA bonus-config:191-206: listAtributos falhou, o diálogo não pode ficar carregando para sempre: "Não deu para carregar os atributos" e tentar de novo ali.
4. BAIXA bonus-config:119: sem fórmula mostra "—".
5. BAIXA config-simples.base.ts, openDialog: registro com envio pendente não reabre com valores velhos (Editar espera a resposta).
6. Tirar os 5 imports mortos de AjudaComponent.
7. minLength(3) do nome também sai de classes, raças e vantagens, se o back aceitar: conferir nos DTOs. Só essa linha e o teste.

## Roteiro do QA extra
iPhone: atributo com mínimo -5, salvar e reabrir. Pontos de Vantagem: texto do aviso. Bônus com atributos fora do ar. Lista de bônus com um sem fórmula e um com sigla excluída. Nome de 1 e 2 letras. Nível: criar outro (número seguinte e foco) e editar (número travado). Rede lenta: salvar, cancelar e reabrir.
