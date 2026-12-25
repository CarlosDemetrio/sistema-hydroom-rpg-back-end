# Bastião · 13ca1ed0 (listas do banco) · parecer 3a

**APROVADO. Nada impede publicar.** Escopo: itens 1 a 4 do BE-47. O tratamento de erro (5 em diante) não foi olhado.

## Impede publicar
Nada.

## Na hora de publicar
1. **Sem backup (`pg_dump`) nem consulta longa aberta no banco.** Uma transação parada em `usuarios` segura a troca por 30 s. Provei: a API nova sobe assim mesmo, com ERROR no log, e a conta nova continua recebendo 500. Enquanto isso, um login na versão antiga ficou preso 29,3 s.
2. **Conferir no log** `Lista de usuarios.status alargada: [ATIVO, BANIDO] -> [ATIVO, BANIDO, PENDENTE]`. Se vier `NÃO alargada`, reiniciar a API com o banco livre refaz a tentativa.
   A linha seguinte, `conferidas: N alterada(s)`, não prova sucesso: ela sai também depois da falha.

## Provado no meu PostgreSQL 16 (perfil prod, login completo com Google falso)
| Caso | Resultado |
|---|---|
| Banco criado por 791efbe9 e versão 033ab2f2 por cima | erro reproduzido: conta nova 500, `usuarios_status_check` |
| 13ca1ed0 sobre esse banco (cópia por pg_dump) | conta nova entra PENDENTE; conta antiga segue |
| 13ca1ed0 direto sobre banco de 791efbe9 | conta nova entra PENDENTE |
| 13ca1ed0 sobre banco criado por 033ab2f2 | 0 alterações; conta nova entra |
| Versão antiga no ar durante a troca | 45 logins em cada antiga (791 e 033), todos certos, pior 0,15 s; as duas ainda criam conta depois |
| Restrições antes e depois, com o número interno | só `usuarios_status_check` mudou; o resto da diferença é tabela nova do Hibernate |
| Segunda subida | tudo idêntico |
| Duas instâncias da mesma versão lançadas juntas | uma altera, a outra não faz nada; conta nova entra nas duas |
| Ordem | listas, porta aberta, administrador da configuração |

## Ponto a ponto
- **Apertar lista:** a troca usa sempre os valores do banco mais os do código. Exceção só na corrida da sugestão 1.
- **Apagar outra restrição:** rodei o reconhecedor do commit contra 17 restrições variadas escritas pelo PostgreSQL. Faixa, composta, `<>`, `NOT IN`, `LIKE`, `upper()`, `OR` e lista numérica ficam. Todas as listas de texto do esquema real são reconhecidas.
- **Cair no meio:** retirar e recriar é um único `ALTER TABLE`; a coluna nunca fica sem restrição. Provado com a espera estourada: a lista antiga permanece.
- **SQL montado:** tabela, coluna e restrição vêm do banco já com aspas; valores têm aspas dobradas. Nada vem de usuário.
- **Envers, herança, coleções, outro schema:** o projeto não usa Envers (só sobraram propriedades), nem herança por tabela, coleções ou outro schema. Nome com schema e com maiúsculas funcionou na consulta.
- **Perfil de teste:** H2 sai logo no começo, sem mexer em nada.
- **Falha:** não derruba a subida e não passa calada: ERROR com coluna, valores e causa.

## Sugestões, para depois
1. **Duas versões diferentes subindo juntas.** `ListasDoBancoMigration.java:78-83` lê a lista antes de travar a tabela. Simulei em SQL: uma acrescenta C, a outra D, e C se perde. Com a mesma versão não acontece, e a próxima subida do código com C corrige. Solução: `pg_advisory_xact_lock` antes da leitura.
2. Espera de 30 s (`:117`) é longa, porque prende também a versão antiga. Melhor 3 a 5 s com algumas tentativas.
3. Contar as falhas na linha final, por exemplo "1 alterada, 1 falhou".

## Limites
- O jar de 13ca1ed0 é montagem minha, de cópia minha. Os de 791efbe9 e 033ab2f2 são cópias de jars prontos (`wt-partida` e `pub-velho.jar`), porque a fila de builds estava longa. Conferi o conjunto de classes e os arquivos de configuração, não o conteúdo de cada classe; as listas que eles criam são as esperadas.
- Voltar para 791efbe9 depois disso não serve: aquele código não conhece PENDENTE. Voltar para 033ab2f2 funciona.
- Suíte geral não rodada por mim.

## Testes do commit
Na fila única no momento desta escrita; o resultado entra aqui embaixo.
