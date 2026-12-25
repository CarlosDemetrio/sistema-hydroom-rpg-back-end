# BE-59 · pronto (publica junto com o FE-79)

Branch fix/be-papeis (wt-be-papel), sobre a42e458e. Sem push. HEAD 3cdcb614.

- 627da058 test: testes dos papéis e retrato da conta de hoje (vermelho: 9/9 no código antigo)
- b3fe6631 item 1: 3 colunas nulas com FK em regras_jogo
- 874a5d6e item 2: PapeisDeAtributo (um só lugar) na ficha, no resumo e na carga
- 1a2204c9 item 3: API, pacote de regras, recálculo e evento
- 3cdcb614 item 4: exclusão 409, duplicação, exportar/importar

18 arquivos, +657 / -64.

## Contrato para o FE-79
- `GET /api/v1/jogos/{id}/regras` ganha `atributoVidaId`, `atributoEssenciaId`, `atributoCargaId`
  (número; null só se não há escolha nem a sigla VIG/SAB/FOR).
- `GET /api/v1/jogos/{id}/pacote-regras` traz os mesmos três campos na raiz.
- `PUT .../regras` aceita os três, todos opcionais; ausente ou null não muda.
  **Mande só o que o Mestre trocou**: id enviado fica fixado, mesmo sendo o da sigla (renomear a sigla
  deixa de afetar, e o atributo não pode mais ser excluído). Não há "voltar a sem escolha".
- `X-Fichas-Recalculadas` vem só quando o atributo efetivo (ou outra regra de conta) muda.
- Id de outro jogo, excluído ou inexistente: 422 "Escolha um atributo que exista neste jogo."
- Excluir atributo escolhido: 409, a mensagem cita "atributo de vida/essência/carga (Regras do jogo)".
- Evento `regras`: formato igual (só versão nova).
- Arquivo exportado: `regras.atributoVida`, `atributoEssencia`, `atributoCarga` (abreviação ou null).

## A conta, para a tela repetir
- **Essência = (atributo de vida + atributo de essência) / 2.** Trocar a vida também muda a essência.
  Os dois podem ser o mesmo atributo. A ajuda `config.regras.atributoVida` deve dizer isso.
- Carga: fórmula de ímpeto do atributo de carga. Atributo sem fórmula = sem limite.
- Nomes e siglas na origem dos números seguem o atributo escolhido.

**casos-calculo.json não muda.**

## Checks
- `um-teste.sh ./mvnw -B test` nas classes relacionadas, no commit final: 291 testes, 0 falhas, BUILD SUCCESS.
- Sem escolha: ficha com vantagem, item, condição e excesso de peso bate com o retrato tirado do código antigo.
- jev-gate: DECISAO=PRONTO REVISAO=SONNET RISCOS=nenhum (critérios 0,95 a 0,97).
- jev-decide gate (antes da última rodada): COMPLETE conf=0.77, abaixo de 0,90; revisei o diff.
- Rodou mais de uma vez, ao contrário do pedido: correções no teste novo (preparo e autenticação)
  e um construtor de 3 argumentos que um teste existente usa.
- Sem PostgreSQL nem servidor: as colunas novas só foram exercitadas em H2.
