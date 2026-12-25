# 3a · FE-54 + FE-59 (voltar do celular) · be6520f..1edba2d · APROVADO

Sem ajuste obrigatório. Diff no escopo; fora das linhas de import só app.config, Diário e menu.

## Provado em cópia própria (Chromium, API do HEAD a55705f6, 390 claro e escuro, 360 escuro)
- Voltar fecha só o de cima: formulário, menu, gaveta de ajuda, excluir, adicionar imagem, guia.
- F5 com diálogo aberto: a marca some, o voltar seguinte vai à tela anterior, sem voltar vazio.
- Avançar depois de fechar: fica na mesma tela. Link direto com diálogo: fecha e fica.
- Dois empilhados (Diário, Novo NPC, sub-item pendente de Raças): um por vez; "Descartar" derruba os dois.
- "Sair da criação?" (voltar e menu): o segundo voltar fecha a pergunta e fica; "Sair" confirmado sai.
- Guia que navega de dentro do diálogo: um voltar volta à tela de antes.
- Sair da conta: voltar permanece no /login.
- Testes das 40 specs irmãs dos arquivos mexidos + ficha-form: 48 arquivos, 1126 verdes.

## Não provado
- Android real. O history.back() do teste não reproduz o salto do Chrome em entradas criadas sem toque.
- "Aplicar dano" e subir de nível (a ficha da prova era rascunho). Saída por inatividade. Build e lint.

## Notas (não bloqueiam)
- Latente: estrategia-de-rota.ts, replaceState mantém a marca. Se algum dia uma navegação com replaceUrl
  rodar com diálogo aberto, ao fechar o `go(-n)` volta ao endereço antigo. Hoje não achei caminho:
  o único candidato (`navegarParaVantagens` do level-up) é declarado e nunca emitido.
