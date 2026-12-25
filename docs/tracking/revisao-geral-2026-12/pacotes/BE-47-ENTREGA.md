# Soldador · BE-47 · ENTREGA PARCIAL: listas do banco prontas

**Commit `13ca1ed0`**, branch `fix/be-listas-banco`, sobre d6742333. Pode publicar só ele; o tratamento de erro vem em commits separados.

**O que muda:** conta nova volta a entrar, como PENDENTE. A correção acontece sozinha na subida, sem passo manual.
Classe nova `config/ListasDoBancoMigration.java`. O `ConstraintMigrationRunner` não serve de lugar e ficou como estava: ele roda com a porta já aberta e sem ordem certa em relação ao administrador da configuração.

## Provas no PostgreSQL 16 (jar de 791efbe9, depois o novo por cima, login pelo OAuth2 com Google falso)
| Caso | Resultado |
|---|---|
| Banco vazio e banco com conta antiga | conta nova entra PENDENTE; conta antiga segue |
| Banco copiado por pg_dump e restaurado (a restrição fica escrita de outra forma) | corrige igual |
| Versão com desvantagens | DESVANTAGEM grava pela API (201) |
| Segunda subida | restrições idênticas, inclusive o número interno |
| Restrições que não são lista, e uma extra em `usuarios` | intactas |
| Ordem no log | listas, porta aberta, administrador da configuração |

Na prova das desvantagens usei uma cópia de `fix/be-desvantagens` sem a linha que apaga a restrição de `tipo_vantagem`, para só a rotina nova responder. As outras duas restrições que sumiram lá são retiradas por aquela branch, não por esta.

## Testes
32 verdes numa execução (15 novos, vermelhos antes): `ListasDoBancoMigrationTest` 14, `ListasDoBancoIntegrationTest` 1, `AdminSeedRunnerTest` 7, `ContaPendenteIntegrationTest` 10. Um deles só roda com `LISTAS_PG_URL`; na suíte geral aparece como pulado. Suíte geral não rodada.
Jev: COMPLETE conf=0.97 scope_creep=0.28 security=0.92 

## Depois de publicar, conferir no log
`Lista de usuarios.status alargada: [ATIVO, BANIDO] -> [ATIVO, BANIDO, PENDENTE]`. Se aparecer `NÃO alargada`, a API sobe mas a conta nova continua recusada: a causa está na mesma linha. Espera no máximo 30 s se a versão antiga estiver usando a tabela.

## Aviso
Um login de teste meu foi parar em outra instância local, na porta 8591, que não é minha. Ela recusou o login; depois disso passei a conferir a porta antes.
