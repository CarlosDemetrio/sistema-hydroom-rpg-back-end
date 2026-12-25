# Visão geral

*Quais são as peças, e como um toque na tela vira dado gravado?*

São três peças: as **telas**, que rodam no navegador; o **servidor**, que confere, calcula e grava; e o **banco**, que guarda. As telas nunca falam com o banco.

```mermaid
flowchart LR
    G[Conta Google] -- diz quem é a pessoa --> S
    T["Telas<br/>Angular e PrimeNG"] -- pedidos --> S["Servidor<br/>Spring Boot"]
    S -- respostas e avisos --> T
    S <--> B[("Banco<br/>PostgreSQL")]
```

| Peça | O que decide | O que não decide |
|---|---|---|
| Telas | Como mostrar; a conta provisória enquanto a pessoa mexe | Quem pode fazer o quê; o número final |
| Servidor | Permissão, cálculo e o que é gravado | Aparência |
| Banco | Nada: guarda o que o servidor manda | |

## O caminho de um toque

Lívia joga com Bram, está no celular e toca em **−1** na Vida.

1. **A tela muda na hora.** A ação ganha um número próprio e fica guardada no aparelho até o servidor confirmar.
2. **O servidor confere quem pede.** A conta está liberada? Bram é dela, ou ela é Mestre do jogo?
3. **O servidor aplica.** Uma mudança por vez em cada ficha: se a Mestre der dano no mesmo instante, os dois valem. Se a internet falhar e a tela mandar a mesma ação de novo, o número próprio impede que ela conte duas vezes.
4. **O banco grava** tudo ou nada.
5. **O servidor responde** com a vida como ficou, e a tela passa a mostrar esse valor.
6. **Um aviso sai** para quem acompanha a ficha: o Painel da Mestre se atualiza sozinho.

## No código

O servidor segue sempre a mesma ordem: `controller` recebe o pedido, `service` aplica as regras, `repository` fala com o banco. Neste exemplo: `FichaController`, `FichaVidaService` e `FichaRepository`. Do lado das telas, a fila de ações está em `fila-sessao.service.ts`.

**Próximo passo:** o item 2 em detalhe, em [Login e papéis](Login-e-papeis.md).
