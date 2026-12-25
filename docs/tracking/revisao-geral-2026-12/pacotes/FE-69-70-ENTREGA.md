# Linguete · FE-69 e FE-70

O toque duplo **não errou o passo** com o conserto na amostra medida (10 de 10, uma rodada).
Commits `c8b7134` (FE-69) e `fc6101f` (FE-70), já lidos, aprovados e juntados.

## O que mudou
- Login: mostra "Se continuar, passe este código ao administrador: …", só com 4 a 16 letras ou números.
- Toque duplo: `depois()` também espera quando já há comando na fila.
- Altura: inteiro de 3 algarismos vira metros ao sair do campo ou no Enter, na criação/edição da aparência e na faixa da raça. Diretiva `shared/altura`.
- "1.72" antes dava 20,00 m (o campo em pt-BR ignora o ponto); agora dá 1,72 m.

## Checks
- Vermelho antes: FE-69, 4 testes; FE-70, 5 testes.
- Depois: FE-69 45/45; FE-70 118/118. tsc da aplicação 0 e build 0 nos dois.
- Jev: só o classify (MEDIUM 0,83, FE-69). **Gate não rodado** em nenhum dos dois.

## Toque duplo em "3. Aptidões", Chromium a 390, 10 toques por rodada
| Intervalo entre toques / CPU | Antes (certos) | Depois (certos) |
|---|---|---|
| 0 ms / 1x | 10 | 10 (inclui botão e endereço) |
| 0 ms / 4x | 10 | não medido |
| **2 ms / 1x** | **7** e **7** (duas rodadas) | **10** (uma rodada) |
| 4, 8, 15, 30 ms / 4x | 10 | não medido |

A linha de 0 ms "depois" foi medida com os toques em sequência; as demais, com os eventos enfileirados.

## Outras provas a 390
- Passos 2, 4, 2, 5, 4: foi a cada um; voltar: 3, 2, 1, Minhas fichas (com o conserto; igual sem ele).
- Código: `0CA61796` aparece; `ligue-0800` não; sem rolagem lateral.
- Altura na criação: 172 → 1,72 m; 1,72 → 1,72 m; 1.72 → 1,72 m; 2 → 2,00 m.

## Sem prova
- Faixa da raça e Enter no navegador (só teste automático); edição da aparência pela ficha (é o mesmo componente).
- Safari e celular de verdade; login falho vindo do servidor real com o código.

Ambiente próprio (5763, 8691, 8699, 4691, 9691) derrubado. Roteiros e prints em entregas/linguete-provas-login/.
