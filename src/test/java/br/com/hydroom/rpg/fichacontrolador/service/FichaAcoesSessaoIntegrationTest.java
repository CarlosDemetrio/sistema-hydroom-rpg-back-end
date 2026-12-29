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
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;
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
    @MockitoSpyBean private Eventos eventos;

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

    // ==================== Contador de restaurações ====================

    @Test
    @DisplayName("Ficha nunca restaurada: restauracaoId nulo no estado e no resultado")
    void nuncaRestaurada() {
        var resposta = aplicar(vida(-5));

        assertThat(resposta.estado().restauracaoId()).isNull();
        assertThat(resposta.resultados().getFirst().restauracaoId()).isNull();
    }

    @Test
    @DisplayName("Cada resultado guarda o contador de quando foi aplicado, inclusive na repetição")
    void contadorPorAcao() {
        AcaoSessaoRequest antes = vida(-5);

        var resposta = aplicar(antes, acao(TipoAcaoSessao.RESTAURAR, null, null, null), vida(-2));

        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::restauracaoId)
                .containsExactly(null, 1, 1);
        assertThat(resposta.estado().restauracaoId()).isEqualTo(1);
        sincronizar();
        assertThat(unico(antes).restauracaoId()).isNull();
    }

    @Test
    @DisplayName("Resetar estado também sobe o contador, sempre crescente")
    void resetarEstadoSobeOContador() {
        unico(acao(TipoAcaoSessao.RESTAURAR, null, null, null));
        sincronizar();
        fichaVidaService.resetarEstado(ficha.getId());
        sincronizar();

        assertThat(fichaVidaService.getEstadoCombate(ficha.getId()).restauracaoId()).isEqualTo(2);
    }

    // ==================== Ajustes da revisão ====================

    @Test
    @DisplayName("Ação repetida depois de 31 dias ainda conta uma vez só")
    void repeticaoDepoisDe31Dias() {
        AcaoSessaoRequest dano = vida(-5);
        unico(dano);
        envelhecer(dano.id(), 31);

        assertThat(unico(dano).vida()).isEqualTo(-5);
        assertThat(vidaAtual()).isEqualTo(13);
    }

    @Test
    @DisplayName("Depois de restaurar, o que veio antes não se desfaz")
    void desfazerDeAntesDaRestauracao() {
        AcaoSessaoRequest primeiro = vida(-5);
        unico(primeiro);
        unico(acao(TipoAcaoSessao.RESTAURAR, null, null, null));
        unico(vida(-5));

        var resultado = unico(desfazer(primeiro.id()));

        assertThat(resultado.vida()).isZero();
        assertThat(resultado.motivo()).isEqualTo("A ficha foi restaurada depois disso");
        assertThat(vidaAtual()).isEqualTo(13);
    }

    @Test
    @DisplayName("O resetar estado antigo também fecha o que veio antes")
    void desfazerDeAntesDoResetarEstado() {
        AcaoSessaoRequest primeiro = vida(-5);
        unico(primeiro);
        assertThat(vidaAtual()).isEqualTo(13);
        sincronizar();
        fichaVidaService.resetarEstado(ficha.getId());
        assertThat(vidaAtual()).isEqualTo(18);
        unico(vida(-5));

        var resultado = unico(desfazer(primeiro.id()));

        assertThat(resultado.vida()).isZero();
        assertThat(resultado.motivo()).isEqualTo("A ficha foi restaurada depois disso");
        assertThat(vidaAtual()).isEqualTo(13);
    }

    @Test
    @DisplayName("Desfazer e restaurar no mesmo lote vale a ordem")
    void restauracaoNoMesmoLote() {
        AcaoSessaoRequest dano = vida(-5);

        var resposta = aplicar(dano, acao(TipoAcaoSessao.RESTAURAR, null, null, null), desfazer(dano.id()));

        assertThat(resposta.resultados().get(2).motivo()).isEqualTo("A ficha foi restaurada depois disso");
        assertThat(vidaAtual()).isEqualTo(18);
    }

    @Test
    @DisplayName("Restaurar não se desfaz")
    void restaurarNaoSeDesfaz() {
        AcaoSessaoRequest restaurar = acao(TipoAcaoSessao.RESTAURAR, null, null, null);
        unico(restaurar);

        var resultado = unico(desfazer(restaurar.id()));

        assertThat(resultado.vida()).isZero();
        assertThat(resultado.motivo()).isEqualTo("Restaurar não se desfaz");
    }

    @Test
    @DisplayName("Membro que saiu da ficha: só a vida volta, com o motivo, também na repetição")
    void desfazerMembroQueSaiu() {
        AcaoSessaoRequest golpe = membro(braco, -5);
        unico(golpe);
        sincronizar();
        jdbc.update("UPDATE membro_corpo_config SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", braco);
        AcaoSessaoRequest volta = desfazer(golpe.id());

        for (int envio = 0; envio < 2; envio++) {
            var resultado = unico(volta);
            sincronizar();
            assertThat(resultado.vida()).isEqualTo(5);
            assertThat(resultado.membro()).isZero();
            assertThat(resultado.motivo()).isEqualTo("O membro não existe mais; só a vida voltou.");
        }
        assertThat(vidaAtual()).isEqualTo(18);
    }

    @Test
    @DisplayName("Total negativo vale zero: dano não vira cura")
    void totalNegativo() {
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 0, vida_total = -2 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 0, total = -2 WHERE ficha_id = ?", ficha.getId());

        var resposta = aplicar(vida(-5), essenciaDe(-1));

        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::vida).containsExactly(0, 0);
        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::essencia).containsExactly(0, 0);
    }

    @Test
    @DisplayName("Dano no membro que já está no máximo do número não zera o dano")
    void danoEnormeNoMembro() {
        sincronizar();
        jdbc.update("UPDATE ficha_vida_membros SET dano_recebido = ? WHERE ficha_id = ? AND membro_corpo_config_id = ?",
                Integer.MAX_VALUE, ficha.getId(), braco);

        var resultado = unico(membro(braco, -5));

        assertThat(resultado.membro()).isZero();
        assertThat(dano(braco)).isEqualTo(Integer.MAX_VALUE);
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

    // ==================== Dano por parte do corpo ====================

    @Test
    @DisplayName("100 no braço tira só o que o braço tinha, e desfazer devolve")
    void golpeQuePassaDoBraco() {
        corpoDe100();
        AcaoSessaoRequest golpe = membro(parte("Braço Direito"), -100);

        var resultado = unico(golpe);

        assertThat(resultado.membro()).isEqualTo(-10);
        assertThat(resultado.vida()).isEqualTo(-10);
        assertThat(resultado.membroGuardado()).isNull();
        assertThat(vidaAtual()).isEqualTo(90);
        assertThat(dano(parte("Braço Direito"))).isEqualTo(10);

        unico(desfazer(golpe.id()));

        assertThat(vidaAtual()).isEqualTo(100);
        assertThat(dano(parte("Braço Direito"))).isZero();
    }

    @Test
    @DisplayName("Golpe em parte perdida é recusado sem gravar; a repetição do que entrou devolve o mesmo")
    void golpeEmPartePerdida() {
        corpoDe100();
        AcaoSessaoRequest entrou = membro(parte("Braço Direito"), -100);
        unico(entrou);
        AcaoSessaoRequest outro = membro(parte("Braço Direito"), -5);

        var recusado = unico(outro);

        assertThat(recusado.motivo())
                .isEqualTo("Braço Direito: parte já perdida, o golpe não entrou. Use Corpo todo.");
        assertThat(vidaAtual()).isEqualTo(90);
        assertThat(acaoRepository.findById(outro.id())).isEmpty();
        var repetido = unico(entrou);
        assertThat(repetido.membro()).isEqualTo(-10);
        assertThat(repetido.vida()).isEqualTo(-10);
    }

    @Test
    @DisplayName("Parte sem vida própria recusa com o outro motivo")
    void golpeEmParteSemVida() {
        corpoDe100();
        Long braco = parte("Braço Direito");
        sincronizar();
        jdbc.update("UPDATE ficha_vida_membros SET vida = 0 WHERE ficha_id = ? AND membro_corpo_config_id = ?",
                ficha.getId(), braco);

        assertThat(unico(membro(braco, -5)).motivo()).isEqualTo(
                "Braço Direito: não tem vida própria com esta vida máxima. Use Corpo todo.");
        assertThat(vidaAtual()).isEqualTo(100);
    }

    @Test
    @DisplayName("Partes que somam mais de 100%: a vida para em zero e desfazer volta tudo")
    void cabecaETronco() {
        corpoDe100();
        AcaoSessaoRequest cabeca = membro(parte("Cabeça"), -75);
        AcaoSessaoRequest tronco = membro(parte("Tronco"), -35);

        assertThat(unico(cabeca).vida()).isEqualTo(-75);
        var segundo = unico(tronco);

        assertThat(segundo.vida()).isEqualTo(-25);
        assertThat(segundo.membro()).isEqualTo(-35);
        assertThat(vidaAtual()).isZero();

        aplicar(desfazer(tronco.id()), desfazer(cabeca.id()));

        assertThat(vidaAtual()).isEqualTo(100);
        assertThat(dano(parte("Cabeça"))).isZero();
        assertThat(dano(parte("Tronco"))).isZero();
    }

    @Test
    @DisplayName("Com a vida já baixa, a cabeça perde tudo e a vida só o que tinha")
    void sangueDepoisCabeca() {
        corpoDe100();
        unico(membro(parte("Sangue"), -60));

        var resultado = unico(membro(parte("Cabeça"), -75));

        assertThat(resultado.membro()).isEqualTo(-75);
        assertThat(resultado.vida()).isEqualTo(-40);
        assertThat(vidaAtual()).isZero();
    }

    @Test
    @DisplayName("Golpe antigo, gravado inteiro, desfaz inteiro")
    void desfazerGolpeAntigo() {
        corpoDe100();
        Long braco = parte("Braço Direito");
        sincronizar();
        entityManager.persist(FichaAcaoSessao.builder().id("golpe-antigo-1").fichaId(ficha.getId())
                .vida(-100).membroId(braco).membroValor(-100).build());
        definirVida(0);
        definirDano(braco, 100);

        unico(desfazer("golpe-antigo-1"));

        assertThat(vidaAtual()).isEqualTo(100);
        assertThat(dano(braco)).isZero();
    }

    @Test
    @DisplayName("Cura em braço com dano antigo acima dele, e desfazer a cura volta ao que estava")
    void curaDeDanoAntigo() {
        corpoDe100();
        Long braco = parte("Braço Direito");
        definirDano(braco, 100);
        definirVida(50);
        AcaoSessaoRequest cura = membro(braco, 5);

        var resultado = unico(cura);

        assertThat(resultado.membro()).isEqualTo(5);
        assertThat(resultado.membroGuardado()).isEqualTo(95);
        assertThat(dano(braco)).isEqualTo(5);
        assertThat(vidaAtual()).isEqualTo(55);

        unico(desfazer(cura.id()));

        assertThat(dano(braco)).isEqualTo(100);
        assertThat(vidaAtual()).isEqualTo(50);
    }

    @Test
    @DisplayName("Com o excedente continuando, o golpe inteiro vai para a vida")
    void excedenteContinua() {
        regras(true, true, true);
        corpoDe100();
        AcaoSessaoRequest golpe = membro(parte("Braço Direito"), -100);

        var resultado = unico(golpe);

        assertThat(resultado.membro()).isEqualTo(-10);
        assertThat(resultado.vida()).isEqualTo(-100);
        assertThat(vidaAtual()).isZero();

        unico(desfazer(golpe.id()));

        assertThat(vidaAtual()).isEqualTo(100);
        assertThat(dano(parte("Braço Direito"))).isZero();
    }

    @Test
    @DisplayName("Excedente continuando em parte já perdida ainda fere a vida")
    void excedenteContinuaEmPartePerdida() {
        regras(true, true, true);
        corpoDe100();
        definirDano(parte("Braço Direito"), 10);
        AcaoSessaoRequest golpe = membro(parte("Braço Direito"), -5);

        var resultado = unico(golpe);

        assertThat(resultado.motivo()).isNull();
        assertThat(resultado.vida()).isEqualTo(-5);
        unico(desfazer(golpe.id()));
        assertThat(vidaAtual()).isEqualTo(100);
    }

    @Test
    @DisplayName("Sem desconto na vida, o excedente não age")
    void excedenteSemDesconto() {
        regras(true, false, true);
        corpoDe100();
        AcaoSessaoRequest golpe = membro(parte("Braço Direito"), -100);

        assertThat(unico(golpe).vida()).isZero();
        assertThat(vidaAtual()).isEqualTo(100);
        assertThat(unico(membro(parte("Braço Direito"), -5)).motivo()).isNotNull();
        unico(desfazer(golpe.id()));
        assertThat(vidaAtual()).isEqualTo(100);
    }

    @Test
    @DisplayName("Curar tudo enche vida e partes sem mexer no resto, e desfazer devolve")
    void curarTudo() {
        corpoDe100();
        Long braco = parte("Braço Direito");
        AcaoSessaoRequest golpe = membro(braco, -100);
        aplicar(golpe, vida(-20), essenciaDe(-3));
        autenticarComo(jogador);
        AcaoSessaoRequest curar = curarTudoAcao();

        var resposta = aplicar(curar);
        var resultado = resposta.resultados().getFirst();

        assertThat(resultado.vida()).isEqualTo(30);
        assertThat(resultado.membros()).containsExactly(new AcoesSessaoResponse.MembroCurado(braco, 10));
        assertThat(resposta.estado().restauracaoId()).isNull();
        assertThat(vidaAtual()).isEqualTo(100);
        assertThat(dano(braco)).isZero();
        assertThat(essenciaAtual()).isEqualTo(1);
        assertThat(unico(curar).membros()).isEqualTo(resultado.membros());

        unico(desfazer(curar.id()));
        assertThat(vidaAtual()).isEqualTo(70);
        assertThat(dano(braco)).isEqualTo(10);

        assertThat(unico(desfazer(golpe.id())).motivo()).isNull();
        assertThat(vidaAtual()).isEqualTo(80);
        assertThat(dano(braco)).isZero();
    }

    @Test
    @DisplayName("Curar tudo só com partes feridas avisa as outras telas, e desfazer também")
    void curarTudoSoNasPartes() {
        corpoDe100();
        definirDano(parte("Braço Direito"), 10);
        AcaoSessaoRequest curar = curarTudoAcao();
        clearInvocations(eventos);

        var resultado = unico(curar);

        assertThat(resultado.vida()).isZero();
        verify(eventos).ficha(any(), eq(Parte.ESTADO), eq("mudou o dano no corpo"));

        clearInvocations(eventos);
        unico(desfazer(curar.id()));

        assertThat(dano(parte("Braço Direito"))).isEqualTo(10);
        verify(eventos).ficha(any(), eq(Parte.ESTADO), eq("mudou o dano no corpo"));
    }

    @Test
    @DisplayName("Desfazer o curar tudo com uma parte que saiu: a vida volta, com o motivo")
    void desfazerCurarTudoSemAParte() {
        corpoDe100();
        Long braco = parte("Braço Direito");
        unico(membro(braco, -10));
        AcaoSessaoRequest curar = curarTudoAcao();
        unico(curar);
        sincronizar();
        jdbc.update("UPDATE membro_corpo_config SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", braco);

        var resultado = unico(desfazer(curar.id()));

        assertThat(resultado.vida()).isEqualTo(-10);
        assertThat(resultado.motivo()).isEqualTo("O membro não existe mais; só a vida voltou.");
    }

    @Test
    @DisplayName("Sem dano por membro, curar tudo e desfazer mexem só na vida")
    void curarTudoSemDanoPorMembro() {
        corpoDe100();
        definirDano(parte("Braço Direito"), 10);
        definirVida(60);
        regras(false, true);
        AcaoSessaoRequest curar = curarTudoAcao();

        var resultado = unico(curar);

        assertThat(resultado.vida()).isEqualTo(40);
        assertThat(resultado.membros()).isNull();
        unico(desfazer(curar.id()));
        assertThat(vidaAtual()).isEqualTo(60);
        assertThat(dano(parte("Braço Direito"))).isEqualTo(10);
    }

    @Test
    @DisplayName("Curar tudo em NPC é só do Mestre")
    void curarTudoNoNpc() {
        jdbc.update("UPDATE fichas SET is_npc = TRUE, jogador_id = NULL WHERE id = ?", ficha.getId());
        corpoDe100();
        AcaoSessaoRequest golpe = membro(parte("Braço Direito"), -100);
        assertThat(unico(golpe).vida()).isEqualTo(-10);
        assertThat(vidaAtual()).isEqualTo(90);
        autenticarComo(jogador);
        assertThatThrownBy(() -> aplicar(curarTudoAcao())).isInstanceOf(ForbiddenException.class);

        autenticarComo(mestre);
        unico(curarTudoAcao());

        assertThat(vidaAtual()).isEqualTo(100);
    }

    @Test
    @DisplayName("Penalidade temporária: golpe e desfazer na parte não perdem a vida guardada")
    void golpeComPenalidade() {
        corpoDe100();
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_total = 80, teto = 100 WHERE ficha_id = ?", ficha.getId());
        AcaoSessaoRequest golpe = membro(parte("Braço Direito"), -100);

        var resultado = unico(golpe);

        assertThat(resultado.vida()).isEqualTo(-10);
        assertThat(vidaAtual()).isEqualTo(70);
        unico(desfazer(golpe.id()));
        assertThat(vidaAtual()).isEqualTo(100);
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

    /** Vida 100: cabeça 75, tronco 35, braço 10, sangue 100. */
    private void corpoDe100() {
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 100, vida_total = 100 WHERE ficha_id = ?", ficha.getId());
        for (var parte : java.util.Map.of("Cabeça", 75, "Tronco", 35, "Braço Direito", 10, "Sangue", 100).entrySet()) {
            jdbc.update("UPDATE ficha_vida_membros SET vida = ? WHERE ficha_id = ? AND membro_corpo_config_id = ?",
                    parte.getValue(), ficha.getId(), parte(parte.getKey()));
        }
    }

    private Long parte(String nome) {
        return jdbc.queryForObject("SELECT id FROM membro_corpo_config WHERE jogo_id = ? AND nome = ?",
                Long.class, jogo.getId(), nome);
    }

    private void definirDano(Long membroId, int valor) {
        sincronizar();
        jdbc.update("UPDATE ficha_vida_membros SET dano_recebido = ? WHERE ficha_id = ? AND membro_corpo_config_id = ?",
                valor, ficha.getId(), membroId);
    }

    @Autowired private RegrasJogoService regrasJogoService;

    @Test
    @DisplayName("Regra de curar tudo desligada: o dano do lote vale e o curar volta recusado, sem derrubar")
    void curarTudoSoDoMestre() {
        autenticarComo(mestre);
        regrasJogoService.atualizar(jogo.getId(), new br.com.hydroom.rpg.fichacontrolador.dto.request
                .AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, false, null, null));
        autenticarComo(jogador);
        assertThat(fichaVidaService.getEstadoCombate(ficha.getId()).podeCurarTudo()).isFalse();
        AcaoSessaoRequest cura = curarTudoAcao();

        var resposta = aplicar(vida(-5), cura);

        assertThat(resposta.resultados()).extracting(ResultadoAcaoResponse::motivo)
                .containsExactly(null, "Neste jogo, só o Mestre cura tudo.");
        assertThat(vidaAtual()).isEqualTo(13);
        assertThat(unico(vida(2)).vida()).isEqualTo(2);

        autenticarComo(mestre);
        assertThat(fichaVidaService.getEstadoCombate(ficha.getId()).podeCurarTudo()).isTrue();
        AcaoSessaoRequest doMestre = curarTudoAcao();
        assertThat(unico(doMestre).motivo()).isNull();
        assertThat(vidaAtual()).isEqualTo(18);
    }

    @Test
    @DisplayName("Com a regra ligada o jogador cura tudo, como antes")
    void jogadorCuraTudoPorPadrao() {
        autenticarComo(jogador);
        assertThat(fichaVidaService.getEstadoCombate(ficha.getId()).podeCurarTudo()).isTrue();
        unico(vida(-5));

        assertThat(unico(curarTudoAcao()).motivo()).isNull();
        assertThat(vidaAtual()).isEqualTo(18);
    }

    private AcaoSessaoRequest curarTudoAcao() {
        return acao(TipoAcaoSessao.CURAR_TUDO, null, null, null);
    }

    private void regras(boolean porMembro, boolean afetaTotal, boolean continua) {
        when(regrasSessaoService.doJogo(any())).thenReturn(new RegrasSessao(porMembro, afetaTotal, continua));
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
