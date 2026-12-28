# PACOTE FE-211 · Criar e editar personagem sem botão morto
Origem: `achados/ONDE-EDITA.md`, pacote 4. Leia lá as linhas T2, C6 (só a parte da criação), C9, C10, I1 e C8.
Branch `feat/fe-criar-editar`, a partir de `fix/fe-juncao-13`. Só a pasta `features/**/ficha-form/` e os specs dela.
1. T2: na edição, sem o passo Equipamentos, "Voltar e escolher" e "Editar equipamentos" abrem a Mochila da ficha; se a escolha do kit só existe na criação, o aviso não aparece na edição.
2. C6: vantagem dada pela raça diz "Da raça Humano", não "Dado pelo Mestre".
3. C9: rótulo fixo "Equipar"; o estado vai no apoio.
4. C10: na edição, "Salvar" em todos os passos; voltar ou sair com algo mudado pergunta; "Sair e continuar depois" só em rascunho. "Próximo" na edição não grava calado.
5. I1: "Índole Bom · Presença Bom".
6. C8: só o texto "Você pode tirar itens na Mochila depois de finalizar." junto do aviso de peso.
Não mudar: troca de raça e classe (C15 espera o dono), pesos, regras, criação em si, passo de habilidades.
Teste primeiro: um por item acima. Verificação: specs de ficha-form pela fila, tipos, 390 e 1440 px, claro e escuro.
