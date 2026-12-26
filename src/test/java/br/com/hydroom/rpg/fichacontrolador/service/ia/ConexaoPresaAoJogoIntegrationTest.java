package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarStatusUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarTipoUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.filter.RefreshAuthoritiesFilter;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoParticipanteService;
import br.com.hydroom.rpg.fichacontrolador.service.TipoConfiguracao;
import br.com.hydroom.rpg.fichacontrolador.service.UsuarioAdminService;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.CRIAR;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.GENERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.SoftAssertions.assertSoftly;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** A mesma pessoa é Mestre dos dois jogos: só a conexão pode fazer a diferença. */
@DisplayName("Conexão de IA: presa ao jogo e ao nível dela, fora da sessão e revogada de vez")
class ConexaoPresaAoJogoIntegrationTest extends PropostaTestBase {

    @Autowired private ConexaoIaService conexoes;
    @Autowired private AuthorizationService autorizacao;
    @Autowired private UsuarioAdminService contas;
    @Autowired private JogoParticipanteService participacoes;
    @Autowired private RefreshAuthoritiesFilter filtroDoSite;
    @Autowired private WebApplicationContext contexto;

    private Long outroJogo;

    @BeforeEach
    void doisJogos() {
        conexoes.definirLigada(true);
        outroJogo = novoJogo();
    }

    @AfterEach
    void apagarConexoes() {
        jdbc.update("DELETE FROM conexoes_ia");
        jdbc.update("DELETE FROM configuracao_ia");
    }

    // ===== 1. SÓ O JOGO DELA =====

    @Test
    @DisplayName("No outro jogo da mesma pessoa, a conexão não é Mestre, participante nem dona de ficha")
    void autorizacaoSoNoJogoDela() {
        Long fichaDaqui = ficha("Daqui");
        Long generoDaqui = genero(jogoId);
        Long generoDeLa = genero(outroJogo);
        Long aqui = jogoId;
        jogoId = outroJogo;
        Long fichaDeLa = ficha("De lá");
        jogoId = aqui;

        conectar(NivelConexaoIa.PROPOR);

        assertSoftly(s -> {
            s.assertThat(autorizacao.isMestreNoJogo(jogoId)).isTrue();
            s.assertThat(autorizacao.isParticipanteNoJogo(jogoId)).isTrue();
            s.assertThat(autorizacao.participaDoJogo(jogoId, mestre.getId())).isTrue();
            s.assertThat(autorizacao.isMestreDaFicha(fichaDaqui)).isTrue();
            s.assertThat(autorizacao.mestreDe(TipoConfiguracao.GENERO, generoDaqui)).isTrue();
            s.assertThat(autorizacao.participaDe(TipoConfiguracao.JOGO, jogoId)).isTrue();

            s.assertThat(autorizacao.isMestreNoJogo(outroJogo)).as("Mestre").isFalse();
            s.assertThat(autorizacao.isParticipanteNoJogo(outroJogo)).as("participante").isFalse();
            s.assertThat(autorizacao.participaDoJogo(outroJogo, mestre.getId())).as("participa").isFalse();
            s.assertThat(autorizacao.isMestreDaFicha(fichaDeLa)).as("Mestre da ficha").isFalse();
            s.assertThat(autorizacao.isDonoDaFicha(fichaDeLa)).as("dono da ficha").isFalse();
            s.assertThat(autorizacao.mestreDe(TipoConfiguracao.GENERO, generoDeLa)).as("Mestre do cadastro").isFalse();
            s.assertThat(autorizacao.participaDe(TipoConfiguracao.JOGO, outroJogo)).as("participa do jogo").isFalse();
        });
    }

    @Test
    @DisplayName("Não exporta, propõe, lista, vê nem desfaz proposta do outro jogo, nem pelo número")
    void servicosSoNoJogoDela() {
        Long pendenteDeLa = service.propor(outroJogo, "Site", null, List.of(op(CRIAR, GENERO, "Pendente"))).getId();
        Long aplicadaDeLa = service.propor(outroJogo, "Site", null, List.of(op(CRIAR, GENERO, "Aplicada"))).getId();
        service.aplicar(aplicadaDeLa, true);

        conectar(NivelConexaoIa.PROPOR);

        assertThat(exportacao.exportar(jogoId).generos()).isNotEmpty();
        assertSoftly(s -> {
            recusa(s, "exportar", ForbiddenException.class, () -> exportacao.exportar(outroJogo));
            recusa(s, "propor", ResourceNotFoundException.class,
                    () -> service.propor(outroJogo, "Claude", null, List.of(op(CRIAR, GENERO, "Novo"))));
            recusa(s, "desfazer", ResourceNotFoundException.class, () -> service.proporDesfazer(outroJogo, "Claude"));
            recusa(s, "listar", ResourceNotFoundException.class, () -> service.listar(outroJogo, 0, 10));
            recusa(s, "ver pendente", ResourceNotFoundException.class, () -> service.buscar(pendenteDeLa));
            recusa(s, "ver aplicada", ResourceNotFoundException.class, () -> service.buscar(aplicadaDeLa));
        });
    }

    @Test
    @DisplayName("Conexão de leitura lê, mas não propõe nem propõe desfazer")
    void leituraNaoPropoe() {
        service.aplicar(propor(op(CRIAR, GENERO, "Aplicado")).getId(), true);
        Long pendente = propor(op(CRIAR, GENERO, "Pendente")).getId();
        long propostas = contarPropostas();

        conectar(NivelConexaoIa.LEITURA);

        assertThat(exportar().generos()).isNotEmpty();
        assertThat(service.buscar(pendente).getStatus()).isEqualTo(StatusPropostaIa.PENDENTE);
        assertSoftly(s -> {
            recusa(s, "propor", ForbiddenException.class, () -> propor(op(CRIAR, GENERO, "Novo")));
            recusa(s, "desfazer", ForbiddenException.class, () -> service.proporDesfazer(jogoId, "Claude"));
        });
        assertThat(contarPropostas()).isEqualTo(propostas);
    }

    @Test
    @DisplayName("Nem no jogo dela a conexão decide proposta, importa ou mexe em conexões")
    void conexaoNaoDecideNemSeMultiplica() {
        Long pendente = propor(op(CRIAR, GENERO, "Pendente")).getId();
        Long conexao = conectar(NivelConexaoIa.PROPOR).conexao().getId();

        assertSoftly(s -> {
            recusa(s, "aplicar", ForbiddenException.class, () -> service.aplicar(pendente, true));
            recusa(s, "recusar", ForbiddenException.class, () -> service.recusar(pendente));
            recusa(s, "importar", ForbiddenException.class, () -> exportacao.importar(jogoId, null));
            recusa(s, "criar chave", ForbiddenException.class,
                    () -> conexoes.criarChave(jogoId, "Filha", NivelConexaoIa.PROPOR, 180));
            recusa(s, "criar chave no outro jogo", ForbiddenException.class,
                    () -> conexoes.criarChave(outroJogo, "Filha", NivelConexaoIa.PROPOR, 180));
            recusa(s, "listar conexões", ForbiddenException.class, () -> conexoes.listar());
            recusa(s, "revogar", ForbiddenException.class, () -> conexoes.revogar(conexao));
            recusa(s, "desligar o recurso", ForbiddenException.class, () -> conexoes.definirLigada(false));
        });
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM conexoes_ia", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status FROM propostas_ia WHERE id = ?", String.class, pendente))
                .isEqualTo("PENDENTE");
    }

    @Test
    @DisplayName("Para a sessão do site nada muda: a mesma pessoa segue Mestre dos dois jogos")
    void sessaoDoSiteIgual() {
        for (Long jogo : List.of(jogoId, outroJogo)) {
            assertThat(autorizacao.isMestreNoJogo(jogo)).isTrue();
            assertThat(autorizacao.mestreDe(TipoConfiguracao.GENERO, genero(jogo))).isTrue();
            assertThat(exportacao.exportar(jogo).generos()).isNotEmpty();
            Long id = service.propor(jogo, "Site", null, List.of(op(CRIAR, GENERO, "Novo"))).getId();
            assertThat(service.aplicar(id, true).getStatus()).isEqualTo(StatusPropostaIa.APLICADA);
        }
    }

    // ===== 2. FORA DA SESSÃO =====

    @Test
    @DisplayName("Se um dia aparecer numa sessão, o site recusa a conexão")
    void siteRecusaConexaoNaSessao() throws Exception {
        conectar(NivelConexaoIa.PROPOR);
        MockHttpSession sessao = new MockHttpSession();
        sessao.setAttribute("SPRING_SECURITY_CONTEXT",
                new SecurityContextImpl(SecurityContextHolder.getContext().getAuthentication()));
        var site = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).addFilters(filtroDoSite).build();

        int resposta = site.perform(get("/api/v1/jogos").session(sessao)).andReturn().getResponse().getStatus();

        assertThat(resposta).isEqualTo(401);
        assertThat(sessao.isInvalid()).isTrue();
    }

    // ===== 3. REVOGADA DE VEZ =====

    @Test
    @DisplayName("Conta banida e depois liberada: a chave antiga não volta a valer, em nenhum jogo")
    void banirAConta() {
        ChaveCriada daqui = criar(jogoId);
        ChaveCriada deLa = criar(outroJogo);
        Usuario admin = admin();
        entrar(admin);

        contas.alterarStatus(mestre.getId(), status(UsuarioStatus.BANIDO), admin.getEmail());
        contas.alterarStatus(mestre.getId(), status(UsuarioStatus.ATIVO), admin.getEmail());

        assertRevogada(daqui);
        assertRevogada(deLa);
        entrar(mestre);
        assertThat(conexoes.autenticar(criar(jogoId).chave())).as("chave nova").isPresent();
    }

    @Test
    @DisplayName("Conta rebaixada a jogador e depois promovida: a chave antiga não volta a valer")
    void rebaixarAConta() {
        ChaveCriada criada = criar(jogoId);
        Usuario admin = admin();
        entrar(admin);

        contas.alterarTipoUsuario(mestre.getId(), tipo(TipoUsuario.USUARIO, "JOGADOR"), admin.getEmail());
        contas.alterarTipoUsuario(mestre.getId(), tipo(TipoUsuario.USUARIO, "MESTRE"), admin.getEmail());

        assertRevogada(criada);
    }

    @Test
    @DisplayName("Administrador rebaixado também perde as conexões; promover não mexe nelas")
    void rebaixarOAdministrador() {
        ChaveCriada criada = criar(jogoId);
        Usuario admin = admin();
        entrar(admin);

        contas.alterarTipoUsuario(mestre.getId(), tipo(TipoUsuario.ADMIN, null), admin.getEmail());
        assertThat(conexoes.autenticar(criada.chave())).as("promovido").isPresent();
        contas.alterarTipoUsuario(mestre.getId(), tipo(TipoUsuario.USUARIO, "MESTRE"), admin.getEmail());

        assertRevogada(criada);
    }

    @Test
    @DisplayName("Mestre removido do jogo e depois de volta: a chave antiga não vale; a do outro jogo segue")
    void removerDoJogo() {
        ChaveCriada daqui = criar(jogoId);
        ChaveCriada deLa = criar(outroJogo);
        entrarComoOutroMestre();

        participacoes.remover(jogoId, participacao());
        jdbc.update("UPDATE jogo_participantes SET deleted_at = NULL WHERE id = ?", participacao());

        assertRevogada(daqui);
        assertThat(conexoes.autenticar(deLa.chave())).isPresent();
    }

    @Test
    @DisplayName("Ex-Mestre banido do jogo e depois de volta como Mestre: a chave antiga não vale")
    void banirDoJogo() {
        ChaveCriada daqui = criar(jogoId);
        ChaveCriada deLa = criar(outroJogo);
        jdbc.update("UPDATE jogo_participantes SET role = 'JOGADOR' WHERE id = ?", participacao());
        entrarComoOutroMestre();

        participacoes.banir(jogoId, participacao());
        participacoes.desbanir(jogoId, participacao());
        jdbc.update("UPDATE jogo_participantes SET role = 'MESTRE' WHERE id = ?", participacao());

        assertRevogada(daqui);
        assertThat(conexoes.autenticar(deLa.chave())).isPresent();
    }

    @Test
    @DisplayName("Mestre que só deixa o papel de jogador continua com a conexão")
    void sairSoDoPapelDeJogador() {
        ChaveCriada criada = criar(jogoId);
        participacoes.entrarComoJogador(jogoId);
        participacoes.remover(jogoId, jdbc.queryForObject("SELECT id FROM jogo_participantes WHERE jogo_id = ? "
                + "AND usuario_id = ? AND role = 'JOGADOR'", Long.class, jogoId, mestre.getId()));

        assertThat(conexoes.autenticar(criada.chave())).isPresent();
    }

    @Test
    @DisplayName("Jogo excluído e depois recuperado: as chaves de todos os Mestres dele não valem; as de outro jogo seguem")
    void excluirOJogo() {
        ChaveCriada daqui = criar(jogoId);
        ChaveCriada deLa = criar(outroJogo);
        entrarComoOutroMestre();
        ChaveCriada doOutroMestre = criar(jogoId);

        jogoService.deletarJogo(jogoId);
        jdbc.update("UPDATE jogos SET deleted_at = NULL WHERE id = ?", jogoId);
        jdbc.update("UPDATE jogo_participantes SET deleted_at = NULL WHERE jogo_id = ?", jogoId);

        assertRevogada(daqui);
        assertRevogada(doOutroMestre);
        assertThat(conexoes.autenticar(deLa.chave())).isPresent();
    }

    // ===== APOIO =====

    private static void recusa(org.assertj.core.api.SoftAssertions s, String caso, Class<?> tipo, ThrowingCallable acao) {
        s.assertThatThrownBy(acao).as(caso).isInstanceOf(tipo);
    }

    /** Cria a chave como a pessoa e passa a agir como a IA. */
    private ChaveCriada conectar(NivelConexaoIa nivel) {
        ChaveCriada criada = conexoes.criarChave(jogoId, "Claude", nivel, 30);
        SecurityContextHolder.getContext().setAuthentication(
                new AutenticacaoDaConexao(conexoes.autenticar(criada.chave()).orElseThrow()));
        return criada;
    }

    private ChaveCriada criar(Long jogo) {
        return conexoes.criarChave(jogo, "Claude", NivelConexaoIa.PROPOR, 30);
    }

    private void assertRevogada(ChaveCriada criada) {
        assertThat(conexoes.autenticar(criada.chave())).isEmpty();
        assertThat(conexoes.validar(criada.conexao().getId())).isEmpty();
        assertThat(jdbc.queryForMap("SELECT revogada_em FROM conexoes_ia WHERE id = ?", criada.conexao().getId()))
                .doesNotContainEntry("revogada_em", null);
    }

    private void entrarComoOutroMestre() {
        Usuario outro = usuario("Outro Mestre", "MESTRE");
        participar(outro, RoleJogo.MESTRE);
        entrar(outro);
    }

    private Long participacao() {
        return jdbc.queryForObject("SELECT id FROM jogo_participantes WHERE jogo_id = ? AND usuario_id = ?",
                Long.class, jogoId, mestre.getId());
    }

    private Long genero(Long jogo) {
        return jdbc.queryForObject("SELECT MIN(id) FROM generos_config WHERE jogo_id = ?", Long.class, jogo);
    }

    private long contarPropostas() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM propostas_ia", Long.class);
    }

    private Usuario admin() {
        Usuario admin = usuario("Admin", "MESTRE");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        return usuarioRepository.save(admin);
    }

    private static AlterarStatusUsuarioRequest status(UsuarioStatus status) {
        return new AlterarStatusUsuarioRequest(status, null);
    }

    private static AlterarTipoUsuarioRequest tipo(TipoUsuario tipo, String papel) {
        return new AlterarTipoUsuarioRequest(tipo, papel);
    }
}
