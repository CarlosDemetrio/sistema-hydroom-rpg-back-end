# PACOTE FE-19C · Pontos de ajuda nas telas que já estavam em construção
Worktree: /private/tmp/claude-501/s/713755736772/scratchpad/wt-fe19c (branch fix/fe-ajuda-config, node_modules instalado). Depende de: FE-19, FE-10 e FE-11 integrados.
Leia a [FICHA](../FICHA.md) e [AJUDA](../achados/AJUDA.md). Só encaixar o `app-ajuda` já pronto; não mude fluxo, rótulo nem validação.
Arquivos: CFG/{classes-config,racas-config,itens-config,tipos-item-config,raridades-item-config}/** e specs.
Chaves:
- Classes: config.classe.{tela,bonus,aptidoes,pontos,vantagens}. Raças: config.raca.{tela,bonusAtributo,classesPermitidas,pontos,vantagens}. Nas duas: config.sigla e config.ordemExibicao, onde o campo existir.
- Raridades: config.raridade.{tela,jogadorPode,faixas}. Tipos: config.tipoItem.tela. Itens: config.item.{tela,peso,durabilidade,efeitos}.
- Sem "?" por enquanto: config.classe.equipamento e os demais marcados no fim do AJUDA.md. Editor de fórmulas já explica o próprio campo: não repetir.
Teste primeiro: em cada tela, o "?" abre o texto certo pelo toque. Aceite em 390 px, claro e escuro. Um spec por comando, pela fila; build e eslint dos alterados.

## Desenho que faltou em classes e raças (TELAS-2, 7.2 e 7.3)
Só em CFG/{classes-config,racas-config}: na lista, sai a coluna Descrição e entra um resumo legível ("+1 Força · 2 classes"); no formulário, seções recolhidas em p-fieldset dizendo o efeito de estarem vazias, "Salvar e criar outro" só no Novo, botões em coluna no celular. Nenhum campo ou função some. Reordenar não pode piscar o esqueleto da lista inteira.

## Miudezas da revisão do FE-11
- Valor, Durabilidade e Nível mínimo do item só aceitam inteiro (`maxFractionDigits=0`): o back é Integer.
- `tabela-em-cartoes.styles.ts` repete o bloco @media de base-config-table: extrair uma constante em shared e usar nos dois; `.caixa` vira `.surface-100`.
- Testes que faltam: aba volta a "Dados" (FM-81), select da FM-08, payload ao editar item, template de raridades com jogo.
