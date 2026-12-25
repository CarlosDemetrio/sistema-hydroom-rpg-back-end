# Lentidão: análise e proposta (18:48). Nada mudado, nada publicado.

## Hipótese CONFIRMADA
Container: Newark (EUA). Neon: São Paulo. Cada ida ao banco atravessa o continente.
Durable Object: cidade não observada; pela documentação, hint 'sam' não cria na América do Sul, nasce no leste da América do Norte.

## Medido (logs do Worker, última hora, só pedidos > 50 ms; wallTime mediano / quantidade / máximo)
- /api/public/health (sem banco): 351 ms / 23 / 2,0 s (suas medidas de fora: 170 a 200 ms)
- /oauth2/authorization/google: 656 ms / 20 / **67,2 s** (o máximo é o 1º pedido logo depois de publicar: partida a frio, 1 amostra só)
- /api/v1/jogos: 1.397 ms / 14 / 1,5 s
- /api/v1/usuarios/me: 1.268 ms / 12 / 1,8 s
- /login/oauth2/code/google: 1.665 ms / 4 / 2,3 s
- /api/v1/admin/usuarios: 1.191 ms / 2
- Container: memória ~527 MiB de 2 GiB; CPU mediana 0,06%, P99 66% (partida). Não é CPU nem memória.
- Neon (documentação): dorme após 5 min, no grátis não dá para desligar; acorda em "algumas centenas de ms". https://neon.com/docs/introduction/scale-to-zero

## Estimativas (não medidas)
- Ida e volta Newark-São Paulo ~120 ms. Então jogos e usuarios/me fariam ~8 a 10 idas ao banco por pedido.
- NÃO contei consultas por tela no código; ficha e configurações nem apareceram nos logs.

## Opções
**A (recomendo): banco para a Virgínia (Neon aws-us-east-1), junto do servidor.**
- jogos/me: ~1,3 s -> ~0,25 a 0,35 s (estimativa). Custo: zero (grátis, até 100 projetos).
- Neon não troca região de projeto: criar projeto novo (https://neon.com/docs/introduction/regions). Dono digita SPRING_DATASOURCE_URL, DB_USERNAME, DB_PASSWORD e BACKUP_DATABASE_URL (este já precisa ser refeito). Sem publicação; o servidor reinicia no próximo pedido após o segredo.
- Dados: quase vazio; copiar ou começar de novo (aí a conta do dono precisa virar ADMIN outra vez). Projeto antigo fica: voltar = regravar os segredos.
- Riscos: dados nos EUA; a Cloudflare não garante a cidade do container (hoje Newark).
**B: trazer o container para o Brasil.**
- Só com scheduling_policy "default" + constraints.regions ["SAM"]; a política atual (durable_object) não aceita região. https://developers.cloudflare.com/containers/concepts/placement/
- O Durable Object continua no leste dos EUA: cada pedido vai e volta duas vezes (~0,3 s), banco perto. jogos ~0,3 s (estimativa).
- Exige mudar o código do Worker e publicar; SAM pode custar mais de tráfego de saída (a documentação não diz a faixa). https://developers.cloudflare.com/containers/platform/pricing/
**C: recriar o objeto para nascer perto: não serve.** 'sam' não cria Durable Object lá. https://developers.cloudflare.com/durable-objects/reference/data-location/
**Depois, em qualquer caso:** reduzir idas ao banco por pedido (código).

## Depois da virada (24/12, 20:18, 12 pedidos por endereço, medidos de fora, conexão nova a cada um)
- `/usuarios/me` sem cookie: 127 ms, **respondido pelo Worker, não passa pelo servidor**; não serve de medida.
- `/usuarios/me` com cookie inválido (servidor e sessão no banco): 318 a 849 ms, meio 577 ms.
- Entrada com o Google: 736 a 1.178 ms, meio 864 ms (antes 656 ms, medido dentro do Worker: não é a mesma régua).
- Falta: `/usuarios/me` e `/jogos` com login, para comparar com 1.268 e 1.397 ms; e achar a causa da variação.
