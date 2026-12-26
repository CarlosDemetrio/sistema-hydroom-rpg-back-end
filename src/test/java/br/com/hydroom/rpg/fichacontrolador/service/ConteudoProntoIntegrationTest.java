package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.ConteudoProntoRunner;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultKitsProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaHabilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
    @Autowired private JogoRepository jogos;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private DefaultClassesProvider fabrica;
    @Autowired private DefaultKitsProvider kitsDeFabrica;
    @Autowired private DefaultClassesProntasProvider prontas;
    @Autowired private DefaultHabilidadesProvider habilidadesProntas;
    @Autowired private GameConfigInitializerService initializer;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private HabilidadeConfigRepository habilidadeRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaHabilidadeRepository fichaHabilidadeRepository;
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
    @DisplayName("Jogo antigo fica com as 38 classes e as 456 habilidades, com os mesmos ids nas 12")
    void jogoAntigo() {
        Long jogo = jogoAntigo(kitsDeFabrica.getDefaultKits());
        Map<String, Long> antes = idsDasClasses(jogo);
        long versao = versao(jogo);

        subir();

        assertThat(classes(jogo)).hasSize(38);
        assertThat(idsDasClasses(jogo)).containsAllEntriesOf(antes);
        assertThat(nomesDasHabilidades(jogo)).hasSize(456).containsExactlyInAnyOrderElementsOf(
                habilidadesProntas.get().stream().map(DefaultHabilidadesProvider.Habilidade::nome).toList());
        assertThat(versao(jogo)).isGreaterThan(versao);
        for (var pronta : prontas.get()) {
            assertThat(descricao(jogo, pronta.nome())).as(pronta.nome()).isEqualTo(pronta.descricao());
            assertThat(kit(jogo, pronta.nome())).as("kit " + pronta.nome()).containsExactlyInAnyOrderElementsOf(
                    linhas(prontas.kits(), pronta.nome()));
        }
    }

    @Test
    @DisplayName("Ficha ativa fica igual: só os bônus e aptidões da classe mudam, e o digitado pelo Mestre fica")
    void fichaAtiva() {
        Long jogo = jogoAntigo(kitsDeFabrica.getDefaultKits());
        entrar();
        Long ficha = fichaService.criar(new CreateFichaRequest(jogo, "Antiga", null,
                jdbc.queryForObject("select id from racas where jogo_id = ? and nome = 'Humano'", Long.class, jogo),
                idsDasClasses(jogo).get("Guerreiro"), null, null, null, true)).getId();
        fichaService.recalcularFicha(ficha);
        assertThat(daClasse(ficha, "Guarda")).isEqualTo(3);
        jdbc.update("update ficha_aptidoes set classe = 5 where ficha_id = ? and aptidao_config_id = "
                + "(select id from aptidao_configs where jogo_id = ? and nome = 'Diplomacia')", ficha, jogo);
        String antes = retrato(ficha);

        subir();

        assertThat(retrato(ficha)).isEqualTo(antes);
        assertThat(daClasse(ficha, "Guarda")).isZero();
        assertThat(daClasse(ficha, "Atletismo")).isEqualTo(4);
        assertThat(daClasse(ficha, "Diplomacia")).isEqualTo(5);
    }

    @Test
    @DisplayName("Bônus que o Mestre mudou fica; descrição e kit trocam; a classe apagada não volta")
    void parteAlteradaEClasseApagada() {
        Long jogo = jogoAntigo(kitsDeFabrica.getDefaultKits());
        Long mago = idsDasClasses(jogo).get("Mago");
        jdbc.update("update classe_bonus set valor_por_nivel = 9 where classe_id = ?", mago);
        jdbc.update("update classes_personagem set deleted_at = current_timestamp where jogo_id = ? and nome = 'Monge'",
                jogo);

        subir();

        assertThat(jdbc.queryForList("select distinct valor_por_nivel from classe_bonus where classe_id = ?",
                Integer.class, mago)).containsExactly(9);
        assertThat(descricao(jogo, "Mago")).isEqualTo(pronta("Mago").descricao());
        assertThat(kit(jogo, "Mago")).containsExactlyInAnyOrderElementsOf(linhas(prontas.kits(), "Mago"));
        assertThat(classes(jogo)).hasSize(37).doesNotContain("Monge");
    }

    @Test
    @DisplayName("Habilidade antiga editada e outra em uso por ficha ficam, com a corrente delas")
    void habilidadeEditadaEEmUso() {
        Long jogo = jogoAntigo(kitsDeFabrica.getDefaultKits());
        var antigas = habilidadesProntas.anteriores();
        var evolucao = antigas.stream().filter(a -> a.evoluiDe() != null).findFirst().orElseThrow();
        var editada = antigas.stream()
                .filter(a -> a.evoluiDe() == null && !a.nome().equals(evolucao.evoluiDe())).findFirst().orElseThrow();
        jdbc.update("update habilidade_config set descricao = 'do Mestre' where jogo_id = ? and nome = ?",
                jogo, editada.nome());
        entrar();
        Long ficha = fichaService.criar(new CreateFichaRequest(jogo, "Com habilidade", null, null, null,
                null, null, null, true)).getId();
        fichaHabilidadeRepository.save(FichaHabilidade.builder()
                .ficha(fichaRepository.getReferenceById(ficha))
                .habilidadeConfig(habilidadeRepository.getReferenceById(idDaHabilidade(jogo, evolucao.nome())))
                .build());

        subir();

        assertThat(nomesDasHabilidades(jogo)).contains(editada.nome(), evolucao.nome(), evolucao.evoluiDe())
                .hasSize(456 + 3);
    }

    @Test
    @DisplayName("Segunda subida, depois de o Mestre editar uma habilidade e apagar outra: nada muda")
    void segundaSubida() {
        Long jogo = jogoAntigo(kitsDeFabrica.getDefaultKits());
        subir();
        jdbc.update("update habilidade_config set descricao = 'do Mestre' where jogo_id = ? and nome = ?",
                jogo, habilidadesProntas.get().get(0).nome());
        jdbc.update("update habilidade_config set deleted_at = current_timestamp where jogo_id = ? and nome = ?",
                jogo, habilidadesProntas.get().get(habilidadesProntas.get().size() - 1).nome());
        String antes = conteudoDoJogo(jogo);

        subir();

        assertThat(conteudoDoJogo(jogo)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Kit da primeira versão também é trocado; item apagado pelo Mestre não volta")
    void kitAntigoEItemApagado() {
        Long jogo = jogoAntigo(prontas.kitsDaPrimeiraVersao());
        Set<String> antigos = prontas.kitsDaPrimeiraVersao().stream().map(DefaultKitsProvider.ItemDeKit::item)
                .collect(Collectors.toSet());
        antigos.addAll(kitsDeFabrica.getDefaultKits().stream().map(DefaultKitsProvider.ItemDeKit::item).toList());
        List<String> soNovos = prontas.kits().stream().map(DefaultKitsProvider.ItemDeKit::item)
                .filter(i -> !antigos.contains(i)).distinct().toList();
        String apagado = soNovos.get(0);
        String nuncaExistiu = soNovos.get(1);
        jdbc.update("update item_configs set deleted_at = current_timestamp where jogo_id = ? and nome = ?",
                jogo, apagado);
        Long item = jdbc.queryForObject("select id from item_configs where jogo_id = ? and nome = ?", Long.class,
                jogo, nuncaExistiu);
        for (String tabela : List.of("item_efeitos", "item_requisitos", "kit_item")) {
            jdbc.update("delete from " + tabela + " where item_config_id = ?", item);
        }
        jdbc.update("delete from item_configs where id = ?", item);

        subir();

        assertThat(jdbc.queryForList("select nome from item_configs where jogo_id = ? and deleted_at is null",
                String.class, jogo)).contains(nuncaExistiu).doesNotContain(apagado);
        assertThat(kit(jogo, "Guerreiro")).containsExactlyInAnyOrderElementsOf(
                linhas(prontas.kits(), "Guerreiro").stream().filter(l -> !l.startsWith(apagado + "|")).toList());
    }

    @Test
    @DisplayName("Erro num jogo desfaz só o dele, não atrapalha o outro e é tentado na subida seguinte")
    void falhaEmUmDeDois() {
        Long comFalha = jogoAntigo(kitsDeFabrica.getDefaultKits());
        Long outro = jogoAntigo(kitsDeFabrica.getDefaultKits());
        String antes = conteudoDoJogo(comFalha);
        doAnswer(chamada -> {
            chamada.callRealMethod();
            throw new IllegalStateException("falha de propósito");
        }).when(habilidades).criarPadrao(argThat((Jogo j) -> j != null && j.getId().equals(comFalha)), any());

        subir();

        assertThat(conteudoDoJogo(comFalha)).isEqualTo(antes);
        assertThat(classes(outro)).hasSize(38);

        reset(habilidades);
        subir();

        assertThat(classes(comFalha)).hasSize(38);
        assertThat(nomesDasHabilidades(comFalha)).hasSize(456);
    }

    /** Como o jogo estava antes: as 12 classes de fábrica, o kit dado e as 156 habilidades, sem as marcas. */
    private Long jogoAntigo(List<DefaultKitsProvider.ItemDeKit> kits) {
        entrar();
        Long jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build())
                .getId();
        jdbc.update("update habilidade_config set evolui_de_id = null where jogo_id = ?", jogo);
        jdbc.update("delete from habilidade_config where jogo_id = ?", jogo);
        for (Long id : jdbc.queryForList("select id from classes_personagem where jogo_id = ?", Long.class, jogo)) {
            for (String tabela : List.of("classe_bonus", "classe_aptidao_bonus", "classe_equipamentos_iniciais")) {
                jdbc.update("delete from " + tabela + " where classe_id = ?", id);
            }
            for (String tabela : List.of("classe_pontos_config", "classe_vantagem_predefinida")) {
                jdbc.update("delete from " + tabela + " where classe_personagem_id = ?", id);
            }
            jdbc.update("delete from classes_personagem where id = ?", id);
        }
        Jogo dono = jogos.findById(jogo).orElseThrow();
        List<ClassePersonagem> criadas = initializer.criarClassesProntas(dono, fabrica.get(), kits);
        Map<String, Long> idPorClasse = criadas.stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, ClassePersonagem::getId));
        Map<String, HabilidadeConfig> porNome = new HashMap<>();
        int ordem = 0;
        for (var antiga : habilidadesProntas.anteriores()) {
            porNome.put(antiga.nome(), habilidadeRepository.save(HabilidadeConfig.builder()
                    .jogo(dono).nome(antiga.nome()).descricao(antiga.descricao()).danoEfeito(antiga.danoEfeito())
                    .custoEssencia(HabilidadeConfigService.semZero(antiga.custoEssencia()))
                    .tags(Tags.limpar(antiga.tags()))
                    .classeIds(new ArrayList<>(antiga.classes().stream().map(idPorClasse::get).toList()))
                    .nivelMinimo(antiga.nivelMinimo())
                    .evoluiDe(antiga.evoluiDe() == null ? null : porNome.get(antiga.evoluiDe()))
                    .ordemExibicao(++ordem)
                    .build()));
        }
        jdbc.update("update jogos set habilidades_prontas_em = null, classes_raciais_prontas_em = null where id = ?",
                jogo);
        return jogo;
    }

    private DefaultClassesProntasProvider.Classe pronta(String nome) {
        return prontas.get().stream().filter(c -> c.nome().equals(nome)).findFirst().orElseThrow();
    }

    private static List<String> linhas(List<DefaultKitsProvider.ItemDeKit> kits, String classe) {
        return kits.stream().filter(k -> k.classe().equals(classe))
                .map(k -> k.item() + "|" + k.grupo() + "|" + k.quantidade()).toList();
    }

    private List<String> kit(Long jogo, String classe) {
        return jdbc.query("select i.nome, e.grupo_escolha, e.quantidade from classe_equipamentos_iniciais e "
                        + "join classes_personagem c on c.id = e.classe_id join item_configs i on i.id = e.item_config_id "
                        + "where c.jogo_id = ? and c.nome = ? and e.deleted_at is null",
                (r, n) -> r.getString(1) + "|" + r.getObject(2) + "|" + r.getInt(3), jogo, classe);
    }

    private String descricao(Long jogo, String classe) {
        return jdbc.queryForObject("select descricao from classes_personagem where jogo_id = ? and nome = ?",
                String.class, jogo, classe);
    }

    private List<String> classes(Long jogo) {
        return jdbc.queryForList("select nome from classes_personagem where jogo_id = ? and deleted_at is null",
                String.class, jogo);
    }

    private Map<String, Long> idsDasClasses(Long jogo) {
        return jdbc.queryForList("select nome, id from classes_personagem where jogo_id = ?", jogo).stream()
                .collect(Collectors.toMap(l -> (String) l.get("nome"), l -> (Long) l.get("id")));
    }

    private List<String> nomesDasHabilidades(Long jogo) {
        return jdbc.queryForList("select nome from habilidade_config where jogo_id = ? and deleted_at is null",
                String.class, jogo);
    }

    private Long idDaHabilidade(Long jogo, String nome) {
        return jdbc.queryForObject("select id from habilidade_config where jogo_id = ? and nome = ?", Long.class,
                jogo, nome);
    }

    private String conteudoDoJogo(Long jogo) {
        return Set.of("classes_personagem", "habilidade_config").stream().sorted()
                .map(t -> jdbc.queryForList("select * from " + t + " where jogo_id = ? order by id", jogo).toString())
                .collect(Collectors.joining())
                + jdbc.queryForObject("select versao_regras from jogos where id = ?", Long.class, jogo);
    }

    /** Classe, atributos, vida e itens: o que a carga não pode mexer. */
    private String retrato(Long ficha) {
        return jdbc.queryForObject("select classe_id from fichas where id = ?", Long.class, ficha)
                + jdbc.queryForList("select atributo_config_id, base, nivel, outros, total from ficha_atributos "
                        + "where ficha_id = ? order by atributo_config_id", ficha).toString()
                + jdbc.queryForList("select vida_total from ficha_vida where ficha_id = ?", ficha)
                + jdbc.queryForList("select id, item_config_id, quantidade from ficha_itens where ficha_id = ? "
                        + "order by id", ficha);
    }

    private int daClasse(Long ficha, String aptidao) {
        return jdbc.queryForObject("select a.classe from ficha_aptidoes a join aptidao_configs c "
                + "on c.id = a.aptidao_config_id where a.ficha_id = ? and c.nome = ?", Integer.class, ficha, aptidao);
    }

    private long versao(Long jogo) {
        return jdbc.queryForObject("select versao_regras from jogos where id = ?", Long.class, jogo);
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
