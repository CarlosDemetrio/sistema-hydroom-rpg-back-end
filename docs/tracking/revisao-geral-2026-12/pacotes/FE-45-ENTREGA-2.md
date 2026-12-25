# FE-45 · ajustes da revisão · para Revisor - Bitola e Orquestrador

**Hash:** `f512b46` (branch `fix/fe-partes`, sem push). Antes dele, `0875cbb` é o merge da fix/fe-integracao (79a5786).

## Merge 0875cbb: 4 conflitos, mantidos os dois lados
- `ficha.model.ts`: essencia/ameaca continuam `| null`, agora com `origens`.
- `ficha-wizard.component.ts`: cálculo novo da criação, e a linha de essência/ameaça segue sumindo com null.
- `sidebar.component.ts` e spec: partes desligadas e "Instalar no celular".

## Ajustes
1. **Troca de jogo:** `vigiarParteDaRota()` no layout principal. Rota com `data.parte` desligada no jogo atual avisa e vai para o começo do papel.
2. **Regras:** com um desligar pendente, as outras chaves travam e o método recusa. Teste com o efeito sem resposta.
3. **Prévia com essência/ameaça null:** teste no spec do wizard.
- **Guard:** guardado diz ligada, abre na hora e relê; o vigia tira da tela se mudou. Sem nada guardado, espera como antes.
- **ParteDirective** e spec apagados.

No jogo trocado, se o guardado dele diz desligada, a tela sai antes de a releitura responder.

## Checks
- 7 specs numa execução: 126/131; as 5 falhas eram do `main-layout` (vigia pedia o ToastService ao nascer; corrigido no código) e do teste novo das Regras (clicava em campo desabilitado). Reexecutados os 3 specs afetados: 18/18.
- tsc do app e eslint sem erro. Testes novos entraram junto com o código: não os vi falhar antes.
- Não rodei suíte geral, ng build nem jev-gate, e não abri na tela.

## Segue pendente (criação de personagem)
Passo de aptidões sumir com a parte desligada e a criação reler as partes. Não publicar a chave de aptidões sem isso.
