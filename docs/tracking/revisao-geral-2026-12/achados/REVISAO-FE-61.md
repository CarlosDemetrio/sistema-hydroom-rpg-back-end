# Bisel · 3a · FE-61 (5072a92..208ce7e) · APROVADO

## Conferido em cópia de 208ce7e (build real, Chrome sem janela, API simulada)
3 temas x claro/escuro x 360 e 390:
- **Passo 5:** Voltar, Concluir e Mais na mesma linha, 44 px, sem corte e sem rolagem lateral; o leitor de tela recebe "Concluir personagem". Passo 3 e 4: "Próximo" com o nome completo para o leitor.
- **Passo 3:** faixa de 107 px, `scroll-padding-top` 108 px; 40 Shift+Tab sem foco coberto.
- **Passo 4:** faixa de 44 px, continua com 52 px; a regra nova não interfere; sem foco coberto.
- **Troca de foto durante a redução (código e testes):** vale a última; cancelar ou reabrir não envia; última acima de 40 MB não envia e deixa o aviso.

## Observações (não bloqueiam)
- A folga do passo 3 é de 1 px (107 contra 108). Se os totais quebrarem para uma segunda linha (números grandes, texto ampliado no aparelho), um campo pode ficar parcialmente coberto. Não reproduzi.
- Já existia, fora deste diff: no aviso de jogo sem níveis falta um espaço em "distribuir.Fale com o Mestre." (step-aptidoes; conferir também step-atributos).
- Escolher outra foto depois que o envio saiu segue como a autora descreveu.

## Checks
Fila: ficha-form e galeria, 13 arquivos, 261 verdes. Build ok. Suíte toda e lint não rodados; não testei aparelho real nem Safari. A worktree tem agora alterações não commitadas em telas de configuração do Mestre, fora do intervalo: não revisei.
