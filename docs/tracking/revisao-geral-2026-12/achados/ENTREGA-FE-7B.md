# Entrega do FE-7B, Diário (Pena, 24/12): bed5a02 em fix/fe-diario
52/52 testes, build ok. visivelParaTodos não é mais enviado. Pendências:
1. Teclado aberto no celular (aceite 2.4.3): só em aparelho de verdade.
2. Ajuda diario.visibilidade: FE-17. 3. Aviso "mudou fora": FE-20.
4. Seletor "Anotacoes" sem acento: ficha-detail, FE-4A.
5. Servidor: unique (ficha, pasta pai, nome) com exclusão lógica; recriar subpasta apagada com o mesmo nome pode falhar no PostgreSQL. Conferir e corrigir no back.
6. Falha de envio mostra dois avisos (toast e no diálogo): ficar só o do diálogo.
