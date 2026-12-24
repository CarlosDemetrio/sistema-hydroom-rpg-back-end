# Zênite · reconferência do FE-20 (2b0041c)

## APROVADO

Os 4 bloqueios e as sugestões a, b, d estão resolvidos.

**Sondas (cópia minha, fila um-teste.sh, uma execução): 12 passam, 0 falhas.**
- Ficha (2): reconexão = 1 carga e 0 `recarregar`; XP = 1.
- Regras (4): versão nova com busca no ar pede de novo; dois `conferir` = 2 pedidos; troca de conta não herda o store; sessão expirada seguida de outra conta mostra vazio.
- **Painel do Mestre (3):** reconexão = 1 leitura; 10 eventos = 1; 403 tira fichas e mostra erro.
- **Detalhe do jogo (3):** reconexão = 1 carga; 10 eventos = 1; 403 esconde o conteúdo e a releitura boa volta.
- Bloqueio 4 e b: lidos no diff, não sondados por mim.

**Sessão expirada e outra conta no mesmo aparelho: limpa antes de mostrar.** `setCurrentUser` chama `conferirDono` antes de publicar o usuário (services/auth.service.ts) e apaga `regras:*` e `sessao:*` de quem era; a chave das regras já leva o id; o login é redirecionamento de página inteira, então o ConfigStore nasce vazio. Se a troca vier sem recarregar (outra aba), o serviço de regras limpa pelo id que guardou.

## Sugestão (não bloqueia)
- Uma mudança de regra com a ficha aberta baixa o pacote duas vezes: o serviço pelo evento e a ficha pelo `recarregar` 100 ms depois.

## Antes de juntar com o FE-57
Continua valendo o item 8 de zenite-2045-acesso.md. O principal: no error.interceptor, o 403 do FE-57 tem de vir antes de `if (skip || calada)`.

## Não rodei
Specs do autor, tsc, lint, build, suíte, prova na tela. O jev-gate dele deu RETRY. Sondas em entregas/sondas-zenite-fe20-b/ (nas duas do Mestre, os testes originais do arquivo ficam em `describe.skip`).
