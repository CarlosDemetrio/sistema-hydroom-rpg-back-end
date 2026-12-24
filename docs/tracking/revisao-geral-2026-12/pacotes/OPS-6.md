# PACOTE OPS-6 · Robô não gasta o servidor
**Medo do dono (24/12):** robô ou golpista subir o custo do container.
**Teto de hoje, pelo preço oficial (container único, 1 vCPU, 2 GiB, 4 GB):** ligado o mês inteiro, cerca de US$ 13; ligado e com o processador a 100% o mês inteiro, cerca de US$ 65; mais US$ 0,30 por milhão de pedidos acima de 10 milhões. Tela e imagens do site são de graça. Não existe segunda instância: manter assim.
**Furos em `infra/cloudflare/src/rotas.ts`:** qualquer cookie `SESSIONID=x` inventado chega ao servidor e o acorda; `/api/public/*` e o início do login também.
**Mudanças:**
1. Passe de aprovado: quando o servidor responde 2xx a uma conta aprovada, o Worker grava um cookie próprio, assinado (HMAC com segredo do Worker, 30 dias, HttpOnly, Secure, SameSite=Lax). Só quem tem passe válido acorda o servidor à vontade. O passe não dá acesso a nada: quem manda continua sendo o servidor.
2. Sem passe, servidor dormindo: só o caminho de login acorda, no máximo 20 vezes por dia no total, guardado no Durable Object; depois disso, página simples "Tente mais tarde". Com passe nunca é barrado. `/api/*` sem passe com o servidor dormindo: 401, sem acordar.
3. `/api/public/*`: se nada usa, 404 no Worker.
4. Limite por IP no Worker (rate limiting binding), antes de chegar ao Durable Object: folgado para uma mesa inteira no mesmo Wi-Fi com atualização a cada 30 s, apertado no login.
5. Junta com o OPS-5: 401 e 403 não estendem o tempo ligado.
**Na conta, com o dono (Cicerone):** aviso de cobrança por e-mail em valor baixo e a regra gratuita de limite de pedidos da zona. Nada pago.
**Teste primeiro:** cookie inventado não acorda; passe vencido ou adulterado não vale; 21ª tentativa de login sem passe não acorda; dono com passe entra mesmo com o limite estourado; mesa com 10 celulares no mesmo IP não é barrada.
**Não segura a primeira publicação;** vai logo depois.

## Parte de conta, pedida pelo dono (24/12): "bloquear todos ips de servidores, todos ips fora do brasil também"
Quem faz: Cicerone, no painel da Cloudflare já logado, só na zona hydroon.com.br. Autorizado: criar estas regras. Não autorizado: contratar nada pago, mexer em outra zona.
1. **Regra 1, fora do Brasil:** bloquear quando o país não é BR. Expressão: `(ip.src.country ne "BR")`. Vale para o site todo, inclusive telas.
2. **Regra 2, redes de servidor:** bloquear por número de rede (ASN), também as com IP no Brasil: AWS, Google Cloud, Azure, Oracle Cloud, DigitalOcean, OVH, Hetzner, Linode/Akamai Cloud, Vultr, Contabo, Alibaba, Tencent, Huawei Cloud, Scaleway, Leaseweb, M247, Datacamp e as hospedagens brasileiras conhecidas (Locaweb, HostGator, KingHost, UOL Host e afins). Conferir cada número numa fonte oficial ou no RDAP antes de incluir; nada de memória. Se o plano tiver lista ou categoria pronta de hospedagem sem custo, preferir.
3. **NÃO bloquear** as redes de saída do Relé Privado do iPhone (Cloudflare, Fastly e Akamai de borda) nem operadoras e provedores de internet. Conferir na documentação da Apple e na lista de saída dela.
4. Modo de combate a robôs gratuito: ligar só se não puser desafio nas chamadas `/api/*`, que quebraria o app. Na dúvida, deixar desligado e anotar.
5. Aviso de cobrança por e-mail em valor baixo, com o dono confirmando o valor.
6. Prova: antes da publicação, as regras aparecem ativas; depois, abrir do celular do dono no 4G e no Wi-Fi, e um acesso de fora do Brasil ou de servidor recebe o bloqueio (o próprio GitHub Actions serve). Olhar os eventos de segurança no dia seguinte para ver se barrou jogador.
Como desligar numa emergência (jogador viajando ou barrado): escrever em PUBLICAR.md, um parágrafo.
