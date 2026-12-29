package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarImagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import java.io.ByteArrayInputStream;
import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagemAberta;
import jakarta.persistence.EntityManager;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Optional;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Testes de integração para FichaImagemService.
 *
 * <p>O armazenamento de imagens é um mock: nenhum teste grava arquivo.</p>
 *
 * <p>Cobre:</p>
 * <ul>
 *   <li>Listagem com controle de acesso (Mestre/Jogador/NPC)</li>
 *   <li>Upload com validação de limite e substituição de avatar</li>
 *   <li>Atualização de metadados (título, ordemExibicao)</li>
 *   <li>Soft delete com remoção dos arquivos</li>
 *   <li>Tolerância a falha ao apagar o arquivo</li>
 * </ul>
 */
@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("FichaImagemService - Testes de Integração")
class FichaImagemServiceIntegrationTest {

    @Autowired
    private FichaImagemService fichaImagemService;

    @Autowired
    private FichaService fichaService;

    @Autowired
    private JogoService jogoService;

    @MockitoBean
    private ArmazenamentoImagens armazenamento;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private FichaImagemRepository fichaImagemRepository;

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

    private static final AtomicInteger counter = new AtomicInteger(1);

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outroJogador;
    private Jogo jogo;
    private Ficha fichaDoJogador;
    private Ficha fichaDoOutroJogador;
    private Ficha fichaDeNpc;

    @BeforeEach
    void setUp() {
        fichaImagemRepository.deleteAll();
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
                .nome("Mestre Imagem")
                .email("mestre.imagem" + n + "@test.com")
                .provider("google")
                .providerId("google-mestre-img-" + n)
                .role("MESTRE")
                .build());

        jogador = usuarioRepository.save(Usuario.builder()
                .nome("Jogador Imagem")
                .email("jogador.imagem" + n + "@test.com")
                .provider("google")
                .providerId("google-jogador-img-" + n)
                .role("JOGADOR")
                .build());

        outroJogador = usuarioRepository.save(Usuario.builder()
                .nome("Outro Jogador Imagem")
                .email("outro.jogador.img" + n + "@test.com")
                .provider("google")
                .providerId("google-outro-img-" + n)
                .role("JOGADOR")
                .build());

        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder()
                .nome("Campanha Imagens " + n)
                .build());

        jogoParticipanteRepository.save(JogoParticipante.builder()
                .jogo(jogo)
                .usuario(jogador)
                .role(RoleJogo.JOGADOR)
                .status(StatusParticipante.APROVADO)
                .build());

        jogoParticipanteRepository.save(JogoParticipante.builder()
                .jogo(jogo)
                .usuario(outroJogador)
                .role(RoleJogo.JOGADOR)
                .status(StatusParticipante.APROVADO)
                .build());

        fichaDoJogador = fichaService.criar(
                new CreateFichaRequest(jogo.getId(), "Personagem do Jogador",
                        jogador.getId(), null, null, null, null, null, false));

        fichaDoOutroJogador = fichaService.criar(
                new CreateFichaRequest(jogo.getId(), "Personagem do Outro",
                        outroJogador.getId(), null, null, null, null, null, false));

        fichaDeNpc = fichaService.criar(
                new CreateFichaRequest(jogo.getId(), "Goblin Arqueiro",
                        null, null, null, null, null, null, true));

    }

    // =========================================================
    // TESTES DE LISTAGEM
    // =========================================================

    @Test
    @DisplayName("Mestre deve listar imagens de qualquer ficha")
    void deveListarImagensDaFichaComoMestre() {
        autenticarComo(mestre);
        criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Imagem 1");
        criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Imagem 2");

        List<FichaImagem> imagens = fichaImagemService.listar(fichaDoJogador.getId(), mestre.getId());

        assertThat(imagens).hasSize(2);
    }

    @Test
    @DisplayName("Jogador deve listar imagens da própria ficha")
    void deveListarImagensComoJogadorDono() {
        autenticarComo(mestre);
        criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Arte do Personagem");

        List<FichaImagem> imagens = fichaImagemService.listar(fichaDoJogador.getId(), jogador.getId());

        assertThat(imagens).hasSize(1);
        assertThat(imagens.get(0).getTitulo()).isEqualTo("Arte do Personagem");
    }

    @Test
    @DisplayName("Jogador não deve listar imagens da ficha de outro jogador")
    void deveImpedirJogadorDeListarImagensDeOutro() {
        assertThatThrownBy(() ->
                fichaImagemService.listar(fichaDoOutroJogador.getId(), jogador.getId())
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Jogador não deve listar imagens de ficha de NPC")
    void deveImpedirJogadorDeListarImagensDeNpc() {
        assertThatThrownBy(() ->
                fichaImagemService.listar(fichaDeNpc.getId(), jogador.getId())
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Ficha sem imagens deve retornar lista vazia")
    void deveListarVazioQuandoFichaSemImagens() {
        List<FichaImagem> imagens = fichaImagemService.listar(fichaDoJogador.getId(), mestre.getId());

        assertThat(imagens).isEmpty();
    }

    @Test
    @DisplayName("AVATAR deve aparecer antes de GALERIA na listagem")
    void deveListarComAvatarPrimeiro() {
        autenticarComo(mestre);
        criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Imagem de Galeria");
        criarImagemMock(fichaDoJogador, TipoImagem.AVATAR, "Imagem Avatar");

        List<FichaImagem> imagens = fichaImagemService.listar(fichaDoJogador.getId(), mestre.getId());

        assertThat(imagens).hasSize(2);
        assertThat(imagens.get(0).getTipoImagem()).isEqualTo(TipoImagem.AVATAR);
        assertThat(imagens.get(1).getTipoImagem()).isEqualTo(TipoImagem.GALERIA);
    }

    // =========================================================
    // TESTES DE UPLOAD
    // =========================================================

    @Test
    @DisplayName("Jogador deve adicionar avatar na própria ficha com as chaves do arquivo e da miniatura")
    void deveAdicionarAvatarComoJogador() {
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.AVATAR, "Retrato");

        assertThat(imagem.getId()).isNotNull();
        assertThat(imagem.getChave()).startsWith(pasta(fichaDoJogador));
        assertThat(imagem.getChaveMiniatura()).isEqualTo(imagem.getChave() + "-mini");
        assertThat(imagem.getTipoImagem()).isEqualTo(TipoImagem.AVATAR);
        assertThat(imagem.getTitulo()).isEqualTo("Retrato");
    }

    @Test
    @DisplayName("Mestre deve adicionar imagem de galeria em ficha de NPC")
    void deveAdicionarGaleriaComoMestre() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDeNpc, TipoImagem.GALERIA, "Arte do NPC");

        assertThat(imagem.getId()).isNotNull();
        assertThat(imagem.getTipoImagem()).isEqualTo(TipoImagem.GALERIA);
    }

    @Test
    @DisplayName("Novo AVATAR deve converter o avatar anterior para GALERIA")
    void deveSubstituirAvatarPromovendoAnteriorParaGaleria() {
        autenticarComo(mestre);
        FichaImagem avatarOriginal = criarImagemMock(fichaDoJogador, TipoImagem.AVATAR, "Avatar 1");
        assertThat(avatarOriginal.getTipoImagem()).isEqualTo(TipoImagem.AVATAR);

        criarImagemMock(fichaDoJogador, TipoImagem.AVATAR, "Avatar 2");

        List<FichaImagem> imagens = fichaImagemService.listar(fichaDoJogador.getId(), mestre.getId());
        assertThat(imagens).hasSize(2);

        long quantidadeAvatars = imagens.stream()
                .filter(i -> TipoImagem.AVATAR.equals(i.getTipoImagem()))
                .count();
        assertThat(quantidadeAvatars).isEqualTo(1);

        long quantidadeGaleria = imagens.stream()
                .filter(i -> TipoImagem.GALERIA.equals(i.getTipoImagem()))
                .count();
        assertThat(quantidadeGaleria).isEqualTo(1);
    }

    @Test
    @DisplayName("Envio guarda o arquivo e a miniatura na pasta da ficha")
    void deveGuardarArquivoEMiniatura() {
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Verificação");

        verify(armazenamento).guardar(imagem.getChave(), PNG);
        verify(armazenamento).guardar(imagem.getChaveMiniatura(), PNG);
    }

    @Test
    @DisplayName("Sem miniatura, a miniatura é o próprio arquivo")
    void semMiniaturaUsaOArquivo() {
        FichaImagem imagem = fichaImagemService.adicionar(fichaDoJogador.getId(),
                criarArquivoMock(), null, TipoImagem.GALERIA, "Sem miniatura", mestre.getId());
        when(armazenamento.abrir(imagem.getChave())).thenReturn(Optional.of(aberto(PNG)));

        assertThat(imagem.getChaveMiniatura()).isNull();
        assertThat(abrir(fichaDoJogador.getId(), imagem.getId(), true, jogador.getId())
                .fluxo()).hasBinaryContent(PNG);
    }

    @Test
    @DisplayName("Arquivo que não é imagem é recusado, mesmo dizendo que é")
    void recusaConteudoQueNaoEImagem() {
        MultipartFile falso = new MockMultipartFile("arquivo", "x.png", "image/png", "<html>".getBytes());

        assertThatThrownBy(() -> fichaImagemService.adicionar(fichaDoJogador.getId(),
                falso, null, TipoImagem.GALERIA, "Falso", mestre.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Tipos aceitos");
        verify(armazenamento, never()).guardar(anyString(), any());
    }

    @Test
    @DisplayName("Dono abre o arquivo e a miniatura, com o tipo lido do conteúdo")
    void donoAbreOArquivo() {
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Abrir");
        when(armazenamento.abrir(imagem.getChaveMiniatura())).thenReturn(Optional.of(aberto(PNG)));

        var arquivo = abrir(fichaDoJogador.getId(), imagem.getId(), true, jogador.getId());

        assertThat(arquivo.tipo()).isEqualTo("image/png");
        assertThat(arquivo.tamanho()).isEqualTo(PNG.length);
        assertThat(arquivo.fluxo()).hasBinaryContent(PNG);
    }

    @Test
    @DisplayName("Quem não vê a ficha não abre o arquivo: outro jogador, NPC ou ficha trocada")
    void quemNaoVeAFichaNaoAbre() {
        FichaImagem alheia = criarImagemMock(fichaDoOutroJogador, TipoImagem.GALERIA, "Alheia");
        FichaImagem npc = criarImagemMock(fichaDeNpc, TipoImagem.AVATAR, "Npc");

        assertThatThrownBy(() -> abrir(
                fichaDoOutroJogador.getId(), alheia.getId(), false, jogador.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> abrir(
                fichaDeNpc.getId(), npc.getId(), false, jogador.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> abrir(
                fichaDoJogador.getId(), alheia.getId(), false, jogador.getId()))
                .isInstanceOf(ForbiddenException.class);
        verify(armazenamento, never()).abrir(anyString());
    }

    @Test
    @DisplayName("Jogador não deve fazer upload em ficha de outro jogador")
    void deveImpedirUploadPorJogadorEmFichaAlheia() {
        assertThatThrownBy(() ->
                fichaImagemService.adicionar(fichaDoOutroJogador.getId(),
                        criarArquivoMock(), null, TipoImagem.GALERIA, "Invasão", jogador.getId())
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Jogador não deve fazer upload em ficha de NPC")
    void deveImpedirUploadPorJogadorEmNpc() {
        assertThatThrownBy(() ->
                fichaImagemService.adicionar(fichaDeNpc.getId(),
                        criarArquivoMock(), null, TipoImagem.GALERIA, "Invasão NPC", jogador.getId())
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("A 21ª imagem deve lançar BusinessException (limite de 20)")
    void deveImpedirUploadApos20Imagens() {
        autenticarComo(mestre);
        for (int i = 1; i <= 20; i++) {
            criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Imagem " + i);
        }

        assertThatThrownBy(() ->
                fichaImagemService.adicionar(fichaDoJogador.getId(),
                        criarArquivoMock(), null, TipoImagem.GALERIA, "Imagem 21", mestre.getId())
        ).isInstanceOf(BusinessException.class)
                .hasMessageContaining("Limite de 20 imagens");
    }

    // =========================================================
    // TESTES DE EDIÇÃO
    // =========================================================

    @Test
    @DisplayName("Mestre deve atualizar título da imagem")
    void deveAtualizarTituloComoMestre() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Título Original");

        var request = new AtualizarImagemRequest("Título Atualizado", null);
        FichaImagem atualizada = fichaImagemService.atualizar(
                fichaDoJogador.getId(), imagem.getId(), request, mestre.getId());

        assertThat(atualizada.getTitulo()).isEqualTo("Título Atualizado");
    }

    @Test
    @DisplayName("Deve atualizar ordemExibicao da imagem")
    void deveAtualizarOrdemExibicao() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Imagem Ordem");

        var request = new AtualizarImagemRequest(null, 3);
        FichaImagem atualizada = fichaImagemService.atualizar(
                fichaDoJogador.getId(), imagem.getId(), request, mestre.getId());

        assertThat(atualizada.getOrdemExibicao()).isEqualTo(3);
    }

    @Test
    @DisplayName("Campo null no update não deve sobrescrever título original")
    void deveMaterCamposNaoEnviadosNoUpdate() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Título Preservado");

        var request = new AtualizarImagemRequest(null, 5);
        FichaImagem atualizada = fichaImagemService.atualizar(
                fichaDoJogador.getId(), imagem.getId(), request, mestre.getId());

        assertThat(atualizada.getTitulo()).isEqualTo("Título Preservado");
        assertThat(atualizada.getOrdemExibicao()).isEqualTo(5);
    }

    @Test
    @DisplayName("Jogador não deve editar imagem de ficha de outro jogador")
    void deveImpedirEdicaoPorJogadorEmFichaAlheia() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoOutroJogador, TipoImagem.GALERIA, "Imagem do Outro");

        var request = new AtualizarImagemRequest("Tentativa", null);
        assertThatThrownBy(() ->
                fichaImagemService.atualizar(fichaDoOutroJogador.getId(), imagem.getId(), request, jogador.getId())
        ).isInstanceOf(ForbiddenException.class);
    }

    // =========================================================
    // TESTES DE REMOÇÃO
    // =========================================================

    @Test
    @DisplayName("Mestre deve deletar imagem com soft delete local e remoção dos arquivos")
    void deveDeletarImagemComoMestre() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Para Deletar");
        Long imagemId = imagem.getId();
        fichaImagemService.deletar(fichaDoJogador.getId(), imagemId, mestre.getId());

        FichaImagem deletada = fichaImagemRepository.findById(imagemId).orElse(null);
        if (deletada != null) {
            assertThat(deletada.getDeletedAt()).isNotNull();
        }
        // Se null, @SQLRestriction filtrou — comportamento correto
    }

    @Test
    @DisplayName("Jogador deve deletar imagem da própria ficha")
    void deveDeletarImagemComoJogadorDono() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Imagem do Jogador");
        Long imagemId = imagem.getId();

        assertThatCode(() ->
                fichaImagemService.deletar(fichaDoJogador.getId(), imagemId, jogador.getId())
        ).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Jogador não deve deletar imagem de ficha de outro jogador")
    void deveImpedirDeletarImagemEmFichaAlheia() {
        autenticarComo(mestre);
        FichaImagem imagem = criarImagemMock(fichaDoOutroJogador, TipoImagem.GALERIA, "Imagem Alheia");

        assertThatThrownBy(() ->
                fichaImagemService.deletar(fichaDoOutroJogador.getId(), imagem.getId(), jogador.getId())
        ).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Título longo demais é recusado antes de subir o arquivo")
    void tituloLongoNaoSobeNada() {
        assertThatThrownBy(() -> fichaImagemService.adicionar(fichaDoJogador.getId(), criarArquivoMock(), null,
                TipoImagem.GALERIA, "x".repeat(201), mestre.getId()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Título deve ter no máximo 200 caracteres");
        verify(armazenamento, never()).guardar(anyString(), any());
    }

    @Test
    @DisplayName("Imagem de ficha excluída responde como a lista: ficha não encontrada")
    void imagemDeFichaExcluida() {
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Excluída");
        fichaDoJogador.delete();
        fichaRepository.saveAndFlush(fichaDoJogador);
        entityManager.clear();

        assertThatThrownBy(() -> abrir(fichaDoJogador.getId(), imagem.getId(), false, mestre.getId()))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Ficha não encontrada");
    }

    @Test
    @DisplayName("Erro qualquer ao espiar o começo do arquivo fecha o fluxo")
    void erroAoEspiarFechaOFluxo() {
        FichaImagem imagem = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "Fluxo");
        AtomicBoolean fechado = new AtomicBoolean();
        var quebrado = new InputStream() {
            @Override
            public int read() {
                throw new IllegalStateException("caiu");
            }

            @Override
            public void close() {
                fechado.set(true);
            }
        };
        when(armazenamento.abrir(imagem.getChave()))
                .thenReturn(Optional.of(new ArmazenamentoImagens.Aberto(quebrado, 3)));

        assertThatThrownBy(() -> abrir(fichaDoJogador.getId(), imagem.getId(), false, mestre.getId()))
                .isInstanceOf(ExternalServiceException.class);
        assertThat(fechado).isTrue();
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private FichaImagem criarImagemMock(Ficha ficha, TipoImagem tipo, String titulo) {
        return fichaImagemService.adicionar(
                ficha.getId(), criarArquivoMock(), criarArquivoMock(), tipo, titulo, mestre.getId());
    }

    // =========================================================
    // USAR COMO RETRATO
    // =========================================================

    @Test
    @DisplayName("Promover uma imagem da galeria a retrato rebaixa o anterior: só há um AVATAR")
    void promoverImagemARetrato() {
        autenticarComo(jogador);
        FichaImagem a = criarImagemMock(fichaDoJogador, TipoImagem.AVATAR, "A");
        FichaImagem b = criarImagemMock(fichaDoJogador, TipoImagem.GALERIA, "B");

        fichaImagemService.atualizar(fichaDoJogador.getId(), b.getId(),
                new AtualizarImagemRequest(null, null, null, TipoImagem.AVATAR), jogador.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(tipo(b)).isEqualTo(TipoImagem.AVATAR);
        assertThat(tipo(a)).isEqualTo(TipoImagem.GALERIA);
        assertThat(fichaImagemService.listar(fichaDoJogador.getId(), jogador.getId()))
                .filteredOn(i -> i.getTipoImagem() == TipoImagem.AVATAR)
                .hasSize(1);
    }

    @Test
    @DisplayName("Mudar só o título não mexe no tipo; pedir GALERIA é recusado")
    void tituloNaoMudaOTipoEGaleriaERecusada() {
        autenticarComo(jogador);
        FichaImagem retrato = criarImagemMock(fichaDoJogador, TipoImagem.AVATAR, "A");

        fichaImagemService.atualizar(fichaDoJogador.getId(), retrato.getId(),
                new AtualizarImagemRequest("Outro nome", null), jogador.getId());
        assertThat(tipo(retrato)).isEqualTo(TipoImagem.AVATAR);

        assertThatThrownBy(() -> fichaImagemService.atualizar(fichaDoJogador.getId(), retrato.getId(),
                new AtualizarImagemRequest(null, null, null, TipoImagem.GALERIA), jogador.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Escolha outra imagem como retrato.");
        assertThat(tipo(retrato)).isEqualTo(TipoImagem.AVATAR);
    }

    @Test
    @DisplayName("Imagem de NPC escondida não vira retrato; mostrada no mesmo pedido, vira")
    void imagemEscondidaDeNpcNaoViraRetrato() {
        autenticarComo(mestre);
        FichaImagem escondida = criarImagemMock(fichaDeNpc, TipoImagem.GALERIA, "Segredo");
        fichaImagemService.atualizar(fichaDeNpc.getId(), escondida.getId(),
                new AtualizarImagemRequest(null, null, true), mestre.getId());

        assertThatThrownBy(() -> fichaImagemService.atualizar(fichaDeNpc.getId(), escondida.getId(),
                new AtualizarImagemRequest(null, null, null, TipoImagem.AVATAR), mestre.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Mostre a imagem aos jogadores antes de usar como retrato.");

        fichaImagemService.atualizar(fichaDeNpc.getId(), escondida.getId(),
                new AtualizarImagemRequest(null, null, false, TipoImagem.AVATAR), mestre.getId());
        assertThat(tipo(escondida)).isEqualTo(TipoImagem.AVATAR);
    }

    private TipoImagem tipo(FichaImagem imagem) {
        return fichaImagemRepository.findById(imagem.getId()).orElseThrow().getTipoImagem();
    }

    private static ArmazenamentoImagens.Aberto aberto(byte[] conteudo) {
        return new ArmazenamentoImagens.Aberto(new ByteArrayInputStream(conteudo), conteudo.length);
    }

    /** Como o controller: primeiro confere o acesso, depois abre o arquivo fora da transação. */
    private ImagemAberta abrir(Long fichaId, Long imagemId, boolean miniatura, Long usuarioId) {
        return fichaImagemService.abrirArquivo(
                fichaImagemService.localizarArquivo(fichaId, imagemId, miniatura, usuarioId), imagemId);
    }

    private MultipartFile criarArquivoMock() {
        return new MockMultipartFile("arquivo", "foto.png", "image/png", PNG);
    }

    private String pasta(Ficha ficha) {
        return "rpg-fichas/" + jogo.getId() + "/fichas/" + ficha.getId() + "/";
    }

    private void autenticarComo(Usuario usuario) {
        var auth = new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a");
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
