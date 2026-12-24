# OPS-6, parte de conta · zona hydroon.com.br (Ops - Cicerone, 24/12)
Nada pago. Só esta zona. Regras lidas no painel como **Active**. Valem quando a zona ficar Active (NS ainda d/e.sec.dns.br). Nenhum acesso de teste feito.

## Regras personalizadas (2/5), ação Block
1. `bloquear fora do Brasil`
   `(ip.src.country ne "BR")`
2. `bloquear redes de servidor`
   `(ip.src.asnum in {16509 14618 396982 8075 31898 14061 16276 24940 213230 63949 20473 51167 45102 37963 132203 45090 136907 55990 12876 60781 28753 9009 60068 212238 27715 28299 46606 53055 53107 47583})`
   AWS 16509 14618 · Google Cloud 396982 · Microsoft 8075 · Oracle 31898 · DigitalOcean 14061 · OVH 16276 · Hetzner 24940 213230 · Linode 63949 · Vultr 20473 · Contabo 51167 · Alibaba 45102 37963 · Tencent 132203 45090 · Huawei 136907 55990 · Scaleway 12876 · Leaseweb 60781 28753 · M247 9009 · Datacamp 60068 212238 · Locaweb/LWSA 27715 28299 · Unified Layer (HostGator) 46606 · DimeNOC 53055 · EVEO 53107 · Hostinger 47583
   Números conferidos no RIPEstat (titular e anúncio); os brasileiros também no RDAP do registro.br.

## Limite de pedidos (1/1, gratuita)
`limite de pedidos na API e login`: mais de **200 pedidos em 10 s por IP** → bloqueia por 10 s.
`(starts_with(http.request.uri.path, "/api/")) or (starts_with(http.request.uri.path, "/oauth2/"))`
Não cobre `/login/oauth2/`. O número é folga estimada para uma mesa no mesmo Wi-Fi; não foi medido.

## Não bloqueado, de propósito
- Relé Privado do iPhone: 13335, 36183, 54113 (amostra da lista de saída da Apple, IPs do Brasil).
- Operadoras e provedores. AS10429 é Telefônica, ficou de fora.
- UOL (7162, 15201): pode ter usuário comum, ficou de fora. KingHost: número não encontrado, não incluído.
- Login do Google e banco não precisam de exceção: a volta do Google é o navegador do jogador; a conexão com o Neon sai do container.

## Modo de combate a robôs
Desligado (conferido). Deixado assim para não pôr desafio em `/api/*`.

## Falta
- Aviso de cobrança por e-mail: o dono escolhe o valor.
- Prova depois de publicar: celular no 4G e no Wi-Fi; um acesso de servidor (GitHub Actions) recebe bloqueio; olhar Security > Events no dia seguinte.
- Esteira: publica pela API da Cloudflare, não pelo site. Um passo que faça curl em hydroon.com.br a partir da Actions será bloqueado.

## Parágrafo para o PUBLICAR.md
**Jogador barrado (viagem, VPN):** Cloudflare → hydroon.com.br → Security → Security rules. Em Security → Events veja qual regra barrou. No menu `…` da regra, escolha Disable; para voltar, Enable. `bloquear fora do Brasil` barra quem está viajando; `bloquear redes de servidor` barra quem usa VPN hospedada nessas redes.
