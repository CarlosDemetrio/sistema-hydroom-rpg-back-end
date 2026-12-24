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

## Servidor: JVM ou nativa

No *Run workflow*, o campo **imagem** escolhe. O padrão é `jvm`. A `nativa` não é compilada nem testada na publicação: sobe a que já passou na fumaça, identificada pelo sha256 do arquivo.

1. GitHub → Actions → **Testar imagem nativa** → Run workflow (só compila e guarda o artefato `api-nativa`, por **7 dias**). Anote o número da execução, que aparece no endereço dela.
2. Na máquina, no mesmo commit:

       gh run download <execução> --name api-nativa --dir <pasta>
       shasum -a 256 <pasta>/api-nativa.tar.gz
       docker load < <pasta>/api-nativa.tar.gz
       FUMACA_MEMORIA=512m python3 scripts/qa/fumaca-imagem.py

   O roteiro precisa de um PostgreSQL descartável em `127.0.0.1:5432` (usuário e banco `ficha`, senha `descartavel`), do `psql`, de `PGPASSWORD` e `GITHUB_STEP_SUMMARY`, e da pasta `log/`. Ele exige também a imagem `api:jvm`, para comparar schema e respostas. O limite de `FUMACA_MEMORIA` vale só para a nativa. Só siga se passar **inteira**.
3. **Publicar na Cloudflare** → imagem = `nativa`, `nativa_execucao` = o número, `nativa_sha256` = o hash do passo 2.

Passados os 7 dias o artefato some: compile e teste de novo. A publicação também recusa a imagem se `src/`, `pom.xml` ou `Dockerfile.native` mudaram desde a compilação.

| | JVM | Nativa |
|---|---|---|
| tamanho do container | 1 vCPU, 2048 MiB, 4 GB | 1 vCPU, 512 MiB, 2 GB |
| partida com banco pronto (na Actions) | 11,0 s | 1,1 s |
| memória depois da fumaça | 375 MiB | 133 MiB |
| 85 h ligado no mês (uso previsto) | US$ 6,60 | US$ 5,44 |
| 160 h | US$ 8,70 | US$ 6,46 |
| 730 h (sempre ligado) | US$ 19,73 | US$ 9,51 |

Conta, já com os US$ 5 do plano; sem impostos:

- memória: (GiB × horas − 25) × US$ 0,009;
- disco: (GB × horas − 200) × US$ 0,000252;
- CPU: (vCPU-horas − 6,25) × US$ 0,072, a mesma nos dois (10 vCPU-h em 85 h; suposição, não medida);
- parcela negativa vale zero.

**O que a fumaça não prova na nativa:** conexões com TLS para fora (Neon, Google, Cloudinary). Na primeira publicação com `nativa`, os passos 2, 4 e 7 abaixo provam as três; se algum falhar, volte para a JVM.

### Voltar para a JVM

1. GitHub → Actions → **Publicar na Cloudflare** → Run workflow, com **imagem** = `jvm` e os mesmos commits (os dois campos da nativa ficam vazios).
2. Abrir o site: o primeiro pedido derruba o servidor nativo e liga o da JVM, já com 2 GiB (a JVM leva mais de 10 s para ligar).
3. Entrar de novo, se o site pedir, e conferir um jogo e uma ficha.

O banco é o mesmo, não há o que migrar. Que a sessão aberta numa imagem continue valendo na outra não foi testado.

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
