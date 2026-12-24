package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse.ResultadoAcaoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAcaoSessaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.RegrasSessaoService.RegrasSessao;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Ações da sessão — Testes de Integração")
class FichaAcoesSessaoIntegrationTest {

    @Autowired private FichaVidaService fichaVidaService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaAcaoSessaoRepository acaoRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    @MockitoBean private RegrasSessaoService regrasSessaoService;

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outroJogador;
    private Jogo jogo;
    private Ficha ficha;
    private Long braco;

    @BeforeEach
    void setUp() {
        regras(true, true);
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        outroJogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Sessão " + UUID.randomUUID()).build());
        participar(jogador);
        participar(outroJogador);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false));
        sincronizar();
        braco = jdbc.queryForObject(
                "SELECT MIN(membro_corpo_config_id) FROM ficha_vida_membros WHERE ficha_id = ?", Long.class, ficha.getId());
        jdbc.update("UPDATE ficha_vida SET vida_atual = 18, vida_total = 18 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 4, total = 4 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_vida_membros SET vida = 8, dano_recebido = 0 WHERE ficha_id = ?", ficha.getId());
    }

    // 1
    @Test
    @DisplayName("Ação repetida vale uma única vez e devolve o mesmo efeito")
    void acaoRepetidaValeUmaVez() {
        AcaoSessaoRequest dano = vida(-5);

        assertThat(unico(dano).vida()).isEqualTo(-5);
        assertThat(unico(dano).vida()).isEqualTo(-5);
        assertThat(vidaAtual()).isEqualTo(13);
    }

    @Test
    @DisplayName("Mesmo id duas vezes no mesmo lote desconta uma vez")
    void mesmoIdNoMesmoLote() {
        AcaoSessaoRequest dano = vida(-5);

        var resposta = aplicar(dano, dano);

        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::vida).containsExactly(-5, -5);
        assertThat(vidaAtual()).isEqualTo(13);
    }

    // 2
    @Test
    @DisplayName("Repetição atrasada não desfaz a cura feita por outra pessoa")
    void repeticaoAtrasadaNaoDesfazCura() {
        AcaoSessaoRequest dano = vida(-5);
        unico(dano);
        autenticarComo(mestre);
        unico(vida(5));
        autenticarComo(jogador);

        var resposta = aplicar(dano);

        assertThat(resposta.estado().vidaAtual()).isEqualTo(18);
        assertThat(vidaAtual()).isEqualTo(18);
    }

    // 3
    @Test
    @DisplayName("Corte no zero é o efeito gravado, e desfazer duas vezes não soma")
    void desfazerRespeitaOCorte() {
        definirVida(3);
        AcaoSessaoRequest dano = vida(-5);
        assertThat(unico(dano).vida()).isEqualTo(-3);
        assertThat(vidaAtual()).isZero();

        assertThat(unico(desfazer(dano.id())).vida()).isEqualTo(3);
        assertThat(vidaAtual()).isEqualTo(3);

        var segunda = unico(desfazer(dano.id()));
        assertThat(segunda.motivo()).isEqualTo("Essa mudança já foi desfeita.");
        assertThat(segunda.vida()).isZero();
        assertThat(vidaAtual()).isEqualTo(3);
    }

    @Test
    @DisplayName("Desfazer alvo desconhecido explica o motivo")
    void desfazerAlvoDesconhecido() {
        assertThat(unico(desfazer("nao-existe-1")).motivo()).isEqualTo("Não dá mais para desfazer essa mudança.");
    }

    // 4
    @Test
    @DisplayName("Dano no membro sai também da vida total")
    void danoNoMembroDesconta() {
        var resultado = unico(membro(braco, -5));

        assertThat(resultado.membro()).isEqualTo(-5);
        assertThat(resultado.vida()).isEqualTo(-5);
        assertThat(resultado.membroId()).isEqualTo(braco);
        assertThat(vidaAtual()).isEqualTo(13);
        assertThat(dano(braco)).isEqualTo(5);
    }

    @Test
    @DisplayName("Desfazer dano no membro devolve só o que saiu da vida e zera o membro")
    void desfazerDanoNoMembro() {
        definirVida(3);
        AcaoSessaoRequest golpe = membro(braco, -5);
        unico(golpe);

        unico(desfazer(golpe.id()));

        assertThat(vidaAtual()).isEqualTo(3);
        assertThat(dano(braco)).isZero();
    }

    // 5
    @Test
    @DisplayName("Desfazer não passa do total")
    void desfazerNaoPassaDoTotal() {
        AcaoSessaoRequest golpe = vida(-5);
        unico(golpe);
        unico(vida(5));

        assertThat(unico(desfazer(golpe.id())).vida()).isZero();
        assertThat(vidaAtual()).isEqualTo(18);
    }

    // 6
    @Test
    @DisplayName("O corte é ação por ação, não pela soma do lote")
    void corteAcaoPorAcao() {
        definirVida(3);

        aplicar(vida(-5), vida(2));

        assertThat(vidaAtual()).isEqualTo(2);
    }

    // 7
    @Test
    @DisplayName("Curar o membro devolve só o dano que havia nele")
    void curaDoMembro() {
        unico(membro(braco, -5));
        definirVida(10);

        var cura = unico(membro(braco, 9));

        assertThat(cura.membro()).isEqualTo(5);
        assertThat(cura.vida()).isEqualTo(5);
        assertThat(dano(braco)).isZero();
        assertThat(vidaAtual()).isEqualTo(15);
    }

    @Test
    @DisplayName("Essência segue o mesmo corte da vida")
    void essencia() {
        assertThat(unico(essenciaDe(-9)).essencia()).isEqualTo(-4);
        assertThat(unico(essenciaDe(1)).essencia()).isEqualTo(1);
        assertThat(essenciaAtual()).isEqualTo(1);
    }

    // 8
    @Test
    @DisplayName("Sem desconto na vida, o membro muda e a vida não")
    void semDesconto() {
        regras(true, false);

        var resultado = unico(membro(braco, -5));

        assertThat(resultado.membro()).isEqualTo(-5);
        assertThat(resultado.vida()).isZero();
        assertThat(dano(braco)).isEqualTo(5);
        assertThat(vidaAtual()).isEqualTo(18);
    }

    @Test
    @DisplayName("Sem dano por membro, a vida muda e o membro não")
    void semDanoPorMembro() {
        regras(false, true);

        var resultado = unico(membro(braco, -5));

        assertThat(resultado.vida()).isEqualTo(-5);
        assertThat(resultado.membro()).isZero();
        assertThat(resultado.membroId()).isNull();
        assertThat(dano(braco)).isZero();
        assertThat(vidaAtual()).isEqualTo(13);
    }

    @Test
    @DisplayName("Com as duas regras desligadas nada muda")
    void semAsDuasRegras() {
        regras(false, false);

        var resultado = unico(membro(braco, -5));

        assertThat(resultado.motivo()).isNull();
        assertThat(dano(braco)).isZero();
        assertThat(vidaAtual()).isEqualTo(18);
    }

    // 9
    @Test
    @DisplayName("Desfazer devolve a vida que saiu mesmo com o desconto já desligado")
    void desfazerDepoisDeDesligarODesconto() {
        AcaoSessaoRequest golpe = membro(braco, -5);
        unico(golpe);
        regras(true, false);

        unico(desfazer(golpe.id()));

        assertThat(vidaAtual()).isEqualTo(18);
        assertThat(dano(braco)).isZero();
    }

    // 10
    @ParameterizedTest
    @EnumSource(value = FichaStatus.class, names = {"MORTA", "ABANDONADA"})
    @DisplayName("Ficha encerrada recusa ação nova e ainda confirma a que já tinha entrado")
    void fichaEncerrada(FichaStatus status) {
        AcaoSessaoRequest antes = vida(-5);
        unico(antes);
        definirStatus(status);

        var resposta = aplicar(antes, vida(-2));

        assertThat(resposta.resultados().get(0).vida()).isEqualTo(-5);
        assertThat(resposta.resultados().get(0).motivo()).isNull();
        assertThat(resposta.resultados().get(1).motivo()).isEqualTo(status == FichaStatus.MORTA
                ? "Esta ficha está morta e não recebe mudanças."
                : "Esta ficha foi abandonada e não recebe mudanças.");
        assertThat(resposta.estado().podeEditar()).isFalse();
        assertThat(vidaAtual()).isEqualTo(13);
        sincronizar();
        assertThat(fichaVidaService.getEstadoCombate(ficha.getId()).podeEditar()).isFalse();
    }

    // 11
    @Test
    @DisplayName("Jogador que não é o dono não escreve")
    void jogadorQueNaoEDono() {
        autenticarComo(outroJogador);

        assertThatThrownBy(() -> aplicar(vida(-5))).isInstanceOf(ForbiddenException.class);
        assertThat(vidaAtual()).isEqualTo(18);
    }

    @Test
    @DisplayName("NPC: jogador não escreve, Mestre escreve")
    void npc() {
        jdbc.update("UPDATE fichas SET is_npc = TRUE, jogador_id = NULL WHERE id = ?", ficha.getId());
        autenticarComo(jogador);
        assertThatThrownBy(() -> aplicar(vida(-5))).isInstanceOf(ForbiddenException.class);

        autenticarComo(mestre);
        assertThat(aplicar(vida(-5)).estado().podeEditar()).isTrue();
        assertThat(vidaAtual()).isEqualTo(13);
    }

    @Test
    @DisplayName("Rascunho aceita ações")
    void rascunho() {
        definirStatus(FichaStatus.RASCUNHO);
        autenticarComo(jogador);

        assertThat(aplicar(vida(-5)).estado().podeEditar()).isTrue();
        assertThat(vidaAtual()).isEqualTo(13);
    }

    // 12
    @Test
    @DisplayName("Restaurar enche tudo uma vez só")
    void restaurar() {
        aplicar(membro(braco, -5), essenciaDe(-3));
        autenticarComo(mestre);
        AcaoSessaoRequest restaurar = acao(TipoAcaoSessao.RESTAURAR, null, null, null);
        aplicar(restaurar);
        assertThat(vidaAtual()).isEqualTo(18);
        assertThat(essenciaAtual()).isEqualTo(4);
        assertThat(dano(braco)).isZero();

        unico(vida(-2));
        aplicar(restaurar);
        assertThat(vidaAtual()).isEqualTo(16);
    }

    @Test
    @DisplayName("Jogador não restaura e o resto do lote não vale")
    void restaurarPeloJogador() {
        autenticarComo(jogador);

        assertThatThrownBy(() -> aplicar(vida(-5), acao(TipoAcaoSessao.RESTAURAR, null, null, null)))
                .isInstanceOf(ForbiddenException.class);
        assertThat(vidaAtual()).isEqualTo(18);
    }

    // 13
    @Test
    @DisplayName("Membro inexistente recusa só a própria ação")
    void membroInexistente() {
        var resposta = aplicar(vida(-1), membro(999_999L, -5), vida(-1));

        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::motivo)
                .containsExactly(null, "Esse membro do corpo não existe mais nesta ficha.", null);
        assertThat(vidaAtual()).isEqualTo(16);
    }

    // 14
    @Test
    @DisplayName("Vida acima do total conta a partir do total")
    void vidaAcimaDoTotal() {
        definirVida(20);

        assertThat(unico(vida(-1)).vida()).isEqualTo(-1);
        assertThat(vidaAtual()).isEqualTo(17);
    }

    // 15
    @Test
    @DisplayName("Id com mais de 30 dias é apagado; com 29 fica")
    void idAntigo() {
        AcaoSessaoRequest velha = vida(-1);
        AcaoSessaoRequest recente = vida(-1);
        aplicar(velha, recente);
        envelhecer(velha.id(), 31);
        envelhecer(recente.id(), 29);

        unico(vida(-1));
        sincronizar();

        assertThat(acaoRepository.findById(velha.id())).isEmpty();
        assertThat(acaoRepository.findById(recente.id())).map(FichaAcaoSessao::getVida).contains(-1);
    }

    @Test
    @DisplayName("Id usado em outra ficha é recusado")
    void idDeOutraFicha() {
        AcaoSessaoRequest dano = vida(-5);
        unico(dano);
        Ficha outra = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Outro", null, null, null, null, null, null, false));
        sincronizar();

        assertThatThrownBy(() -> fichaVidaService.aplicarAcoes(outra.getId(), List.of(dano)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Ação inválida recusa o lote inteiro")
    void acaoInvalida() {
        for (AcaoSessaoRequest invalida : List.of(
                acao(TipoAcaoSessao.VIDA, null, null, null),
                vida(0),
                vida(100_001),
                essenciaDe(-100_001),
                acao(TipoAcaoSessao.MEMBRO, -1, null, null),
                acao(TipoAcaoSessao.DESFAZER, null, null, null))) {
            assertThatThrownBy(() -> aplicar(vida(-5), invalida))
                    .as("%s", invalida).isInstanceOf(BusinessException.class);
        }
        assertThat(vidaAtual()).isEqualTo(18);
    }

    // ==================== HELPERS ====================

    private AcoesSessaoResponse aplicar(AcaoSessaoRequest... acoes) {
        sincronizar();
        var resposta = fichaVidaService.aplicarAcoes(ficha.getId(), List.of(acoes));
        sincronizar();
        return resposta;
    }

    private ResultadoAcaoResponse unico(AcaoSessaoRequest acao) {
        return aplicar(acao).resultados().getFirst();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private AcaoSessaoRequest acao(TipoAcaoSessao tipo, Integer valor, Long membroId, String alvo) {
        return new AcaoSessaoRequest(UUID.randomUUID().toString(), tipo, valor, membroId, alvo);
    }

    private AcaoSessaoRequest vida(int valor) {
        return acao(TipoAcaoSessao.VIDA, valor, null, null);
    }

    private AcaoSessaoRequest essenciaDe(int valor) {
        return acao(TipoAcaoSessao.ESSENCIA, valor, null, null);
    }

    private AcaoSessaoRequest membro(Long membroId, int valor) {
        return acao(TipoAcaoSessao.MEMBRO, valor, membroId, null);
    }

    private AcaoSessaoRequest desfazer(String alvo) {
        return acao(TipoAcaoSessao.DESFAZER, null, null, alvo);
    }

    private void regras(boolean porMembro, boolean afetaTotal) {
        when(regrasSessaoService.doJogo(any())).thenReturn(new RegrasSessao(porMembro, afetaTotal));
    }

    private int vidaAtual() {
        return numero("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", ficha.getId());
    }

    private int essenciaAtual() {
        return numero("SELECT essencia_atual FROM ficha_essencia WHERE ficha_id = ?", ficha.getId());
    }

    private int dano(Long membroId) {
        return numero("SELECT dano_recebido FROM ficha_vida_membros WHERE ficha_id = ? AND membro_corpo_config_id = ?",
                ficha.getId(), membroId);
    }

    private int numero(String sql, Object... parametros) {
        sincronizar();
        return jdbc.queryForObject(sql, Integer.class, parametros);
    }

    private void definirVida(int valor) {
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", valor, ficha.getId());
    }

    private void definirStatus(FichaStatus status) {
        Ficha atual = fichaRepository.findById(ficha.getId()).orElseThrow();
        atual.setStatus(status);
        sincronizar();
    }

    private void envelhecer(String id, int dias) {
        sincronizar();
        jdbc.update("UPDATE ficha_acoes_sessao SET criado_em = ? WHERE id = ?",
                LocalDateTime.now().minusDays(dias), id);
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

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }
}
