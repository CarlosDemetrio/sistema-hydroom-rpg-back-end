# Candelabro · 3a do Worker para o servidor novo · 8a6fd70

**Código APROVADO. NÃO PUBLICAR AGORA: o servidor novo está fora do ar.**
Às 19:24, três tentativas em 30 s: https://api.hydroon.com.br/api/v1/usuarios/me e /oauth2/authorization/google dão **502**. O nginx responde (404 em /), então o túnel está de pé e quem não responde é o que fica atrás dele. O site de hoje segue normal. Publicar agora tiraria do ar a API e o login.

## Antes de publicar (Cais)
1. API de volta: /api/v1/usuarios/me sem login tem de dar **401**.
2. /oauth2/authorization/google tem de dar 302 com redirect_uri=**https://hydroon.com.br**/login/oauth2/code/google. O Spring monta esse endereço pelo host do pedido, não por BACKEND_URL; o Worker entrega com host api.hydroon.com.br, então o porteiro precisa mandar X-Forwarded-Host: hydroon.com.br e X-Forwarded-Proto: https. Não pude conferir, por causa do 502.
3. Porteiro com client_max_body_size de pelo menos 11m. O padrão do nginx é 1 MB e a imagem vai até 10 MB. Não vi a configuração dele.

## Logo depois de publicar
4. Entrar com o Google, recarregar e enviar uma imagem de mais de 1 MB.
5. IP: dois aparelhos em redes diferentes têm de aparecer com IPs diferentes no servidor. Se vier um só, todos dividem o limite de 1500/min e 60 logins/min.
6. As regras de segurança da zona ("redes de servidor", "fora do Brasil") não podem barrar o Worker: olhar Security > Events.

Se 4, 5 ou 6 falhar: voltar a versão no painel.

## Foco pedido
| Ponto | Resultado |
|---|---|
| Cookie e redirecionamento | Passam inteiros: 302 não é seguido, dois Set-Cookie chegam. Cookie sem domínio fica em hydroon.com.br |
| IP do visitante | A documentação da Cloudflare diz que, na mesma zona, CF-Connecting-IP leva o IP do visitante. Conferir no item 5 |
| Corpo e eventos | 10 MB inteiros; o primeiro evento sai antes de a resposta acabar (servidor de mentira, em Node) |
| Servidor fora do ar | O 502 da Cloudflare passa como está. Se o fetch falhar, sai erro 1101; não repete o pedido |
| Laço | Não há: o Worker só atende hydroon.com.br, e // no caminho não troca o destino |
| Container antigo | Nenhum caminho o chama com ORIGEM_API definida. Se estiver ligado na hora, para sozinho: em 2 a 15 min, ou até 3 h depois do último uso de jogo |
| Volta atrás | Apagar ORIGEM_API e publicar volta ao container, pelo código. Voltar pelo painel não foi testado. Nos dois casos todos entram de novo, e o que foi gravado no banco novo não vai para o Neon |

## Rodei (cópia minha, nada publicado)
- node --test: 44/44. tsc: sem erros.
- Ensaio completo: **falhou na minha máquina** ao montar a imagem do container (Docker sem buildx). Sem o bloco containers: passou, com ORIGEM_API certa. A imagem não foi montada aqui.

## Sugestões (não bloqueiam)
- Em pedidoParaOServidor, gravar x-real-ip com o cf-connecting-ip do pedido: deixa o IP explícito.
- Tratar a falha do fetch com 502 e "Confira antes de repetir", como já é no container.
