# QA - Vigia · tela 38469c0 (:4211), servidor :8091 · 390 px · peso, voltar do celular, temas

**Resultado: não passa.** Nada gravou errado nem perdeu dado salvo. Três falhas médias e uma baixa.

| # | Critério | Resultado |
|---|---|---|
| 1 | Peso | NÃO PASSOU só no aviso da Sessão (A); o resto passou |
| 2 | Voltar do navegador | NÃO PASSOU (B, C, D) |
| 3 | Três temas nas telas do peso | PASSOU |

Prints em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados/prints/3b/

## Falhas

**A · média · na Sessão aberta, o aviso de peso não acompanha mudança de regra.**
1. Jogador acima do limite, parado na aba Sessão. 2. Mestre desliga Peso e carga.
Esperado: aviso some. Visto: os números voltam (B.B.A +12 para +14), mas o aviso "Peso 67,5 de 40 kg. Agilidade −5…" continua (33 s ou mais). vg-r37-19-sessao-off-aviso-fica.png
Também: religar não traz o aviso, mesmo com os números já reduzidos (30 s; só recarregando) — vg-r37-21-sessao-religada-30s.png. Editar a faixa (−5 para −6) deixa o aviso dizendo −5 — vg-r37-22-sessao-faixa-editada.png.
Na Mochila, desligar e religar atualizam sozinhos. Pôr ou tirar item atualiza o aviso da Sessão sozinho.

**B · média · com um menu suspenso aberto, o voltar troca de tela em vez de fechar o menu.**
Visto em:
- ficha > "Ações da ficha" (vg-r37-26-acoes-ficha.png);
- Minhas fichas > "Ações" do cartão;
- Diário > "Ações de pasta";
- Mestre > Configurações > Atributos > "Ações de Força";
- foto no topo (o menu **continua aberto** sobre a tela anterior, vg-r37-34-menu-foto-ficou.png);
- seletor de jogo no topo (a lista também fica aberta, vg-r37-35-seletor-jogo-ficou.png);
- criação > lista de Raça (vg-r37-37-criacao-select-voltar.png);
- criação > "Passo 1 de 5" (vg-r37-38-criacao-passos.png).
Esperado: fecha só o menu ou a lista e fica na tela.

**C · média · Diário: o segundo voltar, na pergunta "Descartar anotação", muda de tela com os dois diálogos por cima.**
1. Ficha > Diário > Nova anotação, escrever o título. 2. Voltar (abre "Descartar anotação?", certo). 3. Voltar de novo.
Esperado: fecha só a pergunta e continua escrevendo. Visto: o endereço vai para Minhas fichas e os dois diálogos seguem abertos (vg-r37-28-diario-dialogos-fora-da-tela.png). "Descartar" deixa a pessoa em Minhas fichas; "Continuar escrevendo" devolve o endereço da ficha, mas a pergunta continua aberta.
Com um voltar só, "Continuar escrevendo" funciona; o caminho pelo X + Descartar também.

**D · baixa · lista aberta dentro de um diálogo: o voltar fecha a lista e o diálogo juntos.**
Mestre > Regras do jogo > Acrescentar faixa > abrir "O que cai" > voltar. Esperado: fecha só a lista. vg-r37-39-regras-lista-voltar.png. Medido só nesse diálogo.

## O que passou
- **Faixas (Mestre):** criar, erros de campo vazio e de porcentagem repetida, editar com duas quedas, tirar com confirmação, ficar sem faixa, voltar ao padrão.
- **Jogador:** passar do limite mostra o que caiu e quanto aliviar, na Mochila e na Sessão; mudar de faixa (−2 para −5) e tirar item (pelo Jogador e pelo Mestre) atualizam sozinhos; o total da Agilidade abre a conta com "Excesso de peso".
- **Desligado:** somem os pesos da Mochila e do "Adicionar item", a carga e a linha "Excesso de peso" da conta.
- **Voltar:** menu principal, Aparência, imagem grande, ajuda (?), Curar, Aplicar dano, "Mais" (sessão e criação), conta do atributo, Adicionar item, detalhe do item + confirmação de remover (uma camada por vez), editor do Diário, Nova faixa, Tirar faixa, Novo Atributo, confirmar exclusão. Fechar no X não deixa voltar vazio.
- **Temas:** Escama, Runa e Animus, claro e escuro, em Regras do jogo, Editar faixa, Mochila, Sessão e conta do atributo: sem texto com contraste baixo nem rolagem lateral.

## Observação (não é falha)
- Voltar com "Novo Atributo" preenchido fecha e descarta o digitado sem perguntar (o Diário pergunta).

## Limites
- Um portal só: o Mestre agia pelo servidor enquanto a tela do Jogador ficava aberta.
- Imagem: a 8091 não guarda fotos; a lista de imagens foi simulada no navegador.
- "Voltar" é o do navegador do portal, não o gesto de um celular de verdade.
- O aviso de peso não foi conferido na ficha vista pelo Mestre.

## Dados
Apaguei o jogo de teste 22 "VIGIA PESO". Portal de volta em Escama claro, como jogador2.
