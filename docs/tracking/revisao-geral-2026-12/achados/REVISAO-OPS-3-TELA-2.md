# Bisel · 3a · imagens na tela, reconferência (86e4ae1) · APROVADO

- **Cancelar durante a redução:** não envia (0 envios).
- **Erro em um lugar só:** com o interceptor real e a cadeia loading → erro → acordar, 503, 413, sem conexão e 403 ficam só no diálogo; com o diálogo fechado, um toast. 401 leva ao login, sem segundo toast. `leitura-calada.ts` é idêntico ao do 2b0041c.
- **Miniatura:** 480 no lado menor (1200x2400 → 480x960; 48 MP → 640x480), sem aumentar (300x200 fica), teto de 1600 no maior (4000x500 → 1600x200).
- **Limites:** 40 MB na escolha e 10 MB depois da redução, pelo código e pelos testes da autora.

## Observações (não bloqueiam)
- Escolher outra foto enquanto a primeira está sendo reduzida: vai a primeira, e o diálogo fecha descartando a segunda.
- Memória com foto de 48 MP em aparelho real não foi medida; agora ela passa da escolha (teto de 40 MB). Vale no 3b, junto com 390 px e Safari.
- Na junção com `fix/fe-sem-acesso`, o 403 volta a gerar toast em chamada silenciosa (a autora já avisou).

## Checks
Cópia de 86e4ae1, pela fila. Galeria, imagem-card, interceptors, leitura-calada, fichas-api e ficha-business: 155 verdes. Na primeira execução as minhas 6 sondas falharam por montagem minha (faltava um provider); rodei de novo só elas: 7 passaram, com TypeError solto do AuthService falso da sonda. Suíte toda, build e lint não rodados. Worktree da autora intocada.
