# Gárgula · revisão FE-44 (mural) · 29e0fef..080cc6b

**Veredito: AJUSTAR (2 itens impedem integrar).**

## Impede integrar
1. **Marca como lido aviso que a pessoa não viu.** `shared/components/mural/mural.component.ts`, `carregar()` (assinatura `this.pedido`): nada cancela o GET quando o componente é destruído. Tocar em "Mural" e voltar para "Anotações" (ou sair da página) antes da resposta: a resposta chega, `visivel()` ainda é true e sai `POST /lido`; o número zera. Comum em rede lenta no celular.
   Ajuste: cancelar no destroy (`inject(DestroyRef).onDestroy(() => this.pedido?.unsubscribe())`) e spec do caso.
2. **Sair com o envio em curso oferece "Descartar", e o aviso é publicado assim mesmo.** Mesmo arquivo, `podeSair()`: não olha `salvando()` (só `pedirFechar()` olha). Voltar do celular/navegador durante "Publicar aviso" → pergunta → "Descartar" → o POST segue e a mesa recebe. O pacote pede "travar enquanto envia, ou desfazer".
   Ajuste: em `podeSair()`, `if (this.salvando()) return false;` (depois do ramo do popstate) e spec.

Prova (spec temporário em cópia, worktree intocada): os dois casos falharam como descrito; os outros 12 do `mural.component.spec.ts` passaram.

## Não impede (sugestões)
- O Diário tem o mesmo desenho do item 2 (`ficha-anotacoes-tab.component.ts`, `podeSair()`). Vem de antes deste diff; vale pacote próprio.
- `MuralNovosService` não limpa no logout: outra conta no mesmo aparelho, no mesmo jogo, pode ver o número anterior até a contagem responder (só o número, sem texto).
- `mural.component.ts`, efeito do `jogoId`: troca de jogo fecha o diálogo e descarta o texto sem perguntar. Com o diálogo modal não achei caminho normal pela tela (só perda de participação ao vivo).

## Conferido sem achado
- HTML: passa por `DomSanitizer.sanitize` (spec com onerror/script verde); título por interpolação.
- Rascunho entre pessoas: só memória; `preservado` segue o padrão do Diário.
- `ate`: maior `publicadoEm` como texto, sem converter; ordem correta com casas diferentes.
- Jogador não tem ações de Mestre (rota `jogador/mural` sem `podeEscrever`; ficha é só leitura).
- Resposta atrasada da lista e da contagem descartada; duplo toque em publicar travado por `salvando`.
- `doJogo` passa a ignorar `parte: 'mural'`; nenhum consumidor dependia disso. `mural()` mantém número e lista ao vivo.
- Editor único não quebrou o Diário: `ficha-anotacoes-tab.component.spec.ts` 24/24.
- Etiqueta "Novo" em `warn` (o pacote diz `info`) segue o PADROES-UI, que proíbe azul.

Não rodei navegador, build, lint nem os demais specs.

## Decisões do Orquestrador (25/12, 04:18)
Entram 1, 2, o mesmo defeito no Diário e a limpeza do número ao sair da conta.
