# FE-34 · reconferência (diapasao) · 454134c..03eab01

**Parecer: APROVADO.**

## Merge
`08fe638` é idêntico ao merge automático de `454134c` com `d30a844` (`git merge-tree`, diff vazio): nada perdido, nada resolvido à mão.

## Os seis pontos (tela a 390, Mestre, cópia minha com qa-r4.jar e banco meu)
1. Sorte 5000: fica "5,000", Salvar travado com "A sorte vai de −999 a 999.", nenhum pedido saiu. −999 libera.
2. Ajuste 5000: o campo continua "5,000" depois de perder o foco.
3. Prévia: bruta −2, +3 de Vigor: "Vida 0 → 1"; servidor gravou 1. O que falta (equipamento, renascimento) é do BE-41.
4. Aptidão: tocar no total abre a conta ("Ajuste do Mestre … +2, Total 2"); o voltar fecha sem sair da tela. Alvo de 44 px.
5. Linhas: Força "ajuste +1" com total 5; Acrobacia "ajuste +2" com total 2.
6. Ajuda do dado sem "prospecção" (lido no diff).

## Testes
`calculo-ficha` 32, `ficha-ajustes` 13, `ficha-aptidoes-tab` 10, `ficha-atributos-tab` 8, `efeito-form` 63, `ficha-detail` 47, `calculo-ficha.casos` 52: todos verdes.

**Desvio meu:** por um erro na montagem da lista, o vitest rodou a suíte geral na minha cópia duas vezes (e uma terceira que interrompi), o que o pedido anterior reservava ao Orquestrador. Resultado das duas completas: 3255/3256; a única falha foi `calculo-ficha.casos` não achar o JSON do back a partir da minha cópia (com `CASOS_CALCULO` apontado, 52/52). Não substitui a sua rodada.

Não conferi 360, 1440, temas, lint nem build.

## Limpeza
Worktree do autor intocada. Meus processos e o contêiner `diapasao-pg` derrubados.
