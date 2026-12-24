# Contrato do BE-2 para o front (entregue em fix/be-pontos, 5ed1d2b; em revisão)
- `GET /api/v1/fichas/{id}/vantagens/disponiveis` → lista de `{ vantagemConfigId, nivelAtual, nivelMaximo, custoProximoNivel | null, podeComprar, motivos: string[], exclusivaDe: { racas: string[], classes: string[] }, foraDoPerfil, irregular }`. Listas vazias = livre para todos.
- `FichaVantagemResponse.custoProximoNivel`: null no nível máximo ou com fórmula inválida.
- Compra sem saldo e compra de Insólitus: 422. Distribuir mais pontos que o saldo: 422. Acima do teto: PUT 400, salvar 422. Subir nível de vantagem irregular: 400; concluir ficha com ela: 400. Fora do perfil ou sem pré-requisito: 400.
- `PUT /fichas/{id}/vida`: `vidaAtual` opcional (presente = valor final; ausente = desconta a diferença do dano dos membros, entre 0 e o total); `essenciaAtual` opcional. Desfazer manda os dois valores anteriores. `estado-combate`: `membros[].perdido`.
- `isNpc` vem correto; `adicionadoPor` traz o nome (registros antigos seguem com e-mail: a tela mostra "Mestre" ou nada, nunca o e-mail).
- A prévia de fórmula fica em `/api/jogos` (sem v1).
