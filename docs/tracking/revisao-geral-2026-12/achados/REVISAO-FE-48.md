# 3a · FE-48 · fafcf0f (fix/fe-instalar) · Revisor - Bitola

**AJUSTES.**

## Ajustar
1. **O "Acréscimo" do pacote não foi feito, e a entrega não fala dele:** recarregar no destino quando um pedaço do app dá 404 depois de publicar (uma vez só; na criação e na Sessão, só depois de gravar; com teste). Não há `withNavigationErrorHandler` nem tratamento de ChunkLoad no ramo. Se virou outra tarefa, registrar; se não, falta.
2. **A seta "Voltar" aparece no navegador comum depois de instalar.** `instalar.service.ts`: o `appinstalled` faz `_instalado.set(true)`, e `voltar-instalado` usa esse mesmo sinal. A aba onde a pessoa instalou ganha a seta até recarregar, inclusive no computador (instalar pelo ícone da barra de endereço dispara o evento), que o pacote manda não mudar. Separar "aberto instalado" (display-mode) de "já instalou" (some o convite). Teste: disparar `appinstalled` e conferir que não há seta.

## Testes que não provam
3. `voltar-instalado.component.spec.ts`, "numa tela de dentro, volta": aceita `back` **ou** `navigate` (soma = 1). Passa mesmo se o voltar nunca usar o histórico. Testar os dois casos.
4. Item "Instalar no celular" do menu (pacote, item 3): nenhum teste; `sidebar.component.spec.ts` não mudou. Também nada falha se o `provideAppInitializer` sair do `app.config.ts`, e aí o Android nunca convida.

## Conferido
- Manifesto, `_headers`, sem service worker; nada de API em cache. Áreas seguras já existiam (`viewport-fit=cover` e `env(safe-area-*)`).
- Cor única na barra (#114534): o cabeçalho é o mesmo verde no claro e no escuro, então atende. Muda também a barra do navegador no celular sem instalar.
- Convite só em telas de lista, no fluxo da página.
- Junta limpa com a fix/revisao-geral atual, com o tema e com a FE-50.
- Um por vez, verdes: instalar.service 10, convite 10, voltar 5, header 18, sidebar 9, main-layout 4, app 8, app.config 6.
- Não vi os prints nem testei em aparelho; instalar e login dentro do app seguem pendentes, como a entrega diz.

## Correção do parecer da FE-50
O ajuste 1 está em `admin-usuarios.component.ts:416-417` (escrevi 423-424).
