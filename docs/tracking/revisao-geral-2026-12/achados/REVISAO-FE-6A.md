# Revisão 3a do FE-6A (57ec449): AJUSTES. Revisor - Quilate, 24/12
F = fila-sessao.service.ts, T = ficha-sessao-tab.component.ts. Teste primeiro para cada item; A1 em commit próprio.
- **A1, alto.** F:360-365, 409, 464-491. "Restaurar tudo" pode se repetir sozinho: confirmado durante um envio que falha, aoRestaurar continua armado (rede, 401, 403 e Descartar; também com situação "falhou"). Em falhar(), qualquer falha com aoRestaurar armado limpa o pedido, solta restaurando e chama aoFalhar. Limpar também ao trocar de conta. Teste para rede, 401 e 4xx.
- **M1.** F:385. A heurística da leitura cheia tira o desfazer de quem precisa (toque durante a leitura; total que cai). Trocar por `restauradoEm`, campo novo do estado-combate (abaixo): limpar só o que é anterior; nunca limpar ação pendente. Sem o campo, não limpar nada.
- **M2.** F:483-489. Depois da recusa do lote (4xx), chamar buscar() logo: a tela tem de mostrar o número do servidor.
- **M3.** F:380 e 591. Duas abas: leitura velha vence valor novo. Guardar a hora do PEDIDO da leitura, ignorar a resposta se salvoEm guardado for posterior, e reler.
- **M4.** T:265 e F:483. Máximo de 100000 no campo e em aplicar(): acima disso o servidor recusa o lote inteiro e um toque bom se perde.
- **B1.** F:576-588. Um try por chave de ação: uma ilegível não pode esconder as outras.
- **B2.** F:367-372. Sem pendentes, sair de "recusada".
- **B3.** F:629-633. Enviar também ao esconder o app.
- **B4.** T:676-697. Resposta da ficha antiga não marca a nova como lida; proteger o nulo em ciclo().
- **B5.** F:465-487. 200 que não é JSON = falha de rede; confirmar() sem resultados não pode ficar em "Salvando…".
- **B6.** F:470-477. 401 no restaurar não chama buscar() com outra conta.
- **B7.** T:781. Guardar a fila ao abrir a confirmação.
Decidido: sair da conta NÃO apaga a fila (apagar perderia toques sem rede). O contrato com o back bate; publicar junto com o BE-10, já integrado.
## Servidor (BE-10B, pequeno)
GET /fichas/{id}/estado-combate ganha `restauradoEm` (data e hora da última restauração, por RESTAURAR ou /resetar-estado; nulo se nunca). Coluna anulável, no fim da resposta; a de /sessao/acoes também traz. O valor é comparável com a hora que o servidor devolve para cada ação; se a tela não tiver essa hora, devolver em vez disso o id da última restauração e dizer na entrega.
## Acréscimos ao roteiro do QA
1. Mestre: −1, Restaurar, confirmar e cortar a rede; religar: nada se restaura sozinho e há aviso. Repetir com a sessão expirada. 2. Rede lenta: −5 enquanto o Mestre cura até o máximo; Desfazer continua. 3. Desequipar item que dá vida com algo a desfazer. 4. Sem rede, o Mestre muda a vida e tira o jogador do jogo; religar: valor atual do servidor. 5. Duas abas com rede lenta, tocar em uma: as duas terminam iguais ao servidor. 6. "Quanto" com 999999, com e sem outro toque pendente. 7. Tocar e bloquear o celular na hora; minutos depois, conta uma vez.

Combinado entre Bornal e Cadência: no lugar de restauradoEm, `restauracaoId` (contador por ficha, número ou nulo), no estado e em cada resultado de ação.
