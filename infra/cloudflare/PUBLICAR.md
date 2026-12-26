# Como publicar hoje

Tudo na mão; nada publica por push.

| Mudou | Como publicar |
|---|---|
| Telas ou Worker | GitHub > Actions > **Publicar na Cloudflare**, com `incluir_container` desmarcado |
| Back (`main`) | Coolify > projeto `ficha` > `ficha-api` > **Deploy** (constrói a ponta da `main`) |

Mudou os dois: primeiro o back, depois as telas.

**Voltar a API para o container da Cloudflare** (banco Neon; o que foi gravado no servidor não vai junto): apagar `ORIGEM_API` do `wrangler.jsonc` e rodar a esteira com `incluir_container` marcado.

O que vem abaixo é o roteiro da primeira publicação, de antes da mudança de servidor.

## Cópia na borda (pacote de regras e imagens de raça e item)

O servidor é sempre consultado antes: a Cloudflare só entrega a cópia quando ele responde que a pessoa pode vê-la. A resposta traz `x-veio-de: copia` ou `servidor`.

Para desligar uma camada, no Coolify, variável da `ficha-api` (sem mudar código):

| Variável | Desligada |
|---|---|
| `CACHE_CLOUDFLARE` | `false`: o Worker para de guardar e de usar |
| `CACHE_SERVIDOR_MB` | `0`: o servidor monta a cada pedido |
| `CACHE_APARELHO` | `false`: o aparelho não guarda |

Depois de restaurar o banco, reiniciar o servidor.

### Restaurar cópia do banco: a IA volta desligada ou não reabre

A cópia traz de volta chaves de IA revogadas depois dela, e traz também o interruptor como estava. **Antes de reabrir o site**, com a `ficha-api` parada e a cópia já restaurada, desligar no banco:

```sql
update configuracao_ia set ligada = false;
```

(Se a tabela não existir, a cópia é de antes da IA e não há o que desligar.) Só religar depois de as chaves revogadas terem sido revogadas de novo: ligar a IA devolve o acesso a todas as que a cópia trouxe.

## Endereços da IA (`/mcp` e OAuth)

**Ordem:** 1) servidor com a IA (BE-71); 2) porteiro; 3) telas e Worker.

- **Porteiro (no servidor):** hoje ele responde 404 a tudo que não seja `/api/` ou login. Precisa de um `location =` para cada endereço: `/mcp` (sem buffer e com espera longa), `/oauth2/authorize`, `/oauth2/token`, `/oauth2/register`, `/oauth2/revoke`, `/.well-known/oauth-authorization-server`, `/.well-known/oauth-protected-resource` e `/.well-known/oauth-protected-resource/mcp`.
- **Painel da Cloudflare (o dono mexe):** as IAs chegam de servidores, em geral fora do Brasil. As regras "bloquear redes de servidor" e "bloquear fora do Brasil" e a proteção contra robôs precisam de exceção **só para esses endereços**.
- **Conferir depois:** `curl -i -X POST https://hydroon.com.br/mcp` responde 401 com `WWW-Authenticate`, não HTML.

# Primeira publicação, direto em hydroon.com.br

Não há endereço provisório: o que se provaria nele é conferido logo depois de publicar. Publique num horário em que ninguém vá jogar.

## Antes (tudo marcado)

- [ ] Domínio `hydroon.com.br` **Active** na Cloudflare.
- [ ] DNSSEC antigo fora: `dig DS hydroon.com.br` não responde nada (ou só o que a própria Cloudflare criou).
- [ ] Registros antigos anotados. Vistos em 24/12: `A 199.36.158.100` (Firebase), `TXT hosting-site=hydroon-rpg-2bedc`, `TXT google-site-verification=…` (manter este).
- [ ] O registro `A` antigo apagado na Cloudflare, **na hora de publicar** (o site sai do ar até a publicação terminar).
- [ ] Segredos do Worker e do GitHub gravados (ver README).
- [ ] No Google, a URI `https://hydroon.com.br/login/oauth2/code/google`.
- [ ] Buckets `ficha-imagens` e `ficha-copias` existem.

## Publicar

GitHub → Actions → **Publicar na Cloudflare** → Run workflow. Anote os dois commits do resumo da execução.

## Conferir, nesta ordem

| # | O que fazer | Passa se |
|---|---|---|
| 1 | Abrir `https://hydroon.com.br` | certificado válido e tela de entrada (o certificado pode levar de minutos a 24 h) |
| 1b | `curl -sI` num `main-*.js` do site | `max-age=31536000, immutable` |
| 2 | Entrar com o Google, no computador e no celular | entra e volta para `hydroon.com.br` |
| 3 | Recarregar a página em `/jogos` | a tela volta, sem erro |
| 4 | Criar um jogo e uma ficha; mudar um valor | grava e continua depois de recarregar |
| 4b | Numa ficha em Sessão, mexer na vida; esperar 1 h sem tocar e mexer de novo | responde na hora (o servidor fica 3 h depois do último uso de jogo) |
| 5 | Sem ter usado a Sessão há 3 h, parar tudo por 20 minutos e abrir no celular | responde em menos de 60 s |
| 6 | No painel da Cloudflare e do Neon, 1 h sem uso | container e banco parados (3 h depois, se houve uso de Sessão) |
| 7 | Imagem: enviar e abrir na ficha; abrir o mesmo link sem login | aparece logado; sem login dá erro (**depois da OPS-3**) |
| 8 | Tempo real: dois aparelhos por mais de 15 min | a mudança aparece no outro (**depois do canal de tempo real**, BE-9) |
| 9 | Rodar a esteira **Cópia do banco** | o arquivo aparece em `ficha-copias/neon/` |
| 10 | Restaurar essa cópia num banco vazio do Neon (ver README) | contagem de jogos, fichas e usuários igual |

O administrador vale já no primeiro login; as demais contas aguardam a aprovação dele (ver README).

## Página aberta na versão anterior

O front **não recarrega sozinho** quando um pedaço da versão antiga some: a troca de tela não acontece. Depois de publicar, quem estava com o site aberto precisa recarregar a página.

## Depois da publicação (ainda não provado)

Que o `SIGTERM` espera a gravação em andamento dentro dos 8 s e que o toque guardado no celular chega depois da volta uma única vez (pacote OPS-5).

## Voltar atrás

**Uma versão com defeito:** rode a esteira de novo escolhendo a tag ou o commit anterior (do back em *Use workflow from*, do front em `front_ref`). Colunas novas continuam no banco.

**Voltar o endereço para o Firebase** (só devolve a tela antiga: o back antigo foi desligado):

1. Cloudflare → Workers & Pages → `ficha` → Settings → Domains & Routes → remover `hydroon.com.br`.
2. DNS → criar `A hydroon.com.br 199.36.158.100`, **só DNS** (nuvem cinza).
3. Conferir o site.

Não desligue o Firebase Hosting nem apague o `TXT hosting-site` antes de os itens 1 a 6 passarem.

## Jogador barrado (viagem ou VPN)
Cloudflare > hydroon.com.br > Security > Security rules. Em Security > Events veja qual regra barrou. No menu da regra, Disable; para voltar, Enable. "bloquear fora do Brasil" barra quem viaja; "bloquear redes de servidor" barra quem usa VPN nessas redes. Lista completa em docs/tracking/revisao-geral-2026-12/local/OPS-6-REGRAS.md (só na máquina do dono).
