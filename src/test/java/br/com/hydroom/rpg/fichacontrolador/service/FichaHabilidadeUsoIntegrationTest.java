package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse.ResultadoAcaoResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Usar habilidade na Sessão")
class FichaHabilidadeUsoIntegrationTest {

    private static final String SEM_A_HABILIDADE = "Essa habilidade não está mais na ficha.";

    @Autowired private FichaHabilidadeService service;
    @Autowired private FichaVidaService fichaVidaService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private HabilidadeConfigService cadastro;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RegrasJogoRepository regrasJogoRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Ficha ficha;
    private HabilidadeConfig giro;
    private Long naFicha;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Uso " + UUID.randomUUID()).build());
        participar(jogador);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false));
        giro = noCadastro(jogo, "Giro", "2D6", 3);
        sincronizar();
        essencia(4);
        autenticarComo(jogador);
        naFicha = service.adicionar(ficha.getId(),
                new FichaHabilidadeRequest(giro.getId(), null, null, null, null)).getId();
        sincronizar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Desconta o custo uma vez só; DESFAZER devolve e não repete")
    void usaDesfaz() {
        AcaoSessaoRequest uso = usar(naFicha);

        assertThat(unico(uso).essencia()).isEqualTo(-3);
        assertThat(unico(uso).essencia()).isEqualTo(-3);
        assertThat(essenciaAtual()).isEqualTo(1);

        assertThat(unico(desfazer(uso.id())).essencia()).isEqualTo(3);
        assertThat(essenciaAtual()).isEqualTo(4);
        assertThat(unico(desfazer(uso.id())).motivo()).isEqualTo("Essa mudança já foi desfeita.");
        assertThat(essenciaAtual()).isEqualTo(4);
    }

    @Test
    @DisplayName("Sem essência suficiente nada muda, e o resto do lote entra")
    void faltaEssencia() {
        essencia(2);

        var resposta = aplicar(usar(naFicha), acao(TipoAcaoSessao.ESSENCIA, -1, null, null));

        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::motivo)
                .containsExactly("Falta essência: Giro custa 3 e você tem 2.", null);
        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::essencia).containsExactly(0, -1);
        assertThat(essenciaAtual()).isEqualTo(1);
    }

    @Test
    @DisplayName("O custo é o do servidor e o valor enviado é ignorado")
    void valorIgnorado() {
        assertThat(unico(new AcaoSessaoRequest(id(), TipoAcaoSessao.HABILIDADE, 100, null, null, null, naFicha))
                .essencia()).isEqualTo(-3);
    }

    @Test
    @DisplayName("Sem custo, tirada, de outra ficha ou ficha morta: recusada com motivo")
    void recusas() {
        Long semCusto = service.adicionar(ficha.getId(),
                new FichaHabilidadeRequest(null, "Grito", null, null, null)).getId();
        assertThat(unico(usar(semCusto)).motivo()).isEqualTo("Grito não gasta essência.");

        autenticarComo(mestre);
        Ficha outra = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Outro", jogador.getId(), null, null, null, null, null, false));
        Long daOutra = service.adicionar(outra.getId(),
                new FichaHabilidadeRequest(null, "Voo", null, null, 1)).getId();
        sincronizar();
        autenticarComo(jogador);
        assertThat(unico(usar(daOutra)).motivo()).isEqualTo(SEM_A_HABILIDADE);

        service.remover(ficha.getId(), naFicha);
        sincronizar();
        assertThat(unico(usar(naFicha)).motivo()).isEqualTo(SEM_A_HABILIDADE);

        entityManager.find(Ficha.class, ficha.getId()).setStatus(FichaStatus.MORTA);
        sincronizar();
        assertThat(unico(usar(semCusto)).motivo()).isEqualTo("Esta ficha está morta e não recebe mudanças.");
        assertThat(essenciaAtual()).isEqualTo(4);
    }

    @Test
    @DisplayName("Sem habilidadeId o pedido é recusado")
    void semId() {
        assertThatThrownBy(() -> aplicar(acao(TipoAcaoSessao.HABILIDADE, null, null, null)))
                .isInstanceOf(BusinessException.class).hasMessage("Informe a habilidade.");
    }

    @Test
    @DisplayName("Habilidades ou Essência desligadas: recusada, e a lista do estado respeita a parte")
    void partesDesligadasRecusam() {
        partesDesligadas(Set.of("HABILIDADES"));
        sincronizar();
        var resposta = aplicar(usar(naFicha));
        assertThat(resposta.resultados().getFirst().motivo()).isEqualTo("As habilidades estão desligadas neste jogo.");
        assertThat(resposta.estado().habilidades()).isEmpty();

        partesDesligadas(Set.of("ESSENCIA"));
        sincronizar();
        assertThat(unico(usar(naFicha)).motivo()).isEqualTo("A essência está desligada neste jogo.");

        partesDesligadas(Set.of());
        sincronizar();
        assertThat(essenciaAtual()).isEqualTo(4);
    }

    @Test
    @DisplayName("Tirar a habilidade ou mudar o custo depois não muda o que o DESFAZER devolve")
    void desfazerSemAHabilidade() {
        AcaoSessaoRequest uso = usar(naFicha);
        unico(uso);
        service.remover(ficha.getId(), naFicha);
        sincronizar();

        unico(desfazer(uso.id()));

        assertThat(essenciaAtual()).isEqualTo(4);
    }

    @Test
    @DisplayName("O estado de combate traz as habilidades com o custo do cadastro")
    void estadoTraz() {
        service.adicionar(ficha.getId(), new FichaHabilidadeRequest(null, "Grito", "medo", "alto", null));
        autenticarComo(mestre);
        HabilidadeConfig noJogo = cadastro.buscarPorId(giro.getId());
        noJogo.setCustoEssencia(2);
        cadastro.atualizar(noJogo.getId(), noJogo);
        sincronizar();

        var habilidades = fichaVidaService.getEstadoCombate(ficha.getId()).habilidades();

        assertThat(habilidades).extracting(h -> h.nome()).containsExactly("Giro", "Grito");
        assertThat(habilidades.getFirst().id()).isEqualTo(naFicha);
        assertThat(habilidades.getFirst().custoEssencia()).isEqualTo(2);
        assertThat(habilidades.getFirst().danoEfeito()).isEqualTo("2D6");
        assertThat(habilidades.get(1).descricao()).isEqualTo("alto");
        assertThat(habilidades.get(1).custoEssencia()).isNull();
    }

    private AcoesSessaoResponse aplicar(AcaoSessaoRequest... acoes) {
        sincronizar();
        return fichaVidaService.aplicarAcoes(ficha.getId(), List.of(acoes));
    }

    private ResultadoAcaoResponse unico(AcaoSessaoRequest acao) {
        return aplicar(acao).resultados().getFirst();
    }

    private static String id() {
        return UUID.randomUUID().toString();
    }

    private static AcaoSessaoRequest usar(Long habilidadeId) {
        return new AcaoSessaoRequest(id(), TipoAcaoSessao.HABILIDADE, null, null, null, null, habilidadeId);
    }

    private static AcaoSessaoRequest desfazer(String alvo) {
        return acao(TipoAcaoSessao.DESFAZER, null, null, alvo);
    }

    private static AcaoSessaoRequest acao(TipoAcaoSessao tipo, Integer valor, Long membro, String alvo) {
        return new AcaoSessaoRequest(id(), tipo, valor, membro, alvo);
    }

    private void essencia(int atual) {
        sincronizar();
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = ?, total = 4 WHERE ficha_id = ?", atual, ficha.getId());
    }

    private int essenciaAtual() {
        sincronizar();
        return jdbc.queryForObject("SELECT essencia_atual FROM ficha_essencia WHERE ficha_id = ?",
                Integer.class, ficha.getId());
    }

    private void partesDesligadas(Set<String> partes) {
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogo.getId())
                .orElseGet(() -> RegrasJogo.builder().jogo(entityManager.find(Jogo.class, jogo.getId())).build());
        regras.setPartesDesligadas(new java.util.HashSet<>(partes));
        regrasJogoRepository.save(regras);
    }

    private HabilidadeConfig noCadastro(Jogo alvo, String nome, String dano, Integer custo) {
        return cadastro.criar(HabilidadeConfig.builder()
                .jogo(alvo).nome(nome).danoEfeito(dano).custoEssencia(custo).build());
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void participar(Usuario usuario) {
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(usuario).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    private void autenticarComo(Usuario usuario, String... papeis) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), "n/a",
                java.util.Arrays.stream(papeis).map(SimpleGrantedAuthority::new).toList()));
    }
}
