package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaEstadoCombateResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaEssencia;
import br.com.hydroom.rpg.fichacontrolador.model.FichaProspeccao;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVida;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVidaMembro;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAmeacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaDescricaoFisicaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaEssenciaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaProspeccaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaMembroRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MembroCorpoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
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
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testes de integração para FichaVidaService.
 *
 * <p>Cobre:</p>
 * <ul>
 *   <li>Atualizar vida atual e essência atual com sucesso</li>
 *   <li>Atualizar dano nos membros do corpo</li>
 *   <li>Atualizar prospecção com sucesso</li>
 *   <li>Jogador não autorizado retorna ForbiddenException</li>
 *   <li>Membro inexistente retorna ResourceNotFoundException</li>
 *   <li>DadoProspeccao inexistente retorna ResourceNotFoundException</li>
 * </ul>
 */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("FichaVidaService - Testes de Integração")
class FichaVidaServiceIntegrationTest {

    @Autowired
    private FichaVidaService fichaVidaService;

    @Autowired
    private FichaService fichaService;

    @Autowired
    private JogoService jogoService;

    @Autowired
    private FichaRepository fichaRepository;

    @Autowired
    private FichaAtributoRepository fichaAtributoRepository;

    @Autowired
    private FichaAptidaoRepository fichaAptidaoRepository;

    @Autowired
    private FichaBonusRepository fichaBonusRepository;

    @Autowired
    private FichaVidaRepository fichaVidaRepository;

    @Autowired
    private FichaVidaMembroRepository fichaVidaMembroRepository;

    @Autowired
    private FichaEssenciaRepository fichaEssenciaRepository;

    @Autowired
    private FichaAmeacaRepository fichaAmeacaRepository;

    @Autowired
    private FichaProspeccaoRepository fichaProspeccaoRepository;

    @Autowired
    private FichaDescricaoFisicaRepository fichaDescricaoFisicaRepository;

    @Autowired
    private JogoRepository jogoRepository;

    @Autowired
    private JogoParticipanteRepository jogoParticipanteRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private MembroCorpoConfigRepository membroCorpoConfigRepository;

    @Autowired
    private DadoProspeccaoConfigRepository dadoProspeccaoConfigRepository;

    private static final AtomicInteger counter = new AtomicInteger(1);

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outroJogador;
    private Jogo jogo;
    private Ficha fichaMestre;
    private Ficha fichaJogador;

    @BeforeEach
    void setUp() {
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
        jogoParticipanteRepository.deleteAll();
        jogoRepository.deleteAll();
        usuarioRepository.deleteAll();

        int n = counter.getAndIncrement();

        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Vida " + n)
                .email("mestre-vida" + n + "@test.com")
                .provider("google")
                .providerId("google-mestre-vida-" + n)
                .role("MESTRE")
                .build());

        jogador = usuarioRepository.save(Usuario.builder()
                .nome("Jogador Vida " + n)
                .email("jogador-vida" + n + "@test.com")
                .provider("google")
                .providerId("google-jogador-vida-" + n)
                .role("JOGADOR")
                .build());

        outroJogador = usuarioRepository.save(Usuario.builder()
                .nome("Outro Jogador " + n)
                .email("outro-jogador-vida" + n + "@test.com")
                .provider("google")
                .providerId("google-outro-jogador-vida-" + n)
                .role("JOGADOR")
                .build());

        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder()
                .nome("Jogo Vida Teste " + n)
                .build());

        jogoParticipanteRepository.save(JogoParticipante.builder()
                .jogo(jogo)
                .usuario(jogador)
                .role(RoleJogo.JOGADOR)
                .status(StatusParticipante.APROVADO)
                .build());

        // Mestre cria sua ficha
        fichaMestre = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "NPC Mestre", null, null, null, null, null, null, true));

        // Mestre cria ficha para o jogador
        fichaJogador = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Personagem do Jogador", jogador.getId(), null, null, null, null, null, false));
        // Totais folgados: o servidor não grava vida ou essência acima do total
        folgar(fichaMestre);
        folgar(fichaJogador);
    }

    // =========================================================
    // TESTES: ATUALIZAR VIDA
    // =========================================================

    @Test
    @DisplayName("Mestre deve atualizar vida atual e essência atual com sucesso")
    void mestreDeveAtualizarVidaComSucesso() {
        // Arrange
        autenticarComo(mestre);
        var request = new AtualizarVidaRequest(50, 30, List.of());

        // Act
        fichaVidaService.atualizarVida(fichaMestre.getId(), request);

        // Assert
        FichaVida vidaAtualizada = fichaVidaRepository.findByFichaId(fichaMestre.getId()).orElseThrow();
        assertThat(vidaAtualizada.getVidaAtual()).isEqualTo(50);
        assertThat(fichaEssenciaRepository.findByFichaId(fichaMestre.getId()).orElseThrow().getEssenciaAtual())
                .isEqualTo(30);
    }

    @Test
    @DisplayName("Jogador deve atualizar vida de sua própria ficha")
    void jogadorDeveAtualizarVidaDaSuaFicha() {
        // Arrange
        autenticarComo(jogador);
        var request = new AtualizarVidaRequest(25, 10, List.of());

        // Act
        fichaVidaService.atualizarVida(fichaJogador.getId(), request);

        // Assert
        FichaVida vidaAtualizada = fichaVidaRepository.findByFichaId(fichaJogador.getId()).orElseThrow();
        assertThat(vidaAtualizada.getVidaAtual()).isEqualTo(25);
    }

    @Test
    @DisplayName("Jogador não autorizado deve receber ForbiddenException ao tentar atualizar ficha de outro")
    void jogadorNaoAutorizadoDeveReceberForbiddenAoAtualizarVida() {
        // Arrange — outroJogador não é participante do jogo
        autenticarComo(outroJogador);
        var request = new AtualizarVidaRequest(50, 30, List.of());

        // Act & Assert
        assertThrows(ForbiddenException.class,
                () -> fichaVidaService.atualizarVida(fichaJogador.getId(), request));
    }

    @Test
    @DisplayName("Deve atualizar dano nos membros do corpo ao informar lista de membros")
    void deveAtualizarDanoNosMembros() {
        // Arrange
        autenticarComo(mestre);
        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaId(fichaMestre.getId());

        // Só executa se houver membros configurados no jogo de teste
        if (membros.isEmpty()) {
            return;
        }

        FichaVidaMembro primeiroMembro = membros.get(0);
        Long membroConfigId = primeiroMembro.getMembroCorpoConfig().getId();

        var membroRequest = new AtualizarVidaRequest.MembroVidaRequest(membroConfigId, 15);
        var request = new AtualizarVidaRequest(40, 20, List.of(membroRequest));

        // Act
        fichaVidaService.atualizarVida(fichaMestre.getId(), request);

        // Assert
        FichaVidaMembro membroAtualizado = fichaVidaMembroRepository
                .findByFichaIdAndMembroCorpoConfigId(fichaMestre.getId(), membroConfigId)
                .orElseThrow();
        assertThat(membroAtualizado.getDanoRecebido()).isEqualTo(15);
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao atualizar membro inexistente")
    void deveLancarNotFoundAoAtualizarMembroInexistente() {
        // Arrange
        autenticarComo(mestre);
        Long membroConfigIdInexistente = 999999L;
        var membroRequest = new AtualizarVidaRequest.MembroVidaRequest(membroConfigIdInexistente, 10);
        var request = new AtualizarVidaRequest(40, 20, List.of(membroRequest));

        // Act & Assert
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVidaService.atualizarVida(fichaMestre.getId(), request));
    }

    @Test
    @DisplayName("Deve aceitar lista de membros vazia sem erro")
    void deveAceitarListaMembrosVazia() {
        // Arrange
        autenticarComo(mestre);
        var request = new AtualizarVidaRequest(30, 15, null);

        // Act & Assert — não deve lançar exceção
        fichaVidaService.atualizarVida(fichaMestre.getId(), request);

        FichaVida vida = fichaVidaRepository.findByFichaId(fichaMestre.getId()).orElseThrow();
        assertThat(vida.getVidaAtual()).isEqualTo(30);
    }

    // =========================================================
    // TESTES: ATUALIZAR PROSPECÇÃO
    // =========================================================

    @Test
    @DisplayName("Mestre deve atualizar quantidade de prospecção com sucesso")
    void mestreDeveAtualizarProspeccaoComSucesso() {
        // Arrange
        autenticarComo(mestre);
        List<FichaProspeccao> prospeccoes = fichaProspeccaoRepository.findByFichaId(fichaMestre.getId());

        // Só executa se houver dados de prospecção configurados
        if (prospeccoes.isEmpty()) {
            return;
        }

        FichaProspeccao primeiraPropeccao = prospeccoes.get(0);
        Long dadoProspeccaoConfigId = primeiraPropeccao.getDadoProspeccaoConfig().getId();

        var request = new AtualizarProspeccaoRequest(dadoProspeccaoConfigId, 5);

        // Act
        fichaVidaService.atualizarProspeccao(fichaMestre.getId(), request);

        // Assert
        FichaProspeccao prospeccaoAtualizada = fichaProspeccaoRepository
                .findByFichaIdAndDadoProspeccaoConfigId(fichaMestre.getId(), dadoProspeccaoConfigId)
                .orElseThrow();
        assertThat(prospeccaoAtualizada.getQuantidade()).isEqualTo(5);
    }

    @Test
    @DisplayName("Dono da ficha não define a quantidade de prospecção")
    void donoNaoDefineQuantidade() {
        var dado = dadoProspeccaoConfigRepository.findByJogoIdOrderByOrdemExibicao(
                fichaJogador.getJogo().getId()).get(0);
        var linha = fichaProspeccaoRepository
                .findByFichaIdAndDadoProspeccaoConfigId(fichaJogador.getId(), dado.getId())
                .orElseGet(() -> fichaProspeccaoRepository.save(FichaProspeccao.builder()
                        .ficha(fichaJogador).dadoProspeccaoConfig(dado).quantidade(0).build()));
        autenticarComo(jogador);

        assertThrows(ForbiddenException.class, () -> fichaVidaService.atualizarProspeccao(
                fichaJogador.getId(), new AtualizarProspeccaoRequest(dado.getId(), 9)));
        assertThat(fichaProspeccaoRepository.findById(linha.getId()).orElseThrow().getQuantidade()).isZero();
    }

    @Test
    @DisplayName("Jogador não autorizado deve receber ForbiddenException ao atualizar prospecção")
    void jogadorNaoAutorizadoDeveReceberForbiddenAoAtualizarProspeccao() {
        // Arrange — outroJogador não tem acesso à fichaJogador
        autenticarComo(outroJogador);
        var request = new AtualizarProspeccaoRequest(1L, 5);

        // Act & Assert
        assertThrows(ForbiddenException.class,
                () -> fichaVidaService.atualizarProspeccao(fichaJogador.getId(), request));
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao atualizar dado de prospecção inexistente")
    void deveLancarNotFoundAoAtualizarProspeccaoInexistente() {
        // Arrange
        autenticarComo(mestre);
        Long dadoInexistente = 999999L;
        var request = new AtualizarProspeccaoRequest(dadoInexistente, 5);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVidaService.atualizarProspeccao(fichaMestre.getId(), request));
    }

    // =========================================================
    // TESTES: LISTAR PROSPECÇÕES
    // =========================================================

    @Test
    @DisplayName("Mestre deve listar prospecções de qualquer ficha")
    void mestreDeveListarProspeccoesDeQualquerFicha() {
        // Arrange
        autenticarComo(mestre);

        // Act
        List<FichaProspeccao> prospeccoes = fichaVidaService.listarProspeccoes(fichaMestre.getId());

        // Assert — deve retornar lista (pode estar vazia se não há dados de prospecção configurados)
        assertThat(prospeccoes).isNotNull();
    }

    @Test
    @DisplayName("Jogador deve listar prospecções de sua própria ficha")
    void jogadorDeveListarProspeccoesDeSuaFicha() {
        // Arrange
        autenticarComo(jogador);

        // Act
        List<FichaProspeccao> prospeccoes = fichaVidaService.listarProspeccoes(fichaJogador.getId());

        // Assert
        assertThat(prospeccoes).isNotNull();
    }

    @Test
    @DisplayName("Jogador não autorizado deve receber ForbiddenException ao listar prospecções de ficha de outro")
    void jogadorNaoAutorizadoDeveReceberForbiddenAoListarProspeccoes() {
        // Arrange
        autenticarComo(outroJogador);

        // Act & Assert
        assertThrows(ForbiddenException.class,
                () -> fichaVidaService.listarProspeccoes(fichaJogador.getId()));
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao listar prospecções de ficha inexistente")
    void deveLancarNotFoundAoListarProspeccoesParaFichaInexistente() {
        // Arrange
        autenticarComo(mestre);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVidaService.listarProspeccoes(999999L));
    }

    // =========================================================
    // TESTES: ATUALIZAR VIDA COM FICHA INEXISTENTE
    // =========================================================

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao atualizar vida de ficha inexistente")
    void deveLancarNotFoundAoAtualizarVidaDeFichaInexistente() {
        // Arrange
        autenticarComo(mestre);
        var request = new AtualizarVidaRequest(50, 30, List.of());

        // Act & Assert
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVidaService.atualizarVida(999999L, request));
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao atualizar prospecção de ficha inexistente")
    void deveLancarNotFoundAoAtualizarProspeccaoDeFichaInexistente() {
        // Arrange
        autenticarComo(mestre);
        var request = new AtualizarProspeccaoRequest(1L, 5);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVidaService.atualizarProspeccao(999999L, request));
    }

    // =========================================================
    // TESTES: GET ESTADO-COMBATE
    // =========================================================

    @Test
    @DisplayName("Deve retornar estado de combate com vida e essência corretos")
    void deveRetornarEstadoCombateComVidaEEssenciaCorretos() {
        // Arrange
        autenticarComo(mestre);
        fichaVidaService.atualizarVida(fichaMestre.getId(),
                new AtualizarVidaRequest(42, 7, List.of()));

        // Act
        FichaEstadoCombateResponse estado = fichaVidaService.getEstadoCombate(fichaMestre.getId());

        // Assert
        assertThat(estado.vidaAtual()).isEqualTo(42);
        assertThat(estado.essenciaAtual()).isEqualTo(7);
        assertThat(estado.vidaTotal()).isGreaterThanOrEqualTo(0);
        assertThat(estado.essenciaTotal()).isGreaterThanOrEqualTo(0);
        assertThat(estado.membros()).isNotNull();
    }

    @Test
    @DisplayName("Deve retornar membros com danoRecebido persistido")
    void deveRetornarMembrosComDanoRecebidoPersistido() {
        // Arrange
        autenticarComo(mestre);
        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaId(fichaMestre.getId());

        if (membros.isEmpty()) {
            // Sem membros configurados: verifica lista vazia no response
            FichaEstadoCombateResponse estado = fichaVidaService.getEstadoCombate(fichaMestre.getId());
            assertThat(estado.membros()).isEmpty();
            return;
        }

        FichaVidaMembro primeirMembro = membros.get(0);
        Long membroConfigId = primeirMembro.getMembroCorpoConfig().getId();
        fichaVidaService.atualizarVida(fichaMestre.getId(),
                new AtualizarVidaRequest(50, 10,
                        List.of(new AtualizarVidaRequest.MembroVidaRequest(membroConfigId, 20))));

        // Act
        FichaEstadoCombateResponse estado = fichaVidaService.getEstadoCombate(fichaMestre.getId());

        // Assert
        assertThat(estado.membros()).isNotEmpty();
        FichaEstadoCombateResponse.MembroEstadoResponse membroResponse = estado.membros().stream()
                .filter(m -> m.membroCorpoConfigId().equals(membroConfigId))
                .findFirst()
                .orElseThrow();
        assertThat(membroResponse.danoRecebido()).isEqualTo(20);
        assertThat(membroResponse.vidaRestante()).isEqualTo(
                Math.max(0, membroResponse.vida() - membroResponse.danoRecebido()));
        assertThat(membroResponse.nome()).isNotBlank();
    }

    @Test
    @DisplayName("Deve lançar ResourceNotFoundException ao buscar estado-combate de ficha inexistente")
    void deveLancarNotFoundAoBuscarEstadoCombateDeFichaInexistente() {
        // Arrange
        autenticarComo(mestre);

        // Act & Assert
        assertThrows(ResourceNotFoundException.class,
                () -> fichaVidaService.getEstadoCombate(999999L));
    }

    @Test
    @DisplayName("Jogador deve acessar estado-combate de sua própria ficha")
    void jogadorDeveAcessarEstadoCombateDaSuaFicha() {
        // Arrange
        autenticarComo(jogador);

        // Act
        FichaEstadoCombateResponse estado = fichaVidaService.getEstadoCombate(fichaJogador.getId());

        // Assert
        assertThat(estado).isNotNull();
        assertThat(estado.membros()).isNotNull();
    }

    @Test
    @DisplayName("Jogador não autorizado deve receber ForbiddenException ao acessar estado-combate de ficha de outro")
    void jogadorNaoAutorizadoDeveReceberForbiddenAoBuscarEstadoCombate() {
        // Arrange — outroJogador não é participante do jogo
        autenticarComo(outroJogador);

        // Act & Assert
        assertThrows(ForbiddenException.class,
                () -> fichaVidaService.getEstadoCombate(fichaJogador.getId()));
    }

    // =========================================================
    // HELPERS
    // =========================================================

    // ==================== DANO EM MEMBRO SAI DA VIDA ====================

    @Test
    @DisplayName("Sem vida atual na requisição, desconta a diferença do dano dos membros uma vez só")
    void danoEmMembroSaiDaVidaPelaDiferenca() {
        Long membro = prepararVida(fichaJogador, 30);

        danificar(fichaJogador, membro, 5);
        assertThat(vidaAtual(fichaJogador)).isEqualTo(25);

        danificar(fichaJogador, membro, 5);
        assertThat(vidaAtual(fichaJogador)).isEqualTo(25);

        danificar(fichaJogador, membro, 8);
        assertThat(vidaAtual(fichaJogador)).isEqualTo(22);

        danificar(fichaJogador, membro, 0);
        assertThat(vidaAtual(fichaJogador)).isEqualTo(30);
    }

    @Test
    @DisplayName("A vida atual descontada fica entre zero e a vida total")
    void vidaDescontadaRespeitaOsLimites() {
        Long membro = prepararVida(fichaJogador, 4);

        danificar(fichaJogador, membro, 10);
        assertThat(vidaAtual(fichaJogador)).isZero();

        danificar(fichaJogador, membro, 0);
        assertThat(vidaAtual(fichaJogador)).isEqualTo(4);
    }

    @Test
    @DisplayName("Vida atual presente é o valor final, sem desconto por cima; essência ausente não muda")
    void vidaAtualPresenteEOValorFinal() {
        Long membro = prepararVida(fichaJogador, 30);
        int essencia = fichaEssenciaRepository.findByFichaId(fichaJogador.getId()).orElseThrow().getEssenciaAtual();

        fichaVidaService.atualizarVida(fichaJogador.getId(), new AtualizarVidaRequest(
                20, null, List.of(new AtualizarVidaRequest.MembroVidaRequest(membro, 5))));

        assertThat(vidaAtual(fichaJogador)).isEqualTo(20);
        assertThat(fichaEssenciaRepository.findByFichaId(fichaJogador.getId()).orElseThrow().getEssenciaAtual())
                .isEqualTo(essencia);
    }

    @Test
    @DisplayName("Membro fica perdido quando o dano alcança a vida dele, também no NPC")
    void membroPerdidoNoNpc() {
        autenticarComo(mestre);
        Long membro = prepararVida(fichaMestre, 30);
        FichaVidaMembro registro = fichaVidaMembroRepository
                .findByFichaIdAndMembroCorpoConfigId(fichaMestre.getId(), membro).orElseThrow();
        registro.setVida(6);
        fichaVidaMembroRepository.save(registro);

        danificar(fichaMestre, membro, 5);
        assertThat(perdido(fichaMestre, membro)).isFalse();

        danificar(fichaMestre, membro, 6);
        assertThat(perdido(fichaMestre, membro)).isTrue();
        assertThat(vidaAtual(fichaMestre)).isEqualTo(24);
    }

    private void folgar(Ficha ficha) {
        FichaVida vida = fichaVidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        vida.setVidaTotal(100);
        fichaVidaRepository.save(vida);
        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(ficha.getId()).orElseThrow();
        essencia.setTotal(100);
        fichaEssenciaRepository.save(essencia);
    }

    private Long prepararVida(Ficha ficha, int total) {
        FichaVida vida = fichaVidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        vida.setVidaTotal(total);
        vida.setTeto(total);
        vida.setVidaAtual(total);
        fichaVidaRepository.save(vida);
        return fichaVidaMembroRepository.findByFichaIdWithConfig(ficha.getId()).get(0)
                .getMembroCorpoConfig().getId();
    }

    private void danificar(Ficha ficha, Long membro, int dano) {
        fichaVidaService.atualizarVida(ficha.getId(), new AtualizarVidaRequest(
                null, null, List.of(new AtualizarVidaRequest.MembroVidaRequest(membro, dano))));
    }

    private int vidaAtual(Ficha ficha) {
        return fichaVidaRepository.findByFichaId(ficha.getId()).orElseThrow().getVidaAtual();
    }

    private boolean perdido(Ficha ficha, Long membro) {
        return fichaVidaService.getEstadoCombate(ficha.getId()).membros().stream()
                .filter(m -> m.membroCorpoConfigId().equals(membro))
                .findFirst().orElseThrow().perdido();
    }

    private void autenticarComo(Usuario usuario) {
        var auth = new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a");
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
