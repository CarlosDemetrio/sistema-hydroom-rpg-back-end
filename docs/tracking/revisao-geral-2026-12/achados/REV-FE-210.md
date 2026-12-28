AJUSTES

FE-210 · `a7582fe5` contra `f70956d4` · Revisor Aroeirinha
Só leitura de código (tela, PrimeNG instalado e servidor em `wt-be-lote`). Nada foi rodado: os passos saem do código.
Caminhos: `classes-config/` e `racas-config/` em `src/app/features/mestre/pages/config/configs/`.

## Corrigir antes de juntar

**1. ALTA · O formulário da aba Por nível passa de uma classe para a outra.**
`classes-config.component.ts:593` (`limparSubRecursos`) e `racas-config.component.ts:762` não fecham o `app-por-nivel`.
O conteúdo do `p-dialog` não é destruído ao fechar e `editMode` segue ligado; o `form` do filho (`por-nivel.component.ts:243`) fica vivo.
- Passo: Guerreiro > Adicionar > Habilidade "Muralha", nível 5 > Fechar > "Fechar e descartar" > editar Mago.
  Mago abre no formulário, com "Muralha" e "Pôr no nível 5". Um toque grava no Mago o que foi descartado no Guerreiro.
- Com "Mudar nível" de habilidade aberto, salvar no Mago muda a habilidade do Guerreiro. Com pontos, o servidor recusa.
- Sem digitar nada também: abrir "Adicionar", Fechar, abrir outra classe: vem o formulário, não a lista.
- Trocar de jogo com a janela aberta deixa o mesmo resto: a base só baixa `drawerVisible`, sem passar por `closeDrawer`.
- Celular: o passo do "voltar" (`por-nivel.component.ts:257`) continua na pilha com a janela fechada; o primeiro voltar na lista não faz nada.
- Conserto: soltar o formulário em toda abertura e quando `drawerVisible` cair (o `@if (drawerVisible() ...)` de Começa com já faz isso).
- Teste que falta: abrir A com formulário mexido, descartar, abrir B e ver a lista. O "ao reabrir, volta à aba Por nível" só confere a aba.

**2. ALTA · Limpar "Só para as raças" no X não grava, e a tela diz que gravou.**
`classes-config.component.ts:182-184` e `:673`. O X do `p-multiselect` devolve `null` (`primeng-multiselect.mjs:1684`), que vai assim no PUT.
No servidor nulo mantém o que está; só lista vazia limpa (`ClasseConfiguracaoService.java:137-140`).
- Passo: classe só para Elfo > Nome e descrição > X do campo > Salvar. Sai "Classe atualizada com sucesso"; ao reabrir, Elfo voltou.
- Conserto: mandar `racaIds ?? []`, como Habilidades já faz (`habilidades-config.component.ts:643`). Falta teste com `null`.

**3. MÉDIA · Na aba Sempre, gravar numa lista fecha o que está aberto na outra.**
`sempre/lista-de-valores.component.ts:145-151` zera o formulário sempre que `linhas()` muda, e as duas listas são recalculadas a cada `selectedClasse` novo.
- Passo: B.B.A > Ações > Mudar valor, digitar 3, não gravar; em Aptidões, tirar uma e confirmar. O campo do B.B.A fecha e o 3 some calado.
- Raça: o mesmo com atributo em "Mudar valor" e "Adicionar" em Classes permitidas (também ao trocar a imagem ou salvar a aparência).
- Com "Adicionar bônus" aberto, o formulário some mas a escolha fica guardada: Fechar acusa "Bônus" sem nada à vista.
- Conserto: fechar só quando a própria lista gravou ou o registro mudou.

**4. MÉDIA · As ligações novas da aba Por nível perdem o que foi digitado.**
`por-nivel.component.ts:207-211`: "Níveis" e "Pontos de vantagem" agora aparecem sempre, e as rotas de Configurações não têm guarda de saída.
- Passo: mudar a descrição na última aba, voltar a Por nível, tocar em "Níveis". A tela troca sem perguntar e a descrição se perde.
- Contraria o item 2 do complemento. "Editar" no detalhe já faz certo (`editarNoCadastro` > `pedirFechar`): usar o mesmo caminho.

**5. MÉDIA · Pôr pontos num nível que já tem troca os números digitados, sem dizer.**
`por-nivel.component.ts:326-327`.
- Passo: nível 5 já dá +2 de atributo. Adicionar > Pontos, nível 5, atributo 3 > "Pôr no nível 5". O campo volta a 2 sem aviso; um segundo toque grava 2.
- Abrir a edição está no pacote; perder o digitado, não. Antes o servidor recusava e o 3 ficava na tela.
- Conserto: abrir a edição com os valores digitados e a frase "O nível 5 já dá +2 de atributo".

## Menores (não travam)

**6. BAIXA · Trocar "O quê" apaga o nível digitado.** `por-nivel.component.ts:285`. Adicionar, nível 5, tocar em Vantagem: volta ao nível 1.

**7. BAIXA · "Criar nova" termina no formulário de adicionar.** `habilidades-da-classe.service.ts:136` não fecha o formulário. A habilidade criada fica
escondida atrás dele; antes a lista aparecia logo acima. Conserto: ao criar, voltar à lista.

**8. BAIXA · Detalhe aberto sobrevive à troca de jogo.** `noDetalhe` (`classes:378`, `racas:492`) só é limpo ao abrir ou fechar a janela por aqui.
Vantagem do jogo A continua aberta sobre o jogo B.

**9. BAIXA · "Mudar valor" e "Adicionar" recalculam fichas sem dizer.** `classes:799-805` e `racas:945`; o servidor recalcula (`ClasseConfiguracaoService.java:187`).
O pacote só pede o aviso ao tirar, e isso está feito. Sugestão: uma frase fixa na aba Sempre.

## Conferido, sem defeito
- Resposta atrasada e jogo trocado nas gravações: `guardaDoEnvio` cobre as novas. Toque duplo na aba Por nível: `gravando` desliga os botões.
- Mudar nível da vantagem: põe antes de tirar, e o servidor aceita a mesma vantagem em dois níveis. Falha no segundo passo relê e avisa.
- Os três PUT batem com as rotas e recusam registro de outra classe. Erro do servidor em Por nível mantém o digitado.
- Salvar o nome só tira a pendência se nada foi digitado durante o envio. Avisos de habilidade e evolução iguais aos de antes.
- Testes apagados: a tabela da entrega confere, menos "a escolha agora morre ao fechar" (não morre: defeito 1).
