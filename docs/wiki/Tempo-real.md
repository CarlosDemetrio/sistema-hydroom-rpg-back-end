# Tempo real

*Como o dano que o Mestre aplica aparece no celular do jogador?*

O servidor manda um aviso curto, "a vida desta ficha mudou", e o celular busca o valor novo. Ninguém precisa recarregar a página.

![À esquerda, o Painel de Marina com 1 de dano em Bram; à direita, o celular de Lívia com a vida em 2 de 6 e o aviso Sua vida mudou: 3 para 2](imagens/dano-ao-vivo.webp)
*Marina deu 1 de dano no Painel. O celular de Lívia já estava aberto e mudou sozinho.*

## O caminho do aviso

```mermaid
sequenceDiagram
    participant M as Painel da Marina
    participant S as Servidor
    participant L as Celular da Lívia
    L->>S: abre o canal de avisos
    M->>S: 1 de dano em Bram
    S->>S: confere, grava
    S-->>L: "o estado da ficha mudou"
    L->>S: como está a ficha?
    S-->>L: vida 2 de 6
```

**O aviso não leva o valor.** Ele diz o que mudou, em qual ficha e, às vezes, uma frase curta, como "O Mestre deu 1 de dano". O valor vem na busca seguinte, que passa pelas mesmas permissões de qualquer pedido.

**O aviso só sai depois de gravado.** Se a gravação falhar, ninguém recebe nada.

## Quem recebe

| O que mudou | Quem é avisado |
|---|---|
| Ficha de um jogador | O Mestre e o dono |
| NPC escondido | Só o Mestre |
| NPC que o Mestre mostrou | O Mestre e quem pode vê-lo, sem a frase |
| Anotação que o dono não vê | Só o Mestre |
| Pedido de entrada, aprovação, banimento | O Mestre e a pessoa |
| Regras do jogo, mural | Todos os aprovados |

No exemplo, Caio está no mesmo jogo e não recebe nada: Bram não é dele.

## Quando a tela espera

Vida, essência e dados de prospecção mudam na hora. O resto espera se a pessoa estiver digitando ou com uma janela aberta, para nada sumir debaixo do dedo, e entra quando ela terminar.

## E se a conexão cair?

A tela tenta reabrir o canal sozinha. Quando consegue, busca tudo de novo, porque pode ter perdido avisos no intervalo. Enquanto isso, a aba Sessão lê o servidor a cada 30 segundos. O Painel do Mestre faz essa leitura sempre, com ou sem canal.

Com o aplicativo escondido por mais de 30 segundos, o canal fecha para poupar bateria. Ao voltar, abre e busca tudo.

## No código

O canal usa SSE, um pedido que fica aberto e só recebe.

| Lado | Onde |
|---|---|
| Quem recebe cada aviso | `service/eventos/Eventos` |
| Conexões abertas | `service/eventos/CanalEventos` |
| Receber e reconectar, nas telas | `core/services/tempo-real/tempo-real.service.ts` |
| Esperar a pessoa terminar | `core/services/tempo-real/quando-livre.ts` |

Criou um serviço que muda a ficha? Chame `Eventos` dentro da mesma transação. Sem isso o dado é gravado, mas as outras telas ficam com o valor velho.

**Próximo passo:** o aviso "as regras mudaram" tem um caminho próprio. Veja em [Pacote de regras](Pacote-de-regras.md).
