# Alidade · revisão do FE-65 (d30a844..3bd99cf) · voltar em menus e listas

**NÃO APROVADO: um ajuste impede publicar.** O resto do voltar está certo e melhor que na base.

## Impede publicar

**1 · alta · criação e edição de ficha: escolher um passo no menu "Passo 1 de 5" não troca de passo.**
Onde: `ficha-wizard.component.ts:930` (command do menu) e `:1604-1617` (`registrarPasso`), junto com
`shared/voltar-fecha/estrategia-de-rota.ts:16` e `voltar-fecha.service.ts` (`acertar`).

Passos (390 px): Minhas fichas > ficha em rascunho > editar, passo 1, nada por gravar > "Passo 1 de 5" > tocar "3. Aptidões".

| | base d30a844 | 3bd99cf |
|---|---|---|
| menu: 2, 4, 2, 5, 4 a partir do passo 1 | vai para cada um | **fica no passo 1 nas cinco vezes** |
| no passo 3, menu > 2 | (do 5 para o 2) certo | certo, mas dá dois `go(-1)` e só acerta por coincidência |

Causa, pelo rastro do histórico: o PrimeNG chama o command antes de fechar o menu. A entrada do menu
ainda é a atual, então `location.go(passo 2)` e `location.go(passo 3)` gravam **por cima dela**, os dois
na mesma entrada e com a marca. O menu fecha, o serviço vê a marca sobrando, dá `go(-1)`, e o
assistente recebe "voltou ao passo 1".

Com mudança por gravar funciona: a gravação demora e o menu devolve a entrada antes. "Próximo" também
funciona. O teste unitário chama o `command` direto, sem menu aberto, e por isso não pega.

Ajuste: só mexer nos passos depois que a entrada do menu foi devolvida. Sugestão (não testei): o
serviço expõe uma espera de "histórico assentado" e o command do menu chama `irPara` depois dela.
Um `setTimeout` simples não serve: o `go(-1)` levou de 50 a 300 ms para chegar.
Teste pedido: menu aberto de verdade, com o histórico real, escolher passo para a frente (pulando um)
e para trás; conferir passo, endereço e que o voltar recua um passo por vez.

É o único menu ou lista que achei mexendo no histórico direto. Os outros `replaceUrl` (abas da ficha
e do jogo, painel, aguardando) não partem de menu nem de lista.

## Pode vir depois

**2 · baixa · foco perdido.** Voltar com o menu de ações aberto deixa o foco no `body`; com Esc ele
volta ao botão. `VoltarFechaLista.fechar()` usa `hide()`, que não devolve foco. Na lista de escolha
(Raça) o foco fica no campo, certo.

**3 · baixa · `forward()` sem nada à frente.** `repor` sobrevive à troca de tela. Reproduzi: voltar fecha
um menu, navegação sem toque nem tecla, diálogo aberto só por `click()`. O diálogo fica sem entrada e o
voltar sai da tela. Pelo código, `devolvendo` fica ligado à espera de um `popstate` que não vem e engole
o voltar seguinte. Só alcança quem dispara clique sem toque (talvez o VoiceOver; não medi).
Ajuste: zerar `repor` em navegação que não seja popstate e ouvir também `click` confiável.

**4 · baixa · dois voltares colados (~0 ms) no Diário.** Os dois diálogos seguem abertos, mas sem entrada;
o terceiro voltar sai e perde o texto. Só com disparo por programa: a 20, 40, 120 e 250 ms está certo.
Na base, o segundo já saía da tela em 0 e 20 ms.

**5 · `VOLTAR_FECHA` esquecido falha calado na tela.** Quem segura é só `voltar-fecha.cobertura.spec.ts`,
e a esteira não roda teste: vale enquanto alguém rodar a suíte antes de publicar. O teste não conhece
datepicker, contextmenu, tieredmenu, splitbutton, treeselect, cascadeselect nem confirmPopup (nenhum
em uso hoje), e olha por arquivo: com dois componentes no mesmo arquivo, basta um importar.

## O que passou (Chromium a 390, voltar do próprio navegador por `chrome.tabs.goBack`)

| Caso | Resultado |
|---|---|
| Diário, 2 e 3 voltares a 40, 120 e 250 ms | uma camada por vez, texto mantido, sem laço |
| Menu, 2 voltares rápidos | o 1º fecha, o 2º sai da tela |
| Lista no diálogo, 2 e 3 voltares a 60 ms | lista, diálogo, tela |
| F5 com menu aberto; F5 com editor e pergunta | marca limpa; o voltar seguinte sai, sem voltar vazio |
| Avançar do navegador depois de fechar o menu | nada reabre; o voltar seguinte sai |
| Menu > Perfil; menu > Aparência | sem voltar vazio; a gaveta fecha no voltar |
| Navegação por código com menu aberto | fecha o menu, histórico certo |
| Trocar de jogo pelo seletor | vai ao painel; o voltar retorna à tela anterior |
| Sair da conta pelo menu | fica no login; voltar duas vezes não reabre tela |
| Criação: menu e lista de Raça | o voltar fecha só ele; o seguinte recua o passo ou sai |
| Criação: menu > Perfil com texto escrito | pergunta; o voltar fecha só a pergunta (na base saía da tela) |
| Teclado: Enter abre, Esc fecha | certo, foco no botão |

`forward()` não caiu em outro site nem em página velha em nenhum caso: só é pedido logo depois de um
voltar que consumiu uma entrada nossa, exceto no item 3, em que não há nada à frente.

Testes: `shared/voltar-fecha` 18/18. Fora o item 1, o diff está dentro da ficha.

## Não provado
- **Safari do iPhone:** o WebKit local não abriu pelo Playwright. No código não vi nada exclusivo do
  Chrome, mas isso não é prova. Também não consultei a documentação da Apple.
- **Aplicativo instalado:** não testei instalado. O código não depende da barra do navegador.
- Leitor de tela de verdade e gesto em celular de verdade.
- Suíte completa, lint e build: não rodei.
- Falha A (peso na Sessão): o commit não mexe nela e eu não a conferi.

Meu banco, servidores e portas (8395, 8396, 4395, 4396) derrubados. Nada editado na cópia do autor.

## Decisões do Orquestrador (25/12, 00:25)
- Entram já: 1 (impede publicar), 2 e 3. O 4 fica como está: só acontece por programa.
- 5: acrescentar ao teste de cobertura os componentes que faltam; por arquivo basta.
