# Análise: guardar no aparelho todas as configurações (2026-12-25)
Pedido do dono: "você fez um caching agressivo para todas configurações e padrões do mestre? já que normalmente isso será configurado uma vez e mexido esporadicamente para equilibrar o jogo"

## Como está (lido em a2e1742 e 4e396b01)
- Pacote de regras com versão (`/jogos/{id}/pacote-regras`), guardado em localStorage por pessoa e jogo; abre na hora e confere depois (204 se nada mudou). Toda gravação de configuração soma a versão e avisa pelo canal de eventos (SSE).
- Fora do pacote: itens, raridades, tipos de item, moedas, condições, dificuldades de NPC e possivelmente outros (confirmar todos: faixas de carga, dinheiro inicial, partes ligadas, kits de classe).
- As telas de configuração do Mestre buscam a lista no servidor a cada abertura.
- O servidor não tem cache em memória: monta o pacote do banco sempre que a versão muda para aquele aparelho.

## O que se quer
- Toda configuração do jogo abre na hora, do que está guardado, e se atualiza sozinha só quando mudou. Inclui as telas de configuração do Mestre, com edição sempre sobre dado conferido (não gravar por cima de mudança de outro Mestre).
- Segredo do Mestre (dificuldades, insólitus, tags de NPC) não entra no que vai para o jogador. Trocar de papel ou de conta descarta.
- Cota do localStorage (~5 MB): medir o tamanho real do pacote com o jogo padrão e um catálogo grande de itens; dizer se cabe ou se IndexedDB compensa.
- Decidir, com número, se cache no servidor por jogo+versão+papel vale a pena para 5 a 10 pessoas. Se não valer, não fazer.
- Conferir se TODA gravação das partes que faltam já soma a versão.
- Servidor antigo com telas novas, e o contrário, não podem quebrar.

## Saída
Pacotes BE-63 (se preciso) e FE-89 em docs/tracking/revisao-geral-2026-12/pacotes, formato da seção 6 de ~/.claude/MAESTRI.md. Serão feitos DEPOIS de BE-61/62 e FE-87/88: considerar as branches fix/be-imagens-tags e fix/fe-imagens-tags. O menor caminho que resolve. Não escrever código do sistema.

## Acréscimo do dono (14:15): cache em três camadas
"lembra que estamos no cloudflare, então podemos fazer caching do backend + do cloudflare para melhorar tudo"

Decidido: usar as três camadas (aparelho, Cloudflare, servidor). A dúvida passa a ser o que vai em cada uma, não se elas entram. Isto substitui o "se não valer, não fazer" do cache no servidor.
- **Servidor:** pacote pronto em memória por jogo + versão + papel, com limite de tamanho. A versão na chave dispensa limpeza manual.
- **Cloudflare (Worker em infra/cloudflare):** telas e fontes com nome único por versão, imagens e pacote de regras por versão. Ler o que o Worker já faz hoje antes de propor.
- **Permissão vem antes do cache:** nada de jogo privado pode sair do Cloudflare sem conferir que a pessoa participa do jogo e com qual papel. Dizer como conferir (ex.: o servidor responde só permissão + versão, e o corpo sai do cache) e quanto se ganha descontando essa conferência. Quem foi tirado do jogo perde o acesso na hora. Nunca guardar resposta com Set-Cookie, /usuarios/me, fichas nem o canal de eventos.
- Conferir na documentação atual da Cloudflare: Cache API e regras de cache no plano de hoje, limites e custo. Não pode criar gasto novo.
- Trazer a tabela: o que é guardado, onde, por quanto tempo, o que invalida, e tempo antes/depois medido ou estimado (dizer qual).
- Se o Worker mudar, pacote OPS-10 à parte, com teste das regras de permissão.

## Exigência do dono: "muito bem testado e com cache control decente e invalidacao de caching decente também"
Sem isto a versão não é liberada.

**Cache-Control:** tabela com o cabeçalho exato de CADA tipo de resposta (index.html, service worker/manifest se houver, arquivos com nome único, fontes, imagens, pacote de regras, demais leituras da API, gravações, login, usuário, fichas, eventos, erros 4xx/5xx). Padrão da API é `private, no-store` ou o que o Spring já manda, com exceção declarada uma a uma. Erro nunca é guardado. `Vary` onde couber. Conferir o que sai de verdade pelo Worker, não só no código.

**Invalidação:** por versão na chave, nunca por tempo como garantia. Listar toda gravação que muda algo guardado e provar que ela soma a versão, dentro da mesma transação; um teste de varredura deve falhar quando surgir gravação nova sem isso (molde: VersaoDasRegrasTest). Cobrir também importar, duplicar, excluir e restaurar jogo, troca de papel, saída ou bloqueio de participante, e publicação de versão nova do app (formato antigo guardado é descartado).

**Testes obrigatórios (cada um com o caso que quebra):**
1. Mestre muda; jogador com a tela aberta vê a mudança sem recarregar; com o app fechado ou sem rede, vê ao voltar.
2. Leitura que começou antes da gravação e termina depois não deixa valor velho guardado com versão nova (nas três camadas).
3. Duas gravações simultâneas geram versões diferentes; gravação desfeita não avisa nem guarda.
4. Jogador nunca recebe conteúdo do papel de Mestre, nem pessoa de fora, nem quem acabou de sair, mesmo com o conteúdo já quente no cache.
5. Troca de conta no mesmo aparelho.
6. Dois Mestres editando a mesma configuração.
7. Aviso em tempo real perdido: a próxima conferência corrige.
8. Cloudflare ou cache indisponível: o app funciona direto no servidor.
9. Cota do aparelho cheia.
10. Servidor reiniciado no meio.

Cada pacote diz quais destes cobre. Prever revisão Opus e uma rodada final do QA pelo Worker de verdade rodando localmente (wrangler/miniflare), com medição de antes e depois. Deve existir um jeito simples de desligar cada camada do lado do servidor/Cloudflare sem mudar código.

## Alerta (14:22): o pacote do jogador não é igual para todos
Com o BE-65 (vantagem secreta), cada jogador recebe só os Insólitus que a ficha DELE tem; o pacote de regras já filtra assim hoje. Guardar no servidor ou na Cloudflare só por jogo + versão + papel mostraria a um jogador o segredo revelado a outro. A chave tem de separar isso (ex.: parte comum do jogador + os secretos dele à parte, ou marca do conjunto visível). Conceder ou revogar um Insólitus também tem de invalidar o guardado daquele jogador. Entra no teste obrigatório 4.
