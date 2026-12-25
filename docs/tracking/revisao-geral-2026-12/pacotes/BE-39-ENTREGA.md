# BE-39 · NPC visível mostra ao Jogador só nome e imagem (servidor)

`fix/be-npc-visivel` (wt-npc) em `98222229`, base `00f5f21e`, sem push. 3 commits.

| Commit | Item |
|---|---|
| `94912bca` | `avatarImagemId` em toda resposta de ficha; a lista busca numa consulta só |
| `e89240a1` | travado sai só com id, jogo, nome, `isNpc`, `jogadorTemAcessoStats=false` e avatar |
| `98222229` | Jogador participante baixa o AVATAR (e a miniatura) do NPC que enxerga |

## Para decidir
1. **`GET /api/v1/fichas/{id}` do NPC visível e travado passou de 403 para 200** (só nome e imagem). O pacote pede o link direto com nome e imagem (item 6) e diz que "escondido não aparece nem por id". O achado antigo dizia para manter o 403; se for para manter, a tela tira nome e imagem da lista. Escondido e jogador fora do jogo continuam 403; `/resumo`, atributos etc. continuam 403.
2. **Avisos ao vivo** não levam campo da ficha, então não vazam dado. Quem só vê o nome ainda recebe `{"tipo":"ficha","parte":"estado"}` (sem texto) quando o estado do NPC muda: revela que algo mudou. Não mexi.
3. **Sugestão:** trocar o avatar do NPC só avisa o Mestre; a lista do Jogador atualiza no próximo recarregamento.

## Verificação
- 5 testes novos (`NpcVisivelIntegrationTest`) vermelhos antes.
- Fila: 33 classes, **344 testes, 0 falhas**, incluindo `ForaDoJogoIntegrationTest` (sem rota nova). Depois, à parte, as duas outras classes que varrem o sistema (`ContaPendente`, `VersaoDasRegras`): verdes. Suíte geral é sua.
- `jev-gate`: `DECISAO=PRONTO REVISAO=OPUS RISCOS=permissao`, 4 critérios ≥ 0,94.
- `jev-decide gate`: `COMPLETE conf=0.45 scope_creep=0.44 security=0.15`, **abaixo de 0,90**. Reli o diff de produção e não achei nada fora dos itens. **Peça a revisão.**
- Junção com `fix/be-kit-inicial`: simulada sem conflito. A minha base não tem o que entrou depois na `fix/revisao-geral`.

## JSON (real)

### Travado, visto pelo Jogador (lista e por id, iguais)
```json
{"id":1,"jogoId":1,"nome":"Vilão","jogadorId":null,"racaId":null,"racaNome":null,"classeId":null,"classeNome":null,"generoId":null,"generoNome":null,"indoleId":null,"indoleNome":null,"presencaId":null,"presencaNome":null,"nivel":null,"xp":null,"renascimentos":null,"isNpc":true,"descricao":null,"status":null,"visivelGlobalmente":null,"jogadorTemAcessoStats":false,"dataCriacao":null,"dataUltimaAtualizacao":null,"avatarImagemId":1}
```

### Travado, visto pelo Mestre (por id)
```json
{"id":1,"jogoId":1,"nome":"Vilão","jogadorId":null,"racaId":1,"racaNome":"Humano","classeId":1,"classeNome":"Guerreiro","generoId":1,"generoNome":"Masculino","indoleId":1,"indoleNome":"Bom","presencaId":1,"presencaNome":"Bom","nivel":1,"xp":0,"renascimentos":0,"isNpc":true,"descricao":"Segredo","status":"RASCUNHO","visivelGlobalmente":true,"jogadorTemAcessoStats":null,"dataCriacao":"2026-12-24T22:58:13.28661","dataUltimaAtualizacao":"2026-12-24T22:58:13.366229","avatarImagemId":1}
```

### Liberado, visto pelo Jogador (lista)
```json
{"id":5,"jogoId":3,"nome":"Vilão","jogadorId":null,"racaId":13,"racaNome":"Humano","classeId":25,"classeNome":"Guerreiro","generoId":7,"generoNome":"Masculino","indoleId":7,"indoleNome":"Bom","presencaId":9,"presencaNome":"Bom","nivel":1,"xp":0,"renascimentos":0,"isNpc":true,"descricao":"Segredo","status":"RASCUNHO","visivelGlobalmente":true,"jogadorTemAcessoStats":true,"dataCriacao":"2026-12-24T22:58:13.654909","dataUltimaAtualizacao":"2026-12-24T22:58:13.684164","avatarImagemId":7}
```

### Liberado, visto pelo Mestre (por id)
```json
{"id":5,"jogoId":3,"nome":"Vilão","jogadorId":null,"racaId":13,"racaNome":"Humano","classeId":25,"classeNome":"Guerreiro","generoId":7,"generoNome":"Masculino","indoleId":7,"indoleNome":"Bom","presencaId":9,"presencaNome":"Bom","nivel":1,"xp":0,"renascimentos":0,"isNpc":true,"descricao":"Segredo","status":"RASCUNHO","visivelGlobalmente":true,"jogadorTemAcessoStats":null,"dataCriacao":"2026-12-24T22:58:13.654909","dataUltimaAtualizacao":"2026-12-24T22:58:13.684164","avatarImagemId":7}
```

- Na lista, `jogadorTemAcessoStats` é `true`/`false` para NPC. Por id, como antes, é `null`, menos no travado (`false`): use `false` para desenhar o cadeado.
- Imagem: `GET /api/v1/fichas/{id}/imagens/{avatarImagemId}/arquivo?tamanho=miniatura`. `avatarImagemId=null`: mostrar as iniciais.

## Decisões do Orquestrador (24/12, 23:05)
1. Link direto do NPC travado responde 200 só com nome e imagem: aceito, é o item 6 da ficha. A tela antiga abriria a ficha vazia: **publicar só junto com o FE-64**.
2. O aviso ao vivo sem texto de NPC travado: aceito, não aparece na tela.
3. Trocar o avatar do NPC deve avisar também quem o vê: entra nos ajustes da revisão.
