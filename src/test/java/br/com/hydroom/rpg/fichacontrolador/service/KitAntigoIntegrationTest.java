package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.ConteudoProntoRunner;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Com commit de verdade, um jogo por transação: banco próprio porque nada é desfeito. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:kitantigo;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Troca do kit antigo pelas peças")
class KitAntigoIntegrationTest {

    private static final Map<String, Integer> PECAS = Map.of("Mochila", 1, "Saco de Dormir", 1, "Pederneira", 1,
            "Cantil", 1, "Tocha", 2, "Ração de Viagem", 10, "Corda (15 m)", 1);

    @Autowired private ConteudoProntoRunner subida;
    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Long jogo;
    private Long antigo;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        mestre = usuarios.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        jogo = novoJogo();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Jogo sem kit ganha os kits; a ficha troca o kit antigo pelas peças; o item antigo sai")
    void troca() {
        comoNoAr();
        Long ficha = ficha();
        linha(ficha, 1, null, false);
        Long morta = ficha();
        jdbc.update("update fichas set status = 'MORTA' where id = ?", morta);
        linha(morta, 2, null, false);

        subir();

        assertThat(contar("select count(*) from kit_config where jogo_id = ?", jogo)).isEqualTo(13);
        assertThat(mochila(ficha)).containsExactlyInAnyOrderEntriesOf(PECAS);
        assertThat(mochila(morta)).containsExactlyInAnyOrderEntriesOf(PECAS.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue() * 2)));
        assertThat(ativo(antigo)).isFalse();
    }

    @Test
    @DisplayName("Peça que a ficha já tem soma; a que tem anotação fica e entra outra linha")
    void soma() {
        comoNoAr();
        Long ficha = ficha();
        Long solta = linhaDe(ficha, item("Ração de Viagem"), "Ração de Viagem", 2, null, false);
        Long anotada = linhaDe(ficha, item("Cantil"), "Cantil", 1, "do avô", false);
        linha(ficha, 1, null, false);

        subir();

        assertThat(quantidade(solta)).isEqualTo(12);
        assertThat(quantidade(anotada)).isEqualTo(1);
        assertThat(contar("select count(*) from ficha_itens where ficha_id = ? and nome = 'Cantil' "
                + "and deleted_at is null", ficha)).isEqualTo(2);
    }

    @Test
    @DisplayName("Mochila entra equipada se o kit estava; com outra mochila em uso, não")
    void mochilaEquipada() {
        comoNoAr();
        Long comKit = ficha();
        linha(comKit, 1, null, true);
        Long comOutra = ficha();
        linha(comOutra, 1, null, true);
        linhaDe(comOutra, item("Mochila"), "Mochila", 1, null, true);

        subir();

        String emUso = "select count(*) from ficha_itens where ficha_id = ? and nome = 'Mochila' and equipado "
                + "and deleted_at is null";
        assertThat(contar(emUso, comKit)).isEqualTo(1);
        assertThat(contar(emUso, comOutra)).isEqualTo(1);
    }

    @Test
    @DisplayName("Kit com nota, efeito próprio ou outro nome não muda, e o item antigo fica")
    void naoMexe() {
        comoNoAr();
        Long ficha = ficha();
        Long comNota = linha(ficha, 1, "herança", false);
        Long renomeado = linhaDe(ficha, antigo, "Trouxa velha", 1, null, false);
        Long comEfeito = linha(ficha, 1, null, false);
        jdbc.update("insert into ficha_item_efeitos (ficha_item_id, alvo, valor, nome, created_at, updated_at) "
                + "values (?, 'VIDA', 1, 'Bênção', current_timestamp, current_timestamp)", comEfeito);
        Long comDadiva = linha(ficha, 1, null, false);
        dadiva(comDadiva);
        Long racao = linhaDe(ficha, item("Ração de Viagem"), "Ração de Viagem", 2, null, false);
        dadiva(racao);

        subir();

        assertThat(quantidade(racao)).isEqualTo(2);
        assertThat(List.of(comNota, renomeado, comEfeito, comDadiva)).allSatisfy(l -> assertThat(contar(
                "select count(*) from ficha_itens where id = ? and deleted_at is null", l)).isEqualTo(1));
        assertThat(mochila(ficha)).containsOnlyKeys("Kit de Aventureiro", "Trouxa velha", "Ração de Viagem");
        assertThat(ativo(antigo)).isTrue();
    }

    @Test
    @DisplayName("Kit inicial de classe passa a apontar para as peças; o rascunho não dobra nem perde")
    void kitDaClasse() {
        comoNoAr();
        Long ficha = ficha();
        Long classe = jdbc.queryForObject("select classe_id from fichas where id = ?", Long.class, ficha);
        jdbc.update("delete from classe_equipamentos_iniciais where classe_id = ?", classe);
        jdbc.update("insert into classe_equipamentos_iniciais (classe_id, item_config_id, obrigatorio, quantidade, "
                + "created_at, updated_at) values (?, ?, true, 1, current_timestamp, current_timestamp)",
                classe, antigo);
        Long doKit = jdbc.queryForObject("select max(id) from classe_equipamentos_iniciais", Long.class);
        jdbc.update("update fichas set status = 'RASCUNHO', kit_fechado = false where id = ?", ficha);
        jdbc.update("delete from ficha_itens where ficha_id = ?", ficha);
        Long linha = linha(ficha, 1, null, false);
        jdbc.update("update ficha_itens set origem_kit = 'CLASSE', kit_equipamento_id = ? where id = ?",
                doKit, linha);

        subir();

        assertThat(jdbc.queryForList("select i.nome from classe_equipamentos_iniciais e join item_configs i on "
                + "i.id = e.item_config_id where e.classe_id = ? and e.deleted_at is null", String.class, classe))
                .containsExactlyInAnyOrder("Mochila", "Saco de Dormir", "Pederneira", "Cantil", "Tocha",
                        "Ração de Viagem");
        assertThat(mochila(ficha)).containsExactlyInAnyOrderEntriesOf(PECAS);
        // O que o assistente reconhece bate com a linha nova da classe
        assertThat(contar("select count(*) from ficha_itens f join classe_equipamentos_iniciais e on "
                + "e.id = f.kit_equipamento_id and e.quantidade = f.quantidade where f.ficha_id = ? "
                + "and f.deleted_at is null and e.deleted_at is null", ficha)).isEqualTo(6);
        assertThat(ativo(antigo)).isFalse();
    }

    @Test
    @DisplayName("Item editado pelo Mestre não é trocado")
    void editado() {
        comoNoAr();
        jdbc.update("update item_configs set propriedades = 'só a mochila' where id = ?", antigo);
        Long ficha = ficha();
        linha(ficha, 1, null, false);

        subir();

        assertThat(mochila(ficha)).containsOnlyKeys("Kit de Aventureiro");
        assertThat(contar("select count(*) from kit_config where jogo_id = ?", jogo)).isZero();
    }

    @Test
    @DisplayName("A segunda subida não faz nada, e o jogo novo fica como nasceu")
    void segundaSubida() {
        Long novo = novoJogo();
        String kitsDoNovo = "select count(*) from kit_config where jogo_id = ?";
        comoNoAr();
        Long ficha = ficha();
        linha(ficha, 1, null, false);
        subir();
        Map<String, Integer> depois = mochila(ficha);
        jdbc.update("delete from kit_item where kit_id in (select id from kit_config where jogo_id = ?)", jogo);
        jdbc.update("delete from kit_config where jogo_id = ?", jogo);

        subir();

        assertThat(mochila(ficha)).isEqualTo(depois);
        assertThat(contar(kitsDoNovo, jogo)).isZero();
        assertThat(contar(kitsDoNovo, novo)).isEqualTo(13);
        assertThat(contar("select count(*) from jogos where id = ? and kit_antigo_trocado_em is not null", novo))
                .isEqualTo(1);
    }

    private void dadiva(Long linhaId) {
        jdbc.update("insert into ficha_item_dadivas (ficha_item_id, tipo_efeito, habilidade_nome, created_at, "
                + "updated_at) values (?, 'DA_HABILIDADE', 'Punho', current_timestamp, current_timestamp)", linhaId);
    }

    private Long novoJogo() {
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Kit " + UUID.randomUUID()).build()).getId();
    }

    /** Como está no ar: sem kits, com o item antigo de fábrica e sem a marca. */
    private void comoNoAr() {
        jdbc.update("delete from kit_item where kit_id in (select id from kit_config where jogo_id = ?)", jogo);
        jdbc.update("delete from kit_config where jogo_id = ?", jogo);
        jdbc.update("insert into item_configs (jogo_id, nome, raridade_id, tipo_id, peso, valor, nivel_minimo, "
                + "propriedades, ordem_exibicao, created_at, updated_at) select jogo_id, 'Kit de Aventureiro', "
                + "raridade_id, tipo_id, 12.00, 12, 1, 'mochila, ração 10 dias, corda, archote', 999, "
                + "current_timestamp, current_timestamp from item_configs where id = ?", item("Mochila"));
        antigo = item("Kit de Aventureiro");
        jdbc.update("update jogos set kit_antigo_trocado_em = null where id = ?", jogo);
    }

    private void subir() {
        subida.run(new DefaultApplicationArguments());
    }

    private Long ficha() {
        Long classe = jdbc.queryForObject("select min(id) from classes_personagem where jogo_id = ? "
                + "and deleted_at is null", Long.class, jogo);
        Long ficha = fichaService.criar(new CreateFichaRequest(jogo, "F " + UUID.randomUUID(), null, null, classe,
                null, null, null, false, null)).getId();
        jdbc.update("update fichas set status = 'ATIVA', kit_fechado = true where id = ?", ficha);
        jdbc.update("delete from ficha_itens where ficha_id = ?", ficha);
        return ficha;
    }

    private Long item(String nome) {
        return jdbc.queryForObject("select id from item_configs where jogo_id = ? and nome = ? "
                + "and deleted_at is null", Long.class, jogo, nome);
    }

    private Long linha(Long ficha, int quantidade, String notas, boolean equipado) {
        return linhaDe(ficha, antigo, "Kit de Aventureiro", quantidade, notas, equipado);
    }

    private Long linhaDe(Long ficha, Long item, String nome, int quantidade, String notas, boolean equipado) {
        jdbc.update("insert into ficha_itens (ficha_id, item_config_id, nome, equipado, quantidade, notas, "
                + "created_at, updated_at) values (?, ?, ?, ?, ?, ?, current_timestamp, current_timestamp)",
                ficha, item, nome, equipado, quantidade, notas);
        return jdbc.queryForObject("select max(id) from ficha_itens", Long.class);
    }

    private Map<String, Integer> mochila(Long ficha) {
        return jdbc.queryForList("select nome, sum(quantidade) as total from ficha_itens where ficha_id = ? "
                        + "and deleted_at is null group by nome", ficha).stream()
                .collect(Collectors.toMap(l -> (String) l.get("nome"), l -> ((Number) l.get("total")).intValue()));
    }

    private int quantidade(Long linha) {
        return contar("select quantidade from ficha_itens where id = ?", linha);
    }

    private boolean ativo(Long item) {
        return jdbc.queryForObject("select deleted_at is null from item_configs where id = ?", Boolean.class, item);
    }

    private int contar(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }
}
