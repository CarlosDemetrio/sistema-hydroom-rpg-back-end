package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProntasProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.RacaClassePermitida;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaClassePermitidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ClasseConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Classes exclusivas de raça")
class ClasseDaRacaIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private ClasseConfiguracaoService cadastro;
    @Autowired private ConfiguracaoClasseRepository classes;
    @Autowired private ConfiguracaoRacaRepository racas;
    @Autowired private RacaClassePermitidaRepository permitidas;
    @Autowired private HabilidadeConfigRepository habilidades;
    @Autowired private DefaultHabilidadesProvider prontas;
    @Autowired private DefaultClassesProntasProvider raciais;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private ConfigExportImportService exportacao;
    @Autowired private org.springframework.jdbc.core.JdbcTemplate jdbc;

    private Jogo jogo;
    /** A primeira classe do arquivo, uma raça dela, uma que não é e a primeira classe de todas. */
    private String exclusiva;
    private String daRaca;
    private String deFora;
    private String comum;
    private String soPara;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Raças " + UUID.randomUUID()).build());
        sincronizar();
        var primeira = raciais.get().stream().filter(c -> !c.racas().isEmpty()).findFirst().orElseThrow();
        exclusiva = primeira.nome();
        daRaca = primeira.racas().get(0);
        deFora = racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream().map(Raca::getNome)
                .filter(r -> !primeira.racas().contains(r)).findFirst().orElseThrow();
        soPara = "Classe '" + exclusiva + "' é só para: "
                + primeira.racas().stream().sorted().collect(Collectors.joining(", "));
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Jogo novo tem as classes e habilidades dos arquivos, as de raça restritas e completas")
    void jogoNovo() {
        Map<String, ClassePersonagem> doJogo = classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .collect(Collectors.toMap(ClassePersonagem::getNome, c -> c));
        List<HabilidadeConfig> todas = habilidades.findByJogoIdOrderByOrdemExibicao(jogo.getId());

        assertThat(doJogo).hasSize(26);
        assertThat(todas).hasSize(314);
        assertThat(todas).hasSize(prontas.get().size());
        for (ClassePersonagem classe : doJogo.values()) {
            assertThat(todas).filteredOn(h -> h.getClasseIds().contains(classe.getId()))
                    .as("habilidades de " + classe.getNome())
                    .hasSize((int) prontas.get().stream().filter(p -> p.classes().contains(classe.getNome())).count());
        }
        assertThat(doJogo.values()).filteredOn(c -> !c.getRacaIds().isEmpty()).hasSize(18);
        assertThat(doJogo.values()).filteredOn(c -> Boolean.TRUE.equals(c.getInsolita())).hasSize(10);
        for (var pronta : raciais.get()) {
            ClassePersonagem classe = doJogo.get(pronta.nome());
            assertThat(classe.getRacaIds()).as(pronta.nome())
                    .containsExactlyInAnyOrderElementsOf(pronta.racas().stream().map(r -> raca(r).getId()).toList());
            assertThat(contar("ClasseEquipamentoInicial e", "e.classe", classe)).as("kit " + pronta.nome())
                    .isEqualTo(pronta.kit().fixos().size() + pronta.kit().grupos().stream().mapToInt(List::size).sum());
            assertThat(contar("ClasseBonus e", "e.classe", classe)).as("bônus " + pronta.nome())
                    .isEqualTo(pronta.bonus().size());
            assertThat(contar("ClasseAptidaoBonus e", "e.classe", classe)).as("aptidões " + pronta.nome())
                    .isEqualTo(pronta.aptidoes().size());
            assertThat(contar("ClasseVantagemPreDefinida e", "e.classePersonagem", classe))
                    .as("vantagens " + pronta.nome()).isEqualTo(pronta.vantagens().size());
            assertThat(contar("ClassePontosConfig e", "e.classePersonagem", classe))
                    .as("pontos " + pronta.nome()).isEqualTo(pronta.pontos().niveis().size());
        }
    }

    @Test
    @DisplayName("A raça da classe cria a ficha, outra é recusada, e raça sem restrição aceita as comuns")
    void criacao() {
        assertThat(criar(daRaca, exclusiva).getId()).isNotNull();
        assertThatThrownBy(() -> criar(deFora, exclusiva))
                .isInstanceOf(BusinessException.class)
                .hasMessage(soPara);
        assertThat(criar(deFora, comum()).getId()).isNotNull();
    }

    @Test
    @DisplayName("Raça que só permite uma classe comum recusa a exclusiva até para ela mesma")
    void asDuasPrecisamAceitar() {
        permitidas.save(RacaClassePermitida.builder().raca(raca(daRaca)).classe(classe(comum())).build());
        sincronizar();

        assertThatThrownBy(() -> criar(daRaca, exclusiva))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Classe '" + exclusiva + "' não é permitida para a raça '" + daRaca + "'");
    }

    @Test
    @DisplayName("Trocar a raça de uma ficha de classe exclusiva é recusado; mudar o nome, não")
    void troca() {
        Long ficha = criar(daRaca, exclusiva).getId();
        sincronizar();

        fichaService.atualizar(ficha, mudanca("Outro nome", null));
        sincronizar();

        assertThatThrownBy(() -> fichaService.atualizar(ficha, mudanca(null, raca(deFora).getId())))
                .isInstanceOf(BusinessException.class)
                .hasMessage(soPara);
    }

    @Test
    @DisplayName("O Mestre restringe uma classe em uso: a ficha continua salvando")
    void restringirEmUso() {
        Long ficha = criar(deFora, comum()).getId();
        cadastro.ligar(classe(comum()), jogo.getId(), List.of(raca(daRaca).getId()));
        sincronizar();

        Ficha salva = fichaService.atualizar(ficha, mudanca("Segue salvando", null));

        assertThat(salva.getNome()).isEqualTo("Segue salvando");
    }

    @Test
    @DisplayName("Excluir as raças da classe não a abre para ninguém e o texto não as cita")
    void racaExcluida() {
        raciais.get().stream().filter(c -> c.nome().equals(exclusiva)).findFirst().orElseThrow()
                .racas().forEach(nome -> raca(nome).delete());
        sincronizar();

        assertThat(classe(exclusiva).getRacaIds()).isNotEmpty();
        assertThatThrownBy(() -> criar(deFora, exclusiva))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Classe '" + exclusiva + "' é só para: nenhuma raça deste jogo");
    }

    @Test
    @DisplayName("Ligar: raça de outro jogo é 404; nulo mantém, lista vazia limpa e não repete")
    void ligar() {
        ClassePersonagem classe = classe(comum());
        Long raca = raca(daRaca).getId();

        assertThatThrownBy(() -> cadastro.ligar(classe, jogo.getId(), List.of(-1L)))
                .isInstanceOf(ResourceNotFoundException.class);
        cadastro.ligar(classe, jogo.getId(), List.of(raca, raca));
        assertThat(classe.getRacaIds()).containsExactly(raca);
        cadastro.ligar(classe, jogo.getId(), null);
        assertThat(classe.getRacaIds()).containsExactly(raca);
        cadastro.ligar(classe, jogo.getId(), List.of());
        assertThat(classe.getRacaIds()).isEmpty();
    }

    @Test
    @DisplayName("Classe insólita: o jogador leva 403 ao criar e ao trocar; o Mestre a põe e o jogador salva")
    void insolita() {
        var mestre = SecurityContextHolder.getContext().getAuthentication();
        Usuario jogador = usuarioRepository.save(Usuario.builder().nome("Jogador")
                .email(UUID.randomUUID() + "@test.com").provider("google").providerId(UUID.randomUUID().toString())
                .role("JOGADOR").build());
        entityManager.persist(JogoParticipante.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        sincronizar();
        String recusa = "Classe 'Kyrie' é insólita: só o Mestre a concede.";

        entrar(jogador);
        assertThatThrownBy(() -> criar(deFora, "Kyrie", false))
                .isInstanceOf(ForbiddenException.class).hasMessage(recusa);
        Long ficha = criar(deFora, comum(), false).getId();
        sincronizar();
        Long kyrie = classe("Kyrie").getId();
        assertThatThrownBy(() -> fichaService.atualizar(ficha, mudancaDeClasse(kyrie)))
                .isInstanceOf(ForbiddenException.class).hasMessage(recusa);
        sincronizar();

        SecurityContextHolder.getContext().setAuthentication(mestre);
        fichaService.atualizar(ficha, mudancaDeClasse(kyrie));
        sincronizar();

        entrar(jogador);
        Ficha salva = fichaService.atualizar(ficha, mudanca("Segue salvando", null));
        assertThat(salva.getNome()).isEqualTo("Segue salvando");
        assertThat(salva.getClasse().getId()).isEqualTo(kyrie);
    }

    @Test
    @DisplayName("O Atlas aceita as 4 classes dele e nenhuma outra comum")
    void atlas() {
        List<String> aceitas = raciais.get().stream()
                .filter(c -> !c.insolita() && (c.racas().isEmpty() || c.racas().contains("Atlas")))
                .map(DefaultClassesProntasProvider.Classe::nome).toList();

        assertThat(aceitas).hasSize(4);
        aceitas.forEach(nome -> assertThat(criar("Atlas", nome).getId()).isNotNull());
    }

    @Test
    @DisplayName("Copiar o jogo e exportar e importar mantêm a insólita")
    void copiasMantemInsolita() {
        Jogo copia = duplicacao.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());
        sincronizar();
        assertThat(insolitas(copia.getId())).hasSize(10).contains("Kyrie");

        ConfigExportResponse arquivo = exportacao.exportar(jogo.getId());
        jdbc.update("update classes_personagem set nome = 'Outra' where jogo_id = ? and nome = 'Kyrie'", copia.getId());
        sincronizar();
        exportacao.importar(copia.getId(),
                new tools.jackson.databind.ObjectMapper().convertValue(arquivo, ConfigImportRequest.class));
        sincronizar();

        assertThat(insolitas(copia.getId())).contains("Kyrie");
    }

    private List<String> insolitas(Long jogoId) {
        return classes.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(c -> Boolean.TRUE.equals(c.getInsolita())).map(ClassePersonagem::getNome).toList();
    }

    private static void entrar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }

    private static UpdateFichaRequest mudancaDeClasse(Long classeId) {
        return new tools.jackson.databind.ObjectMapper().convertValue(Map.of("classeId", classeId),
                UpdateFichaRequest.class);
    }

    private Ficha criar(String raca, String classe) {
        return criar(raca, classe, true);
    }

    private Ficha criar(String raca, String classe, boolean npc) {
        return fichaService.criar(new CreateFichaRequest(jogo.getId(), "Ficha " + UUID.randomUUID(), null, raca(raca).getId(),
                classe(classe).getId(), null, null, null, npc));
    }

    private static UpdateFichaRequest mudanca(String nome, Long racaId) {
        return new tools.jackson.databind.ObjectMapper().convertValue(
                java.util.stream.Stream.of(Map.entry("nome", String.valueOf(nome)), Map.entry("racaId", String.valueOf(racaId)))
                        .filter(e -> !e.getValue().equals("null"))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)),
                UpdateFichaRequest.class);
    }

    /** O padrão já não traz classe de qualquer raça que o jogador possa escolher: o caso cria a sua. */
    private String comum() {
        if (comum == null) {
            comum = "Aventureiro";
            classes.save(ClassePersonagem.builder().jogo(jogo).nome(comum).build());
            sincronizar();
        }
        return comum;
    }

    private ClassePersonagem classe(String nome) {
        return classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals(nome)).findFirst().orElseThrow();
    }

    private Raca raca(String nome) {
        return racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(r -> r.getNome().equals(nome)).findFirst().orElseThrow();
    }

    private long contar(String de, String campo, ClassePersonagem classe) {
        return entityManager.createQuery("select count(e) from " + de + " where " + campo + " = :classe", Long.class)
                .setParameter("classe", classe).getSingleResult();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
