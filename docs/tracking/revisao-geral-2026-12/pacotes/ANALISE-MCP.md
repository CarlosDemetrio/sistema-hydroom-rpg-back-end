# Análise: MCP para uma IA configurar o jogo (2026-12-25)
Pedido do dono: "quero outra coisa, quero um mcp para conectar na IA e ela configurar as coisas no lugar do mestre"

## O que se quer
O Mestre conecta a IA dele (Claude, ChatGPT ou outra que aceite MCP) ao sistema e pede em português: "crie a raça Anão das Minas com +2 Vigor e imagem", "deixe as vantagens de combate 1 ponto mais caras", "monte 6 guardas da Cidade X com tag", "importe minhas regras deste texto". A IA lê o que existe, propõe e grava.

## Exigências
- **Entrada segura.** MCP remoto com OAuth, no padrão atual da especificação; o Mestre entra com a conta Google de sempre e autoriza. Nada de senha ou chave colada, se der para evitar. Escolhe QUAL jogo e se é só leitura ou leitura e gravação. Tela "IAs conectadas" para ver, quando usou e revogar na hora. Conta pendente ou banida não conecta.
- **Mesmas regras da tela.** Passa pelos services de hoje: permissão, validação, sigla única, versão das regras, tempo real, cache. Sem caminho paralelo ao banco. Só Mestre daquele jogo; jogador fica para depois.
- **Nada de surpresa.** Mudança em lote tem prévia ("vai mudar 12 vantagens e recalcular 4 fichas") e só grava depois da confirmação; desfazer o último lote; excluir pede confirmação própria. Ficha de jogador e contas ficam fora da primeira versão, NPC dentro. Avisar se houver sessão acontecendo.
- **Histórico:** o que a IA mudou, quando, o valor de antes; no sistema aparece "Mestre, pela IA".
- **Texto do jogo não é ordem.** Descrição, anotação ou tag escrita por jogador pode tentar dar ordens à IA: marcar como dado de terceiros, e a confirmação do que grava é nossa, não da IA.
- **Limites:** por conta e por minuto, tamanho de lote, sem custo novo de hospedagem.
- **Boas ferramentas para IA:** poucas e claras em vez de uma por rota; respostas curtas; erros que dizem como corrigir; uma que explica o jogo (o que está ligado, siglas, fórmulas) e uma que testa fórmula sem gravar.
- Desligável: o administrador liga ou desliga no sistema; nasce desligado.

## Perguntas a responder
1. Onde roda: dentro do servidor Spring (há suporte oficial compatível com Boot 4?) ou no Worker chamando a API? Um só, com motivo.
2. Quem emite a autorização OAuth, já que o login de hoje é sessão com Google. Biblioteca pronta e mantida; não inventar criptografia.
3. O que cada cliente (Claude web/desktop/celular/Code, ChatGPT) exige HOJE para conectar, e em que plano pago. Consultar a documentação atual, não a memória.
4. A API atual serve ou falta gravação em lote, prévia e desfazer?
5. Imagens: a IA consegue mandar uma? Se não for simples, fica para depois.
6. Exportar/importar já existente resolve parte (rascunho em arquivo, prévia, aplicar)?

## Saída
Proposta curta em docs/tracking/revisao-geral-2026-12/mcp/PROPOSTA.md, primeira versão pequena que já seja útil, ameaças e como cada uma é tratada, custo, e pacotes BE-67+ , FE-103+ e OPS-11 (se preciso) no formato da seção 6 de ~/.claude/MAESTRI.md. Dizer o que dá para fazer antes do cache (BE-63). Não escrever código do sistema.

## Decisão do dono (14:40): genérico
"é para ser genérica e funcionar pra todas né". Seguir a especificação do MCP, sem recurso exclusivo de um cliente e sem lista fixa de clientes aceitos.
- A confirmação e a prévia não podem depender do que o cliente sabe mostrar: precisam funcionar em qualquer um.
- Prever as diferenças de OAuth entre clientes (registro automático, metadados, PKCE, endereço de retorno) e, para quem não faz OAuth, uma chave gerada na tela "IAs conectadas", por jogo, com validade, mostrada uma vez e revogável.
- Cliente que só tem ferramentas (sem recursos nem prompts do MCP) tem de conseguir tudo.
- Teste de aceite: o inspetor oficial do MCP e ao menos dois clientes de empresas diferentes. Tabela do que cada cliente conhecido aceita hoje e o plano que exige.

## Prioridade do dono (14:50)
"mas foca nas principais claude, chatgpt, gemini e muse". Continua genérico pela especificação; o desenho, a tabela e o teste de aceite cobrem estas quatro.
- Muse: entendido como a IA da Meta (Meta AI). Confirmar na documentação atual se o aplicativo dela aceita MCP de terceiros, e como.
- Para cada uma: aceita MCP remoto hoje? No site, no celular ou só em ferramenta de programador? Que login exige, que plano, em que país e com qual limite? Data e fonte oficial.
- Se alguma não aceitar pelo aplicativo comum, dizer isso claramente e qual é o caminho que existe. Não prometer.
- O passo a passo da tela "IAs conectadas" tem um guia curto para cada uma.
