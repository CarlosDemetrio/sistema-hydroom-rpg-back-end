# Porteiro: os 8 endereços da IA (preparado, NÃO aplicado)

Só depois do servidor com a IA (BE-71) no ar. Tudo no servidor, em `~/ficha-tunnel`.

## Trecho (`trecho-ia.conf`), entra antes de `location / { return 404; }`

```nginx
  # Endereços da IA (MCP e OAuth): só o endereço exato
  location = /mcp { proxy_buffering off; proxy_read_timeout 3600s; proxy_pass $api; }
  location = /oauth2/authorize { proxy_pass $api; }
  location = /oauth2/token { proxy_pass $api; }
  location = /oauth2/register { proxy_pass $api; }
  location = /oauth2/revoke { proxy_pass $api; }
  location = /.well-known/oauth-authorization-server { proxy_pass $api; }
  location = /.well-known/oauth-protected-resource { proxy_pass $api; }
  location = /.well-known/oauth-protected-resource/mcp { proxy_pass $api; }
```

## Aplicar

```sh
cd ~/ficha-tunnel
cp -p porteiro.conf porteiro.conf.antes-ia
awk 'FNR==NR{t=t $0 "\n"; next} /location \/ \{ return 404; \}/{printf "%s", t} {print}' trecho-ia.conf porteiro.conf.antes-ia > porteiro.novo
cat porteiro.novo > porteiro.conf    # `cat >` mantém o arquivo montado no container; `mv` e editores quebram a montagem
docker exec ficha-porteiro nginx -t && docker exec ficha-porteiro nginx -s reload
```
Se o `nginx -t` falhar, não recarregar (o que está no ar continua) e voltar o arquivo.

## Conferir

```sh
curl -i -X POST https://api.hydroon.com.br/mcp     # 401 com WWW-Authenticate (antes: 404)
curl -s -o /dev/null -w '%{http_code}\n' https://api.hydroon.com.br/mcpx   # 404
curl -s -o /dev/null -w '%{http_code}\n' https://hydroon.com.br/api/public/health   # 200
```

## Voltar

```sh
cd ~/ficha-tunnel && cat porteiro.conf.antes-ia > porteiro.conf && docker exec ficha-porteiro nginx -t && docker exec ficha-porteiro nginx -s reload
```
