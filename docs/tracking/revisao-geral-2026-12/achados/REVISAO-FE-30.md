# Safira · FE-30 kit inicial da raça (15f293e..a14b060)

## Veredito: APROVADO. Nada impede integrar.

## Conferido sem achado
- Classe x troca de nomes da API: único uso de produção é o componente e a contagem da classe, ambos atualizados; rota da classe segue /classes/{id}; `dono` tem padrão 'classe'.
- Raça errada: gravar e remover usam `donoId`/`dono` da própria instância; ela é recriada a cada abertura (seções fechadas) e só existe com o diálogo daquela raça.
- Resposta atrasada: a contagem passa por `guardaDoEnvio` (abertura + jogo); os pedidos do componente morrem com ele.
- Raça nova: a seção fica dentro de `@if (editMode())`; ao criar, carrega com o id e o `jogoId` devolvidos pelo servidor.
- Lista do "Adicionar": largura presa à tela e nome quebra linha. Muda também o desenho na classe, como a entrega avisa.

## Não impede (herdado da classe, lido no código, não reproduzido)
- Nas linhas já gravadas do kit (`classe-equip-inicial.component.ts`, obrigatórios e grupos), um nome longo SEM espaços não quebra e pode criar rolagem lateral em 360 px. Ajuste: `min-w-0` no contêiner e `overflow-wrap: anywhere` no nome.
- Se a contagem inicial responder depois de um "Adicionar", a legenda fica com o número antigo até reabrir (janela mínima).

## Checks
- Os specs tocados passam. ERRO MEU: a lista de specs saiu vazia (o hook do rtk quebrou o comando) e o vitest rodou a SUÍTE INTEIRA, uma vez, pela fila, num clone meu em a14b060: 179/180 arquivos, 3294/3295.
- A única falha é `calculo-ficha.casos.spec.ts` ("encontra o arquivo de casos"): o caminho do arquivo do back não existe a partir do meu clone; fora do diff.
- Não rodei build, tsc, lint nem navegador; não subi servidor nem banco. Código do autor intocado.
