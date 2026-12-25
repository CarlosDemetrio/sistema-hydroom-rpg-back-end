# BE-44 · total cortado em zero — PRONTO

Commit `1c44aedb`, branch `fix/be-total-cortado` (sobre d5993ba0), sem push.

## Item 1: já funcionava
A conta **não vem vazia** no código de d5993ba0: vida, essência e ameaça já ganham a parcela **"Mínimo zero"**,
e atributo e bônus não são cortados (ficam negativos). Rodei os três casos (ajuste, desvantagem, item) no
código original: passam, sem "Origens não fecham" no log (boia-corte-conta-antes.log). Não mudei parcela nenhuma.
O achado do FE-34 era de leitura, não de prova. Se a tela mostrar conta vazia, preciso da ficha que reproduz.
O aviso de conta que não fecha de verdade continua.

## Item 2: campos novos no resumo
`vidaBruta` (int) e `essenciaBruta` (int; nulo com a Essência desligada). Vêm em toda resposta de resumo.
Sem corte, são iguais ao total; cortado, são negativos (`bruta == -"Mínimo zero"`).
**Decisão minha, confirme:** em NPC, o jogador recebe bruta = total (as origens de NPC já são só do Mestre).

## JSON (ajuste de -999 em vida e essência; só os campos que interessam)
```json
{
 "vidaTotal": 0,
 "vidaBruta": -998,
 "essenciaTotal": 0,
 "essenciaBruta": -998,
 "origens": {
  "vida": {
   "id": 1,
   "configId": null,
   "nome": "Vida",
   "total": 0,
   "origens": [
    {
     "origem": "NIVEL",
     "nome": "Nível",
     "valor": 1,
     "insolitus": false,
     "formula": null,
     "atributos": null
    },
    {
     "origem": "AJUSTE",
     "nome": "Maldição",
     "valor": -999,
     "insolitus": false,
     "formula": null,
     "atributos": null
    },
    {
     "origem": "OUTROS",
     "nome": "Mínimo zero",
     "valor": 998,
     "insolitus": false,
     "formula": null,
     "atributos": null
    }
   ]
  },
  "essencia": {
   "id": 1,
   "configId": null,
   "nome": "Essência",
   "total": 0,
   "origens": [
    {
     "origem": "NIVEL",
     "nome": "Nível",
     "valor": 1,
     "insolitus": false,
     "formula": null,
     "atributos": null
    },
    {
     "origem": "AJUSTE",
     "nome": "Maldição",
     "valor": -999,
     "insolitus": false,
     "formula": null,
     "atributos": null
    },
    {
     "origem": "OUTROS",
     "nome": "Mínimo zero",
     "valor": 998,
     "insolitus": false,
     "formula": null,
     "atributos": null
    }
   ]
  }
 }
}
```

## Prova
- Vermelho antes: $.vidaBruta não existia (boia-corte-vermelho.log).
- Uma execução com as classes de cálculo, resumo, ajuste, item, vida e peso: 347 testes, 0 falhas.
- Jev: COMPLETE conf 0,73, abaixo de 0,90 ; revisei o diff: 3 arquivos, a soma do bruto virou um método usado
  pelo cálculo, pela parcela "Mínimo zero" e pelo resumo. Nenhum total nem ordem mudou.

## Decisões do Orquestrador (24/12, 23:40)
- NPC: o jogador recebe bruta igual ao total. Confirmado.
- Item 1 já funcionava: encerrado sem mudança.
- A tela passar a usar vidaBruta e essenciaBruta na prévia: FE-66.
