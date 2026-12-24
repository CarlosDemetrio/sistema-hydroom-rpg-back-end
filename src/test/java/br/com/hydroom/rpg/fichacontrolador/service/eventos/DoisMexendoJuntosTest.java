package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaVantagemService;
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
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Mestre e jogador na mesma ficha: a mudança de um não apaga a do outro")
class DoisMexendoJuntosTest extends LigacaoTestBase {

    @Autowired private FichaService fichaService;
    @Autowired private FichaVantagemService fichaVantagemService;
    @Autowired private FichaRepository fichaRepository;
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

    @Test
    @DisplayName("Mestre dá XP enquanto o jogador grava atributos: nível e vida continuam combinando")
    void xpEAtributos() throws Exception {
        Long ficha = novaFicha();
        long salto = xpDoNivel5();

        sobrepostas(() -> fichaService.concederXp(ficha, new ConcederXpRequest(salto, null)),
                dono, () -> fichaService.atualizarAtributos(ficha, List.of()));

        conferirNivelEVida(ficha);
    }

    @Test
    @DisplayName("Mestre dá XP enquanto um item do jogador recalcula: nível e vida continuam combinando")
    void xpERecalculo() throws Exception {
        Long ficha = novaFicha();
        long salto = xpDoNivel5();

        sobrepostas(() -> fichaService.concederXp(ficha, new ConcederXpRequest(salto, null)),
                dono, () -> fichaService.recalcularFicha(ficha));

        conferirNivelEVida(ficha);
    }

    @Test
    @DisplayName("Dois XP ao mesmo tempo somam os dois")
    void doisXp() throws Exception {
        Long ficha = novaFicha();

        sobrepostas(() -> fichaService.concederXp(ficha, new ConcederXpRequest(10L, null)),
                mestre, () -> fichaService.concederXp(ficha, new ConcederXpRequest(5L, null)));

        assertThat(ler("xp", "fichas", "id", ficha)).isEqualTo(15);
    }

    @Test
    @DisplayName("Jogador compra vantagem enquanto o Mestre muda um atributo: fica o atributo novo")
    void comprarEAtributo() throws Exception {
        Long ficha = novaFicha();
        Long atributo = umId("atributo_config");
        Long vantagem = vantagemQuePedeAtributo(ficha, atributo);
        como(dono);

        sobrepostas(() -> mestreGravaBase(ficha, atributo, 3),
                dono, () -> fichaVantagemService.comprar(ficha, vantagem));

        assertThat(base(ficha, atributo)).isEqualTo(3);
    }

    @Test
    @DisplayName("Jogador sobe vantagem enquanto o Mestre muda um atributo: fica o atributo novo")
    void subirEAtributo() throws Exception {
        Long ficha = novaFicha();
        Long atributo = umId("atributo_config");
        Long vantagem = vantagemQuePedeAtributo(ficha, atributo);
        Long comprada = id(dono, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(vantagem)));
        // total desatualizado: a subida recalcula e regrava a linha do atributo
        jdbc.update("update ficha_atributos set total=0 where ficha_id=?", ficha);

        sobrepostas(() -> mestreGravaBase(ficha, atributo, 3),
                dono, () -> fichaVantagemService.aumentarNivel(ficha, comprada));

        assertThat(base(ficha, atributo)).isEqualTo(3);
    }

    @Test
    @DisplayName("Jogador renomeia a ficha enquanto o Mestre muda um atributo: fica o atributo novo")
    void renomearEAtributo() throws Exception {
        Long ficha = novaFicha();
        Long atributo = umId("atributo_config");
        mestreGravaBase(ficha, atributo, 2);

        sobrepostas(() -> mestreGravaBase(ficha, atributo, 3),
                dono, () -> fichaService.atualizar(ficha,
                        new UpdateFichaRequest("Aria II", null, null, null, null, null, null, null, null)));

        assertThat(base(ficha, atributo)).isEqualTo(3);
    }

    @Test
    @DisplayName("Mestre dá XP enquanto o nível é refeito pela tabela: o nível novo fica")
    void xpENivelRefeito() throws Exception {
        Long ficha = novaFicha();
        long salto = xpDoNivel5();
        jdbc.update("update fichas set nivel=3 where id=?", ficha);

        sobrepostas(() -> fichaService.concederXp(ficha, new ConcederXpRequest(salto, null)),
                mestre, () -> fichaService.refazerNivelPeloXp(ficha));

        assertThat(ler("nivel", "fichas", "id", ficha)).isEqualTo(5);
    }

    private Long vantagemQuePedeAtributo(Long ficha, Long atributo) throws Exception {
        mestreGravaBase(ficha, atributo, 2);
        Long vantagem = id(mestre, post("/api/v1/configuracoes/vantagens").content(
                ("{\"jogoId\":%d,\"nome\":\"Pede atributo\",\"formulaCusto\":\"0\",\"nivelMaximo\":3,"
                        + "\"tipoVantagem\":\"VANTAGEM\"}").formatted(jogo.getId())));
        pedir(mestre, post("/api/v1/configuracoes/vantagens/{v}/prerequisitos", vantagem)
                .content("{\"tipo\":\"ATRIBUTO\",\"atributoId\":%d,\"valorMinimo\":1}".formatted(atributo)));
        return vantagem;
    }

    private void mestreGravaBase(Long ficha, Long atributo, int base) {
        // dentro da gravação aberta, segura a linha como o service faz
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive()) {
            fichaRepository.findByIdParaAlterar(ficha);
        }
        jdbc.update("update ficha_atributos set base=? where ficha_id=? and atributo_config_id=?",
                base, ficha, atributo);
    }

    private int base(Long ficha, Long atributo) {
        return jdbc.queryForObject("select base from ficha_atributos where ficha_id=? and atributo_config_id=?",
                Integer.class, ficha, atributo);
    }

    /** A primeira fica aberta, a segunda começa em outra conexão e espera a trava. */
    private void sobrepostas(Runnable primeira, Usuario quem, Runnable segunda) throws Exception {
        CompletableFuture<?>[] outra = new CompletableFuture<?>[1];
        como(mestre);
        new TransactionTemplate(transactionManager).executeWithoutResult(t -> {
            primeira.run();
            fichaRepository.flush();
            outra[0] = CompletableFuture.runAsync(() -> {
                como(quem);
                try {
                    segunda.run();
                } finally {
                    SecurityContextHolder.clearContext();
                }
            });
            assertThat(catchThrowableOfType(TimeoutException.class, () -> outra[0].get(400, TimeUnit.MILLISECONDS)))
                    .as("a segunda espera a primeira").isNotNull();
        });
        outra[0].get(15, TimeUnit.SECONDS);
        como(mestre);
    }

    private long xpDoNivel5() {
        return jdbc.queryForObject("select xp_necessaria from niveis_config where jogo_id=? and nivel=5",
                Long.class, jogo.getId());
    }

    private void conferirNivelEVida(Long ficha) {
        int vida = ler("vida_total", "ficha_vida", "ficha_id", ficha);
        assertThat(ler("nivel", "fichas", "id", ficha)).isEqualTo(5);
        fichaService.recalcularFicha(ficha);
        assertThat(vida).isEqualTo(ler("vida_total", "ficha_vida", "ficha_id", ficha));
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
