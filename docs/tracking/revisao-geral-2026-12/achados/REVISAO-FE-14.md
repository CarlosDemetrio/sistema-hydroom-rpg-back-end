# Revisão 3a do FE-14 (até cd781e3): AJUSTES. Revisor - Lanterna, 24/12
F = features/mestre/pages/dashboard/dashboard-mestre.component.ts. Um commit por item, teste primeiro.
1. F:895-912, XP omitido. semConfirmacao só sai com sucesso ou troca de jogo. Falha ambígua que gravou, Mestre fecha, dá o mesmo valor de novo: chegou(antes) = true, não envia e o aviso diz entregue. Limpar semConfirmacao e "XP não enviado" na própria leitura que confirma (xp >= partida + valor), tirando também de falhas(), para "Tentar de novo" não reenviar. Teste: falha ambígua, fechar, nova rodada igual envia.
2. F:824 (filtro em 522), pedido some. resolvidos guarda 'p'+id e o back reaproveita o registro (JogoParticipanteService.solicitar, l.67-72). Tirar a chave quando uma leitura iniciada depois da ação responder. Teste: recusado que pede de novo reaparece.
3. F:728, estado-combate sem numeração de leitura: resposta velha pode sobrescrever as etiquetas. Usar a mesma numeração do resumo. Teste.
4. Teste que falta: XP ao grupo com personagem fora da vista.
## Para o FE-46, com a tela nova
- Dano ou cura pelo painel (aceite 5.3 item 3, em aberto): usa a fila do FE-6A.
- Sair da tela no meio de um lote de XP: avisar antes de sair e dizer quem faltou.
