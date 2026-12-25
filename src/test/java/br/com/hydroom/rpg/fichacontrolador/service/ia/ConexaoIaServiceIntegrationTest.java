package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.filter.RefreshAuthoritiesFilter;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.data.domain.AuditorAware;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.CRIAR;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.GENERO;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Conexões de IA: chave, validação a cada pedido e interruptor")
@ExtendWith(OutputCaptureExtension.class)
class ConexaoIaServiceIntegrationTest extends PropostaTestBase {

    @Autowired private ConexaoIaService conexoes;
    @Autowired private AuthorizationService autorizacao;
    @Autowired private AuditorAware<Long> auditorProvider;
    @Autowired private RefreshAuthoritiesFilter filtroDoSite;

    @BeforeEach
    void ligar() {
        conexoes.definirLigada(true);
    }

    @AfterEach
    void apagarConexoes() {
        jdbc.update("DELETE FROM conexoes_ia");
        jdbc.update("DELETE FROM configuracao_ia");
    }

    // ===== VALIDAÇÃO A CADA PEDIDO =====

    @Test
    @DisplayName("Chave válida leva à conexão, com a pessoa e o jogo")
    void chaveValida() {
        ChaveCriada criada = criar("Claude");

        assertThat(criada.chave()).matches("hyd_[A-Za-z0-9_-]{43}");
        assertThat(conexoes.autenticar(criada.chave())).hasValueSatisfying(c -> {
            assertThat(c.getId()).isEqualTo(criada.conexao().getId());
            assertThat(c.getJogo().getId()).isEqualTo(jogoId);
            assertThat(c.getUsuario().getEmail()).isEqualTo(mestre.getEmail());
            assertThat(c.getNivel()).isEqualTo(NivelConexaoIa.PROPOR);
        });
        assertThat(conexoes.validar(criada.conexao().getId())).isPresent();
    }

    @ParameterizedTest(name = "{0}")
    @DisplayName("O que mudou no banco vale já no pedido seguinte")
    @CsvSource(delimiter = '|', textBlock = """
            rebaixado a jogador no jogo      | UPDATE jogo_participantes SET role = 'JOGADOR' WHERE jogo_id = :jogo
            participação deixou de valer     | UPDATE jogo_participantes SET status = 'BANIDO' WHERE jogo_id = :jogo
            saiu do jogo                     | UPDATE jogo_participantes SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = :jogo
            conta rebaixada pelo admin       | UPDATE usuarios SET role = 'JOGADOR' WHERE id = :usuario
            conta banida                     | UPDATE usuarios SET status = 'BANIDO' WHERE id = :usuario
            conta pendente                   | UPDATE usuarios SET status = 'PENDENTE' WHERE id = :usuario
            conta excluída                   | UPDATE usuarios SET deleted_at = CURRENT_TIMESTAMP WHERE id = :usuario
            jogo excluído                    | UPDATE jogos SET deleted_at = CURRENT_TIMESTAMP WHERE id = :jogo
            chave vencida                    | UPDATE conexoes_ia SET expira_em = TIMESTAMP '2020-01-01 00:00:00' WHERE jogo_id = :jogo
            recurso desligado                | UPDATE configuracao_ia SET ligada = FALSE
            recurso nunca ligado             | DELETE FROM configuracao_ia
            """)
    void recusaNoPedidoSeguinte(String caso, String mudanca) {
        ChaveCriada criada = criar("Claude");
        assertThat(conexoes.autenticar(criada.chave())).isPresent();

        int linhas = jdbc.update(mudanca.replace(":jogo", jogoId.toString()).replace(":usuario", mestre.getId().toString()));

        assertThat(linhas).isEqualTo(1);
        assertRecusada(criada);
    }

    @Test
    @DisplayName("Revogada para na hora; revogar de novo não muda a data")
    void revogada() {
        ChaveCriada criada = criar("Claude");
        conexoes.revogar(criada.conexao().getId());
        assertRecusada(criada);

        LocalDateTime quando = revogadaEm(criada);
        conexoes.revogar(criada.conexao().getId());
        assertThat(revogadaEm(criada)).isEqualTo(quando);
    }

    @Test
    @DisplayName("Desligar bloqueia sem apagar: ao religar, a mesma chave volta a valer")
    void desligarEReligar() {
        ChaveCriada criada = criar("Claude");
        conexoes.definirLigada(false);
        assertRecusada(criada);
        assertThatThrownBy(() -> criar("Outra")).isInstanceOf(ConflictException.class);

        conexoes.definirLigada(true);
        assertThat(conexoes.autenticar(criada.chave())).isPresent();
    }

    @Test
    @DisplayName("Chave errada, vazia ou sem prefixo é recusada")
    void chaveErrada() {
        String chave = criar("Claude").chave();
        String trocada = chave.substring(0, chave.length() - 1) + (chave.endsWith("A") ? "B" : "A");

        for (String errada : new String[]{null, "", "hyd_", trocada, chave.substring(4), chave + "A", " " + chave,
                chave.toLowerCase()}) {
            assertThat(conexoes.autenticar(errada)).as("%s caracteres", errada == null ? 0 : errada.length()).isEmpty();
        }
    }

    @Test
    @DisplayName("Último uso é gravado no máximo a cada 5 minutos")
    void ultimoUso() {
        ChaveCriada criada = criar("Claude");
        assertThat(ultimoUso(criada)).isNull();
        conexoes.autenticar(criada.chave());
        LocalDateTime primeiro = ultimoUso(criada);
        assertThat(primeiro).isNotNull();

        conexoes.autenticar(criada.chave());
        assertThat(ultimoUso(criada)).isEqualTo(primeiro);

        LocalDateTime antigo = primeiro.minusMinutes(6);
        jdbc.update("UPDATE conexoes_ia SET ultimo_uso = ?", antigo);
        conexoes.validar(criada.conexao().getId());
        assertThat(ultimoUso(criada)).isAfter(antigo);
    }

    // ===== SEGREDO =====

    @Test
    @DisplayName("A chave não fica no banco nem no log, e não sai pelo toString")
    void chaveNaoVaza(CapturedOutput saida) throws Exception {
        ChaveCriada criada = criar("Claude");
        String chave = criada.chave();
        conexoes.autenticar(chave);
        conexoes.autenticar(chave + "x");
        conexoes.revogar(criada.conexao().getId());

        var linha = jdbc.queryForMap("SELECT * FROM conexoes_ia WHERE id = ?", criada.conexao().getId());
        String resumo = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(chave.getBytes(StandardCharsets.UTF_8)));
        assertThat(linha.get("segredo_resumo")).isEqualTo(resumo);
        assertThat(linha.get("final4")).isEqualTo(chave.substring(chave.length() - 4));
        assertThat(linha.values()).noneMatch(v -> String.valueOf(v).contains(chave.substring(4, 20)));
        assertThat(criada.toString()).doesNotContain(chave.substring(4));
        assertThat(saida.getAll()).contains("Conexão de IA").doesNotContain(chave.substring(4, 20)).doesNotContain(resumo);
    }

    // ===== CRIAR, LISTAR E REVOGAR =====

    @Test
    @DisplayName("Validade só de 30, 90 ou 180 dias; nome obrigatório e até 60 caracteres")
    void pedidoInvalido() {
        for (int dias : List.of(30, 90, 180)) {
            assertThat(conexoes.criarChave(jogoId, "IA", NivelConexaoIa.LEITURA, dias).conexao().getExpiraEm())
                    .isBetween(LocalDateTime.now().plusDays(dias).minusMinutes(1), LocalDateTime.now().plusDays(dias));
        }
        for (int dias : List.of(-1, 0, 31, 365)) {
            assertThatThrownBy(() -> conexoes.criarChave(jogoId, "IA", NivelConexaoIa.LEITURA, dias))
                    .isInstanceOf(ValidationException.class);
        }
        for (String nome : new String[]{null, " ", "a".repeat(61)}) {
            assertThatThrownBy(() -> criar(nome)).isInstanceOf(ValidationException.class);
        }
    }

    @Test
    @DisplayName("Só o Mestre daquele jogo cria; administrador que não é Mestre dele, não")
    void quemCria() {
        Usuario jogador = usuario("Jogador", "MESTRE");
        participar(jogador, RoleJogo.JOGADOR);
        for (Usuario pessoa : List.of(jogador, usuario("De fora", "MESTRE"), admin())) {
            entrar(pessoa);
            assertThatThrownBy(() -> criar("Claude")).isInstanceOf(ForbiddenException.class);
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM conexoes_ia", Long.class)).isZero();
    }

    @Test
    @DisplayName("Cada um vê e revoga só as suas; o administrador revoga qualquer uma")
    void listarERevogar() {
        ChaveCriada criada = criar("Claude");
        Long id = criada.conexao().getId();
        assertThat(conexoes.listar()).extracting(ConexaoIa::getId).containsExactly(id);

        entrar(usuario("Outro", "MESTRE"));
        assertThat(conexoes.listar()).isEmpty();
        assertThatThrownBy(() -> conexoes.revogar(id)).isInstanceOf(ResourceNotFoundException.class);
        assertThat(conexoes.autenticar(criada.chave())).isPresent();

        entrar(admin());
        assertThat(conexoes.listar()).isEmpty();
        conexoes.revogar(id);
        assertRecusada(criada);

        entrar(mestre);
        assertThat(conexoes.listar()).isEmpty();
    }

    @Test
    @DisplayName("Dez ativas por pessoa; revogada, vencida e de jogo excluído não contam")
    void limite() {
        List<ChaveCriada> criadas = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            criadas.add(criar("IA " + i));
        }
        assertThatThrownBy(() -> criar("Demais")).isInstanceOf(ConflictException.class).hasMessageContaining("10");

        conexoes.revogar(criadas.get(0).conexao().getId());
        criar("No lugar da revogada");
        jdbc.update("UPDATE conexoes_ia SET expira_em = TIMESTAMP '2020-01-01 00:00:00' WHERE id = ?", criadas.get(1).conexao().getId());
        criar("No lugar da vencida");
        assertThatThrownBy(() -> criar("Demais")).isInstanceOf(ConflictException.class);

        jdbc.update("UPDATE jogos SET deleted_at = CURRENT_TIMESTAMP WHERE id = ?", jogoId);
        jogoId = novoJogo();
        criar("Em outro jogo");
        assertThat(conexoes.listar()).extracting(ConexaoIa::getNome).containsExactly("Em outro jogo");
    }

    @Test
    @DisplayName("Pedidos ao mesmo tempo não passam do limite")
    void limiteAoMesmoTempo() throws Exception {
        for (int i = 0; i < 9; i++) {
            criar("IA " + i);
        }
        CountDownLatch largada = new CountDownLatch(1);
        List<Throwable> recusas = new ArrayList<>();
        try (var fila = Executors.newFixedThreadPool(6)) {
            List<Future<?>> pedidos = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                pedidos.add(fila.submit(() -> {
                    entrar(mestre);
                    largada.await();
                    return criar("Junto");
                }));
            }
            largada.countDown();
            for (Future<?> pedido : pedidos) {
                try {
                    pedido.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    recusas.add(e.getCause());
                }
            }
        }
        assertThat(recusas).hasSize(5).allSatisfy(r -> assertThat(r).isInstanceOf(ConflictException.class));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM conexoes_ia", Long.class)).isEqualTo(10);
    }

    // ===== AUTENTICAÇÃO DA CONEXÃO =====

    @Test
    @DisplayName("Conexão de administrador não herda o poder dele, nem passando pelo filtro do site")
    void naoHerdaAdministrador() throws Exception {
        Usuario admin = admin();
        participar(admin, RoleJogo.MESTRE);
        entrar(admin);
        ConexaoIa conexao = conexoes.autenticar(criar("Claude").chave()).orElseThrow();
        Long deOutro = jogoId;
        entrar(mestre);
        Long jogoAlheio = novoJogo();

        SecurityContextHolder.getContext().setAuthentication(new AutenticacaoDaConexao(conexao));
        filtroDoSite.doFilter(new MockHttpServletRequest("POST", "/mcp"), new MockHttpServletResponse(),
                new MockFilterChain());

        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        assertThat(autenticacao).isInstanceOfSatisfying(AutenticacaoDaConexao.class, a -> {
            assertThat(a.getConexaoId()).isEqualTo(conexao.getId());
            assertThat(a.getJogoId()).isEqualTo(deOutro);
            assertThat(a.getNivel()).isEqualTo(NivelConexaoIa.PROPOR);
            assertThat(a.getCredentials()).isNull();
        });
        assertThat(autenticacao.getAuthorities()).extracting("authority").containsExactly("ROLE_MESTRE");
        assertThat(autorizacao.isAdmin()).isFalse();
        assertThat(autorizacao.isMestreNoJogo(deOutro)).isTrue();
        assertThat(autorizacao.isMestreNoJogo(jogoAlheio)).isFalse();
    }

    @Test
    @DisplayName("O que a conexão grava leva o autor e o auditor certos")
    void autorEAuditor() {
        ConexaoIa conexao = conexoes.autenticar(criar("Claude").chave()).orElseThrow();
        SecurityContextHolder.getContext().setAuthentication(new AutenticacaoDaConexao(conexao));

        PropostaIa proposta = propor(op(CRIAR, GENERO, "Agênero"));

        assertThat(proposta.getCreatedBy()).isEqualTo(mestre.getEmail());
        assertThat(proposta.getUsuario().getId()).isEqualTo(mestre.getId());
        assertThat(auditorProvider.getCurrentAuditor()).contains(mestre.getId());
    }

    // ===== APOIO =====

    private ChaveCriada criar(String nome) {
        return conexoes.criarChave(jogoId, nome, NivelConexaoIa.PROPOR, 90);
    }

    private Usuario admin() {
        Usuario admin = usuario("Admin", "ADMIN");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        return usuarioRepository.save(admin);
    }

    private void assertRecusada(ChaveCriada criada) {
        assertThat(conexoes.autenticar(criada.chave())).isEmpty();
        assertThat(conexoes.validar(criada.conexao().getId())).isEmpty();
    }

    private LocalDateTime ultimoUso(ChaveCriada criada) {
        return data("ultimo_uso", criada);
    }

    private LocalDateTime revogadaEm(ChaveCriada criada) {
        return data("revogada_em", criada);
    }

    private LocalDateTime data(String coluna, ChaveCriada criada) {
        return jdbc.queryForObject("SELECT " + coluna + " FROM conexoes_ia WHERE id = ?", LocalDateTime.class,
                criada.conexao().getId());
    }
}
