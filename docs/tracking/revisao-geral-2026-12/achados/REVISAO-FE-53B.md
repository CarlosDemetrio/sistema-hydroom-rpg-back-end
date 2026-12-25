# 3a · FE-53B (penalidade por peso) · fix/revisao-geral..51b28a9 · APROVADO

Diff dentro da ficha; contrato confere com o servidor (CargaResponse, FaixaCargaResponse, limites 100..1000 e 1..999).

## Provado (cópia própria, API do HEAD a55705f6, 360 e 390, claro e escuro)
- Mochila e Sessão: "Peso 42 de 32 kg. Agilidade −2. Alivie 10 kg para voltar ao normal."
- Ficha: total tocável; a conta mostra "Excesso de peso −2 · Total −2".
- Regras: 50%, 150% repetido e campo vazio recusados no campo, com o digitado mantido; alvo repetido recusado.
- Tirar as duas faixas, voltar ao padrão, criar faixa em Vida; parte desligada some (carga nula, sem aviso) e religada volta.
- Sem rolagem lateral, nenhum alvo abaixo de 44 px nem texto abaixo de 14 px no que medi.
- 10 arquivos de teste dos mexidos: 146 verdes.

## Na junção (não é defeito deste intervalo)
Se o voltar (FE-54) entrar, faltam VOLTAR_FECHA em faixas-carga.component.ts:52 e
ficha-atributos-tab.component.ts:15; sem isso a spec de cobertura falha. Ver o parecer do voltar.

## Não provado
Visão de jogador, erro de rede ao salvar, build, lint. Ficha de prova em rascunho.

## Sobra (do autor, confirmo)
Chaves `carga.penalidade` e `config.regras.carga.penalidade` faltam em achados/AJUDA.md.
