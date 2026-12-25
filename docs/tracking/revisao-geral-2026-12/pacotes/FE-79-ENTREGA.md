# FE-79 · feito, com 1 texto para você decidir (Tarrafa)

wt-fe-papel, fix/fe-papeis, 417d3ab..669ef00. Sem push. 17 arquivos, +293 / -35.
- 235f6cd item 1: seção "Cálculos da ficha" + ajudas (vida cita a essência; carga e mochila citam a fórmula).
- 669ef00 item 2: criação, subida de nível, resumo, Sessão, mochila e regras locais usam o id das regras.

## DECIDIR
O aviso pedido pelo pacote é falso para vida e essência: sem atributo elas NÃO ficam zero
(o servidor ainda soma nível, renascimentos etc.; só a parte do atributo é zero; a essência
ainda usa o outro papel). Carga fica mesmo zero. Deixei o texto do pacote.
Sugestão: "A vida dos personagens fica sem a parte do atributo." (idem essência).

## Publicar junto com o BE-59
Com servidor antigo a seção some, mas a conta local fica sem atributo de vida/essência.

## Comportamento
- Trocar sempre pergunta (não há contagem de fichas para os papéis). PUT só com o papel trocado.
- Guardado das regras no aparelho: esquema 1 -> 2, para trazer os três ids.

## Checks
- Vermelho antes: 11 falhas novas, 290 passando.
- Final: 10 specs, 390/390 (casos via CASOS_CALCULO apontando para wt-be-papel; sem a variável
  o teste não acha o arquivo a partir desta worktree, e a 1ª rodada final deu 329/330 por isso;
  antes dela, um erro meu de lista no zsh não rodou nada).
- tsc app 0 · ng build 0 (avisos que não são destes arquivos). tsc dos specs tem erros só em arquivos não tocados.
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum
- jev-decide gate: RETRY conf=0.15 scope_creep=0.60 security=0.74. NÃO chegou a COMPLETE 0,90;
  pela lista de arquivos, não vi nada fora do pacote. Peço revisão de código.

## Navegador (jar qa-59, banco e portas meus, já derrubados)
390 e 1440, claro e escuro, sem rolagem lateral. Jogo padrão: Vigor, Sabedoria, Força.
Trocar vida para Agilidade: PUT {"atributoVidaId":2}; vida 9->13, essência 7->9.
Telas em entregas/fe79-telas/. Subida de nível e criação provadas só por teste, não no navegador.

## Siglas fixas que sobraram (nenhuma faz conta em tela viva)
- ficha-form/sections/{atributos,vida,pericias}: listas FOR/DES/CON/SAB; não achei quem importe (sugestão: apagar).
- Exemplos de ajuda e placeholders com "Força"/"FOR"; ícones do tema por sigla (FOR, VIG, SAB):
  atributo renomeado perde o ícone próprio. Folha de impressão: só comentário.
# FE-79 · acertos (Tarrafa)

fix/fe-papeis, 669ef00..03a0493. Sem push.
- d48aa96 textos: aviso sem atributo (vida e essência "sem a parte do atributo"); carga:
  "Os personagens ficam sem limite de carga: podem levar qualquer peso sem penalidade."
  CargaService: sem atributo o limite é zero, e zero é sem limite (isso corrige a minha entrega
  anterior, que dizia "carga fica zero"). Exemplos: total * 8, 15 dá 120 kg; o da unidade do
  ímpeto passou de 45 para 120 kg. Ficaram os exemplos genéricos "total * 3 = 45" (sem kg).
- 9346480 apagadas ficha-form/sections, ficha-form.component.html (sem componente, era o único
  que as citava) e o README que as descrevia. Grep em src/app (rotas e specs): nada usa.
  Sobrou ficha-form.component.ts, um reexport que também não vi ninguém importar; não mexi.
- 03a0493 Novo NPC: atributos em uma coluna (só classes PrimeFlex).
  Palavras quebradas antes: 5 a 1024 e 1440 (rótulo 67 px). Depois: nenhuma a 390, 768, 1024
  e 1440, com o nome "Resistência Sobrenatural Extraordinária" (rótulo 131/490/301/301 px).
  Uma palavra única maior que o rótulo ainda quebraria, em vez de vazar.

## Checks
- Textos: teste vermelho (1 falha) e depois 5 specs, 50/50.
- NPC: vermelho = a medida no navegador; npcs.component.spec passando.
- tsc app 0, ng build 0. tsc dos specs: os mesmos 36 erros de antes (medido antes do commit do NPC).
- Prints: entregas/fe79-telas/npc-depois-390.png e -1440.png (tema escuro).
- Servidor, tela e banco meus derrubados.
