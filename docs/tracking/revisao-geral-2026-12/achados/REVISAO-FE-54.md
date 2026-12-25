# 3a · FE-54 + FE-59 (voltar do celular) · be6520f..1edba2d · AJUSTES
(substitui o parecer das 22:21, que dizia APROVADO sem olhar a junção)

O comportamento no intervalo pedido está certo. O ajuste é de junção: a branch parte de be6520f, 46
commits atrás de fix/revisao-geral (941e555), e junta com 7 conflitos.

## Ajustar
1. Trazer a branch para cima de fix/revisao-geral. Conflitos em: ficha-galeria-tab, level-up-dialog,
   ficha-detail, classes-config, itens-config, niveis-config, vantagens-config (.component.ts).
2. Telas novas sem VOLTAR_FECHA (na junção, voltar-fecha.cobertura.spec.ts falha):
   - src/app/pages/profile/profile.component.ts:34 (confirmação de sair, :36)
   - src/app/shared/layout/header.component.ts:36 (confirmação de sair, :52)
   - src/app/shared/components/aparencia/aparencia.component.ts:16 (gaveta, :23)
   - src/app/features/mestre/pages/config/configs/regras-config/regras-config.component.ts:25 (:77)
   - src/app/features/jogador/pages/ficha-detail/ficha-detail.component.ts:90 (conferir ao resolver o conflito)
3. Com o FE-53B junto, também: regras-config/faixas-carga.component.ts:52 (diálogo e confirmação) e
   ficha-atributos-tab.component.ts:15 (gaveta).
4. Depois: rodar a spec de cobertura e provar no navegador "sair da conta" (voltar com a pergunta aberta)
   e a gaveta Aparência. Não provei: essas telas não existem no intervalo revisado.

## Provado no intervalo (cópia própria; 390 claro e escuro, 360 escuro)
- Voltar fecha só o de cima: formulário, menu, ajuda, excluir, adicionar imagem, guia.
- F5 com diálogo aberto, avançar, link direto: sem voltar vazio e sem sair da tela.
- Empilhados (Diário, Novo NPC, sub-item pendente de Raças): um por vez; "Descartar" derruba os dois.
- "Sair da criação?" por voltar e por menu: segundo voltar fecha a pergunta; "Sair" sai.
- Sair da conta (sem pergunta nesta base): voltar fica no /login.
- 48 arquivos de teste (mexidos + ficha-form): 1126 verdes.

## Não provado
Android real (salto do Chrome em entrada criada sem toque), "Aplicar dano", subir de nível, inatividade, build, lint.

## Nota
Latente: estrategia-de-rota.ts, replaceState mantém a marca; navegação com replaceUrl com diálogo aberto
voltaria ao endereço antigo ao fechar. Não achei caminho (`navegarParaVantagens` nunca é emitido).
