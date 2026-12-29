package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAptidaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarAnotacaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoAnotacao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Ficha morta ou abandonada é só leitura para o jogador")
class FichaEncerradaSoLeituraIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaVantagemService vantagemService;
    @Autowired private FichaTituloService tituloService;
    @Autowired private FichaAparenciaService aparenciaService;
    @Autowired private FichaAnotacaoService anotacaoService;
    @Autowired private JogoService jogoService;
    @Autowired private KitInicialFichaService kitService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private FichaAtributoRepository atributoRepository;
    @Autowired private FichaAptidaoRepository aptidaoRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private GeneroConfigRepository generoRepository;
    @Autowired private IndoleConfigRepository indoleRepository;
    @Autowired private PresencaConfigRepository presencaRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long ficha;
    private Long atributo;
    private Long aptidao;
    private Long vantagemNova;
    private Long vantagemTida;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        como(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Encerrada " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        // Toda classe pronta é de uma raça ou insólita: a primeira passa a ser de qualquer uma
        var classe = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        classe.setRacaIds(new ArrayList<>());
        classeRepository.save(classe);
        ficha = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", jogador.getId(),
                racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                classe.getId(),
                generoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                indoleRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                presencaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                false)).getId();
        aparenciaService.salvar(ficha, new AparenciaRequest(170, null, 25, "castanhos", "preto", null, null, true));
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        sincronizar();
        fichaService.completar(ficha);
        sincronizar();

        atributo = atributoRepository.findByFichaIdWithConfig(ficha).getFirst().getAtributoConfig().getId();
        aptidao = aptidaoRepository.findByFichaIdWithConfig(ficha).getFirst().getAptidaoConfig().getId();
        vantagemNova = vantagem("Nova").getId();
        vantagemTida = fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(entityManager.getReference(Ficha.class, ficha))
                .vantagemConfig(vantagem("Tida")).nivelAtual(1).custoPago(0).build()).getId();
        sincronizar();
    }

    @ParameterizedTest
    @EnumSource(value = FichaStatus.class, names = {"MORTA", "ABANDONADA"})
    @DisplayName("jogador não muda nada da ficha encerrada")
    void jogadorRecusado(FichaStatus status) {
        encerrar(status);
        String texto = status == FichaStatus.MORTA
                ? "Esta ficha está morta e não recebe mudanças."
                : "Esta ficha foi abandonada e não recebe mudanças.";
        List<Object> antes = retrato();
        como(jogador);

        List<Runnable> rotas = List.of(
                () -> fichaService.atualizar(ficha, nome("Outro")),
                () -> fichaService.atualizarAtributos(ficha, List.of(new AtualizarAtributoRequest(atributo, 1, null, null))),
                () -> fichaService.atualizarAptidoes(ficha, List.of(new AtualizarAptidaoRequest(aptidao, 1, null, null))),
                () -> fichaService.definirNumeroSorte(ficha, 3),
                () -> fichaService.completar(ficha),
                () -> aparenciaService.salvar(ficha, new AparenciaRequest(171, null, 25, "castanhos", "preto", null, null, null)),
                () -> vidaService.atualizarVida(ficha, new AtualizarVidaRequest(1, null, null)),
                () -> vantagemService.comprar(ficha, vantagemNova),
                () -> vantagemService.aumentarNivel(ficha, vantagemTida),
                () -> tituloService.exibir(ficha, null, null));

        for (Runnable rota : rotas) {
            assertThatThrownBy(rota::run).isInstanceOf(BusinessException.class).hasMessage(texto);
        }
        assertThat(retrato()).isEqualTo(antes);
    }

    @ParameterizedTest
    @EnumSource(value = FichaStatus.class, names = {"MORTA", "ABANDONADA"})
    @DisplayName("descrição e anotação continuam gravando")
    void diarioAberto(FichaStatus status) {
        encerrar(status);
        como(jogador);

        fichaService.atualizarDescricao(ficha, "Descansa em paz");
        var nota = anotacaoService.criar(ficha,
                new CriarAnotacaoRequest("Adeus", "Fim", TipoAnotacao.JOGADOR, false, null, null), jogador.getId());
        sincronizar();

        assertThat(nota.getId()).isNotNull();
        assertThat(jdbc.queryForObject("SELECT descricao FROM fichas WHERE id = ?", String.class, ficha))
                .isEqualTo("Descansa em paz");
    }

    @ParameterizedTest
    @EnumSource(value = FichaStatus.class, names = {"MORTA", "ABANDONADA"})
    @DisplayName("o Mestre segue podendo")
    void mestrePassa(FichaStatus status) {
        encerrar(status);
        como(mestre);

        fichaService.atualizar(ficha, nome("Renomeado"));
        fichaService.atualizarAtributos(ficha, List.of(new AtualizarAtributoRequest(atributo, 1, null, null)));
        fichaService.atualizarAptidoes(ficha, List.of(new AtualizarAptidaoRequest(aptidao, 1, null, null)));
        fichaService.definirNumeroSorte(ficha, 3);
        aparenciaService.salvar(ficha, new AparenciaRequest(171, null, 25, "castanhos", "preto", null, null, true));
        vidaService.atualizarVida(ficha, new AtualizarVidaRequest(1, null, null));
        vantagemService.comprar(ficha, vantagemNova);
        vantagemService.aumentarNivel(ficha, vantagemTida);
        tituloService.exibir(ficha, null, null);
        sincronizar();

        assertThat(jdbc.queryForObject("SELECT nome FROM fichas WHERE id = ?", String.class, ficha))
                .isEqualTo("Renomeado");
        assertThat(fichaService.completar(ficha).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    private static UpdateFichaRequest nome(String nome) {
        return new UpdateFichaRequest(nome, null, null, null, null, null, null, null, null);
    }

    private VantagemConfig vantagem(String nome) {
        return vantagemRepository.save(VantagemConfig.builder().jogo(jogo).nome(nome)
                .tipoVantagem(TipoVantagem.VANTAGEM).formulaCusto("0").nivelMaximo(3)
                .permiteEscolhaJogador(true).build());
    }

    private List<Object> retrato() {
        return new ArrayList<>(java.util.stream.Stream.of("fichas WHERE id", "ficha_atributos WHERE ficha_id",
                        "ficha_aptidoes WHERE ficha_id", "ficha_vida WHERE ficha_id",
                        "ficha_descricao_fisica WHERE ficha_id", "ficha_vantagens WHERE ficha_id")
                .map(de -> (Object) jdbc.queryForList("SELECT * FROM " + de + " = ? ORDER BY id", ficha))
                .toList());
    }

    private void encerrar(FichaStatus status) {
        jdbc.update("UPDATE fichas SET status = ? WHERE id = ?", status.name(), ficha);
        sincronizar();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private void como(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a",
                        List.of(new SimpleGrantedAuthority(usuario == mestre ? "ROLE_MESTRE" : "ROLE_JOGADOR"))));
    }

    private Usuario usuario(String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(papel).email(papel + id + "@test.com").provider("google").providerId(id).build());
    }
}
