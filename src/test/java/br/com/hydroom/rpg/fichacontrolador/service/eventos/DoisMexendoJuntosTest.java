package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Mestre e jogador na mesma ficha: a mudança de um não apaga a do outro")
class DoisMexendoJuntosTest extends LigacaoTestBase {

    @Autowired private FichaService fichaService;
    @Autowired private PlatformTransactionManager transactionManager;

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    private Long novaFicha() throws Exception {
        Long ficha = id(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Aria\",\"jogadorId\":%d}".formatted(jogo.getId(), dono.getId())));
        jdbc.update("update ficha_vida set vida_total=30, vida_atual=30 where ficha_id=?", ficha);
        jdbc.update("update ficha_essencia set total=10, essencia_atual=10 where ficha_id=?", ficha);
        return ficha;
    }

    private int ler(String coluna, String tabela, String chave, Long ficha) {
        return jdbc.queryForObject(
                "select " + coluna + " from " + tabela + " where " + chave + " = ?", Integer.class, ficha);
    }

    @Test
    @DisplayName("Jogador com a tela velha gasta essência depois do dano do Mestre: ficam os dois")
    void telaVelha() throws Exception {
        Long ficha = novaFicha();
        String acao = "{\"acoes\":[{\"id\":\"%s\",\"tipo\":\"%s\",\"valor\":%d}]}";

        // a tela do jogador ainda mostra 30 de vida e 10 de essência
        pedir(mestre, post("/api/v1/fichas/{f}/sessao/acoes", ficha)
                .content(acao.formatted(UUID.randomUUID(), "VIDA", -5)));
        pedir(dono, post("/api/v1/fichas/{f}/sessao/acoes", ficha)
                .content(acao.formatted(UUID.randomUUID(), "ESSENCIA", -2)));

        assertThat(ler("vida_atual", "ficha_vida", "ficha_id", ficha)).isEqualTo(25);
        assertThat(ler("essencia_atual", "ficha_essencia", "ficha_id", ficha)).isEqualTo(8);

        // o PUT antigo, mandando só o que mudou, também não devolve a vida
        pedir(dono, put("/api/v1/fichas/{f}/vida", ficha).content("{\"essenciaAtual\":7}"));
        assertThat(ler("vida_atual", "ficha_vida", "ficha_id", ficha)).isEqualTo(25);
    }

    @Test
    @DisplayName("Mestre dá XP enquanto a gravação do jogador ainda está aberta: ficam os dois")
    void gravacoesSobrepostas() throws Exception {
        Long ficha = novaFicha();

        como(dono);
        new TransactionTemplate(transactionManager).executeWithoutResult(t -> {
            fichaService.atualizarDescricao(ficha, "cicatriz no rosto");
            emOutraConexao(mestre, () -> fichaService.concederXp(ficha, new ConcederXpRequest(10L, null)));
        });

        assertThat(ler("xp", "fichas", "id", ficha)).isEqualTo(10);
        assertThat(jdbc.queryForObject("select descricao from fichas where id=?", String.class, ficha))
                .isEqualTo("cicatriz no rosto");
    }

    private void como(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }

    private void emOutraConexao(Usuario usuario, Runnable gravacao) {
        CompletableFuture.runAsync(() -> {
            como(usuario);
            try {
                gravacao.run();
            } finally {
                SecurityContextHolder.clearContext();
            }
        }).orTimeout(20, TimeUnit.SECONDS).join();
    }
}
