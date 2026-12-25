# PACOTE OPS-12 · A ficha no Grafana que já existe
Dono (25/12): "tem grafana no coolify. vc pode aidiconar ela e por na existente mesmo do projeto da workers, só criar paineis próprios para ele"
Autorizado: ligar a ficha ao Grafana existente e criar painéis PRÓPRIOS. Continua valendo: "só não vamos derrubar nada de lá".

## Fase 1: olhar (sem mudar nada)
O que há no Coolify: Grafana, de onde ele tira dados (Prometheus, Loki, outro), como as fontes e os painéis são carregados, em que rede está, se já mede containers e o Postgres, memória livre. Dizer o jeito de incluir a ficha SEM reiniciar nada dos outros: arquivo de alvo lido a quente ou recarga do Prometheus, e não recriar o container. Se só der reiniciando algo do outro projeto, PARAR e trazer a pergunta com o tempo fora do ar.

## Fase 2: servidor da ficha (pacote BE-79, com um builder, não com o Cais)
Hoje em produção só `health` está exposto. Métricas numa porta de gestão separada, só na rede interna do Docker, nunca pelo Worker, pelo túnel nem por domínio público. Teste: `/actuator/prometheus` pelo endereço público dá 401 ou 404. Entra na próxima publicação.
Métricas: as padrão (pedidos por rota modelo, tempo, erros, JVM, pool do banco) e poucas nossas: mesas com gente conectada, conexões de tempo real, falhas de cálculo, envio de imagem, contas esperando aprovação. Rótulos sem nome, e-mail, id de pessoa, de jogo ou de ficha.

## Fase 3: painéis, em pasta própria "Ficha RPG"
1. **Está tudo bem?** no ar ou não, erros, tempo de resposta (metade e 95% dos pedidos), memória, banco, idade da última cópia de segurança.
2. **Mesa ao vivo:** gente conectada, tempo real, rotas mais lentas durante a sessão.
3. **Servidor:** container, JVM, conexões do banco, disco.
Painéis como arquivo versionado em `infra/grafana/` (sem endereço interno nem senha), para refazer se perder. Títulos em português. Não tocar em painel, alerta, pasta, usuário ou fonte dos outros.
Alertas: só propor (fora do ar por 3 minutos, cópia atrasada, disco acima de 85%) e perguntar por onde avisar.

## Limites
Senha e login do Grafana quem digita é o dono, no terminal ou no navegador. Nada de abrir porta. Nada de prune, apagar ou atualizar imagem. Guardar cópia do arquivo de configuração antes de mexer e dizer como desfazer.
