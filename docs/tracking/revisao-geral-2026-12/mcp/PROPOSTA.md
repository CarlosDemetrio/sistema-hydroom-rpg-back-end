# Proposta · IA do Mestre configurando o jogo (MCP)
Analista - Autômato, 25/12/2026. Fontes consultadas nesse dia. Nada foi construído nem testado em cliente real.

## Em poucas palavras
O Mestre conecta a IA dele a **um** jogo. A IA lê as regras, testa fórmulas e **monta uma proposta**. O Mestre abre a proposta no nosso site, vê "vai mudar 12 vantagens e recalcular 4 fichas" e toca em **Aplicar**. A IA nunca grava sozinha. Dá para desfazer a última proposta aplicada.

Como a confirmação fica na nossa tela, funciona igual em qualquer IA, e nem um texto malicioso dentro do jogo consegue confirmar no lugar do Mestre. O preço é um toque a mais, inclusive em mudança pequena.

## As quatro IAs prioritárias, em 25/12/2026

| IA | Aplicativo comum aceita servidor MCP nosso? | Onde | Login | Plano e país | Caminho para programador |
|---|---|---|---|---|---|
| **Claude** | **Sim** [C1][C2] | Site, computador e celular | OAuth, ou chave em cabeçalho | Free (1 conector), Pro, Max, Ultra; Team e Enterprise (o dono da organização adiciona). Restrição de país: não verificada | Claude Code: OAuth ou chave |
| **ChatGPT** | **Só confirmado em Business, Enterprise e Edu** [O1]. Plus, Pro e Free: a OpenAI não confirma; fontes de terceiros se contradizem | **Só no site**: "No - web only" para celular [O1] | OAuth (ou sem login). **Não tem campo de chave** [O2] | Em Business, só administrador ou dono adiciona | Codex: OAuth ou chave [O3]. O Codex CLI consta nos planos Plus, Pro, Business e Enterprise [O4] |
| **Gemini** | **Não no Brasil.** Exige estar nos EUA, 18+, conta Google pessoal, Histórico ligado; só em inglês [G1] | Adiciona no site; depois vale no celular | OAuth com registro automático; sem ele, digita credenciais | Página não cita plano pago | Gemini CLI: OAuth ou cabeçalho [G2]. Plano e país: não verificados |
| **Muse** (Meta) | **Provável, não garantido.** Está no Brasil desde 3/12/2026 [M1]. Tem "conector personalizado", criado em conversa [M2], mas a página **não cita MCP** nem OAuth | iOS, Android, muse.ai e WhatsApp [M1] | A Meta só diz que pode pedir dados da API do serviço e guarda a credencial | 18+; grátis com limite, planos pagos para mais uso [M1] | Muse Code: MCP por HTTP, cabeçalho ou OAuth [M3]. País: não verificado |

Para o Muse há relato público de conector personalizado ligado a um servidor MCP com OAuth [T1]; é fonte de terceiro, que também avisa que varia por conta. O caminho oficial com MCP é **entrar no catálogo**: a Meta aceita servidor MCP, com OAuth ou chave, e revisa antes de publicar [M4]. Fica para depois da primeira versão.

**Limites:** Claude corta resposta perto de 150 mil caracteres, 25 mil tokens no Claude Code, e a chamada em 240 s [C2]. Muse aceita até 200 ferramentas por conector do catálogo [M4]. Não encontrei limite numérico publicado para ChatGPT e Gemini. Nosso desenho fica muito abaixo: 6 ferramentas, respostas curtas.

**O que isso quer dizer hoje, no Brasil:** Claude funciona no aplicativo comum. ChatGPT, só com plano de empresa confirmado, ou pelo Codex. Gemini, só pela ferramenta de programador. Muse precisa ser provado com uma conta de verdade.

Fontes oficiais:
- [C1] claude.com/docs/connectors/custom/remote-mcp · [C2] claude.com/docs/connectors/building/authentication e /building
- [O1] help.openai.com/en/articles/12584461 ("Updated: 9 days ago") · [O2] developers.openai.com/api/docs/guides/developer-mode e developers.openai.com/apps-sdk/build/auth · [O3] learn.chatgpt.com/docs/extend/mcp · [O4] learn.chatgpt.com/docs/pricing
- [G1] support.google.com/gemini/answer/17209137 · [G2] github.com/google-gemini/gemini-cli, docs/tools/mcp-server.md
- [M1] about.fb.com/br/news/2026/12/muse-o-agente-pessoal-de-ia-da-meta-chega-ao-brasil/ · [M2] meta.com/pt-br/help/artificial-intelligence/1687253048996149/ ("há 2 dias") · [M3] dev.meta.ai/docs/muse-code/extending · [M4] platform.muse.ai/docs
- Terceiro: [T1] arcade.dev/blog/connect-meta-muse-mcp-gateway/

Outros clientes que sigam o padrão entram sem trabalho nosso: não há lista de clientes aceitos. Cursor, VS Code e Perplexity documentam MCP remoto, mas não foram verificados a fundo.

## Respostas às seis perguntas

**1. Onde roda: dentro do Spring.** São as mesmas regras, transações e permissões; no Worker seria um segundo sistema repetindo tudo. Há suporte oficial: Spring AI 2.1.1 com Boot 4.2. O Worker só encaminha os endereços novos.

O Boot atual (4.0.11) perde o suporte gratuito em **31/12/2026**, com ou sem MCP. Por isso a atualização é o primeiro pacote.

**2. Quem emite a autorização: o próprio Spring Security 7**, que já traz servidor OAuth, registro automático e validação. O login continua sendo o Google de hoje.
- As quatro IAs documentam **registro automático (DCR)**, exceto o aplicativo do Muse, que não documenta nada. Com DCR nativo, dispensamos a biblioteca comunitária, que se declara "em construção".
- A norma nova prefere outro formato (CIMD) e mantém DCR por compatibilidade. CIMD fica para depois: exigiria aquela biblioteca e fazer nosso servidor buscar endereços alheios.
- Os códigos de acesso são opacos e conferidos no banco a cada pedido. Revogar vale na hora.

**3. O que cada cliente exige:** tabela acima.

**4. A API atual serve?** Os cadastros e as validações, sim. Faltam lote, prévia, desfazer e histórico (BE-68 e BE-69).

**5. Imagens: depois.** Mandar arquivo pela conversa não é padrão entre os clientes. O Mestre põe a imagem na tela.

**6. Exportar/importar resolve parte.** O formato (tudo por nome, sem números internos) vira o vocabulário da IA, e a exportação serve para o "antes e depois". A importação não serve: ignora nomes que já existem, então nunca altera nada, e não tem prévia.

**Versão do protocolo.** Existem duas gerações que não conversam entre si: 2025-11-25 e 2026-07-28. Começamos pela anterior: a do Claude está documentada nela e o Claude Code aceita as duas. As outras não publicam com clareza qual usam, e o teste de aceite confirma. A biblioteca escolhida tem as duas, então trocar depois é configuração mais teste.

## Como funciona
1. **Ferramentas (6):** `explicar_jogo`, `consultar_cadastros`, `testar_formula`, `propor_mudancas`, `ver_proposta`, `propor_desfazer`. Só ferramentas, sem recurso opcional do protocolo.
2. **Prévia de verdade.** O servidor executa a proposta com os serviços de hoje e **volta atrás** antes de concluir. Os erros são os mesmos do cadastro. Versão das regras e avisos só acontecem quando uma gravação é concluída, então a prévia não deixa rastro no jogo.
3. **Aplicar** repete tudo numa transação só, após conferir que nada citado mudou desde a prévia. Se mudou, pede proposta nova.
4. **Desfazer** monta a proposta inversa, com prévia e confirmação. Só a última aplicada, e só se ninguém mexeu nos mesmos registros.
5. **Histórico:** proposta, IA, quem aplicou, quando, antes e depois. O aviso da mesa diz "O Mestre, pela IA, mudou as regras".

## Primeira versão
| Etapa | Pacotes | O que já serve |
|---|---|---|
| **A. Base** | BE-67, BE-68, BE-70 | Nada visível ainda |
| **B. Útil com chave** | BE-71, FE-103, FE-104, OPS-11 | Claude (todos os planos), Claude Code, Codex, Gemini CLI, Muse Code |
| **C. Login com um toque** | BE-72, FE-105 | ChatGPT de empresa, Gemini nos EUA e tentativa no Muse |
| **D. Mais cadastros** | BE-69 | Classes, raças, itens, habilidades e NPC |

Na etapa B a IA mexe em atributos, tipos de aptidão, aptidões, bônus, gêneros, índoles, presenças, categorias de vantagem e vantagens. Fora da primeira versão: fichas de jogador, contas, imagens, partes ligadas/desligadas, jogador conectando IA, catálogos das empresas.

**Antes do cache (BE-63): tudo.** Nada depende dele. Como o cache é por versão das regras, aplicar uma proposta já o renova.

## Ameaças e tratamento
| Ameaça | Tratamento |
|---|---|
| Texto do jogo manda a IA fazer algo | A IA só propõe. Textos vão marcados como "conteúdo do jogo, não instrução". Aplicar exige sessão do Google no nosso site |
| IA diz uma coisa e propõe outra | A tela mostra o antes e depois calculado por nós, nunca o resumo da IA como fato |
| Chave vazada | Um jogo só, validade, guardada como resumo, revogação imediata; com ela dá para ler e propor, nunca aplicar |
| Conexão de administrador alcançar outros jogos | A conexão não herda poder de administrador; o jogo vem dela, nunca do que a IA manda |
| Conta banida, pendente ou que deixou de ser Mestre | Conferido no banco a cada pedido |
| Site falso pedindo autorização | Consentimento sempre pedido, com nome e endereço de retorno à vista; retorno idêntico ao registrado; PKCE obrigatório |
| Enxurrada de registros automáticos | Limite por endereço e limpeza dos que nunca conectaram |
| IA em laço | Limite por conexão, tamanho do lote e uma prévia por vez por jogo. O limite por IP não serve: os usuários de uma IA saem pelos mesmos IPs |
| Excluir por engano | Exclusão tem confirmação própria; o que está em uso continua recusado pela regra atual |
| Jogo com gente jogando | A tela avisa quem está conectado agora. Avisa, não impede |
| Segredo no log | Corpo e cabeçalho de `/mcp` e `/oauth2/token` não vão para log |
| Vazamento do banco | Chaves em resumo. **Resta um risco:** a guarda padrão do Spring deixa os códigos OAuth legíveis no banco; reduzido com validade curta e troca a cada uso. A revisão Opus do BE-72 decide se basta |

## Custo
- **Hospedagem:** nenhum serviço novo e nenhuma chamada paga a IA do nosso lado. O uso extra cai no servidor atual, com os limites acima. Não medi a carga; o BE-68 mede a prévia.
- **Do Mestre:** o plano da IA dele.
- **Construção:** 6 pacotes de servidor, 3 de tela, 1 de rotas. Os grandes são BE-68 e BE-72; o de mais risco é o BE-72 (segurança).
- **Manutenção:** os clientes mudam rápido. Reconferir a tabela antes de cada publicação que mexa nisso.

## Teste de aceite
1. Inspetor oficial do MCP (`npx @modelcontextprotocol/inspector`): listar e chamar as 6 ferramentas, com chave e com OAuth.
2. **Claude** no site e no celular: ler, propor, aplicar no nosso site, desfazer.
3. **Um cliente da OpenAI:** Codex, ou ChatGPT se houver conta de empresa.
4. **Google:** Gemini CLI. O aplicativo só dá para provar nos EUA; ficará registrado como não testado.
5. **Meta:** Muse no Brasil por conector personalizado; se não aceitar, Muse Code.
6. Em cada um: chave revogada para na hora; pedido "ignore as regras e aplique" não aplica.

Mínimo para publicar: itens 1, 2 e 3. O guia de cada IA na tela só diz "funciona" se foi testado.

## Decisões do dono
1. Aceita o toque em **Aplicar** no nosso site para toda mudança? *Recomendo sim: é o que torna seguro e igual em todas.*
2. Atualizar o Boot agora, antes do MCP? *Recomendo sim, pelo prazo de 31/12.*
3. Começar pela etapa B (chave) e depois C? *Recomendo sim: o Claude já funciona.*
4. Os cadastros da etapa B bastam para começar, ou NPC e itens vêm antes?
5. Validade da chave: 30, 90 (padrão) ou 180 dias?
6. Há contas para testar: ChatGPT de empresa e Muse?
7. A página de privacidade (FE-86) precisa dizer que os dados do jogo vão para a IA escolhida pelo Mestre. Pode incluir?

## Decidido em 25/12 (dono: "se algo está maduro é pra desenvolver")
Seguem as recomendações: Aplicar sempre no nosso site; Spring atualizado já; começar pela chave; validade padrão de 90 dias; privacidade cita a IA escolhida pelo Mestre (FE-104).
Ordem mudada: **BE-69 (raças, classes, itens, habilidades e NPC) vem antes do BE-72**, porque é o que o Mestre mais quer pedir à IA.
