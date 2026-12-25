# 3a do FE-37 · Desvantagens na tela
Revisor: Pêndulo · `fix/fe-desvantagens` 454134c..ad61d78 (21 arquivos, +931 −100) · servidor `fix/revisao-geral` em 932ceeec

## Veredito: AJUSTES (dois, só de texto)
Permissão, pontos, cadastro e cálculo estão certos contra o servidor. Os dois ajustes são frases que dizem ao jogador algo que não é verdade.

### Ajustes
1. **"Assumir uma devolve pontos." aparece quando nenhuma devolve.** `step-vantagens.component.ts:303`.
   - Num jogo novo, as desvantagens padrão devolvem 0. O jogador lê a frase, assume, e o saldo não muda.
   - A mesma frase aparece na ficha ATIVA, em Comprar vantagem > Desvantagens, onde todas as não assumidas dizem "Só na criação".
   - Correção: mostrar a frase só se houver alguma que ele possa assumir agora e que devolva mais de 0. A linha "Devolve N pontos" de cada uma já está certa.
2. **A desvantagem que o jogador assumiu aparece como "Comprada".** `ficha-vantagens-tab.component.ts:65` e `:789`.
   - O detalhe mostra "Devolveu 2 pontos · Comprada", e desvantagem não se compra.
   - Correção: em `origem()`, para desvantagem de origem JOGADOR, usar "Escolhida na criação". Não mudar o texto das vantagens. Incluir um teste.

## O que foi conferido

**Permissão** (tela e API)
| Situação | Resultado |
|---|---|
| Jogador assume a permitida no rascunho | ok |
| Jogador vê a não permitida que não tem | não aparece |
| Jogador tenta pela API a que só o Mestre dá | 422 |
| Jogador retira ou sobe a da classe, ou a dada pelo Mestre | 403 / 422; a tela não oferece Retirar |
| Jogador mexe em ficha alheia | 403 |
| Jogador sobe a que escolheu, no rascunho | ok, na ficha |
| Ficha ATIVA: jogador assume, retira ou sobe | recusado; na ficha, Subir desabilitado com "Só na criação" e sem Retirar |
| Mestre dá, sobe e retira | ok; vê as não permitidas na lista |
| Mestre de outra mesa jogando nesta | tratado como jogador; sem "Dar desvantagem" |

**Pontos: tela igual ao servidor na criação**
- Criação: 7 → assume (devolve 2) 9 → assume (devolve 1) 10.
- Com os pontos gastos, Retirar mostra a mensagem do servidor e nada muda.
- Ficha: Mestre dá uma de 5 → saldo 5; nível 2 → 10; retira → 0. Jogador sobe a dele → "Devolveu 4 pontos". Aqui comparei o saldo do servidor e o "Devolveu N" da tela.

**Cadastro**
- Abrir e salvar sem mexer, com efeito já cadastrado, em uma Vantagem, um Insólitus e uma Desvantagem: nenhum campo mudou.
- Vantagem → Desvantagem → Vantagem antes de salvar: a fórmula continua.
- Trocar o tipo de uma em uso: 409, a mensagem aparece e o diálogo continua aberto.

**Bônus de classe negativo**
- Pela tela: zero desabilita Adicionar; −2 grava e a Esquiva da ficha existente vai de 0 a −2.
- −1,5 por nível no nível 1 vira −2: o servidor arredonda para longe do zero, igual ao positivo.
- Na criação aparece "Penalidade: -2 Esquiva por nível".

**Telas a 390 e 360, claro e escuro** (criação, ficha, detalhe, cadastro, classe)
- Sem rolagem horizontal nem texto cortado. Contraste do vermelho de 5,6 a 9,1.
- Na criação, ficha e detalhe, nenhum botão abaixo de 44 px. No cadastro e na classe, os botões − e + têm 40 px de largura (44 de altura).
- "Dar desvantagem" foi visto só a 390 claro e 360 escuro. Resposta atrasada de diálogo fechado não mexe no que está aberto.

**Testes, um por vez na fila**
- 10 arquivos, 338 testes, 0 falhas. Build ok. Não rodei a suíte inteira nem o lint.
- Desfiz trechos do código para ver se os testes acusam. Acusaram: cor do total negativo, Retirar a do Mestre e Retirar fora do rascunho.
- **Não acusou:** tirar o filtro `permiteEscolhaJogador` da tela (`:657`). No spec (`:720`), a desvantagem "Maldito" some porque não está em `disponiveis`, não pelo filtro. O servidor já a esconde, então não há falha hoje. Para provar o filtro, incluir `disponivel(6)` no cenário.

## Conflitos
| Junção | Conflito | Como resolver |
|---|---|---|
| com `fix/fe-juncao-6` (d30a844) | nenhum | direto |
| com `fix/fe-kit-inicial` (b65917a) | `ajuda.textos.spec.ts`, lista de chaves | manter as duas linhas: `'criacao.desvantagens',` e depois `'criacao.equipamentos',` |
| `fe-juncao-6` com `fe-kit-inicial` (não é do FE-37) | `ficha-wizard.component.spec.ts`, fim do arquivo | manter os dois `describe`; fechar o primeiro com `  });` e `});` antes do segundo |

Juntei as três na minha cópia assim, na ordem juncao-6, desvantagens, kit. O typecheck do app passou, e também os specs de ajuda (4), assistente (129) e revisão (16). O typecheck dos specs acusa erros, nenhum em arquivo do FE-37; não comparei com a base. Não abri a junção no navegador.

## Sugestões (não bloqueiam)
- Bônus total negativo na ficha (B.B.M -2) fica na cor normal; só o de atributo fica vermelho. O pacote pedia só atributo, mas é ali que a penalidade da classe aparece.
- "Devolveu 0 pontos" no detalhe (`:311`): esconder quando for 0, como a lista já faz.
- Ao subir, a confirmação não diz quantos pontos devolve; ao Mestre retirar, não avisa que o saldo pode ficar negativo.
- "−5 Bônus em Vida Total por nível" lê mal; "−5 Vida por nível" bastaria.
- `inputmode="numeric"` (`vantagens-config:283`) não chega ao campo, que fica `decimal`. Outras telas usam a mesma forma.
- O comentário sobre "nivel" ficou em cima de `chaveDoTipo` (`vantagens-config:736`); era da propriedade seguinte.
- Servidor, fora deste pacote: a lista de configurações entrega ao jogador também as desvantagens que só o Mestre dá. A tela esconde, mas quem olhar a resposta vê o nome.

## Ambiente
Servidor, banco, login falso e tela próprios, já derrubados. A primeira parte (criação, API e a primeira passada do Mestre) rodou no `qa-r5.jar` e na compilação do autor; cadastro, classe, telas e ficha ATIVA, no servidor atual e na minha compilação de ad61d78. Para testar a ficha ATIVA, mudei o status direto no meu banco. Código do autor intocado.
Prints: `/private/tmp/claude-501/s/491204746757/scratchpad/prints-fe37/`

## Decisões do Orquestrador (25/12, 00:18)
- Entram já: os dois ajustes, o teste do filtro e as sugestões 1 (bônus total negativo em vermelho), 2, 3, 4 e 6. O efeito repetido com a descrição (FE-68) entra junto.
- A lista de configurações com o nome das que só o Mestre dá: fica como está, o jogador já consulta as regras do jogo.
