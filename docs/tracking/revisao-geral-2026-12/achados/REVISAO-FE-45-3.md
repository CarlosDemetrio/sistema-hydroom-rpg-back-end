# Bitola · FE-45 última reconferência (f336ba0): APROVADO

1. Configuração: vigia ligado no ConfigLayout; o spec do layout prova a saída para as Regras.
2. Troca de papel: minha sonda passa (painel do Mestre chega ao painel). Segundo caso meu, navegação da troca que falha: a tela sem a parte ainda sai.
3. Formulário aberto: nenhuma tela vigiada tem canDeactivate. Na troca de jogo o diálogo já se perdia antes, porque o ConfigLayout recria a tela por jogo (e a máscara do diálogo cobre o cabeçalho).
   Resíduo, não bloqueia: se outro aparelho desligar a parte e este receber um 422 com o diálogo aberto naquela tela, o vigia sai sem perguntar e o digitado se perde.

Testes, execução única em cópia limpa: 5 arquivos, 27/27 (inclui minha sonda, depois removida); tsc app = 0. Não abri na tela.

Segue pendente: criação com aptidões desligadas. Não publicar a chave de aptidões sem isso.
