# ANÁLISE · Ascensão, terceira rodada: o dono respondeu
Corrige BE-93, BE-94, FE-153, FE-154, FE-155 e FE-156. O BE-93 está sendo construído em `fix/be-escada` (Builder BE - Obelisco).

## Palavras do dono (25/12, ditadas)
> As prospecções são por sessão. Se eu tenho um D4 eu tenho até quatro que eu posso ganhar pra poder usar, quatro ao máximo, e se eu não usá-las na sessão eu perco. Ao renascer, como elas não ficam armazenadas, não tem essa questão de as antigas virarem um novo dado. Num erro crítico o dado da ascensão soma, e ele só anula o erro se você tiver os usos disponíveis. Se você não tiver, erro crítico normalmente. Glória é por feito, analisado por quem está narrando. [...] Jogamos hoje e você começa com 0 prospecções. Se você tirar 20 ganha uma (o máximo é o seu dado de prospecção). Terminou a sessão, se tinha alguma que você não usou, ela se foi. Não é que você já começa com ela, mas você ganha no máximo o valor do dado.

## Regra
1. Quem nunca renasceu não tem prospecção de etapa.
2. A sessão começa com 0. Cada 20 natural dá uma. O máximo é o número de faces do dado da etapa: d4 até 4, d6 até 6, d8 até 8, d10 até 10, d12 até 12.
3. Fim da sessão: o que sobrou se perde.
4. Renascer não converte nem soma nada.
5. Ascensão: o dado soma em toda jogada. No 1 natural também soma, e o erro só é anulado se a pessoa gastar um uso disponível; sem uso, erro crítico normal.
6. Glória: por feito, a critério do Mestre. O FE-152 já atende.

## O que cai
`ProspeccoesVoltam`, `ProspeccoesAoSubir` e as "4 prospecções de presente". `AscensaoNoErro` vira a regra 5 como padrão.

## Decidir na análise
- Quem registra o 20: a rolagem é na mesa. Proposta: a própria pessoa toca em "Tirei 20" na ficha, com trava no máximo, e o Mestre vê e pode corrigir. Encaixar no fluxo de conceder e usar que já existe.
- Como a sessão termina: ver se o sistema já tem começo e fim de sessão. Se não tiver, um botão do Mestre "Encerrar sessão" que zera a mesa toda, com confirmação e desfazer. Nada some sozinho por tempo.
- O que é o "uso" que anula o erro: a leitura natural é a mesma prospecção ganha com o 20. Tratar assim e marcar para confirmar.
- Continua configurável: ganhar com 20 (ligado), máximo por etapa (padrão: faces do dado) e o que se perde no fim da sessão.
- O que o Mestre deu à mão fora disso continua intocado.
