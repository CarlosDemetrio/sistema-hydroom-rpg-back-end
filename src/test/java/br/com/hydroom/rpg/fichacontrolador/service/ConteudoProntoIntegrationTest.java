package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.ConteudoProntoRunner;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

/** Com commit de verdade, um jogo por transação: banco próprio porque nada é desfeito. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:conteudo;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Conteúdo pronto nos jogos que já existem")
class ConteudoProntoIntegrationTest {

    @Autowired private ConteudoProntoRunner subida;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private HabilidadeConfigService habilidades;

    private Usuario mestre;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        entrar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Jogo antigo sem habilidades recebe as 156 uma vez; a que o Mestre apagou depois não volta")
    void jogoAntigo() {
        Long jogo = jogoAntigoSemHabilidades();
        long versao = versao(jogo);

        subir();

        assertThat(quantas(jogo)).isEqualTo(156);
        assertThat(versao(jogo)).isEqualTo(versao + 1);
        entrar();
        habilidades.deletar(jdbc.queryForObject(
                "select max(id) from habilidade_config where jogo_id = ?", Long.class, jogo));
        long depois = versao(jogo);

        subir();

        assertThat(quantas(jogo)).isEqualTo(155);
        assertThat(versao(jogo)).isEqualTo(depois);
    }

    @Test
    @DisplayName("Habilidade do jogo com o mesmo nome fica como está")
    void homonimaFica() {
        Long jogo = jogoAntigoSemHabilidades();
        jdbc.update("insert into habilidade_config (jogo_id, nome, dano_efeito, ordem_exibicao, created_at, updated_at) "
                + "values (?, 'Golpe Firme', 'do Mestre', 7, current_timestamp, current_timestamp)", jogo);

        subir();

        assertThat(quantas(jogo)).isEqualTo(156);
        assertThat(jdbc.queryForMap("select dano_efeito, classe_ids, nivel_minimo, ordem_exibicao "
                + "from habilidade_config where jogo_id = ? and nome = 'Golpe Firme'", jogo))
                .containsEntry("dano_efeito", "do Mestre").containsEntry("classe_ids", null)
                .containsEntry("nivel_minimo", null).containsEntry("ordem_exibicao", 7);
    }

    @Test
    @DisplayName("A falha em um jogo desfaz só o dele, não para os outros e é tentada na subida seguinte")
    void falhaEmUmDeDois() {
        Long comFalha = jogoAntigoSemHabilidades();
        Long outro = jogoAntigoSemHabilidades();
        doAnswer(chamada -> {
            chamada.callRealMethod();
            throw new IllegalStateException("falha de propósito");
        }).when(habilidades).criarPadrao(argThat((Jogo j) -> j != null && j.getId().equals(comFalha)), any());

        subir();

        assertThat(quantas(comFalha)).isZero();
        assertThat(marca(comFalha)).isNull();
        assertThat(quantas(outro)).isEqualTo(156);

        reset(habilidades);
        subir();

        assertThat(quantas(comFalha)).isEqualTo(156);
        assertThat(marca(comFalha)).isNotNull();
    }

    @Test
    @DisplayName("Duas subidas ao mesmo tempo não duplicam")
    void duasSubidasJuntas() {
        Long jogo = jogoAntigoSemHabilidades();

        CompletableFuture.allOf(CompletableFuture.runAsync(this::subir), CompletableFuture.runAsync(this::subir))
                .join();

        assertThat(quantas(jogo)).isEqualTo(156);
    }

    @Test
    @DisplayName("Jogo novo e cópia de jogo já nascem marcados")
    void jogoNovoNasceMarcado() {
        Long novo = novoJogo();
        Long copia = duplicacao.duplicar(novo, "Cópia " + UUID.randomUUID()).getId();

        assertThat(List.of(marca(novo), marca(copia))).doesNotContainNull();
    }

    private void subir() {
        SecurityContextHolder.clearContext();
        subida.run(null);
    }

    private void entrar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }

    private Long novoJogo() {
        entrar();
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build()).getId();
    }

    private Long jogoAntigoSemHabilidades() {
        Long jogo = novoJogo();
        jdbc.update("update habilidade_config set evolui_de_id = null where jogo_id = ?", jogo);
        jdbc.update("delete from habilidade_config where jogo_id = ?", jogo);
        jdbc.update("update jogos set habilidades_prontas_em = null where id = ?", jogo);
        return jogo;
    }

    private int quantas(Long jogo) {
        return jdbc.queryForObject("select count(*) from habilidade_config where jogo_id = ? and deleted_at is null",
                Integer.class, jogo);
    }

    private long versao(Long jogo) {
        return jdbc.queryForObject("select versao_regras from jogos where id = ?", Long.class, jogo);
    }

    private Object marca(Long jogo) {
        return jdbc.queryForMap("select habilidades_prontas_em from jogos where id = ?", jogo)
                .get("habilidades_prontas_em");
    }
}
