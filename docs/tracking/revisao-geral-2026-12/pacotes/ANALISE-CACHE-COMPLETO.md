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
