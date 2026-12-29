package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("JogoDuplicacaoService — Testes de Integração")
class JogoDuplicacaoServiceIntegrationTest {

    @Autowired private JogoDuplicacaoService jogoDuplicacaoService;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private JogoParticipanteRepository jogoParticipanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private JogoService jogoService;
    @Autowired private EntityManager entityManager;
    @Autowired private RegrasJogoRepository regrasJogoRepository;
    @Autowired private PartesDoJogoService partesDoJogoService;

    private static final AtomicInteger counter = new AtomicInteger();

    private Usuario mestre;
    private Jogo jogoOrigem;

    @BeforeEach
    void setUp() {
        int id = counter.incrementAndGet();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Dup " + id)
                .email("mestre-dup-" + id + "@test.com")
                .provider("google")
                .providerId("google-dup-" + id)
                .build());

        setAuthentication(mestre.getEmail(), "ROLE_MESTRE");

        jogoOrigem = jogoRepository.save(Jogo.builder().nome("Jogo Original").jogoAtivo(true).build());
        jogoParticipanteRepository.save(JogoParticipante.builder()
                .jogo(jogoOrigem).usuario(mestre).role(RoleJogo.MESTRE)
                .status(StatusParticipante.APROVADO).build());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("deve duplicar jogo criando novo com mesmo nome do mestre como participante")
    void deveDuplicarJogoComNovoNome() {
        Jogo novo = jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Jogo Cópia");

        assertThat(novo).isNotNull();
        assertThat(novo.getId()).isNotEqualTo(jogoOrigem.getId());
        assertThat(novo.getNome()).isEqualTo("Jogo Cópia");
    }

    @Test
    @DisplayName("deve criar participação do mestre no novo jogo")
    void deveCriarParticipacaoMestreNoNovoJogo() {
        Jogo novo = jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Cópia");

        boolean mestreParticipa = jogoParticipanteRepository
                .existsByJogoIdAndUsuarioIdAndRoleAndStatus(novo.getId(), mestre.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        assertThat(mestreParticipa).isTrue();
    }

    @Test
    @DisplayName("deve copiar atributos do jogo original para o novo jogo")
    void deveCopiarAtributosParaNovoJogo() {
        atributoRepository.save(AtributoConfig.builder()
                .jogo(jogoOrigem).nome("Força").abreviacao("FOR").ordemExibicao(1).build());

        Jogo novo = jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Cópia Com Configs");

        List<AtributoConfig> atributos = atributoRepository.findByJogoIdOrderByOrdemExibicao(novo.getId());
        assertThat(atributos).hasSize(1);
        assertThat(atributos.get(0).getNome()).isEqualTo("Força");
    }

    @Test
    @DisplayName("deve lançar ForbiddenException se usuário não for Mestre do jogo")
    void deveLancarErroSeNaoForMestre() {
        int id = counter.incrementAndGet();
        Usuario jogador = usuarioRepository.save(Usuario.builder()
                .nome("Jogador " + id).email("jogador-" + id + "@test.com")
                .provider("google").providerId("g-j-" + id).build());

        setAuthentication(jogador.getEmail(), "ROLE_JOGADOR");

        assertThatThrownBy(() -> jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Tentativa"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("jogo duplicado deve ter a mesma contagem de cada tipo de configuração da origem")
    void deveCopiarTodasAsConfiguracoesDoJogoPadrao() {
        Jogo origem = jogoService.criarJogo(CriarJogoRequest.builder().nome("Padrão completo").build());
        entityManager.flush();
        ContagemConfiguracoes.completar(entityManager, origem.getId());
        Map<String, Long> esperado = ContagemConfiguracoes.contar(entityManager, origem.getId());

        Jogo novo = jogoDuplicacaoService.duplicar(origem.getId(), "Padrão duplicado");
        entityManager.flush();
        entityManager.clear();

        assertThat(esperado).allSatisfy((tipo, total) -> assertThat(total).as(tipo).isPositive());
        assertThat(ContagemConfiguracoes.contar(entityManager, novo.getId())).isEqualTo(esperado);
        assertThat(ContagemConfiguracoes.contar(entityManager, origem.getId())).isEqualTo(esperado);
    }

    @Test
    @DisplayName("jogo duplicado nasce com as mesmas partes desligadas")
    void deveCopiarAsPartesDesligadas() {
        regrasJogoRepository.save(RegrasJogo.builder().jogo(jogoOrigem)
                .partesDesligadas(Set.of("PROSPECCAO")).danoMembroAfetaVidaTotal(false)
                .danoExcedenteContinua(true).build());

        Jogo novo = jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Cópia Com Regras");
        entityManager.flush();
        entityManager.clear();

        PartesDoJogo partes = partesDoJogoService.doJogo(novo.getId());
        assertThat(partes.desligadas()).containsExactlyInAnyOrder(ParteDoJogo.PROSPECCAO, ParteDoJogo.INFLUENCIA, ParteDoJogo.BADALARES, ParteDoJogo.MESA_ONLINE);
        assertThat(partes.danoMembroAfetaVidaTotal()).isFalse();
        assertThat(partes.danoExcedenteContinua()).isTrue();
    }

    @Test
    @DisplayName("jogo duplicado leva as regras do jogador como estão: nulo continua nulo")
    void deveCopiarAsRegrasDoJogador() {
        regrasJogoRepository.save(RegrasJogo.builder().jogo(jogoOrigem)
                .jogadorRedistribuiPontos(false).modoPegarItem(ModoPegarItem.PAGANDO).jogadorSomaDinheiro(false)
                .jogadorCuraTudo(false).numeroSorteTravado(true).build());

        Long novo = jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Cópia").getId();
        entityManager.flush();
        entityManager.clear();

        RegrasJogo copia = regrasJogoRepository.findByJogoId(novo).orElseThrow();
        assertThat(copia.getJogadorRedistribuiPontos()).isFalse();
        assertThat(copia.getModoPegarItem()).isEqualTo(ModoPegarItem.PAGANDO);
        assertThat(copia.getJogadorSomaDinheiro()).isFalse();
        assertThat(copia.getJogadorCuraTudo()).isFalse();
        assertThat(copia.getJogadorVeItensDoMestre()).isNull();
        assertThat(copia.getNumeroSorteTravado()).isTrue();
    }

    private void setAuthentication(String email, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null,
                        List.of(new SimpleGrantedAuthority(role))));
    }

    @Test
    @DisplayName("habilidades: classe e anterior apontam para as cópias; sem classe que reste, sai o nível")
    void deveCopiarProgressaoDasHabilidades() {
        ClassePersonagem guerreiro = ClassePersonagem.builder().jogo(jogoOrigem).nome("Guerreiro").build();
        ClassePersonagem extinta = ClassePersonagem.builder().jogo(jogoOrigem).nome("Extinta").build();
        entityManager.persist(guerreiro);
        entityManager.persist(extinta);
        // A anterior vem depois na ordem: a ligação não pode depender dela
        HabilidadeConfig anterior = HabilidadeConfig.builder().jogo(jogoOrigem).nome("Golpe Firme")
                .classeIds(List.of(guerreiro.getId())).nivelMinimo(1).ordemExibicao(2).build();
        entityManager.persist(anterior);
        entityManager.persist(HabilidadeConfig.builder().jogo(jogoOrigem).nome("Golpe Quebra-Guarda")
                .classeIds(List.of(guerreiro.getId())).nivelMinimo(8).evoluiDe(anterior).ordemExibicao(1).build());
        entityManager.persist(HabilidadeConfig.builder().jogo(jogoOrigem).nome("Órfã")
                .classeIds(List.of(extinta.getId())).nivelMinimo(3).ordemExibicao(3).build());
        extinta.delete();
        entityManager.flush();
        entityManager.clear();

        Long novo = jogoDuplicacaoService.duplicar(jogoOrigem.getId(), "Cópia").getId();
        entityManager.flush();
        entityManager.clear();

        var copias = entityManager.createQuery(
                        "SELECT h FROM HabilidadeConfig h WHERE h.jogo.id = :id ORDER BY h.ordemExibicao",
                        HabilidadeConfig.class)
                .setParameter("id", novo).getResultList();
        Long classeCopiada = entityManager.createQuery(
                        "SELECT c.id FROM ClassePersonagem c WHERE c.jogo.id = :id", Long.class)
                .setParameter("id", novo).getSingleResult();
        assertThat(copias).extracting(HabilidadeConfig::getNivelMinimo).containsExactly(8, 1, null);
        assertThat(copias.get(0).getClasseIds()).containsExactly(classeCopiada);
        assertThat(copias.get(0).getEvoluiDe().getId()).isEqualTo(copias.get(1).getId());
        assertThat(copias.get(2).getClasseIds()).isEmpty();
    }
}
