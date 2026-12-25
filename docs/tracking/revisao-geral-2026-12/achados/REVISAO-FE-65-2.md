# Alidade · reconferência do voltar (3bd99cf..11fbc49)

**APROVADO. Nada impede publicar.** O menu de passos voltou a funcionar.

## Item 1, no Chromium a 390, com o voltar do próprio navegador
| Caso | Resultado |
|---|---|
| Sem mudança: 2, 4, 2, 5, 4 a partir do 1 | vai para cada um |
| Com mudança: 3, 1, 2, 4, 2, 5, 4 | vai para cada um e grava (nos passos 3 e 1 de volta também; no 4 não havia o que mudar) |
| Voltar depois disso | 3, 2, 1, Minhas fichas, nos dois casos |
| Processador 4x mais lento, 1 para 3, cinco vezes | certo nas cinco |

## Rodar o comando depois do histórico criou outro problema?
| Procurei | Resultado |
|---|---|
| Comando que nunca roda | Não achei. Sair, Perfil, Aparência, Primeiros passos, Editar, Excluir, Descer e Enter no teclado rodam |
| Roda duas vezes | Um toque roda uma vez. Toque duplo roda duas, **igual à base** (Sair, Descer) |
| Tocar rápido em outro item | Rodam os dois, na ordem, com o mesmo passo final da base (4 e 2; 2 e 5) |
| Tela trocada no meio | O comando ainda roda: Aparência abriu sobre o Perfil. O voltar fecha a gaveta e depois recua certo |
| Tocar em Editar e voltar na hora | Sai da tela, sem diálogo solto |
| Menu que navega (Perfil, Editar ficha) | O voltar retorna à tela certa |
| Menu que abre diálogo (Editar, Excluir) | O 1º voltar fecha só o diálogo, o 2º sai |
| Sair; trocar de jogo | Fica no login ao voltar; troca e volta certo |

Nenhum comando de menu de hoje depende do toque na hora (copiar, abrir arquivo ou janela).

## Pode vir depois
**Baixa, nova: toque duplo no passo pode deixar o endereço errado.** Dois toques colados em "3. Aptidões": a tela vai
ao passo 3, mas o endereço fica `passo=1` (6 de 10 vezes; com 60 ms entre os toques não vi; na base, 0 de 5). O voltar seguinte ainda
recuou certo (2, 1). Pelo código, um F5 ali reabriria no passo 1; não testei.
Causa: o 2º toque cai entre a chegada do `popstate` e a navegação que o roteador agenda para ele. `depois()` vê o
histórico limpo e roda na hora, e o roteador regrava o endereço antigo por cima.
Ajuste de uma linha (não testei): em `depois()`, também esperar quando `aFazer` não estiver vazio.

O toque duplo rodar o comando duas vezes já existia; em Descer, move e desfaz. Fica como sugestão.

## Itens 2, 3 e 5
- **2, foco:** certo no menu do usuário e em Ações de Força; volta ao botão. No balão de ajuda só há o teste do autor.
- **3, `forward()`:** o código zera `repor` ao trocar de tela. Diálogo aberto só por clique do código continua sem
  entrada e o voltar sai da tela; o seguinte funciona. O clique confiável de um leitor de tela eu não consegui produzir.
- **5, cobertura:** a lista proíbe os componentes sem diretiva. Li, não rodei. Segue por arquivo e só vale para quem rodar a suíte.

## Limites
- **Testes automáticos não rodados por mim:** estavam na fila única da máquina quando fechei o parecer.
  Os 333/333 são os da entrega.
- Safari do iPhone, aplicativo instalado, leitor de tela e celular de verdade continuam sem prova.

Banco, servidores e portas meus derrubados; a cópia do autor está intacta.
