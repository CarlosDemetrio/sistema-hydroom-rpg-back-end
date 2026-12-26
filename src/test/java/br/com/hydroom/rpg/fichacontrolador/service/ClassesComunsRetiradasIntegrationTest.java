package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.ConteudoProntoRunner;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultKitsProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Com commit de verdade, um jogo por transação: banco próprio porque nada é desfeito. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:comuns;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Retirada das 12 classes comuns")
class ClassesComunsRetiradasIntegrationTest {

    private static final Set<String> MAGAS = Set.of("Enirah", "Lignus", "Warlock", "Hydroarcanis",
            "Ceifador Sombrio", "Phaedrus", "Tyler", "Shusai", "O Coletor", "Noel", "Tecnomancer");

    @Autowired private ConteudoProntoRunner subida;
    @Autowired private JogoService jogoService;
    @Autowired private JogoRepository jogos;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DefaultClassesProvider fabrica;
    @Autowired private DefaultClassesProntasProvider classesProntas;
    @Autowired private DefaultHabilidadesProvider habilidadesProntas;
    @Autowired private GameConfigInitializerService initializer;
    @Autowired private HabilidadeConfigRepository habilidadeRepository;
    @Autowired private FichaService fichaService;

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
    @DisplayName("Jogo novo nasce com 26 classes, 314 habilidades e 302 itens; magas com 3 iniciais e com ataque sem custo")
    void jogoNovo() {
        Long jogo = novoJogo();

        assertThat(classes(jogo)).hasSize(26);
        assertThat(contar("habilidade_config", jogo)).isEqualTo(314);
        assertThat(contar("item_configs", jogo)).isEqualTo(302);
        Map<String, Long> iniciais = habilidadesProntas.get().stream().filter(h -> h.nivelMinimo() == 1)
                .flatMap(h -> h.classes().stream())
                .collect(Collectors.groupingBy(c -> c, Collectors.counting()));
        assertThat(iniciais.keySet()).containsExactlyInAnyOrderElementsOf(classes(jogo));
        iniciais.forEach((classe, total) -> {
            if (MAGAS.contains(classe)) {
                assertThat(total).as(classe).isGreaterThanOrEqualTo(3);
            } else {
                assertThat(total).as(classe).isGreaterThanOrEqualTo(2);
            }
        });
        Set<String> comAtaque = habilidadesProntas.get().stream()
                .filter(h -> h.nivelMinimo() == 1 && h.tags().contains("ataque") && h.custoEssencia() == null)
                .flatMap(h -> h.classes().stream()).collect(Collectors.toSet());
        List<String> devemTer = classesProntas.get().stream()
                .filter(c -> c.insolita() || bonus(c, "B.B.M") > bonus(c, "B.B.A"))
                .map(DefaultClassesProntasProvider.Classe::nome).toList();
        assertThat(devemTer).isNotEmpty();
        assertThat(comAtaque).containsAll(devemTer);
    }

    private static double bonus(DefaultClassesProntasProvider.Classe classe, String nome) {
        return classe.bonus().stream().filter(b -> b.bonus().equals(nome))
                .mapToDouble(b -> b.valorPorNivel().doubleValue()).sum();
    }

    @Test
    @DisplayName("As cinco trocas levam bônus e aptidões da classe nova, mantêm itens e vantagens e não repetem")
    void trocaAsFichas() {
        Long jogo = jogoComoNoAr();
        Map<Long, String> esperadas = Map.of(
                ficha(jogo, "Guerreiro", "Atlas"), "Guerreiro Atlas",
                ficha(jogo, "Guerreiro", "Ikarúz"), "Dialteruz",
                ficha(jogo, "Guerreiro", "Anakarys"), "Kyrie",
                ficha(jogo, "Necromante", "Anakarys"), "Ceifador Sombrio",
                ficha(jogo, "Fauno (Herdeiro)", "Karzarcryer"), "Lignus");
        Long fora = ficha(jogo, "Mago", "Humano");
        Long morta = ficha(jogo, "Guerreiro", "Atlas");
        jdbc.update("update fichas set status = 'MORTA' where id = ?", morta);
        Long ativa = esperadas.keySet().iterator().next();
        jdbc.update("update fichas set status = 'ATIVA' where id = ?", ativa);
        // No ar as fichas não têm habilidade nenhuma
        jdbc.update("delete from ficha_habilidades");
        Map<Long, String> antes = esperadas.keySet().stream().collect(Collectors.toMap(f -> f, this::guardado));
        assertThat(antes.values()).allSatisfy(g -> assertThat(g).isNotBlank());

        subir();

        esperadas.forEach((ficha, classe) -> {
            assertThat(classeDa(ficha)).isEqualTo(classe);
            assertThat(aptidoesDaFicha(ficha)).as(classe).isNotEmpty()
                    .containsExactlyInAnyOrderEntriesOf(aptidoesDaClasse(jogo, classe));
            assertThat(guardado(ficha)).isEqualTo(antes.get(ficha));
            assertThat(habilidadesDa(ficha)).as(classe).containsExactlyInAnyOrderElementsOf(iniciais(classe));
        });
        assertThat(classeDa(morta)).isEqualTo("Guerreiro Atlas");
        assertThat(habilidadesDa(morta)).isEmpty();
        assertThat(classeDa(fora)).isEqualTo("Mago");
        assertThat(classes(jogo)).hasSize(27).contains("Mago");
        // As 26, mais as antigas do Mago, que continua no jogo
        assertThat(contar("habilidade_config", jogo)).isEqualTo(314 + habilidadesProntas.anteriores().stream()
                .filter(h -> h.classes().equals(List.of("Mago"))).count());
        assertThat(habilidadesDa(fora)).isNotEmpty();

        String depois = conteudo(jogo);
        jdbc.update("update jogos set classes_comuns_retiradas_em = null where id = ?", jogo);
        subir();
        assertThat(conteudo(jogo)).isEqualTo(depois);
    }

    @Test
    @DisplayName("Item só das classes que saíram sai; o que uma ficha usa fica")
    void itensDasClasses() {
        Long jogo = jogoComoNoAr();
        List<Long> itens = jdbc.queryForList("select id from item_configs i where jogo_id = ? and not exists "
                + "(select 1 from item_requisitos r where r.item_config_id = i.id) and not exists "
                + "(select 1 from classe_equipamentos_iniciais e where e.item_config_id = i.id) "
                + "order by id limit 2", Long.class, jogo);
        for (Long item : itens) {
            jdbc.update("insert into item_requisitos (item_config_id, tipo, alvo) values (?, 'CLASSE', 'Monge')", item);
        }
        Long ficha = ficha(jogo, "Guerreiro", "Atlas");
        jdbc.update("insert into ficha_itens (ficha_id, item_config_id, nome, equipado, quantidade, created_at, "
                + "updated_at) values (?, ?, 'Guardado', false, 1, current_timestamp, current_timestamp)",
                ficha, itens.get(1));

        subir();

        assertThat(jdbc.queryForObject("select deleted_at is null from item_configs where id = ?", Boolean.class,
                itens.get(0))).isFalse();
        assertThat(jdbc.queryForObject("select deleted_at is null from item_configs where id = ?", Boolean.class,
                itens.get(1))).isTrue();
    }

    /** Como está no ar: as 26, mais as 12 com as habilidades delas, as 23 no nível 3 e sem as 14 novas. */
    private Long jogoComoNoAr() {
        Long jogo = novoJogo();
        for (String nova : List.of("Frasco de Cola", "Asa de Luz", "Tinta nos Olhos", "Olho de Avaliador",
                "Aceite, É de Coração", "Dardo da Odisseia", "Reversum Intentio", "Ferrum Di'umbra", "Lancea Yarun", "Manus Luminar", "Kiba no Celesta", "Corte do Códice", "Scriptum Vulnera", "Chamado de Oblivion")) {
            jdbc.update("delete from habilidade_config where jogo_id = ? and nome = ?", jogo, nova);
        }
        jdbc.update("update habilidade_config set nivel_minimo = 3 where jogo_id = ? and nivel_minimo = 1 and nome in "
                + "('Vínculo Vitalis', 'Vinculum Sempiternum', 'Toque da Eternidade', 'Colete em Desonra', "
                + "'Arma Ikarúz')", jogo);
        Jogo dono = jogos.findById(jogo).orElseThrow();
        Map<String, Long> idPorClasse = initializer.criarClassesProntas(dono, fabrica.get(),
                        List.<DefaultKitsProvider.ItemDeKit>of()).stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, ClassePersonagem::getId));
        int ordem = 1000;
        for (var antiga : habilidadesProntas.anteriores()) {
            if (jdbc.queryForObject("select count(*) from habilidade_config where jogo_id = ? and nome = ?",
                    Integer.class, jogo, antiga.nome()) > 0) {
                continue;
            }
            habilidadeRepository.save(HabilidadeConfig.builder().jogo(dono).nome(antiga.nome())
                    .classeIds(new ArrayList<>(antiga.classes().stream().map(idPorClasse::get).toList()))
                    .nivelMinimo(antiga.nivelMinimo()).ordemExibicao(++ordem).build());
        }
        jdbc.update("update jogos set classes_comuns_retiradas_em = null where id = ?", jogo);
        return jogo;
    }

    private Long novoJogo() {
        entrar();
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build()).getId();
    }

    private Long ficha(Long jogo, String classe, String raca) {
        entrar();
        return fichaService.criar(new CreateFichaRequest(jogo, classe + " " + raca, null,
                jdbc.queryForObject("select id from racas where jogo_id = ? and nome = ?", Long.class, jogo, raca),
                jdbc.queryForObject("select id from classes_personagem where jogo_id = ? and nome = ?", Long.class,
                        jogo, classe), null, null, null, true)).getId();
    }

    private String classeDa(Long ficha) {
        return jdbc.queryForObject("select c.nome from fichas f join classes_personagem c on c.id = f.classe_id "
                + "where f.id = ?", String.class, ficha);
    }

    /** Itens e vantagens: o que a troca não mexe. */
    private String guardado(Long ficha) {
        return jdbc.queryForList("select item_config_id, quantidade from ficha_itens where ficha_id = ? order by id",
                ficha).toString() + jdbc.queryForList("select vantagem_config_id, nivel_atual from ficha_vantagens "
                + "where ficha_id = ? order by id", ficha);
    }

    private Map<String, Integer> aptidoesDaFicha(Long ficha) {
        return jdbc.queryForList("select c.nome, a.classe from ficha_aptidoes a join aptidao_config c "
                        + "on c.id = a.aptidao_config_id where a.ficha_id = ? and a.classe <> 0", ficha).stream()
                .collect(Collectors.toMap(l -> (String) l.get("nome"), l -> ((Number) l.get("classe")).intValue()));
    }

    private Map<String, Integer> aptidoesDaClasse(Long jogo, String classe) {
        return jdbc.queryForList("select a.nome, b.bonus from classe_aptidao_bonus b join aptidao_config a "
                        + "on a.id = b.aptidao_id join classes_personagem c on c.id = b.classe_id "
                        + "where c.jogo_id = ? and c.nome = ? and b.deleted_at is null and b.bonus <> 0", jogo, classe)
                .stream()
                .collect(Collectors.toMap(l -> (String) l.get("nome"), l -> ((Number) l.get("bonus")).intValue()));
    }

    private List<String> habilidadesDa(Long ficha) {
        return jdbc.queryForList("select h.nome from ficha_habilidades f join habilidade_config h "
                + "on h.id = f.habilidade_config_id where f.ficha_id = ? and f.deleted_at is null", String.class, ficha);
    }

    private List<String> iniciais(String classe) {
        return habilidadesProntas.get().stream().filter(h -> h.nivelMinimo() == 1 && h.classes().contains(classe))
                .map(DefaultHabilidadesProvider.Habilidade::nome).toList();
    }

    private List<String> classes(Long jogo) {
        return jdbc.queryForList("select nome from classes_personagem where jogo_id = ? and deleted_at is null",
                String.class, jogo);
    }

    private long contar(String tabela, Long jogo) {
        return jdbc.queryForObject("select count(*) from " + tabela + " where jogo_id = ? and deleted_at is null",
                Long.class, jogo);
    }

    private String conteudo(Long jogo) {
        return classes(jogo).stream().sorted().toList().toString() + contar("habilidade_config", jogo)
                + contar("item_configs", jogo)
                + jdbc.queryForList("select h.ficha_id, h.habilidade_config_id from ficha_habilidades h "
                        + "join fichas f on f.id = h.ficha_id where f.jogo_id = ? and h.deleted_at is null "
                        + "order by h.id", jogo);
    }

    private void subir() {
        SecurityContextHolder.clearContext();
        subida.run(null);
    }

    private void entrar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
