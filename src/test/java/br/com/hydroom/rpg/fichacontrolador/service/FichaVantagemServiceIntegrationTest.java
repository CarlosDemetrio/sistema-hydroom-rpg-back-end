package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.VantagemDisponivelResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaVantagemMapper;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemConfiguracaoService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testes de integração para FichaVantagemService.
 *
 * <p>Cobre:</p>
 * <ul>
 *   <li>Compra de vantagem sem pré-requisitos</li>
 *   <li>Compra com pré-requisitos atendidos</li>
 *   <li>Rejeição por pré-requisitos não atendidos</li>
 *   <li>Rejeição por vantagem já comprada (conflito)</li>
 *   <li>Aumento de nível</li>
 *   <li>Rejeição por exceder nível máximo</li>
 *   <li>Verificação de inexistência de endpoint de remoção</li>
 * </ul>
 */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("FichaVantagemService - Testes de Integração")
class FichaVantagemServiceIntegrationTest {

    @Autowired
    private FichaVantagemService fichaVantagemService;

    @Autowired
    private FichaService fichaService;

    @Autowired
    private JogoService jogoService;

    @Autowired
    private FichaRepository fichaRepository;

    @Autowired
    private FichaVantagemRepository fichaVantagemRepository;

    @Autowired
    private VantagemConfigRepository vantagemConfigRepository;

    @Autowired
    private VantagemPreRequisitoRepository vantagemPreRequisitoRepository;

    @Autowired
    private JogoRepository jogoRepository;

    @Autowired
    private JogoParticipanteRepository jogoParticipanteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private FichaDescricaoFisicaRepository fichaDescricaoFisicaRepository;

    @Autowired
    private FichaProspeccaoRepository fichaProspeccaoRepository;

    @Autowired
    private FichaAmeacaRepository fichaAmeacaRepository;

    @Autowired
    private FichaEssenciaRepository fichaEssenciaRepository;

    @Autowired
    private FichaVidaMembroRepository fichaVidaMembroRepository;

    @Autowired
    private FichaVidaRepository fichaVidaRepository;

    @Autowired
    private FichaBonusRepository fichaBonusRepository;

    @Autowired
    private FichaAptidaoRepository fichaAptidaoRepository;

    @Autowired
    private FichaAtributoRepository fichaAtributoRepository;

    @Autowired
    private CategoriaVantagemRepository categoriaVantagemRepository;

    @Autowired
    private FichaVantagemMapper fichaVantagemMapper;

    @Autowired
    private ConfiguracaoRacaRepository racaRepository;

    @Autowired
    private ConfiguracaoClasseRepository classeRepository;

    @Autowired
    private GeneroConfigRepository generoRepository;

    @Autowired
    private IndoleConfigRepository indoleRepository;

    @Autowired
    private PresencaConfigRepository presencaRepository;

    @Autowired
    private ClasseVantagemPreDefinidaRepository classeVantagemRepository;

    @Autowired
    private VantagemAutoConcessaoService vantagemAutoConcessaoService;

    @PersistenceContext
    private EntityManager entityManager;

    @Autowired
    private FormulaEvaluatorService formulaEvaluatorService;

    @Autowired
    private VantagemConfiguracaoService vantagemConfiguracaoService;

    @Autowired
    private VantagemEfeitoRepository vantagemEfeitoRepository;

    @Autowired
    private PontosVantagemConfigRepository pontosVantagemConfigRepository;

    private static final AtomicInteger counter = new AtomicInteger(1);

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Ficha ficha;

    @BeforeEach
    void setUp() {
        // Limpar na ordem correta (dependências primeiro)
        vantagemPreRequisitoRepository.deleteAll();
        fichaVantagemRepository.deleteAll();
        fichaDescricaoFisicaRepository.deleteAll();
        fichaProspeccaoRepository.deleteAll();
        fichaAmeacaRepository.deleteAll();
        fichaEssenciaRepository.deleteAll();
        fichaVidaMembroRepository.deleteAll();
        fichaVidaRepository.deleteAll();
        fichaBonusRepository.deleteAll();
        fichaAptidaoRepository.deleteAll();
        fichaAtributoRepository.deleteAll();
        fichaRepository.deleteAll();
        vantagemConfigRepository.deleteAll();
        categoriaVantagemRepository.deleteAll();
        jogoParticipanteRepository.deleteAll();
        jogoRepository.deleteAll();
        usuarioRepository.deleteAll();

        int n = counter.getAndIncrement();

        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Teste")
                .email("mestre.vant" + n + "@test.com")
                .provider("google")
                .providerId("google-mestre-vant-" + n)
                .role("MESTRE")
                .build());

        jogador = usuarioRepository.save(Usuario.builder()
                .nome("Jogador Teste")
                .email("jogador.vant" + n + "@test.com")
                .provider("google")
                .providerId("google-jogador-vant-" + n)
                .role("JOGADOR")
                .build());

        // Criar jogo como Mestre (inicializa configs automaticamente)
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder()
                .nome("Jogo Vantagem Teste " + n)
                .build());

        // Adicionar jogador como participante aprovado
        JogoParticipante participante = JogoParticipante.builder()
                .jogo(jogo)
                .usuario(jogador)
                .role(RoleJogo.JOGADOR)
                .status(StatusParticipante.APROVADO)
                .build();
        jogoParticipanteRepository.save(participante);

        // Criar ficha para o jogador
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Personagem Teste", jogador.getId(),
                null, null, null, null, null, false));

        definirPontosVantagem(100);
    }

    /** Define o saldo total de pontos de vantagem de uma ficha de nível 1. */
    private void modoTotal() {
        var regras = entityManager.createQuery("from RegrasJogo r where r.jogo.id = :jogo", RegrasJogo.class)
                .setParameter("jogo", jogo.getId()).getResultStream().findFirst()
                .orElseGet(() -> RegrasJogo.builder().jogo(jogo).build());
        regras.setModoCustoVantagem(br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem.TOTAL);
        entityManager.persist(regras);
        entityManager.flush();
    }

    private void definirPontosVantagem(int pontos) {
        List<PontosVantagemConfig> configs = pontosVantagemConfigRepository.findByJogoIdOrderByNivel(jogo.getId());
        configs.stream().filter(p -> p.getNivel() <= 1).forEach(p -> p.setPontosGanhos(0));
        PontosVantagemConfig nivelUm = configs.stream().filter(p -> p.getNivel() == 1).findFirst()
                .orElseGet(() -> PontosVantagemConfig.builder().jogo(jogo).nivel(1).build());
        nivelUm.setPontosGanhos(pontos);
        pontosVantagemConfigRepository.save(nivelUm);
    }

    @Test
    @DisplayName("Recusa a compra quando o custo passa do saldo de pontos")
    void recusaCompraSemSaldo() {
        definirPontosVantagem(2);
        VantagemConfig vantagem = criarVantagem("Cara Demais", "3", 5);

        BusinessException erro = assertThrows(BusinessException.class,
                () -> fichaVantagemService.comprar(ficha.getId(), vantagem.getId()));

        assertThat(erro.getMessage()).isEqualTo("Falta 1 ponto de vantagem.");
    }

    @Test
    @DisplayName("Subir de nível cobra só a diferença, e recusa quando ela passa do saldo")
    void subirNivelValidaADiferencaContraOSaldo() {
        modoTotal();
        definirPontosVantagem(2);
        VantagemConfig vantagem = criarVantagem("Crescente", "nivel_vantagem", 5);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());
        fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId()); // custo 2, paga mais 1

        assertThrows(BusinessException.class,
                () -> fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId()));
        assertThat(fichaVantagemRepository.findById(comprada.getId()).orElseThrow().getCustoPago()).isEqualTo(2);
    }

    @Test
    @DisplayName("Comprar, subir e revogar vantagem atualizam os números da ficha")
    void comprarSubirERevogarRecalculamAFicha() {
        VantagemConfig vantagem = criarVantagem("Saúde de Teste", "1", 5);
        vantagem.getEfeitos().add(vantagemEfeitoRepository.save(VantagemEfeito.builder()
                .vantagemConfig(vantagem)
                .tipoEfeito(TipoEfeito.BONUS_VIDA)
                .valorPorNivel(new BigDecimal("5"))
                .build()));
        int semVantagem = vidaTotal();

        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());
        assertThat(vidaTotal()).isEqualTo(semVantagem + 5);

        fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId());
        assertThat(vidaTotal()).isEqualTo(semVantagem + 10);

        fichaVantagemService.revogarVantagem(ficha.getId(), comprada.getId());
        assertThat(vidaTotal()).isEqualTo(semVantagem);
    }

    private int vidaTotal() {
        return fichaVidaRepository.findByFichaId(ficha.getId()).orElseThrow().getVidaTotal();
    }

    @Test
    @DisplayName("Toda vantagem do jogo padrão calcula custo do nível 1 ao máximo, acima de zero")
    void todaVantagemPadraoCalculaCusto() {
        List<VantagemConfig> padrao = vantagemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.VANTAGEM)
                .toList();
        assertThat(padrao).isNotEmpty();

        for (VantagemConfig vantagem : padrao) {
            for (int nivel = 1; nivel <= vantagem.getNivelMaximo(); nivel++) {
                assertThat(formulaEvaluatorService.calcularCustoVantagem(vantagem.getFormulaCusto(), 0, nivel))
                        .as("%s nível %d: %s", vantagem.getNome(), nivel, vantagem.getFormulaCusto())
                        .isPositive();
            }
        }
    }

    @Test
    @DisplayName("Riqueza, com custo 'nivel * 5', é comprada por 5 no nível 1")
    void compraVantagemComNivelNaFormula() {
        VantagemConfig riqueza = vantagemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> "Riqueza".equals(v.getNome()))
                .findFirst().orElseThrow();

        assertThat(fichaVantagemService.comprar(ficha.getId(), riqueza.getId()).getCustoPago()).isEqualTo(5);
    }

    @Test
    @DisplayName("Cadastro aceita 'nivel' na fórmula de custo")
    void cadastroAceitaNivelNaFormulaDeCusto() {
        VantagemConfig salva = vantagemConfiguracaoService.criar(VantagemConfig.builder()
                .jogo(jogo)
                .nome("Custo Por Nivel")
                .formulaCusto("nivel * 2")
                .nivelMaximo(3)
                .ordemExibicao(99)
                .build());

        assertThat(salva.getId()).isNotNull();
    }

    @Test
    @DisplayName("Recusa a compra de Insólitus, que só o Mestre concede")
    void recusaCompraDeInsolitus() {
        VantagemConfig insolitus = criarVantagemInsolitus("Sangue Antigo", "0", 1);

        // Para quem não o tem, o Insólitus responde como o que não existe
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVantagemService.comprar(ficha.getId(), insolitus.getId()));
    }

    // ==================== DISPONÍVEIS ====================

    @Test
    @DisplayName("Disponíveis: sem saldo diz quantos pontos faltam")
    void disponiveisSemSaldo() {
        definirPontosVantagem(1);
        VantagemConfig vantagem = criarVantagem("Cara", "3", 5);

        VantagemDisponivelResponse item = disponivel(vantagem);

        assertThat(item.podeComprar()).isFalse();
        assertThat(item.custoProximoNivel()).isEqualTo(3);
        assertThat(item.nivelAtual()).isZero();
        assertThat(item.motivos()).containsExactly("Faltam 2 pontos");
    }

    @Test
    @DisplayName("Disponíveis: OU dentro do mesmo tipo de pré-requisito e E entre tipos")
    void disponiveisOuDentroDoTipoEEntreTipos() {
        VantagemConfig a = criarVantagem("Base A", "1", 5);
        VantagemConfig b = criarVantagem("Base B", "1", 5);
        VantagemConfig alvo = criarVantagem("Alvo", "1", 5);
        exigir(alvo, VantagemPreRequisito.builder().requisito(a));
        exigir(alvo, VantagemPreRequisito.builder().requisito(b));
        exigir(alvo, VantagemPreRequisito.builder().tipo(TipoPreRequisito.NIVEL).valorMinimo(5));

        assertThat(disponivel(alvo).motivos()).containsExactlyInAnyOrder(
                "Requer Base A nível 1 (você tem 0) ou Base B nível 1 (você tem 0)",
                "Requer nível 5 (você está no 1)");

        fichaVantagemService.comprar(ficha.getId(), b.getId());

        assertThat(disponivel(alvo).motivos()).containsExactly("Requer nível 5 (você está no 1)");
    }

    @Test
    @DisplayName("Disponíveis: fórmula com nivel; comprada abaixo do máximo cobra a diferença; no máximo não cobra")
    void disponiveisCompradaAbaixoENoMaximo() {
        modoTotal();
        VantagemConfig vantagem = criarVantagem("Escalonada", "nivel * 3", 2);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        VantagemDisponivelResponse abaixo = disponivel(vantagem);
        assertThat(abaixo.nivelAtual()).isEqualTo(1);
        assertThat(abaixo.custoProximoNivel()).isEqualTo(3);
        assertThat(abaixo.podeComprar()).isTrue();
        assertThat(fichaVantagemService.custoProximoNivel(comprada, br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem.TOTAL)).isEqualTo(3);

        fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId());

        VantagemDisponivelResponse maximo = disponivel(vantagem);
        assertThat(maximo.custoProximoNivel()).isNull();
        assertThat(maximo.podeComprar()).isFalse();
        assertThat(maximo.motivos()).containsExactly("Já está no nível máximo");
    }

    @Test
    @DisplayName("Disponíveis: fórmula quebrada vira motivo, sem derrubar a lista")
    void disponiveisFormulaQuebrada() {
        VantagemConfig quebrada = criarVantagem("Quebrada", "xyz * 2", 5);

        VantagemDisponivelResponse item = disponivel(quebrada);

        assertThat(item.custoProximoNivel()).isNull();
        assertThat(item.podeComprar()).isFalse();
        assertThat(item.motivos()).containsExactly("Fórmula de custo inválida");
    }

    @Test
    @DisplayName("Disponíveis: Insólitus não aparece")
    void disponiveisSemInsolitus() {
        VantagemConfig insolitus = criarVantagemInsolitus("Oculto", "0", 1);

        assertThat(fichaVantagemService.listarDisponiveis(ficha.getId()))
                .noneMatch(item -> item.vantagemConfigId().equals(insolitus.getId()));
    }

    @Test
    @DisplayName("Disponíveis: jogador não lê ficha alheia")
    void disponiveisDeFichaAlheia() {
        autenticarComo(mestre);
        Ficha alheia = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Alheia", null, null, null, null, null, null, false));
        autenticarComo(jogador);

        assertThrows(ForbiddenException.class,
                () -> fichaVantagemService.listarDisponiveis(alheia.getId()));
    }

    @Test
    @DisplayName("Disponíveis: tudo que diz poder comprar, compra")
    void disponiveisTudoQuePodeCompraDeFato() {
        List<VantagemDisponivelResponse> compraveis = fichaVantagemService.listarDisponiveis(ficha.getId())
                .stream().filter(VantagemDisponivelResponse::podeComprar).toList();
        assertThat(compraveis).isNotEmpty();

        for (VantagemDisponivelResponse item : compraveis) {
            definirPontosVantagem(1000);
            assertThat(fichaVantagemService.comprar(ficha.getId(), item.vantagemConfigId()).getCustoPago())
                    .isEqualTo(item.custoProximoNivel());
        }
    }

    // ==================== EXCLUSIVAS DE RAÇA E CLASSE ====================

    @Test
    @DisplayName("Exclusiva de raça: recusada sem raça ou com outra, aceita com a certa")
    void exclusivaDeRaca() {
        Raca elfo = criarRaca("Elfo Teste");
        VantagemConfig vantagem = criarVantagem("Visão Élfica", "1", 5);
        exigir(vantagem, VantagemPreRequisito.builder().tipo(TipoPreRequisito.RACA).raca(elfo));

        assertForaDoPerfil(vantagem, "Exclusiva da raça Elfo Teste (raça ainda não escolhida)");
        assertThat(disponivel(vantagem).exclusivaDe().racas()).containsExactly("Elfo Teste");
        assertThat(disponivel(vantagem).exclusivaDe().classes()).isEmpty();

        vestir(criarRaca("Anão Teste"), null);
        assertForaDoPerfil(vantagem, "Exclusiva da raça Elfo Teste (a ficha é Anão Teste)");

        vestir(elfo, null);
        assertDentroDoPerfil(vantagem);
    }

    @Test
    @DisplayName("Exclusiva de classe: recusada com outra, aceita com a certa")
    void exclusivaDeClasse() {
        ClassePersonagem mago = criarClasse("Mago Teste");
        VantagemConfig vantagem = criarVantagem("Grimório", "1", 5);
        exigir(vantagem, VantagemPreRequisito.builder().tipo(TipoPreRequisito.CLASSE).classe(mago));

        vestir(null, criarClasse("Guerreiro Teste"));
        assertForaDoPerfil(vantagem, "Exclusiva da classe Mago Teste (a ficha é Guerreiro Teste)");

        vestir(null, mago);
        assertDentroDoPerfil(vantagem);
    }

    @Test
    @DisplayName("Exclusiva de raça + classe: exige as duas")
    void exclusivaDeRacaEClasse() {
        Raca elfo = criarRaca("Elfo Duplo");
        ClassePersonagem mago = criarClasse("Mago Duplo");
        VantagemConfig vantagem = criarVantagem("Canto Arcano", "1", 5);
        exigir(vantagem, VantagemPreRequisito.builder().tipo(TipoPreRequisito.RACA).raca(elfo));
        exigir(vantagem, VantagemPreRequisito.builder().tipo(TipoPreRequisito.CLASSE).classe(mago));

        vestir(elfo, criarClasse("Ladino Duplo"));
        assertForaDoPerfil(vantagem, "Exclusiva da classe Mago Duplo (a ficha é Ladino Duplo)");

        vestir(criarRaca("Orc Duplo"), mago);
        assertForaDoPerfil(vantagem, "Exclusiva da raça Elfo Duplo (a ficha é Orc Duplo)");

        vestir(elfo, mago);
        assertDentroDoPerfil(vantagem);
    }

    @Test
    @DisplayName("Trocar de raça deixa a vantagem irregular e impede concluir a ficha")
    void trocarDeRacaDeixaIrregular() {
        Raca elfo = criarRaca("Elfo Troca");
        VantagemConfig vantagem = criarVantagem("Passo Leve", "1", 5);
        exigir(vantagem, VantagemPreRequisito.builder().tipo(TipoPreRequisito.RACA).raca(elfo));
        vestir(elfo, criarClasse("Classe Troca"));
        completarDadosObrigatorios();
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        vestir(criarRaca("Humano Troca"), ficha.getClasse());

        VantagemDisponivelResponse item = disponivel(vantagem);
        assertThat(item.irregular()).isTrue();
        assertThat(item.podeComprar()).isFalse();
        assertThrows(ValidationException.class,
                () -> fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId()));
        ValidationException erro = assertThrows(ValidationException.class,
                () -> fichaService.completar(ficha.getId()));
        assertThat(erro.getMessage()).contains("Passo Leve");

        comprada.setOrigem(OrigemVantagem.SISTEMA);
        fichaVantagemRepository.save(comprada);

        assertThat(disponivel(vantagem).irregular()).isFalse();
        assertThat(fichaService.completar(ficha.getId()).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    private VantagemDisponivelResponse disponivel(VantagemConfig vantagem) {
        return fichaVantagemService.listarDisponiveis(ficha.getId()).stream()
                .filter(item -> item.vantagemConfigId().equals(vantagem.getId()))
                .findFirst().orElseThrow();
    }

    private void exigir(VantagemConfig vantagem, VantagemPreRequisito.VantagemPreRequisitoBuilder requisito) {
        vantagemPreRequisitoRepository.save(requisito.vantagem(vantagem).build());
    }

    private Raca criarRaca(String nome) {
        return racaRepository.save(Raca.builder().jogo(jogo).nome(nome).ordemExibicao(90).build());
    }

    private ClassePersonagem criarClasse(String nome) {
        return classeRepository.save(ClassePersonagem.builder().jogo(jogo).nome(nome).ordemExibicao(90).build());
    }

    private void vestir(Raca raca, ClassePersonagem classe) {
        ficha.setRaca(raca);
        ficha.setClasse(classe);
        ficha = fichaRepository.save(ficha);
    }

    private void completarDadosObrigatorios() {
        ficha.setGenero(generoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0));
        ficha.setIndole(indoleRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0));
        ficha.setPresenca(presencaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0));
        ficha = fichaRepository.save(ficha);
        preencherAparencia(ficha);
    }

    private void assertForaDoPerfil(VantagemConfig vantagem, String motivo) {
        VantagemDisponivelResponse item = disponivel(vantagem);
        assertThat(item.foraDoPerfil()).isTrue();
        assertThat(item.podeComprar()).isFalse();
        assertThat(item.motivos()).contains(motivo);
        ValidationException erro = assertThrows(ValidationException.class,
                () -> fichaVantagemService.comprar(ficha.getId(), vantagem.getId()));
        assertThat(erro.getMessage()).contains(motivo);
    }

    private void assertDentroDoPerfil(VantagemConfig vantagem) {
        assertThat(disponivel(vantagem).foraDoPerfil()).isFalse();
        assertThat(disponivel(vantagem).podeComprar()).isTrue();
        fichaVantagemService.comprar(ficha.getId(), vantagem.getId());
    }

    // ==================== REVOGADAS ====================

    @Test
    @DisplayName("Vantagem revogada volta a ser comprada, do nível 1")
    void revogadaPodeSerCompradaDeNovo() {
        VantagemConfig vantagem = criarVantagem("Vai e Volta", "nivel_vantagem", 5);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());
        fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId());
        fichaVantagemService.revogarVantagem(ficha.getId(), comprada.getId());

        FichaVantagem deNovo = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        assertThat(deNovo.getNivelAtual()).isEqualTo(1);
        assertThat(deNovo.getCustoPago()).isEqualTo(1);
        assertThat(fichaVantagemService.listar(ficha.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Insólitus revogado pode ser concedido de novo")
    void insolitusRevogadoPodeSerConcedidoDeNovo() {
        VantagemConfig insolitus = criarVantagemInsolitus("Marca", "0", 1);
        FichaVantagem concedida = fichaVantagemService.concederInsolitus(ficha.getId(), insolitus.getId());
        fichaVantagemService.revogarVantagem(ficha.getId(), concedida.getId());

        fichaVantagemService.concederInsolitus(ficha.getId(), insolitus.getId());

        assertThat(fichaVantagemService.listar(ficha.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Vantagem revogada não conta como pré-requisito, saldo gasto nem sobe de nível")
    void revogadaNaoContaParaNada() {
        definirPontosVantagem(1);
        VantagemConfig base = criarVantagem("Base Revogada", "1", 5);
        VantagemConfig alvo = criarVantagem("Depende", "1", 5);
        exigir(alvo, VantagemPreRequisito.builder().requisito(base));
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), base.getId());
        fichaVantagemService.revogarVantagem(ficha.getId(), comprada.getId());
        // Sem isto a linha revogada vem do cache da sessão, o que não acontece entre requisições
        entityManager.flush();
        entityManager.clear();

        assertThat(disponivel(base).podeComprar()).isTrue();
        assertThat(disponivel(alvo).motivos())
                .containsExactly("Requer Base Revogada nível 1 (você tem 0)");
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId()));
    }

    @Test
    @DisplayName("Auto-concessão não devolve a vantagem que o Mestre revogou, nem quebra")
    void autoConcessaoIgnoraRevogada() {
        ClassePersonagem classe = criarClasse("Classe Auto");
        VantagemConfig vantagem = criarVantagem("Dom da Classe", "1", 5);
        classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).vantagemConfig(vantagem).nivel(1).build());
        vestir(null, classe);
        FichaVantagem concedida = vantagemAutoConcessaoService.concederVantagensParaNivel(ficha, 1).get(0);
        fichaVantagemService.revogarVantagem(ficha.getId(), concedida.getId());
        entityManager.flush();
        entityManager.clear();

        Ficha recarregada = fichaRepository.findById(ficha.getId()).orElseThrow();

        assertThat(vantagemAutoConcessaoService.concederVantagensParaNivel(recarregada, 1)).isEmpty();
    }

    @Test
    @DisplayName("NPC sem limite compra vantagem sem saldo de pontos")
    void npcCompraSemSaldo() {
        definirPontosVantagem(0);
        Ficha npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Ogro", null, null, null, null, null, null, true, true));
        VantagemConfig vantagem = criarVantagem("Couro Grosso", "9", 5);

        assertThat(fichaVantagemService.comprar(npc.getId(), vantagem.getId()).getCustoPago()).isEqualTo(9);
    }

    // =========================================================
    // TESTES DE COMPRA
    // =========================================================

    @Test
    @DisplayName("Deve comprar vantagem sem pré-requisitos")
    void deveComprarVantagemSemPreRequisitos() {
        // Arrange
        VantagemConfig vantagem = criarVantagem("Vantagem Simples", "1", 5);

        // Act
        autenticarComo(mestre);
        FichaVantagem resultado = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        // Assert
        assertThat(resultado.getId()).isNotNull();
        assertThat(resultado.getNivelAtual()).isEqualTo(1);
        assertThat(resultado.getCustoPago()).isEqualTo(1);
        assertThat(resultado.getVantagemConfig().getId()).isEqualTo(vantagem.getId());
        assertThat(resultado.getFicha().getId()).isEqualTo(ficha.getId());
    }

    @Test
    @DisplayName("Deve comprar vantagem com pré-requisitos atendidos")
    void deveComprarVantagemComPreRequisitosAtendidos() {
        // Arrange - criar vantagem pré-requisito e a vantagem principal
        VantagemConfig prereqVantagem = criarVantagem("Pré-Requisito", "2", 5);
        VantagemConfig vantagemPrincipal = criarVantagem("Vantagem Principal", "3", 5);

        // Criar a relação de pré-requisito
        VantagemPreRequisito preRequisito = VantagemPreRequisito.builder()
                .vantagem(vantagemPrincipal)
                .requisito(prereqVantagem)
                .nivelMinimo(1)
                .build();
        vantagemPreRequisitoRepository.save(preRequisito);

        // Comprar o pré-requisito primeiro
        autenticarComo(mestre);
        fichaVantagemService.comprar(ficha.getId(), prereqVantagem.getId());

        // Act - comprar a vantagem principal
        FichaVantagem resultado = fichaVantagemService.comprar(ficha.getId(), vantagemPrincipal.getId());

        // Assert
        assertThat(resultado.getId()).isNotNull();
        assertThat(resultado.getNivelAtual()).isEqualTo(1);
        assertThat(resultado.getVantagemConfig().getId()).isEqualTo(vantagemPrincipal.getId());

        // Verificar que ambas as vantagens foram compradas
        List<FichaVantagem> vantagens = fichaVantagemService.listar(ficha.getId());
        assertThat(vantagens).hasSize(2);
    }

    @Test
    @DisplayName("Deve rejeitar compra com pré-requisitos não atendidos")
    void deveRejeitarCompraComPreRequisitosNaoAtendidos() {
        // Arrange
        VantagemConfig prereqVantagem = criarVantagem("Req Não Atendido", "2", 5);
        VantagemConfig vantagemPrincipal = criarVantagem("Vantagem Com Req", "3", 5);

        VantagemPreRequisito preRequisito = VantagemPreRequisito.builder()
                .vantagem(vantagemPrincipal)
                .requisito(prereqVantagem)
                .nivelMinimo(1)
                .build();
        vantagemPreRequisitoRepository.save(preRequisito);

        // Act & Assert - tentar comprar sem ter o pré-requisito
        autenticarComo(mestre);
        assertThrows(ValidationException.class,
                () -> fichaVantagemService.comprar(ficha.getId(), vantagemPrincipal.getId()));
    }

    @Test
    @DisplayName("Deve rejeitar compra de vantagem já comprada (ConflictException)")
    void deveRejeitarCompraDeVantagemJaComprada() {
        // Arrange
        VantagemConfig vantagem = criarVantagem("Vantagem Única", "1", 5);

        // Comprar a vantagem uma vez
        autenticarComo(mestre);
        fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        // Act & Assert - tentar comprar novamente
        assertThrows(ConflictException.class,
                () -> fichaVantagemService.comprar(ficha.getId(), vantagem.getId()));
    }

    // =========================================================
    // TESTES DE AUMENTO DE NÍVEL
    // =========================================================

    @Test
    @DisplayName("Deve aumentar nível de vantagem")
    void deveAumentarNivelDeVantagem() {
        // Arrange
        VantagemConfig vantagem = criarVantagem("Vantagem Nivelável", "nivel_vantagem", 5);

        autenticarComo(mestre);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());
        assertThat(comprada.getNivelAtual()).isEqualTo(1);

        // Act
        FichaVantagem atualizada = fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId());

        // Assert
        assertThat(atualizada.getNivelAtual()).isEqualTo(2);
        assertThat(atualizada.getCustoPago()).isEqualTo(3); // por nível: 1 + 2
    }

    @Test
    @DisplayName("Deve rejeitar aumento de nível além do nível máximo")
    void deveRejeitarAumentoAlemDoNivelMaximo() {
        // Arrange - vantagem com nivelMaximo = 1
        VantagemConfig vantagem = criarVantagem("Vantagem Limite", "1", 1);

        autenticarComo(mestre);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());
        assertThat(comprada.getNivelAtual()).isEqualTo(1);
        assertThat(comprada.getVantagemConfig().getNivelMaximo()).isEqualTo(1);

        // Act & Assert - tentar subir nível além do máximo
        assertThrows(ValidationException.class,
                () -> fichaVantagemService.aumentarNivel(ficha.getId(), comprada.getId()));
    }

    // =========================================================
    // TESTES DE LISTAGEM
    // =========================================================

    @Test
    @DisplayName("Deve listar vantagens da ficha")
    void deveListarVantagensDaFicha() {
        // Arrange
        VantagemConfig v1 = criarVantagem("Vantagem A", "1", 5);
        VantagemConfig v2 = criarVantagem("Vantagem B", "2", 5);

        autenticarComo(mestre);
        fichaVantagemService.comprar(ficha.getId(), v1.getId());
        fichaVantagemService.comprar(ficha.getId(), v2.getId());

        // Act
        List<FichaVantagem> vantagens = fichaVantagemService.listar(ficha.getId());

        // Assert
        assertThat(vantagens).hasSize(2);
    }

    // =========================================================
    // TESTES DE REGRA DE NEGÓCIO: SEM REMOÇÃO
    // =========================================================

    @Test
    @DisplayName("Não deve existir método de remoção de vantagem na ficha")
    void naoDevePermitirRemocaoDeVantagem() {
        // Verificar via repositório - nenhum delete deve ser exposto pelo service
        // O FichaVantagemService não deve ter método deletar/remover
        // Esta é uma verificação de design: o service não expõe deleção
        boolean temMetodoDeletar = java.util.Arrays.stream(FichaVantagemService.class.getMethods())
                .anyMatch(m -> m.getName().toLowerCase().contains("deletar")
                        || m.getName().toLowerCase().contains("remover")
                        || m.getName().toLowerCase().contains("excluir")
                        || m.getName().toLowerCase().contains("delete")
                        || m.getName().toLowerCase().contains("remove"));

        assertThat(temMetodoDeletar).isFalse();
    }

    // =========================================================
    // TESTES DE categoriaNome (Tarefa 3)
    // =========================================================

    @Test
    @DisplayName("Listar vantagens retorna categoriaNome quando vantagem tem categoria")
    void listarVantagnensRetornaCategoriaNomeQuandoTemCategoria() {
        // Arrange
        CategoriaVantagem categoria = categoriaVantagemRepository.save(
                CategoriaVantagem.builder()
                        .jogo(jogo)
                        .nome("Combate")
                        .ordemExibicao(1)
                        .build());

        VantagemConfig vantagem = VantagemConfig.builder()
                .jogo(jogo)
                .nome("Golpe Preciso")
                .formulaCusto("1")
                .nivelMaximo(3)
                .categoriaVantagem(categoria)
                .ordemExibicao(0)
                .build();
        vantagemConfigRepository.save(vantagem);

        autenticarComo(mestre);
        fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        // Act
        List<FichaVantagem> vantagens = fichaVantagemService.listar(ficha.getId());
        FichaVantagemResponse response = fichaVantagemMapper.toResponse(vantagens.get(0), null, List.of(), null);

        // Assert
        assertThat(response.categoriaNome()).isEqualTo("Combate");
    }

    @Test
    @DisplayName("Listar vantagens retorna categoriaNome null quando vantagem não tem categoria")
    void listarVantagnensRetornaCategoriaNomeNullQuandoSemCategoria() {
        // Arrange — vantagem sem categoriaVantagem
        VantagemConfig vantagem = criarVantagem("Vantagem Sem Categoria", "1", 5);

        autenticarComo(mestre);
        fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        // Act
        List<FichaVantagem> vantagens = fichaVantagemService.listar(ficha.getId());
        FichaVantagemResponse response = fichaVantagemMapper.toResponse(vantagens.get(0), null, List.of(), null);

        // Assert
        assertThat(response.categoriaNome()).isNull();
    }

    // =========================================================
    // TESTES DE INSOLITUS
    // =========================================================

    @Test
    @DisplayName("Deve conceder Insolitus pelo Mestre sem custo de pontos")
    void deveConcederInsolitusSeJaMestre() {
        // Arrange
        VantagemConfig insolitus = criarVantagemInsolitus("Poder Divino", "1", 3);

        // Act
        autenticarComo(mestre);
        FichaVantagem resultado = fichaVantagemService.concederInsolitus(ficha.getId(), insolitus.getId());

        // Assert
        assertThat(resultado.getId()).isNotNull();
        assertThat(resultado.getNivelAtual()).isEqualTo(1);
        assertThat(resultado.getCustoPago()).isEqualTo(0);
        assertThat(resultado.getConcedidoPeloMestre()).isTrue();
        assertThat(resultado.getVantagemConfig().getTipoVantagem()).isEqualTo(TipoVantagem.INSOLITUS);
    }

    @Test
    @DisplayName("Deve rejeitar concessao de Insolitus por Jogador")
    void deveRejeitarConcessaoInsolitusSeJogador() {
        // Arrange
        VantagemConfig insolitus = criarVantagemInsolitus("Poder Proibido", "1", 3);

        // Act & Assert
        autenticarComo(jogador);
        assertThrows(ForbiddenException.class,
                () -> fichaVantagemService.concederInsolitus(ficha.getId(), insolitus.getId()));
    }

    @Test
    @DisplayName("Deve rejeitar concessao de Insolitus quando tipo e VANTAGEM")
    void deveRejeitarConcessaoInsolitusQuandoTipoVantagem() {
        // Arrange - vantagem normal, nao insolitus
        VantagemConfig vantagemNormal = criarVantagem("Vantagem Normal", "1", 5);

        // Act & Assert
        autenticarComo(mestre);
        assertThrows(ValidationException.class,
                () -> fichaVantagemService.concederInsolitus(ficha.getId(), vantagemNormal.getId()));
    }

    // =========================================================
    // TESTES DE REVOGACAO
    // =========================================================

    @Test
    @DisplayName("Deve revogar vantagem pelo Mestre (soft delete)")
    void deveRevogarVantagemPeloMestre() {
        // Arrange
        VantagemConfig vantagem = criarVantagem("Vantagem Revogavel", "1", 5);
        autenticarComo(mestre);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        // Act
        fichaVantagemService.revogarVantagem(ficha.getId(), comprada.getId());

        // Assert - vantagem nao aparece mais na listagem (soft delete)
        List<FichaVantagem> vantagens = fichaVantagemService.listar(ficha.getId());
        assertThat(vantagens).isEmpty();
    }

    @Test
    @DisplayName("Deve revogar Insolitus pelo Mestre")
    void deveRevogarInsolitusComSucesso() {
        // Arrange
        VantagemConfig insolitus = criarVantagemInsolitus("Insolitus Revogavel", "1", 3);
        autenticarComo(mestre);
        FichaVantagem concedido = fichaVantagemService.concederInsolitus(ficha.getId(), insolitus.getId());

        // Act
        fichaVantagemService.revogarVantagem(ficha.getId(), concedido.getId());

        // Assert
        List<FichaVantagem> vantagens = fichaVantagemService.listar(ficha.getId());
        assertThat(vantagens).isEmpty();
    }

    @Test
    @DisplayName("Deve rejeitar revogacao de vantagem por Jogador depois de finalizada")
    void deveRejeitarRevogacaoPorJogador() {
        // Arrange
        VantagemConfig vantagem = criarVantagem("Vantagem Protegida", "1", 5);
        autenticarComo(mestre);
        FichaVantagem comprada = fichaVantagemService.comprar(ficha.getId(), vantagem.getId());

        // Act & Assert
        ficha.setStatus(br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus.ATIVA);
        fichaRepository.saveAndFlush(ficha);
        autenticarComo(jogador);
        assertThrows(ForbiddenException.class,
                () -> fichaVantagemService.revogarVantagem(ficha.getId(), comprada.getId()));
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private VantagemConfig criarVantagemInsolitus(String nome, String formulaCusto, int nivelMaximo) {
        VantagemConfig vantagem = VantagemConfig.builder()
                .jogo(jogo)
                .nome(nome)
                .formulaCusto(formulaCusto)
                .nivelMaximo(nivelMaximo)
                .tipoVantagem(TipoVantagem.INSOLITUS)
                .ordemExibicao(0)
                .build();
        return vantagemConfigRepository.save(vantagem);
    }

    private VantagemConfig criarVantagem(String nome, String formulaCusto, int nivelMaximo) {
        VantagemConfig vantagem = VantagemConfig.builder()
                .jogo(jogo)
                .nome(nome)
                .formulaCusto(formulaCusto)
                .nivelMaximo(nivelMaximo)
                .ordemExibicao(0)
                .build();
        return vantagemConfigRepository.save(vantagem);
    }

    private void autenticarComo(Usuario usuario) {
        var auth = new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a");
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    private void preencherAparencia(Ficha ficha) {
        fichaDescricaoFisicaRepository.findByFichaId(ficha.getId()).ifPresent(d -> {
            d.setAltura(170);
            d.setIdade(25);
            d.setDescricaoOlhos("castanhos");
            d.setDescricaoCabelos("preto");
        });
    }
}
