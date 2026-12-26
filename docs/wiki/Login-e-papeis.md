# Login e papéis

*Quem pode fazer o quê, e quem decide?*

Quem decide é sempre o servidor, a cada pedido. São duas portas: o **administrador** libera a conta no sistema, e a pessoa entra em cada jogo. O **Mestre** pode exigir a própria aprovação.

```mermaid
flowchart TD
    A[Entra com o Google] --> B[Conta em espera]
    B -- administrador aprova --> C[Conta liberada]
    C -- toca em Entrar --> D{O jogo pede aprovação?}
    D -- não --> E[Joga]
    D -- sim --> F[Pedido em um jogo]
    F -- Mestre aprova --> E
```

## Primeira porta: a conta

O sistema não guarda senha: o Google confirma quem é a pessoa. A conta nova nasce em espera, e tudo o que ela consegue é ver a própria situação e sair.

<img src="imagens/aguardando-celular.webp" alt="Tela no celular: Sua conta está aguardando liberação, com os botões Verificar de novo e Sair" width="280">

*A única tela de uma conta em espera.*

Ao aprovar, o administrador escolhe o papel da conta:

| Papel da conta | O que ganha |
|---|---|
| Jogador | Entrar em jogos |
| Mestre | O mesmo, e criar os próprios jogos |

## Segunda porta: o jogo

Quem ainda não entrou não vê o jogo por dentro. Em Regras do jogo, o Mestre escolhe se a entrada é direta, que é o padrão, ou só com a aprovação dele.

O papel da conta não abre jogo nenhum. **Dentro de cada jogo vale a participação nele.** Marina é Mestre em "O Farol de Ambrel" porque criou o jogo; no jogo de outra pessoa, seria jogadora.

![Tela do jogo O Farol de Ambrel com o pedido de Caio, os botões Aprovar e Recusar, e Lívia já aprovada](imagens/pedido-de-entrada-computador.webp)
*Num jogo com aprovação, Caio pediu para entrar. Até Marina aprovar, ele não abre o jogo nem as fichas.*

| No jogo | Mestre | Jogador aprovado |
|---|---|---|
| Ver e mexer nas fichas dos jogadores | Todas | Só as suas |
| NPCs | Cria, muda e escolhe o que mostrar | Vê o que o Mestre mostrar |
| Regras do jogo | Muda | Usa |
| Dar XP | Sim | Não |
| Aprovar, remover e banir | Sim | Não |

Quem foi recusado ou removido pode tentar de novo. Quem foi banido, não: só volta se o Mestre desfizer.

## O que acontece quando não pode

A tela esconde os botões que não servem para a pessoa, mas isso é só conforto. A recusa de verdade é do servidor. Testado com o jogo de exemplo:

- Caio tenta abrir a ficha de Bram, que é de Lívia: **recusado**.
- Lívia tenta mudar a fórmula de um bônus: **recusado**.
- Caio tenta abrir um NPC que Marina escondeu: a resposta é **"não encontrado"**, para não revelar que ele existe.

A situação da conta é lida do banco a cada pedido. Por isso, uma aprovação ou um bloqueio vale no toque seguinte, sem sair e entrar de novo.

## No código

| Conferência | Onde |
|---|---|
| Primeiro login e conta nova | `CustomOAuth2UserService` |
| Conta em espera ou bloqueada | `RefreshAuthoritiesFilter` |
| Participação no jogo e dono da ficha | `AuthorizationService` |
| Entrar, aprovar, remover e banir | `JogoParticipanteService` |

Endereço novo precisa dizer quem pode usá-lo. `ContaPendenteIntegrationTest` percorre todas as rotas e falha se alguma atender uma conta em espera.

**Próximo passo:** quem pode mexer já está claro; veja o que o servidor faz com o número, no [Motor de cálculo](Motor-de-calculo.md).
