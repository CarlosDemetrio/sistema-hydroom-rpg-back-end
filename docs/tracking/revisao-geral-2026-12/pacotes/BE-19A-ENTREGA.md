Trovão · BE-19A condições temporárias · PRONTO (branch fix/be-condicoes, sem push)

## Commits (base 0555bfc5)
d09dc4a3 configurar (item 1 + uso/excluídos) · 0dd22b0d exportar/importar/duplicar (2) · 4cee28fc aplicar, lote, rodada, parte CONDICOES (3-5) ·
30ac499d descanso (6) · c4e934e4 estado de combate (7) · a6230645 padrão (8) · cff90123 contrato HTTP · d369ae50 varreduras ·
82d875e0 ativas sem carregar fichas · 28fc0bd0 correção na importação · cc59e31e ValidationMessages
49 arquivos, +2583 -23. FichaCalculationService não foi tocado. Não abri dúvida: nada contradisse o pacote.

## Checks
- Bateria final pedida (+ Configuracao*, RegrasJogo*, Recadastro*, ReferenciaExcluida*, RecalculoAoMudar*): 300 testes, 0 falhas, 2 pulados, BUILD SUCCESS.
- PostgreSQL 16 próprio, banco criado pelo qa-p5.jar e reaberto com o jar novo: 0 erros no log; padrão cria 8 e depois 0;
  12 aplicações juntas = 10 acúmulos; mesmo acaoId 16x juntas = 1 avanço; 7 toques diferentes juntos sem perda; 80 pedidos misturados, todos 200;
  vigor 15: vida 16 → 11 com veneno → 16 após 3 rodadas. Container, backend (8096) e login falso (8097) derrubados.
  Essa prova rodou antes dos três últimos commits (junção da consulta, importação, mensagens), cobertos pela bateria em H2.
- jev-gate: DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao. jev-decide gate: COMPLETE 0,95, scope_creep 0,57, security 0,38
  (rodado antes do último commit, só mensagens). classify inicial: ESCALATE 0,49; não recrutei Opus, isso é seu.

## Decisões minhas que vale conferir
1. Ficha morta/abandonada/rascunho: aplicar E retirar dão 422. Efeito: condição presa em ficha morta impede excluir a configuração.
2. CONDICOES desligada: cadastro e "padrão" continuam (como habilidades); o que é de ficha dá 422; descanso não apaga o guardado.
3. Atributo/bônus/aptidão usado em condição não se exclui (409). Jogo novo já referencia Vigor, Esquiva, Reflexo, B.B.A etc.
4. Na ficha, efeitos e danoPorRodada já vêm multiplicados pelos acúmulos.
5. Lote 1–50; avançar rodada 1–100. Efeito em parte desligada só é recusado quando é novo.
6. Criei PUT /api/v1/configuracoes/condicoes/reordenar (padrão das outras configurações).
7. Testes antigos ajustados: ListasDoBanco (conta embutidos), ForaDoJogo, ConfiguracaoSoDoJogo, VersaoDasRegras.
Não conferi o front: a chave CONDICOES passa a vir em GET /regras; publicar com o FE-36.

## Contrato JSON para a tela

GET /api/v1/fichas/{id}/estado-combate → campos novos:
```json
{
 "condicoes": [
  {"id":38,"condicaoId":1,"nome":"Envenenado","cor":"#2E7D32","descricao":"O veneno corrói o vigor a cada rodada.",
   "duracaoTipo":"RODADAS","rodadasRestantes":3,"acumulos":1,"efeitos":[{"alvoNome":"Vigor","valor":-5}],
   "danoPorRodada":1,"podeRemover":true},
  {"id":40,"condicaoId":6,"nome":"Sangrando","cor":"#C62828","descricao":"Perde vida a cada rodada até estancar.",
   "duracaoTipo":"ATE_RETIRAR","rodadasRestantes":null,"acumulos":1,"efeitos":[],"danoPorRodada":2,"podeRemover":true}
 ],
 "aplicaveis": [{"condicaoId":1,"nome":"Envenenado"},{"condicaoId":2,"nome":"Caído"}]
}
```
duracaoTipo: RODADAS | ATE_DESCANSAR | ATE_RETIRAR. descricao, rodadasRestantes, danoPorRodada podem ser null. Parte desligada: as duas listas vazias.
aplicaveis: Mestre = todas; dono = as liberadas; ficha fora de jogo ou quem só vê o NPC = vazia.

Ficha (Mestre; dono nas liberadas):
- GET /api/v1/fichas/{id}/condicoes → [condicao como acima]
- POST mesma rota {"condicaoId":1,"duracaoTipo":"RODADAS","rodadas":3} (só condicaoId é obrigatório) → 200 condicao
- DELETE /api/v1/fichas/{id}/condicoes/{condicoes[].id} → 204
- 403 "Só o Mestre aplica esta condição." / "Só o Mestre retira esta condição."; 422 "Só dá para aplicar condição em personagem em jogo."

Jogo (só Mestre), base /api/v1/jogos/{jogoId}:
- GET /condicoes/ativas → [{"fichaId":1,"condicoes":[...]}] (só quem tem, em jogo)
- POST /condicoes/aplicar {"fichaIds":[1,2],"condicaoId":1,"duracaoTipo":null,"rodadas":null} → [{"fichaId":1,"motivo":null}]
- POST /condicoes/avancar-rodada {"acaoId":"8-a-24-letras","fichaIds":[1,2]} → [{"fichaId":1,"sairam":["Envenenado"],"avisos":["Envenenado: 1 de dano"]}]
  Toque repetido: listas vazias. Gerar um acaoId por toque e reusar no reenvio.
- POST /configuracoes/condicoes/padrao → [configurações criadas]

Cadastro: GET /api/v1/configuracoes/condicoes?jogoId= · GET/PUT/DELETE /{id} · POST
```json
{"jogoId":1,"nome":"Caído","descricao":"…","cor":"#8D6E63","duracaoTipo":"ATE_RETIRAR","duracaoRodadas":null,
 "acumula":false,"jogadorPodeAplicar":true,"danoPorRodada":null,"ordemExibicao":2,
 "efeitos":[{"alvo":"BONUS","alvoConfigId":7,"valor":-2}]}
```
alvo: ATRIBUTO | APTIDAO | BONUS | VIDA | ESSENCIA | AMEACA. Resposta traz também id, dataCriacao, dataUltimaAtualizacao (efeitos sem alvoNome).
PUT: campo ausente fica como está; "efeitos" troca a lista inteira; danoPorRodada 0 limpa; descricao "" apaga.
Eventos ao vivo: ficha/estado ao aplicar, retirar e avançar; "regras" nas mudanças de cadastro.
