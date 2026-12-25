# BE-38 item 1 · conta bloqueada sai na hora — PRONTO

Commit `1ba949ae`, branch `fix/be-canal`, sem push.

Ao bloquear, depois do commit, o servidor encerra os canais daquela conta (celular e computador).
A tela reabre, recebe 401 (formato de sempre) e vai ao login. Contrato e permissões não mudaram.

## Prova
- Vermelho antes: `CanalEventosHttpTest.contaBloqueadaSaiNaHora` falhou em "[celular]" não encerrou (boia-vermelho.log).
- Verde: CanalEventosHttpTest 6, EventosDestinatariosTest 10, UsuarioAdminControllerIntegrationTest 8; 0 falhas (boia-verde.log).
- O teste cobre: bloqueio desfeito não derruba; os dois canais fecham; reabrir dá 401; o outro usuário continua recebendo.
- Jev: COMPLETE conf 0,96, scope_creep 0,38, security 0,24.

## Diff
5 arquivos, +64 -1: UsuarioAdminService, CanalEventos, Eventos e dois arquivos de teste.

## Limite conhecido
Um canal que já passou pelo filtro e ainda não se registrou no instante exato do commit fica aberto
(janela de milissegundos). Ele não recebe dados de jogo (bloqueado fica fora dos destinatários), só o pulso.
