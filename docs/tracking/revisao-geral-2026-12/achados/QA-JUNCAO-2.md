# QA - Vigia · 3b da junção (tela 0453a4e, 8091 qa-be33)
390 px, claro e escuro, Jogador e Mestre. Prints em docs/tracking/revisao-geral-2026-12/achados/prints/3b/vg-3b-*.png.

| # | Critério | Resultado |
|---|---|---|
| 1 | Cores e contraste | PASSOU com 2 sobras (abaixo) |
| 2 | Criação de personagem | PASSOU no fluxo; 1 defeito no voltar do celular |
| 3 | Diário, voltar com texto | PASSOU |
| 4 | Instalar no celular | PASSOU (simulado) |
| 5 | Quem saiu e Mestre/Jogador de fora | PASSOU (API) |
| 6 | Configuração do Mestre segue salvando | PASSOU |

## O que falhou
**Média · 2.** No passo 4 (Vantagens), com "Detalhes" aberto, o voltar do celular fecha o diálogo E volta para o passo 3. Esperado: só fechar o diálogo. Repetiu 2 vezes. vg-3b-detalhes-antes.png / -depois-do-voltar.png
**Baixa · 1.** Título "Sucesso" do aviso verde no claro: 2,9:1 (mínimo 4,5). Escuro passa. vg-3b-toast-sucesso.png
**Baixa · 1.** Campo com erro: a borda não muda, só aparece o texto embaixo; e o vermelho do texto na criação dá 4,0:1 no claro (#dc2626 sobre o fundo verde claro). vg-3b-campo-erro.png

## Sobras já conhecidas ou a confirmar
- Depois de Concluir, o voltar reabre o passo 5 como "Editar personagem" (já estava no FE-27).
- Na Revisão, "Mais" desce para uma segunda linha. No portal a largura útil é 373 (barra de rolagem); confirmar em 390 real.

## O que foi visto em cada um
1. Sem azul (só as cores de categoria e raridade, que são dado) e sem texto apagado em 19 telas de configuração, listas, diálogos, 9 telas de Jogador e 10 de Mestre.
2. Passos 1 a 5 até virar ficha ativa; vantagens por categoria, com descrição; "O Mestre concede" (13) sem botão de comprar; Próximo sempre visível; voltar pelo botão e pelo celular (sem diálogo aberto) mantém os pontos; menu de passos; "Sair da criação?" pelo voltar e pelo menu lateral.
3. Voltar do celular e Cancelar com texto perguntam; "Continuar escrevendo" mantém título e texto; "Descartar" fecha.
4. Aparece em Minhas fichas e Jogos, não na ficha nem na criação; iPhone mostra o passo a passo; "Agora não" e recusar a janela do Android escondem, também depois de recarregar; o menu guarda "Instalar no celular".
5. Banido, removido, pendente e quem nunca entrou: 403 em listas, itens e sub-recursos da configuração. Aprovado lê e não grava (403). Mestre de outro jogo: 403 em ler e gravar. Ids de outro jogo (aptidão, bônus, classe, raça): recusados.
6. Editar e salvar em 18 telas = 200 com aviso de sucesso; habilidade e gênero criados (201), gênero excluído (204). Habilidades: só criei.

Não testado: celular de verdade (voltar por gesto, instalação real), queda de rede na criação, tela "Sobre". Não cobrei tempo real, três temas, partes, FE-57 nem os ajustes de Vantagens em obra.

## Dados
Criei os jogos 15 "VIGIA 3B" e 16 "VIGIA 3B ADM" e apaguei os dois. Não toquei em qa-periscopio-*. Portal de volta: jogador2, jogo 12, tema claro, navegador no padrão.


## PASSAGEM para quem seguir
- Próxima: junção do tempo real com acesso perdido; esperar o aviso de que está na 4211.
- Abertos: as 3 falhas acima (com quem corrige); do R36 (entregas/vigia-1954.md), ação recusada aplicada depois sem aviso e abas que culpam a conexão; R34, R35, R48.
- Scripts: /private/tmp/claude-501/s/379627317830/scratchpad (h.sh para o portal, be.py para API, setup.py cria jogo e ficha, au.js mede contraste e azul).
- Cuidado no portal: recarregar a página antes de usar o voltar faz sair do app; navegar por dentro.
