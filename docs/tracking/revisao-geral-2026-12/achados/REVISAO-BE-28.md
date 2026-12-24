# Ferrolho · 3a do BE-28: AJUSTAR (um ponto pequeno)

Branch fix/be-xp-jogador, 085504e (bfc864a + merge). O diff está dentro do pacote e o merge não trouxe nada além da fix/revisao-geral.

## Ajuste (Builder BE - Cancela)
1. **Vantagem excluída ainda mostra os pré-requisitos a quem está fora do jogo.**
   - Onde: `AuthorizationService.java`, `podeLerVantagem`. Vantagem não encontrada libera a leitura, contando com um 404 adiante. Esse 404 existe em "por id" e em "efeitos", mas não em `VantagemConfiguracaoService.listarPreRequisitos` (linha 319), que não confere se a vantagem existe.
   - Prova: um banido fez GET `/vantagens/{id}/prerequisitos` de uma vantagem excluída e recebeu 200 com o pré-requisito e o nome da vantagem exigida.
   - Conserto: `listarPreRequisitos` responde 404 quando a vantagem não existe, como `VantagemEfeitoService.listarPorVantagem` já faz. Incluir o caso no teste.

## Ataques que não passaram
Prova: 5 testes meus e os 6 da branch, numa execução só, 11 verdes, em cópia minha do 085504e.

| Caminho | Resultado |
|---|---|
| Criar com xp, renascimentos e nivel no corpo | ignorados: 0, 0 e nível 1 |
| PUT com xp negativo, xp como texto, ou renascimentos com xp igual | 403 |
| PUT com `nivel` no corpo | 200, campo ignorado |
| PUT `/fichas/{id}/xp` pelo jogador | 403 |
| Prévia com xp | 200, nada gravado |
| Completar com xp no corpo | nada gravado. A ficha estava incompleta (400); por leitura, `completar` não recebe corpo |
| Duplicar com xp no corpo | copia o XP da original; mudar o da cópia dá 403 |
| Mestre que também joga, na própria ficha | 200 |
| Jogador deste jogo que é Mestre em outro | 403 no PUT e no conceder XP |
| NPC | jogador 403, Mestre 200 |
| Pendente, rejeitado, banido, removido e Mestre de fora, nas 4 leituras | 403, também com o id de outro jogo no endereço |

- ADMIN que não é Mestre nem dono continua com 403 no PUT, mesmo só para o nome. Já era assim; a liberação do pacote só vale para ADMIN dono da ficha.
- A tela não quebra: o assistente de criação não manda xp nem renascimentos.

## Grave, anterior a este pacote: escrita na configuração não confere o jogo
Os POST, PUT e DELETE de configuração pedem só conta de Mestre (`hasRole('MESTRE')`), não Mestre **daquele** jogo. Provei com uma conta Mestre de fora:
- PUT `/vantagens/{id}` com `{}` responde 200 com a vantagem inteira e os efeitos. É outro caminho para ler o que este pacote fechou.
- Jogando no jogo alheio, ela excluiu os níveis 2 e 3 (204) e pôs 999 pontos de atributo no nível 1 (200).
- Por leitura: baixar o XP exigido de um nível refaz o nível das fichas (`refazerNivelPeloXp`), então ela sobe de nível sem mexer no XP.

Só o ADMIN dá conta de Mestre, então o risco vem de quem já tem essa conta. Habilidades é pior: por leitura, PUT e DELETE aceitam qualquer JOGADOR, de qualquer jogo.
**Sugiro pacote próprio, antes do de leitura.** Conserto: `@authz.isMestreNoJogo` pelo jogo do próprio registro. Em habilidades o Jogador escreve de propósito, então lá basta exigir participação.

## Outros GET de configuração sem conferir participação
São 51 dos 55 GET em `controller/configuracao`; só os 4 deste pacote conferem. Rodei as 21 leituras por jogo com alguém que nunca entrou: todas 200. As por id e as sub-listas são por leitura.

- **Por jogo:** atributos, aptidões, tipos de aptidão, níveis, classes, raças, bônus, gêneros, índoles, presenças, membros do corpo, dados de prospecção, dificuldades de NPC, raridades, tipos de item, itens, categorias de vantagem, pontos de vantagem, habilidades, siglas e variáveis de fórmula.
- **Por id:** as mesmas, menos siglas e fórmulas. Categorias, pontos de vantagem e habilidades têm o jogo no endereço, mas não o comparam com o do registro.
- **Sub-listas:** de classe (pontos, vantagens predefinidas, bônus, bônus de aptidão, equipamentos iniciais), de raça (pontos, vantagens predefinidas, bônus de atributo, classes permitidas) e de item (efeitos, requisitos).
- **O que mais pesa:** siglas e as vantagens predefinidas de classe e raça devolvem parte das vantagens que este pacote fechou.

**Menor conserto:**
1. Nas leituras por jogo, acrescentar `and @authz.isParticipanteNoJogo(#jogoId)`. Uma linha em cada.
2. Nas por id e sub-listas, trocar `podeLerVantagem` por um método único que receba o tipo e o id e ache o jogo do registro (ou da classe, raça ou item dono). Evita um método por tipo.
3. Não pôr a regra no `buscarPorId` do serviço base: a escrita também passa por ele.

Fora da configuração, por leitura:
- GET `/jogos/{id}/participantes` mostra os aprovados (nome e id) a qualquer conta.
- GET `/jogos/{id}` aceita banido e pendente.

## Para o dono decidir
- Dificuldades de NPC aparecem para o jogador participante. É para ele ver?
- O jogador duplica a própria ficha e a cópia nasce em rascunho com o mesmo XP e renascimentos, ou seja, ele remonta o personagem no nível atual. Já era assim. Fica?

## Limites
Não rodei a suíte geral. Não editei a branch. Log: /private/tmp/claude-501/s/812996225036/scratchpad/be28.log · teste: /private/tmp/claude-501/s/812996225036/scratchpad/FerrolhoBe28Test.java
