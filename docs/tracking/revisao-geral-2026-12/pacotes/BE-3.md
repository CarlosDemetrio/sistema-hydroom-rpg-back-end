# BE-3
Leia /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/FICHA.md antes. Detalhes em /Users/carlosdemetrio/IdeaProjects/ficha-controlador/docs/tracking/revisao-geral-2026-12/achados. Worktree a criar pelo Orquestrador.

#### PACOTE N2 · Configuração alterada chega às fichas (back)
- **Objetivo:** criar, alterar ou excluir configuração não deixa ficha desatualizada nem quebrada.
- **Não mudar:** fórmulas, configuração padrão, contrato das respostas de sucesso.
- **Mudanças** (detalhe em BE.md): `AbstractConfiguracaoService` e services de configuração: BE-10 (409 com quantidade e nomes das fichas), BE-11, BE-16, BE-17, BE-18, BE-26.
- **Teste primeiro** (integração): dado jogo com ficha, quando cria um atributo, então a ficha passa a tê-lo com valor 0; dado classe usada por ficha, quando exclui, então 409 com o nome da ficha.
- **Depende de:** N3 (usa o cálculo corrigido) e D-F9 para o recálculo automático.


Também BE-12 a BE-14, BE-19, BE-21 a BE-25, BE-42 a BE-44, BE-50, BE-51, BE-53, CT-25 (back), C-01 (teste primeiro). D-F9 decidido: recalcular sozinho e informar quantas fichas mudaram.
