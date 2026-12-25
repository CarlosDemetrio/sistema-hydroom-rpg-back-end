# Cais: onde está o tempo depois da virada (só medição; nada mudado)

## Régua do OPS-8 (wallTime no Worker), /api/public/health
| | antes (Newark+Neon) | agora, conexão reaproveitada | agora, 1º pedido de uma conexão |
|---|---|---|---|
| mediana | 351 ms (23) | 232 (GIG, 31) / 278 (GRU, 11) | 463 (GIG, 16) / 496 (GRU, 24) |
usuarios/me (antes 1.268) e jogos (antes 1.397): NÃO MEDIDOS. Não há nenhum 200 com login no servidor novo desde que o app subiu.
Estimativa (não medida): perto do health, porque o banco está ao lado.

## Onde está o tempo (total visto do Mac do dono, ~310 ms com conexão reaproveitada)
| trecho | medido |
|---|---|
| Brasil -> Cloudflare (GIG) | ~30 ms (trace); conexão nova soma DNS+TCP+TLS ~100 |
| Worker -> túnel -> servidor -> volta | ~230 ms (wallTime) |
| dentro disso: túnel <-> Cloudflare | RTT 3 a 36 ms (métricas do cloudflared) |
| porteiro | ~3 ms |
| Java (health, sem banco) | 9 ms mediana, max 24 |
| banco | 0,8 a 8 ms por consulta |
| resto: travessia Brasil <-> Europa | ~200 ms (por diferença) |
Do próprio servidor, dando a volta pela Cloudflare: 76 ms mediana (inclui conexão nova).

## Por que varia
- CONFIRMADO: conexão nova x reaproveitada: +230 a 260 ms no wallTime (~1 ida e volta a mais até a Europa). Acontece também chamando api.hydroon direto (707 x 290 ms), então não é o Worker.
  Hipótese (não provada): a borda que atende não tem conexão pronta até o túnel.
- Cidade do Worker (GIG ou GRU): NÃO é a causa (uma amostra inicial sugeriu isso; a segunda, separada, desmentiu).
- Cidade do túnel: conectado em fra17, fra12, cdg08 e rix01; RTT ~6-12 ms em Frankfurt e 16-36 nas outras. Efeito pequeno.
- CPU: não é. Load ~3 em 6 núcleos, sem steal (era 10 durante a construção).
- Banco e Java: não são.
- Picos de ~700-940 ms aparecem mesmo com reaproveitamento; causa não achada.

## Propostas (nenhuma aplicada)
1. Primeiro o dono entrar; medir me/jogos e contar pedidos por tela.
2. Menos pedidos em série na abertura das telas (código; não contei ainda).
3. Testar Argo Smart Routing (pago; conferir preço). Pode reduzir a travessia e o custo da conexão nova; ganho incerto.
4. O ganho grande é o servidor no Brasil: tira ~200 ms de todo pedido (estimativa). Custa outra máquina.
