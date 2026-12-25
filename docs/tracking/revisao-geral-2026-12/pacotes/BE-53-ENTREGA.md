# Gávea · BE-53 · 367eb362 (fix/be-sobras-erros, sem push)

Os 5 itens feitos e testados. jev-decide: COMPLETE 0,93. jev-gate: **ESCOPO**, não PRONTO (ver "Gate").

## Contrato para a tela (`fila-sessao.service.ts`)
`POST /fichas/{id}/sessao/acoes`, em cada item de `resultados`, dois campos novos e opcionais:
- `vidaGuardada`, `essenciaGuardada` (inteiro com sinal): quanto o valor guardado mudou.
- Só vêm quando diferem de `vida` / `essencia` (penalidade temporária). Sem penalidade o JSON é o de antes.
- `vida` e `essencia` continuam sendo a mudança do número mostrado.
- Cura escondida: `vida: 0, vidaGuardada: 2`. Desfazer responde `vida: 0, vidaGuardada: -2` e volta o valor exato.
- Na tela: `semEfeito` (linhas 142 e 521) precisa contar esses campos, senão a cura segue saindo do desfazer.
- Também aparecem em dano e em desfazer quando diferem, não só na cura.
Só o servidor mudou; a tela fica para outro pacote.

## Para a revisão olhar
- `UncheckedIOException` (hoje só a leitura do arquivo enviado) passa a responder 500 "Erro interno do servidor (código X)".
- Envio: o 500 vale quando a causa de fundo é E/S que não vem do que chegou (disco, pasta). Cortado, sem boundary ou conexão caída: 400. Grande: 413, como antes.
- Violação ao gravar: subiu de aviso para erro no log, com a pilha. Código e corpo da resposta iguais.
- Disco cheio foi provado só por unidade; pasta temporária ruim, com Tomcat real.

## Testes
Vermelho antes: 44 testes, 7 falhas, uma por comportamento novo (com pontos de ligação vazios só para compilar; a primeira tentativa parou na compilação).
Depois, pela fila, H2 (nenhum banco ou servidor meu ficou de pé):
```
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0-- in Erro fora dos controllers não mostra nada de dentro
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0-- in Nenhum e-mail no log
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0-- in POST /fichas/{id}/sessao/acoes — contrato HTTP
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0-- in CT-15 - status HTTP de erros do cliente
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0-- in Upload que falha por culpa nossa
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0-- in Upload de imagem acima do limite
[INFO] Tests run: 17, Failures: 0, Errors: 0, Skipped: 0-- in Entrada inválida: código certo e texto em português
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0-- in Imagem pelo nosso endereço: contrato HTTP
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0-- in Ações da sessão — concorrência
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0-- in Aparência — concluir e gravar ao mesmo tempo
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0-- in FichaVidaService.resetarEstado — Testes de Integração
[INFO] Tests run: 25, Failures: 0, Errors: 0, Skipped: 0-- in FichaVidaService - Testes de Integração
[INFO] Tests run: 15, Failures: 0, Errors: 0, Skipped: 0-- in Penalidade temporária em volta do ajuste: desfazer, duplicar, rascunho e restaurar
[INFO] Tests run: 38, Failures: 0, Errors: 0, Skipped: 0-- in Ações da sessão — Testes de Integração
[INFO] Tests run: 21, Failures: 0, Errors: 0, Skipped: 0-- in ConfigExportImportService — Testes de Integração
[INFO] Tests run: 7, Failures: 0, Errors: 0, Skipped: 0-- in Toda gravação de configuração soma a versão das regras e avisa o jogo
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0-- in Penalidade temporária: o teto acompanha a ficha e o aviso diz o que a tela mostra
[INFO] Tests run: 26, Failures: 0, Errors: 0, Skipped: 0-- in Aparência e origem da ficha
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0-- in Falha nossa se distingue da falha de quem pede
[INFO] Tests run: 197, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Gate
```
jev-decide gate: COMPLETE conf=0.93 scope_creep=0.39 security=0.23
jev-gate: escopo=0.14 area_sensivel=0.79 nao_mudar=0.69 (contrato atual das respostas); criterios 0.90 a 0.97
DECISAO=ESCOPO REVISAO=OPUS RISCOS=area_sensivel,nao_mudar
```
Não reverti nada: o que toca o contrato são os dois campos pedidos no item 1, e não achei excesso a tirar.
Se quiser os campos só na resposta de cura, é o ajuste a pedir.

## diff --stat
```
 .../dto/response/AcoesSessaoResponse.java          |  7 ++-
 .../exception/GlobalExceptionHandler.java          | 47 +++++++++++++--
 .../service/ConfigExportImportService.java         |  3 +-
 .../service/FichaAparenciaService.java             |  2 +-
 .../fichacontrolador/service/FichaVidaService.java | 10 +++-
 .../fichacontrolador/config/LogSemEmailTest.java   |  5 +-
 .../controller/UploadAcimaDoLimiteTest.java        | 21 +++++++
 .../controller/UploadComDiscoRuimTest.java         | 55 +++++++++++++++++
 .../exception/FalhaNossaNoLogTest.java             | 70 ++++++++++++++++++++++
 .../ConfigExportImportServiceIntegrationTest.java  | 25 ++++++++
 .../FichaTetoSemPenalidadeIntegrationTest.java     | 41 +++++++++++++
 11 files changed, 276 insertions(+), 10 deletions(-)
```

## Revisão do Orquestrador (25/12, 02:33)
APROVADO 367eb362. O gate acusou contrato, mas são só os dois campos opcionais pedidos. Entra na 5ª publicação.
