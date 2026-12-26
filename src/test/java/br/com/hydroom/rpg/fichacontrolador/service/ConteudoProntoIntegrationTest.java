package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.ConteudoProntoRunner;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesRaciaisProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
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
import java.util.stream.Stream;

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
    @Autowired private DefaultClassesProvider comuns;
    @Autowired private DefaultClassesRaciaisProvider raciais;
    @Autowired private DefaultHabilidadesProvider prontas;
    @Autowired private FichaService fichaService;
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
    @DisplayName("Jogo antigo sem habilidades recebe as prontas uma vez; a que o Mestre apagou depois não volta")
    void jogoAntigo() {
        Long jogo = jogoAntigoSemHabilidades();
        long versao = versao(jogo);

        subir();

        assertThat(quantas(jogo)).isEqualTo(prontas.get().size());
        assertThat(versao(jogo)).isEqualTo(versao + 1);
        entrar();
        habilidades.deletar(jdbc.queryForObject(
                "select max(id) from habilidade_config where jogo_id = ?", Long.class, jogo));
        long depois = versao(jogo);

        subir();

        assertThat(quantas(jogo)).isEqualTo(prontas.get().size() - 1);
        assertThat(versao(jogo)).isEqualTo(depois);
    }

    @Test
    @DisplayName("Habilidade do jogo com o mesmo nome fica como está")
    void homonimaFica() {
        Long jogo = jogoAntigoSemHabilidades();
        jdbc.update("insert into habilidade_config (jogo_id, nome, dano_efeito, ordem_exibicao, created_at, updated_at) "
                + "values (?, 'Golpe Firme', 'do Mestre', 7, current_timestamp, current_timestamp)", jogo);

        subir();

        assertThat(quantas(jogo)).isEqualTo(prontas.get().size());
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
        assertThat(quantas(outro)).isEqualTo(prontas.get().size());

        reset(habilidades);
        subir();

        assertThat(quantas(comFalha)).isEqualTo(prontas.get().size());
        assertThat(marca(comFalha)).isNotNull();
    }

    @Test
    @DisplayName("Duas subidas ao mesmo tempo não duplicam")
    void duasSubidasJuntas() {
        Long jogo = jogoAntigoSemHabilidades();

        CompletableFuture.allOf(CompletableFuture.runAsync(this::subir), CompletableFuture.runAsync(this::subir))
                .join();

        assertThat(quantas(jogo)).isEqualTo(prontas.get().size());
    }

    @Test
    @DisplayName("Jogo novo e cópia de jogo já nascem marcados nas duas entregas")
    void jogoNovoNasceMarcado() {
        Long novo = novoJogo();
        Long copia = duplicacao.duplicar(novo, "Cópia " + UUID.randomUUID()).getId();

        assertThat(List.of(marca(novo), marca(copia))).doesNotContainNull();
        for (Long jogo : List.of(novo, copia)) {
            assertThat(jdbc.queryForMap("select classes_raciais_prontas_em from jogos where id = ?", jogo)
                    .get("classes_raciais_prontas_em")).isNotNull();
        }
    }

    @Test
    @DisplayName("Jogo antigo recebe as classes de raça e as habilidades delas uma vez; a apagada não volta")
    void classesEmJogoAntigo() {
        Long jogo = jogoAntigoSemClassesRaciais();
        entrar();
        fichaService.criar(new CreateFichaRequest(jogo, "Antiga", null,
                jdbc.queryForObject("select min(id) from racas where jogo_id = ?", Long.class, jogo),
                jdbc.queryForObject("select min(id) from classes_personagem where jogo_id = ?", Long.class, jogo),
                null, null, null, true));
        long versao = versao(jogo);
        String antes = fichas(jogo);

        subir();

        assertThat(classes(jogo)).hasSize(comuns.get().size() + raciais.get().size());
        assertThat(quantas(jogo)).isEqualTo(prontas.get().size());
        assertThat(versao(jogo)).isGreaterThan(versao);
        assertThat(fichas(jogo)).isEqualTo(antes);
        String apagada = raciais.get().get(0).nome();
        jdbc.update("update classes_personagem set deleted_at = current_timestamp where jogo_id = ? and nome = ?",
                jogo, apagada);

        subir();

        assertThat(classes(jogo)).doesNotContain(apagada);
    }

    @Test
    @DisplayName("Classe do Mestre com o mesmo nome fica como está e não ganha habilidade")
    void classeHomonima() {
        Long jogo = jogoAntigoSemClassesRaciais();
        jdbc.update("update jogos set habilidades_prontas_em = null where id = ?", jogo);
        String nome = raciais.get().get(0).nome();
        jdbc.update("insert into classes_personagem (jogo_id, nome, descricao, ordem_exibicao, created_at, updated_at) "
                + "values (?, ?, 'do Mestre', 99, current_timestamp, current_timestamp)",
                jogo, nome.toUpperCase());

        subir();

        Long id = jdbc.queryForObject("select id from classes_personagem where jogo_id = ? and lower(nome) = lower(?)",
                Long.class, jogo, nome);
        assertThat(jdbc.queryForMap("select descricao, raca_ids, ordem_exibicao from classes_personagem where id = ?",
                id)).containsEntry("descricao", "do Mestre").containsEntry("raca_ids", null)
                .containsEntry("ordem_exibicao", 99);
        assertThat(habilidadesDe(jogo, id)).isZero();
        assertThat(classes(jogo)).hasSize(comuns.get().size() + raciais.get().size());
    }

    @Test
    @DisplayName("Raça renomeada não recebe as classes dela")
    void racaRenomeada() {
        Long jogo = jogoAntigoSemClassesRaciais();
        String raca = raciais.get().get(0).racas().get(0);
        jdbc.update("update racas set nome = 'Renomeada' where jogo_id = ? and nome = ?", jogo, raca);

        subir();

        List<String> semEla = raciais.get().stream()
                .filter(c -> c.racas().stream().anyMatch(r -> !r.equals(raca)))
                .map(DefaultClassesRaciaisProvider.Classe::nome).toList();
        assertThat(classes(jogo)).hasSize(comuns.get().size() + semEla.size()).containsAll(semEla);
    }

    @Test
    @DisplayName("Item que o jogo não tem pula a linha do kit, sem derrubar a classe")
    void itemQueFalta() {
        Long jogo = jogoAntigoSemClassesRaciais();
        var classe = raciais.get().get(0);
        String item = classe.kit().fixos().get(0).item();
        jdbc.update("update item_configs set deleted_at = current_timestamp where jogo_id = ? and nome = ?", jogo, item);

        subir();

        assertThat(classes(jogo)).contains(classe.nome());
        assertThat(jdbc.queryForObject("select count(*) from classe_equipamentos_iniciais e "
                + "join classes_personagem c on c.id = e.classe_id where c.jogo_id = ? and c.nome = ?",
                Integer.class, jogo, classe.nome()))
                .isEqualTo((int) Stream.concat(classe.kit().fixos().stream(),
                                classe.kit().grupos().stream().flatMap(List::stream))
                        .filter(l -> !l.item().equals(item)).count());
    }

    @Test
    @DisplayName("Erro nas classes de um jogo desfaz só o dele e não atrapalha o outro")
    void falhaNasClasses() {
        Long comFalha = jogoAntigoSemClassesRaciais();
        Long outro = jogoAntigoSemClassesRaciais();
        doAnswer(chamada -> {
            chamada.callRealMethod();
            throw new IllegalStateException("falha de propósito");
        }).when(habilidades).criarPadrao(argThat((Jogo j) -> j != null && j.getId().equals(comFalha)), any());

        subir();

        assertThat(classes(comFalha)).hasSize(comuns.get().size());
        assertThat(classes(outro)).hasSize(comuns.get().size() + raciais.get().size());

        reset(habilidades);
        subir();

        assertThat(classes(comFalha)).hasSize(comuns.get().size() + raciais.get().size());
    }

    /** Como o jogo era antes das classes de raça: sem elas, sem as habilidades delas e sem a marca. */
    private Long jogoAntigoSemClassesRaciais() {
        Long jogo = novoJogo();
        List<Long> ids = jdbc.queryForList(
                "select id from classes_personagem where jogo_id = ? and raca_ids is not null", Long.class, jogo);
        jdbc.update("update habilidade_config set evolui_de_id = null where jogo_id = ?", jogo);
        for (Long id : ids) {
            jdbc.update("delete from habilidade_config where jogo_id = ? "
                    + "and concat(',', classe_ids, ',') like ?", jogo, "%," + id + ",%");
            for (String tabela : List.of("classe_bonus", "classe_aptidao_bonus", "classe_equipamentos_iniciais")) {
                jdbc.update("delete from " + tabela + " where classe_id = ?", id);
            }
            for (String tabela : List.of("classe_pontos_config", "classe_vantagem_predefinida")) {
                jdbc.update("delete from " + tabela + " where classe_personagem_id = ?", id);
            }
            jdbc.update("delete from classes_personagem where id = ?", id);
        }
        jdbc.update("update jogos set classes_raciais_prontas_em = null where id = ?", jogo);
        return jogo;
    }

    private List<String> classes(Long jogo) {
        return jdbc.queryForList("select nome from classes_personagem where jogo_id = ? and deleted_at is null",
                String.class, jogo);
    }

    private int habilidadesDe(Long jogo, Long classe) {
        return jdbc.queryForObject("select count(*) from habilidade_config where jogo_id = ? "
                + "and concat(',', classe_ids, ',') like ?", Integer.class, jogo, "%," + classe + ",%");
    }

    private String fichas(Long jogo) {
        return jdbc.queryForList("select * from fichas where jogo_id = ? order by id", jogo).toString();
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
