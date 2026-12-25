# 3a do FE-40 (fix/fe-temas 47aeb70 sobre b2d0dcc)

**Veredito: AJUSTES** (1 a 4). O resto está aprovado, dentro do pacote.

## Ajustes

**1. Junção com ece2264: conflito em `src/index.html`, e há regra divergente por trás.**
A ece2264 fixa o theme-color na cor da faixa (#114534, "verde no claro e no escuro"). O FE-40 o troca pela cor do fundo (`theme.service.ts`, efeito do construtor; `theme/temas/index.ts`, campo `fundo`). Resolver só o texto faria o app sobrescrever o verde ao subir.
- Em `index.ts`, trocar `fundo {claro, escuro}` por uma cor de barra por tema, igual à `--app-faixa`: #114534, #23261F, #38184F.
- No `index.html`, ficar com o lado da ece2264 (#114534, manifest, apple-touch-icon e título).
- Ajustar o teste "a cor do navegador acompanha o tema".
- O `manifest.webmanifest` continua verde nos três (é estático).

**2. Troca de tema sem rede deixa a tela mentindo** (reproduzido).
`aparencia.component.ts:50-55` + `theme.service.ts`, `aplicar()`: o tema continua Escama, mas os rádios Escama **e** Runa ficam marcados, sem aviso nenhum. Com a rede de volta, tocar de novo não resolve: o navegador guarda a falha do `import()` até recarregar.
Pedido: o rádio volta para o tema em uso e sai um aviso ("Não deu para baixar o tema. Recarregue a página."). Teste com `carregar` rejeitando.

**3. Abertura em Runa ou Animus pisca o fundo da Escama e baixa a fonte dela** (medido, com 300 ms de atraso por .js).
Quadros: transparente, depois rgb(228,236,231) (Escama claro), depois o fundo do tema. `source-sans-3-latin-400` é baixada nos dois. Contraria os itens 3 e 4.
Causa: `app.config.ts` injeta o preset da Escama e só depois o `provideAppInitializer` busca o outro.
Sugestão: carregar o tema guardado em `main.ts`, antes do `bootstrapApplication`, e passar o preset ao `providePrimeNG`.
No mesmo ponto, pôr um prazo: se o pedido do tema **travar** (não falhar), a tela fica vazia para sempre (reproduzido). Se falhar, cai em Escama, certo.

**4. O pacote inicial cresce** de 1,35 MB para 1,39 MB (259,7 → 270,6 kB transferidos).
Fontes, preset e desenhos de Runa e Animus estão em arquivos separados, certo. O que entrou foi a gaveta (Drawer, SelectButton, RadioButton) pelo `header.component.ts`. Sugestão: `@defer` no `<app-aparencia>`. O item 4 do pacote fala dos "outros dois" temas; se você ler assim, este ponto é opcional.

## Menor (pode ir junto)
- Runa: o emblema usa `Grenze, Georgia, serif`, sem `'Noto Sans Runic'`. A runa sai pela fonte do aparelho e pode virar quadrado onde não houver. Acrescentar em `--app-fonte-titulo` de `runa.ts`.

## Conferido, sem problema
- Valor inválido (`cereja`): Escama.
- Guardado "light"/"dark" continua valendo; aparência e tema independentes.
- "Aparelho" segue a mudança do sistema ao vivo (emulado), com theme-color.
- Troca com a ficha aberta: faixa, medidores e theme-color mudam na hora.
- Toque duplo em Classes e Raças: um pedido só, com teste.
- Contraste, 6 casos a 390 px: entrada, mestre (painel, jogos, jogo, NPCs, classes, raças, atributos, vantagens, perfil, ficha), jogador (painel, jogos, fichas, criar, habilidades, ficha), gaveta, formulário com erro, avisos de sucesso, atenção e erro. **Nenhum texto ou ícone abaixo do mínimo.** A medição não cobre bordas nem foco (o `temas.spec.ts` cobre).
- A 1440 px só a ficha em Runa.
- Componentes: nenhum pergunta qual é o tema.
- Cor fixa: o diff não acrescenta nenhuma a componente (só as amostras em `index.ts`, que precisam existir sem baixar o tema). Há `text-red-*`, `text-green-*` e afins anteriores ao FE-40 em várias telas: sugestão para o FE-17.

## Junção e checks
- `git merge-tree` contra ece2264: conflito só em `src/index.html`. Árvore junta, com o `index.html` da ece2264: build de produção passa (inicial 1,42 MB). Não rodei testes na árvore junta.
- Build de 47aeb70 verde. Specs de tema, `shared/components`, `shared/layout`, classes e raças: 30 arquivos, 602/602. Suíte geral não rodada.
- Testes pedidos nos ajustes 1 e 2 ainda não existem.

## "Não visto" da entrega: o que sobra
Aparelho real (modo "Aparelho", barra do sistema, runas no celular) e telas de admin. Avisos na tela e tela de entrada nos três temas: vistos agora.

## Como medi
Cópia do 47aeb70 no meu scratchpad; worktrees não editadas. Build servido numa porta própria (4279, já encerrada), com proxy para o backend de QA que já estava na 8091; gravações interceptadas no navegador, só login e leitura chegaram nele.
A primeira rodada de testes estourou os 10 minutos na fila (ng build dentro de `sh -c`); refiz separado.
