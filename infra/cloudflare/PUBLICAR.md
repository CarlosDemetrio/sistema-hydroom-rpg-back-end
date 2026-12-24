# Primeira publicação, direto em hydroon.com.br

Não há endereço provisório: o que se provaria nele é conferido logo depois de publicar. Publique num horário em que ninguém vá jogar.

## Antes (tudo marcado)

- [ ] Domínio `hydroon.com.br` **Active** na Cloudflare.
- [ ] DNSSEC antigo fora: `dig DS hydroon.com.br` não responde nada (ou só o que a própria Cloudflare criou).
- [ ] Registros antigos anotados. Vistos em 24/12: `A 199.36.158.100` (Firebase), `TXT hosting-site=hydroon-rpg-2bedc`, `TXT google-site-verification=…` (manter este).
- [ ] O registro `A` antigo apagado na Cloudflare, **na hora de publicar** (o site sai do ar até a publicação terminar).
- [ ] Segredos do Worker e do GitHub gravados (ver README).
- [ ] `PASSE_SEGREDO` gravado pelo dono (ver "Robô não gasta o servidor").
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

## Robô não gasta o servidor

O dono cadastra o segredo, uma vez, nesta pasta (o valor vai direto do gerador para a Cloudflare, sem aparecer na tela):

```bash
openssl rand -base64 48 | npx wrangler secret put PASSE_SEGREDO
```

**Com o segredo:**

- Quem o servidor atende como conta aprovada ganha um passe de 30 dias no aparelho, renovado com o uso. Sair apaga o passe. O passe não dá acesso a nada.
- Com o servidor ligado, nada muda para ninguém.
- Com o servidor desligado, quem tem passe o acorda sempre. Sem passe, só a entrada acorda (a leitura de saúde `/api/public/health` que a tela de entrada faz, ou a ida ao Google), no máximo 20 vezes por dia somando todo mundo e 6 de um mesmo IP (uma entrada demorada pode contar 2). Só conta quem encontra o servidor desligado: dez celulares no mesmo Wi-Fi gastam 1 ou 2. Depois disso a resposta é 429, sem ligar, até o dia seguinte; um aparelho com passe que abra o site acorda o servidor, e enquanto ele estiver ligado todos entram.
- Aparelho sem passe com o servidor desligado pode ver a tela de entrada, mesmo com a sessão ainda válida: basta entrar de novo.
- O Worker e o front da FE-53 saem na mesma publicação: com o front antigo, abrir a tela de entrada lê a saúde sozinha e cada abertura sem passe com o servidor desligado gasta uma das 20.
- **O limite é de vezes que acorda, não de tempo ligado.** Com o servidor ligado, um robô com cookie inventado passa e cada pedido recomeça a contagem de inatividade: dá para mantê-lo ligado sem parar. Risco aceito; o teto é o mês inteiro ligado, cerca de US$ 13.

**Sem o segredo** o site funciona como antes: não há passe nem limite de acordar, e qualquer cookie de sessão acorda o servidor. O registro do Worker avisa "PASSE_SEGREDO não cadastrado".

**Trocar o segredo** invalida todos os passes (use se um aparelho ou conta bloqueada ficar acordando o servidor; conta bloqueada não entra, mas o passe que já tinha vale até vencer).

**Limite por IP** (vale com ou sem segredo): 600 pedidos e 60 entradas por minuto. Acima disso, "Muitos pedidos" por um minuto. A contagem é aproximada, por região da Cloudflare. Os valores estão em `wrangler.jsonc`.

Conferir depois de publicar: entrar, abrir um jogo e ver no navegador o cookie `__Host-passe`; sair e ver que ele sumiu; numa janela anônima, `/api/public/outra` responde 404 e `/api/public/health` responde 200 (liga o servidor).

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
