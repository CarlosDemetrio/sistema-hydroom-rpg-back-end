# Contrato do BE-2 para o front (parcial, commit 17b0c25 em fix/be-pontos, ainda sem revisão)
- `GET /api/v1/fichas/{id}/vantagens/disponiveis` → lista de `{ vantagemConfigId, nivelAtual, nivelMaximo, custoProximoNivel | null, podeComprar, motivos: string[], exclusivaDe: { racas: string[], classes: string[] }, foraDoPerfil, irregular }`. Listas vazias = livre para todos.
- `FichaVantagemResponse` ganhou `custoProximoNivel` (null no nível máximo ou com fórmula inválida).
- Comprar sem saldo ou Insólitus: 422. Fora do perfil ou sem pré-requisito: 400.
