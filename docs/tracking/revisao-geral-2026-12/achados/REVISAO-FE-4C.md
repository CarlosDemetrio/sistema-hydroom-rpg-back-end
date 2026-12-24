# Revisão 3a do FE-4C (a1765a8..0aa6d2f): AJUSTES. Revisor - Cerne, 24/12
JD = features/jogador/pages/ficha-detail/components. LU = JD/level-up-dialog/level-up-dialog.component.ts. TAB = JD/ficha-vantagens-tab/ficha-vantagens-tab.component.ts.
## Corrigir, nesta ordem, um commit por item, teste primeiro
1. ALTA, perde dado. LU:469 e LU:506-524. Aptidões com mudança > Voltar > "Salvar e avançar" em Atributos sem mexer: manda PUT de atributos vazio, lerValores zera novasAptidoes e a distribuição some sem aviso. Gravar tudo o que está pendente (atributos e aptidões), nunca mandar lista vazia, não zerar o que não foi gravado.
2. ALTA, compra dupla. TAB:658-660: emAndamento volta a null antes da releitura; "Subir para o nível 2 (2 pts)" reabilita com rótulo e custo velhos e um segundo toque compra o nível 3. Liberar só quando a releitura terminar, como o step-vantagens.
3. MÉDIA. LU:81 e LU:180: X, Esc e "Depois" ativos durante a gravação, e X e Esc durante a compra. closable e closeOnEscape = !salvando() && !comprando(); "Depois" travado em salvando.
4. MÉDIA. Saldo preso no topo (LU:129 e LU:150): no celular o número some nos últimos atributos.
5. MÉDIA, testes. Oito sabotagens passaram verdes: TAB sem reler após mudança; sem guarda de emAndamento; recusa sem reler; LU com mínimo livre (dá para baixar o já gravado sem estar devendo); sem reler após salvar; "Continuar" no descarte não reabre; compra não avisa o pai; NPC sem os passos. Cobrir todas.
6. BAIXAS, entram: NPC sem "0" grande nem "limite por atributo" (LU:129-157); jogo sem níveis diz por que fechou (LU:410); a 1440 os grupos alinham com o saldo (TAB:217).
## Fora daqui, no FE-4A
isMestre global em ficha-detail.component.ts:524 (Mestre de outro jogo e Admin veem botões que dão 403); abas não são lazy (ficha-detail:240). Saldo negativo depende do BE-3 bloco 3.
## Roteiro do QA (390x844, 360 e 1440, claro e escuro)
1. Saldo 2, nível 1 com 4 pagos, próximo custa 2: habilita, confirma "Restam 0", sobe, saldos atualizam. 2. Saldo 1: "Falta 1 ponto"; rede lenta e dois toques não compram dois níveis. 3. Dada de graça: mostrado = cobrado; requisito com motivo; excluída não sobe. 4. Subir de nível, salvar, mexer em aptidões, Voltar, Salvar e avançar: aptidões ficam. 5. "Depois" com mudança: Continuar mantém, Descartar fecha, reabrir funciona. 6. Rede caindo ao salvar mantém valores; fechar durante gravação e compra. 7. Comprar no diálogo e na aba; NPC como Mestre. 8. Jogador não vê Conceder nem Revogar; Mestre concede e revoga. 9. Percorrer as outras abas depois de comprar.
