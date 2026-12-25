# Painéis da ficha no Grafana

Três painéis para a pasta "Ficha RPG":

- `ficha-esta-tudo-bem.json`: no ar, erros, tempo de resposta, memória, banco, última cópia.
- `ficha-mesa-ao-vivo.json`: conexões de tempo real, rotas, falhas de cálculo, envio de imagem.
- `ficha-servidor.json`: máquina (CPU, memória, disco), Java, conexões do banco, avisos e erros.

## Para importar
Criar a pasta "Ficha RPG" e, em cada arquivo, Dashboards > New > Import, escolhendo essa pasta.

## O que os painéis esperam
- Fonte Prometheus com uid `prometheus`.
- Coleta da ficha com `job="ficha"`; a porta de métricas liga com `APP_METRICAS_PORTA` no backend.
- Painel "Servidor": node-exporter com `job="node"` e `host="workers"`.
- "Última cópia de segurança": métrica `ficha_copia_ultima_timestamp_seconds`, que ainda não tem quem a produza. Até lá mostra "Ainda não medido".

O canal de tempo real (`/api/v1/eventos`) fica fora dos pedidos e tempos de resposta.
