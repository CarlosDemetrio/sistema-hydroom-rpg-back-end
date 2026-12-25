# Azulejo: borda de erro nos selects e campos numéricos da configuração

Ramo `fix/fe-miudos-celular`, commit **`93a8098`**, sem push, árvore limpa.

`[invalid]` em 15 campos `p-select` / `p-input-number` de formulário (tipos de item, itens, aptidões, vantagens, níveis, membros do corpo, pontos de vantagem, prospecção), depois de tocados ou de tentar salvar; e 8 no formulário de efeito de vantagem, só depois de tentar salvar. Não há `p-autocomplete` nem `p-multiselect` obrigatório nessas telas.

- Teste antes: os 9 novos falharam. Depois: `features/mestre/pages/config` 37 arquivos, 768/768; `tsc` 0; build verde. Suíte geral não rodada.
- Jev (antes da limpeza de barras `\'` que sobraram nos templates): `COMPLETE conf=0.69 scope_creep=0.39`. Pede revisão.
- Não vi as telas no navegador.
- Ficaram de fora: os formulários de "Adicionar" dentro de classe, raça e item (efeito e requisito), equipamento inicial e pontos por nível. O botão fica desabilitado até preencher, então não há tentativa de salvar nem mensagem.
