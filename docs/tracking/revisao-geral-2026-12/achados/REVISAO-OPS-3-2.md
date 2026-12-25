# 3a · OPS-3 servidor, reconferência (Alicate)

`fix/be-imagens-r2` fb91df99. Mesmas sondas do primeiro parecer, em cópia minha.

## APROVADO

| Item | Antes | Agora |
|---|---|---|
| 1 Apagar só depois do commit | transação desfeita apagava o arquivo | desfeita: registro ativo, 0 pedidos de apagar |
| 2 Conexão presa | 1 ao abrir e durante todo o envio ao aparelho | 0 nos dois momentos |
| 3 Endereço malformado | sistema não subia | sobe nos 3 casos; envio dá 503; o log não repete o digitado |
| 4 Erro do SDK | id da chave e assinatura iam para a tela | 502 com texto nosso; log só com `HTTP 403` ou o tipo do erro |
| 5 Ficha excluída | 500 | 404, igual à lista |
| a Envio desfeito | arquivo órfão; título de 300 dava 409 | apaga o que subiu, inclusive se a miniatura falhar; título dá 400 antes de subir |
| b Fluxo em erro qualquer | ficava aberto | fecha; responde 502 |

**Apagar que falha no balde:** responde 204, o registro sai, tenta o original e a miniatura mesmo com o primeiro falhando, e nenhuma conexão fica presa. O arquivo sobra no balde e fica só o log, como combinado.

**Tabela nova:** no PostgreSQL 18, com `ficha_imagens` já existente (colunas obrigatórias e os dois índices antigos, montados por mim), o sistema subiu e criou `imagens_da_ficha` com a chave primária e os 2 índices próprios. Envio, leitura e exclusão funcionaram; a antiga ficou com 0 linhas. Nenhum código, script ou infra usa a tabela antiga.

O acesso continua igual ao da lista em todas as situações, no H2 e no PostgreSQL.

## Sugestões, sem bloquear
- `FichaImagemService.java`, `guardarAteConfirmar`: a limpeza é registrada **depois** de `guardar`. Se o R2 grava mas a resposta se perde (tempo esgotado), o arquivo fica órfão (provado: 502 e nenhum pedido de apagar). Inverter as duas linhas resolve; apagar o que não existe não faz mal.
- `R2_ENDPOINT` com `HTTPS://` em maiúsculas conta como inválido e desliga o envio (lido no código). O log avisa.

Envio e exclusão seguem segurando uma conexão durante a rede, como aceito no primeiro parecer.

## Testes
- H2: 70 testes do projeto, 0 falhas (as 6 classes do primeiro parecer e da entrega, mais `ImagensTransacaoTest`), e 11 sondas.
- PostgreSQL 18 descartável: 8 sondas. Container já removido.
- Não rodei a suíte geral. Nada foi testado contra o R2 de verdade: falta enviar, abrir e apagar uma imagem depois de configurar.

Para publicar continuam valendo `SPRING_PROFILES_ACTIVE=prod` e as quatro `R2_*` chegando ao container.

Logs: `/private/tmp/claude-501/s/097339375182/scratchpad/ops3-h2.log` e `/private/tmp/claude-501/s/097339375182/scratchpad/ops3-pg.log`.
