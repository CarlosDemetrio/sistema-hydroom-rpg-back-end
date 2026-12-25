# BE-14A · acréscimo: um 422 só ao concluir

Commit `92f2ff9d` na `fix/be-kit-inicial` (wt-kit), sem push. Teste vermelho antes (`concluirJuntaFichaEKit`); depois, uma execução na fila com as 13 classes de concluir: **225 testes, 0 falhas**.

- Falta algo da ficha e do kit: 422, `errors` com os dois (ex.: `genero`, `aparencia.altura`, `kit.CLASSE.1`), `message` = "Ficha incompleta: campos obrigatórios ausentes".
- Só o kit: 422, "Falta escolher o kit inicial" (como antes).
- **Só a ficha, sem pendência de kit: continua 400**, como já era antes do kit. Entendi o "422 só" como o caso em que os dois se juntam; se quiser 422 também neste, é uma linha e muda o contrato atual.
- Vantagens do perfil e saldo de pontos seguem conferidos depois, um de cada vez.

Aguardando a revisão.
