# 3a · site instalável e versão nova (FE-48 + FE-52), fix/fe-instalar 72fb26c: AJUSTES (2)

Testado numa cópia minha, a 390 px, API simulada. A worktree não foi editada.

## 1. BLOQUEIA · formulário digitado é apagado pela recarga
`core/services/versao-nova.service.ts`, `gravarERecarregar`: só a criação e a fila da Sessão se apresentam. No navegador: "Novo jogo" com o nome digitado + troca de tela com pedaço faltando = recarrega e o texto some. Vale o mesmo para os demais formulários (diálogos de configuração, anotações, perfil). A entrega cita como sugestão; o pedido é: havendo algo por gravar, mostrar o aviso em vez de recarregar.
Atenção: o "Tentar novamente" refaz a mesma checagem; quem não grava sozinho precisa de uma saída ("Recarregar e perder o que digitei").

## 2. BLOQUEIA · sem sinal, a recarga derruba o app
`versao-nova.service.ts`, `aoFalhar`. Sem rede, o erro de pedaço é o mesmo. No navegador: offline + tocar numa tela ainda não carregada = `chrome-error://chromewebdata/`, o app inteiro some (não há service worker). Antes ficava na tela. É o jogador com sinal ruim.
Sugestão: só recarregar depois de confirmar o servidor (um fetch do index.html sem cache; `navigator.onLine` sozinho não basta); senão, o aviso.

## Menor, não bloqueia
- Sem teste: tirar `ocupado()`/`comprando()` de `gravarAntesDaRecarga` mantém `ficha-wizard.versao.spec` verde.
- Fila "recusada": o aviso manda conferir a conexão e "Tentar novamente" nunca passa.
- Já era da casca: trocar de tela com gravação em andamento manda um segundo PUT igual (`podeSair` não olha `ocupado()`).
- Ficha ainda não criada: quem pergunta é o guard, antes da recarga; "passo 1 incompleto com nome cria o rascunho" não acontece por esse caminho no navegador.

## Conferido
- Pedaço sempre barrado: uma recarga, aviso, sem laço.
- Sessão caída com ponto por gravar: 1 PUT e /login. Gravação em andamento: termina antes, depois o aviso.
- Dois "Voltar": as telas com voltar próprio dentro dos layouts têm a diretiva; 404 e sem acesso ficam fora deles (conferido no código, não instalado).
- FE-48, ajustes 2, 3 e 4: código lido, specs verdes.
- 9 specs do ramo numa execução: 133/133. Sabotagens: sem o handler de navegação e sem a fila, os testes caem.
- Não rodei lint, tsc nem build; sem aparelho. Fila da Sessão pendente conferida por código e spec, não no navegador.
