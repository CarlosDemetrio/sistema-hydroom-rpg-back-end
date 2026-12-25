# FE-80 pronto (fix/fe-miudos-7, sobre 399cd44, sem push)

Hash final 109851c · 12 commits · 26 arquivos, +481 −68
ae5c52a item 1 · 0094b71 item 2 · 074d842 item 3 · bbbb320 item 4 · aa9482b item 5 · 69492bd item 6
1341919 item 7 · fc52903 item 8 · 0546aa7 título · 8a80d75 menos · bf755b7 prospecção · 109851c essência vazia (tipo)

Testes: execução única, 14 specs com voltar-fecha.cobertura: 463/463. Depois do 109851c só rodei ficha-imprimir (14/14).
Cada item teve teste vermelho antes. tsc app 0 · build ok · lint 0 erros (só avisos).
tsc de specs falha em arquivos do projeto, inclusive nos mocks de ConfirmationService de specs que toquei, em linhas que já existiam.
jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (1ª passada deu RETRY por log sem nomes de teste).
Tela: PDF do Chrome e categorias a 390 em bigode-0738-provas/ (ambiente próprio 8177/8178/4277/5479, derrubado).
O NPC da prova não tinha valor negativo, habilidade nem vantagem: o sinal de menos e a ordem após habilidades estão provados só em teste.

Decisões a conferir
- Item 4: ficou o aviso do servidor (interceptor); saiu "Erro ao salvar a ordem."
- Item 5: título do aviso "Fichas atualizadas"; 1 diz "1 ficha foi recalculada".
- Item 6: Essência desligada também esconde o tipo "Bônus de Essência".
- Folha: título usa só o nome (sem o título do personagem); prospecção lista só quantidade > 0; se a leitura dela falhar, a folha mostra o erro, como as outras leituras.

Sugestões (não feitas)
- base-config.component.ts ainda diz "Preencha todos os campos obrigatórios" (fora dos quatro do pacote).
- Itens, tipos e raridades: fechar o diálogo com envio em curso e abrir outro deixa o botão ocupado até a resposta, que fecha o diálogo novo (já era assim o fechamento).
