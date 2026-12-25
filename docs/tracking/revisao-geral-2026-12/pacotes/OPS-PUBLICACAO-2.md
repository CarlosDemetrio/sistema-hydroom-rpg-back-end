# Servidor publicado

- No ar: 033ab2f275980faa17daf0b3a7be157137fda4b5 (igual à main do GitHub)
- Hora: subiu 24/12 22:05 (hora deste Mac); 01:05:15 UTC de 25/12; partida em 45,7 s; sem reinício
- Cópia antes: workers:~/ficha-tunnel/copias/ficha-20261225-010047Z.dump — 231831 bytes, permissão 600, 57 tabelas com dados no índice (restauração não testada)
- Depois da subida: 60 tabelas no banco (antes 57)
- SPRING_PROFILES_ACTIVE (perfil prod) e as 4 R2_* presentes no container (só nomes)
- Log da api: 0 ERROR, 0 DDL recusado, 6 WARN de rotina (dialeto do Hibernate, constraint inexistente ignorada, 2 do AOP, admin ainda sem primeiro login)
- Log do banco: 5 "ERROR: relation spring_session... already exists" na partida — é a criação das tabelas de sessão que já existem; a aplicação segue
- Público: health 200, usuarios/me 401, jogos 401, login Google 302 para hydroon.com.br; api.hydroon.com.br/actuator 404
- Volta, se precisar: imagem guardada como ficha-api-volta:791efbe9 no servidor (não precisou)
- Nada de outros sistemas foi tocado; sem prune
- Pode disparar as telas.
