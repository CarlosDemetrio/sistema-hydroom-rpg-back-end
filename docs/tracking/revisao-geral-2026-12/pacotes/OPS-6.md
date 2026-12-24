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
