# Ferrolho · 3a do BE-31: APROVADO

Branch fix/be-config-acesso, cd6fcca, revisado pelo hash em cópia minha. O BE-28 (3b38e76) está dentro. Sem ajustes à Cadeado.

## Execução
Uma rodada, 95 testes: 81 verdes e 14 falhas, **todas provocadas por mim**. Pus na cópia uma rota sem conferência (GET e PUT) para ver se a varredura da Cadeado a pegaria. As 14 falhas são dela e citam só essa rota. Sem ela, a branch tem 238 verdes no log da Cadeado; não repeti essa rodada.

## Ataques do BE-28 refeitos
| Ataque | Antes | Agora |
|---|---|---|
| Mestre de fora: PUT vantagem com `{}` | 200 com tudo | 403 |
| Jogador com conta de Mestre exclui níveis 2 e 3 | 204 | 403 |
| O mesmo põe 999 pontos no nível 1 | 200 | 403 |
| O mesmo exclui vantagem | 409 (em uso) | 403 |
| As 21 leituras por jogo, por quem nunca entrou | 200 | 403 |
| Pré-requisitos de vantagem excluída, por banido | 200 | 404 |

XP e renascimentos seguem protegidos, com os mesmos resultados do parecer do BE-28.

## Rota que escapou: nenhuma
- **Lista:** conferi todas as rotas de `controller/configuracao`; todas têm conferência, do tipo certo. As escritas pedem o Mestre do jogo e habilidades pedem participar.
- **Filho de outro jogo:** usei o endereço de uma classe, raça ou item do atacante com o id real de um filho alheio, em 11 sub-listas, PUT e DELETE. Todos 400, nada alterado.
- **Reordenar** com id de outro jogo: 403 em gêneros, classes e vantagens.
- **Login do Google**, como no uso real: Mestre do jogo 200, Mestre de fora 403. Sem login, 401.
- **Fora da pasta:** exportar, ativar, painel, regras e excluir jogo deram 403. Importar, editar e duplicar pararam antes, no corpo inválido (400); a conferência do Mestre neles eu vi por leitura.

## Fluxos que tinham de continuar: todos passaram
- **Entrar no jogo:** ver os abertos, pedir, ver o pedido pendente, cancelar, pedir de novo, ser aprovado, ler jogo, participantes, regras e classes, criar ficha, ser removido e pedir outra vez.
- **Jogo novo e duplicado:** o Mestre lê e altera a configuração na hora, e outro Mestre leva 403.
- **Mestre que entra e sai como jogador** continua Mestre.
- **Administrador fora do jogo:** 403 em GET `/jogos/{id}`, como decidido; participantes 200.

## De 400 para 404
- Nenhuma tela trata esse 400 de forma especial. O aviso passa de erro para alerta, com o texto "Jogo com ID N não encontrado".
- A tela de editar jogo mostra "tentar novamente" para qualquer falha, então não muda.
- Remover efeito com endereço de outro jogo não acontece pela tela.
- Falta de `jogoId` continua 400.
- Jogo excluído: a lista dá 404, e um registro dele por id dá 403, porque as participações acabam junto com o jogo.

## Para o BE-33 (ids no corpo)
- **Confirmado por teste:** categoria da vantagem, tipo da aptidão e atributo da dificuldade de NPC aceitam id de outro jogo (201), e a resposta mostra o nome alheio.
- **Pode sair da lista da Cadeado:** raridade e tipo do item já conferem o jogo no serviço. A troca de raridade deu 400 no teste; tipo e criação eu vi por leitura.

## Sugestão (não bloqueia)
Remover efeito de vantagem não confere se ele é da vantagem do endereço, só se é do mesmo jogo. O Mestre só alcança efeitos do próprio jogo. Cabe no BE-33.

## Limites
Não rodei a suíte geral nem abri as telas: a parte de tela é leitura do código (d8a55a2). Log: /private/tmp/claude-501/s/812996225036/scratchpad/be31.log · testes: FerrolhoBe31Test.java, FerrolhoBe31FluxoTest.java e FerrolhoBe28Test.java, na mesma pasta.
