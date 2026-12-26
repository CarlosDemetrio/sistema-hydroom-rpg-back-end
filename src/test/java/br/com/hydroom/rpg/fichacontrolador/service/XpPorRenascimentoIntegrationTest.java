package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// A prévia desfaz a transação de verdade: por isso o teste não abre uma, e tem um banco só dele
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:xprenascimento;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("BE-114: subir pede mais XP a cada renascimento")
class XpPorRenascimentoIntegrationTest {

    @Autowired private RenascimentoService service;
    @Autowired private FichaService fichaService;
    @Autowired private FichaXpService xpService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private JogoService jogoService;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService recalculoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private RacaBonusAtributoRepository racaBonusRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private VantagemConfigRepository vantagemConfigRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transacoes;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Raca raca;
    private VantagemConfig vantagem;
    private Long kael;

    @BeforeEach
    void montar() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        como(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Renascer " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        raca = racaRepository.save(Raca.builder().jogo(jogo).nome("Povo forte").ordemExibicao(90).build());
        racaBonusRepository.save(RacaBonusAtributo.builder().raca(raca)
                .atributo(atributoRepository.findById(atributo("VIG")).orElseThrow()).bonus(2).build());
        vantagem = vantagemConfigRepository.save(VantagemConfig.builder().jogo(jogo).nome("Gasto").formulaCusto("1")
                .nivelMaximo(3).tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
        kael = personagem("Kael", false);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Jogo novo nasce com 10; jogo sem o valor vale 0, e exportar leva o 0 escrito")
    void padroes() {
        assertThat(regrasJogoService.escada(jogo.getId()).renascerXpAMais()).isEqualTo(10);
        assertThat(regrasJogoService.exportarEscada(jogo.getId())).isNull();
        jdbc.update("UPDATE regras_jogo SET renascer_xp_a_mais = NULL WHERE jogo_id = ?", jogo.getId());
        assertThat(regrasJogoService.escada(jogo.getId()).renascerXpAMais()).isZero();
        assertThat(regrasJogoService.escada(jogo.getId()).padrao()).isTrue();

        Long novo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Novo " + UUID.randomUUID()).build()).getId();
        regrasJogoService.importarEscada(novo, regrasJogoService.exportarEscada(jogo.getId()));
        assertThat(regrasJogoService.escada(novo).renascerXpAMais()).isZero();

        regra(25);
        regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(null, null, true));
        assertThat(regrasJogoService.escada(jogo.getId()).renascerXpAMais()).isEqualTo(25);
        assertThatThrownBy(() -> regra(1000)).isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Soma simples arredondada para cima: 5 renascimentos pedem 50% a mais; ascensão não soma")
    void soma() {
        long nivel2 = tabela(2);
        ficha(1, 0, 5, 4);
        assertThat(resumo().xpProximoNivel()).isEqualTo(nivel2 * 3 / 2);
        assertThat(resumo().xpNivelAtual()).isEqualTo(tabela(1) * 3 / 2);
        fichaService.concederXp(kael, new ConcederXpRequest(nivel2 * 3 / 2 - 1, null));
        assertThat(resumo().nivel()).isEqualTo(1);
        fichaService.concederXp(kael, new ConcederXpRequest(1L, null));
        assertThat(resumo().nivel()).isEqualTo(2);

        jdbc.update("UPDATE niveis_config SET xp_necessaria = xp_necessaria + 1 WHERE jogo_id = ? AND nivel = 3", jogo.getId());
        ficha(2, nivel2 * 2, 1, 0);
        long exato = (tabela(3) * 110 + 99) / 100;
        assertThat(resumo().xpProximoNivel()).isEqualTo(exato);
        fichaService.concederXp(kael, new ConcederXpRequest(exato - 1 - nivel2 * 2, null));
        assertThat(resumo().nivel()).isEqualTo(2);
        fichaService.concederXp(kael, new ConcederXpRequest(1L, null));
        assertThat(resumo().nivel()).isEqualTo(3);

        ficha(35, tabela(35) * 2, 1, 0);
        assertThat(resumo().xpProximoNivel()).isNull();
    }

    @Test
    @DisplayName("Nível 20 com 5 renascimentos: ligar a regra depois não abaixa em nenhum caminho")
    void ninguemPerdeNivel() {
        regra(0);
        long xp = tabela(20) + 200;
        ficha(20, xp, 4, 0);
        regra(10);
        assertThat(resumo().nivel()).isEqualTo(20);
        assertThat(resumo().xpNivelAtual()).isGreaterThan(resumo().xp());
        service.anotar(kael, new AnotarRenascimentosRequest(5, 0, null));
        regra(40);
        fichaService.concederXp(kael, new ConcederXpRequest(100L, null));
        assertThat(resumo().nivel()).isEqualTo(20);
        xpService.corrigir(kael, new CorrigirXpRequest(-50L, "Erro", null, null));
        assertThat(resumo().nivel()).isEqualTo(20);
        fichaService.atualizar(kael, new UpdateFichaRequest(null, null, null, null, null, null, xp + 60, null, null));
        assertThat(resumo().nivel()).isEqualTo(20);
        fichaService.refazerNivelPeloXp(kael);
        assertThat(resumo().nivel()).isEqualTo(20);

        // Tirar XP de verdade desce até onde a tabela desceria
        xpService.corrigir(kael, new CorrigirXpRequest(-300L, "Erro", null, null));
        assertThat(resumo().nivel()).isEqualTo(19);
    }

    @Test
    @DisplayName("Quem subiu já com a regra desce ao corrigir o XP dado por engano")
    void corrigirDentroDaRegra() {
        long nivel6 = tabela(6) * 3 / 2;
        ficha(5, nivel6 - 1, 5, 0);
        fichaService.concederXp(kael, new ConcederXpRequest(1L, null));
        assertThat(resumo().nivel()).isEqualTo(6);
        xpService.corrigir(kael, new CorrigirXpRequest(-1L, "Erro", null, null));
        assertThat(resumo().nivel()).isEqualTo(5);
    }

    @Test
    @DisplayName("Corrigir o lançamento dado por engano volta ao nível de antes dele; na correção solta, a prévia avisa a queda")
    void corrigirOEngano() {
        long xp = tabela(20) + 200;
        ficha(20, xp, 5, 0);
        long engano = tabela(21) * 3 / 2 - xp;
        fichaService.concederXp(kael, new ConcederXpRequest(engano, null));
        assertThat(resumo().nivel()).isEqualTo(21);
        Long lancamento = jdbc.queryForObject(
                "SELECT max(id) FROM ficha_xp_lancamentos WHERE ficha_id = ?", Long.class, kael);

        var solta = xpService.corrigir(kael, new CorrigirXpRequest(-engano, "Erro", null, true));
        assertThat(solta.nivelDepois()).isEqualTo(16);
        assertThat(solta.avisos()).contains("O nível cai de 21 para 16, porque cada renascimento pede mais XP.");

        // Tirar além do engano desce até onde a tabela sem o acréscimo desceria
        assertThat(xpService.corrigir(kael, new CorrigirXpRequest(-engano - 300, "Erro", lancamento, true))
                .nivelDepois()).isEqualTo(19);

        var pelaLinha = xpService.corrigir(kael, new CorrigirXpRequest(-engano, "Erro", lancamento, null));
        assertThat(pelaLinha.nivelDepois()).isEqualTo(20);
        assertThat(pelaLinha.avisos()).noneMatch(a -> a.contains("O nível cai"));
        assertThat(resumo().xp()).isEqualTo(xp);
        fichaService.refazerNivelPeloXp(kael);
        assertThat(resumo().nivel()).isEqualTo(20);
    }

    @Test
    @DisplayName("Refazer os níveis pela tabela: o companheiro que segue o dono fica no nível dele")
    void companheiroNaoPassaDoDono() {
        ficha(20, tabela(24), 5, 0);
        Long iris = personagem("Íris", false);
        jdbc.update("UPDATE fichas SET dono_ficha_id = ?, nivel = 20, xp = ? WHERE id = ?", kael, tabela(24), iris);

        recalculoService.recalcularRefazendoNivel(jogo.getId());

        assertThat(resumo().nivel()).isEqualTo(20);
        assertThat(resumoService.getResumo(iris).nivel()).isEqualTo(20);
    }

    @Test
    @DisplayName("Renascer avisa quanto cada nível pede a mais; desfazer volta ao nível de antes")
    void renascer() {
        long xp = tabela(35);
        ficha(35, xp, 1, 0);
        var pedido = new RenascerRequest(TipoRenascimento.RENASCIMENTO, 2, null, null, true, null, null, null);
        assertThat(service.renascer(kael, pedido).avisos()).contains("Cada nível pede 20% a mais de XP.");
        var ato = service.renascer(kael, new RenascerRequest(
                TipoRenascimento.RENASCIMENTO, 2, null, null, null, null, null, null));
        assertThat(resumo().nivel()).isEqualTo(1);
        assertThat(resumo().xpProximoNivel()).isEqualTo((tabela(2) * 120 + 99) / 100);
        service.desfazer(kael, ato.atoId(), false);
        assertThat(resumo().nivel()).isEqualTo(35);

        regra(0);
        assertThat(service.renascer(kael, pedido).avisos()).noneMatch(a -> a.contains("a mais de XP"));
    }

    @Test
    @DisplayName("NPC, companheiro e parte desligada seguem a tabela de base")
    void semAcrescimo() {
        ficha(1, 0, 5, 0);
        assertThat(resumo().xpProximoNivel()).isGreaterThan(tabela(2));
        jdbc.update("UPDATE fichas SET is_npc = TRUE WHERE id = ?", kael);
        assertThat(resumo().xpProximoNivel()).isEqualTo(tabela(2));
        jdbc.update("UPDATE fichas SET is_npc = FALSE WHERE id = ?", kael);
        Long dono = personagem("Dono", false);
        jdbc.update("UPDATE fichas SET dono_ficha_id = ? WHERE id = ?", dono, kael);
        assertThat(resumo().xpProximoNivel()).isEqualTo(tabela(2));
        jdbc.update("UPDATE fichas SET dono_ficha_id = NULL WHERE id = ?", kael);
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        assertThat(resumo().xpProximoNivel()).isEqualTo(tabela(2));
    }

    private br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse resumo() {
        return resumoService.getResumo(kael);
    }

    private long tabela(int nivel) {
        return jdbc.queryForObject("SELECT xp_necessaria FROM niveis_config WHERE jogo_id = ? AND nivel = ?",
                Long.class, jogo.getId(), nivel);
    }

    private void ficha(int nivel, long xp, int renascimentos, int ascensoes) {
        jdbc.update("UPDATE fichas SET nivel = ?, xp = ?, renascimentos = ?, ascensoes = ? WHERE id = ?",
                nivel, xp, renascimentos, ascensoes, kael);
    }

    private void regra(int porCento) {
        regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(
                null, null, null, null, null, null, null, null, null, null, porCento));
    }

    // ==================== APOIO ====================

    /** Nível 35, bases 2/1/0 e níveis 40/20/42, 30 aptidões e 50 de vantagem gastos. */
    private Long personagem(String nome, boolean npc) {
        Long id = npc
                ? fichaService.criar(new CreateFichaRequest(jogo.getId(), nome, null, null, null, null, null, null, true)).getId()
                : fichaService.criar(new CreateFichaRequest(jogo.getId(), nome, jogador.getId(), null, null, null,
                null, null, false)).getId();
        jdbc.update("UPDATE fichas SET raca_id = ?, nivel = 35, xp = 640000, status = 'ATIVA' WHERE id = ?", raca.getId(), id);
        pontos(id, "VIG", 2, 40);
        pontos(id, "SAB", 1, 20);
        pontos(id, "INT", 0, 42);
        jdbc.update("UPDATE ficha_aptidoes SET base = 30 WHERE id = (SELECT min(id) FROM ficha_aptidoes WHERE ficha_id = ?)", id);
        jdbc.update("UPDATE ficha_vida SET outros = 10 WHERE ficha_id = ?", id);
        jdbc.update("UPDATE ficha_ameaca SET outros = 3 WHERE ficha_id = ?", id);
        new TransactionTemplate(transacoes).executeWithoutResult(t -> fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(fichaRepository.findById(id).orElseThrow()).vantagemConfig(vantagem).nivelAtual(1)
                .custoPago(50).build()));
        fichaService.recalcularFicha(id);
        return id;
    }

    private void pontos(Long ficha, String sigla, int base, int nivel) {
        jdbc.update("UPDATE ficha_atributos SET base = ?, nivel = ? WHERE ficha_id = ? AND atributo_config_id = ?",
                base, nivel, ficha, atributo(sigla));
    }

    private Long atributo(String sigla) {
        return jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND abreviacao = ?",
                Long.class, jogo.getId(), sigla);
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@teste.local").provider("google").providerId(id).role(role).build());
    }

    private static void como(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }
}
