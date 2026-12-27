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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Renascer e a subida de dados usam transações próprias: o teste não abre uma e tem um banco só dele
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pontos;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("BE-135: pontos com trava, vantagem sempre paga e requisito de item")
class PontosComTravaIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaVantagemService vantagemService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private AvaliadorRequisitosItem nivelDeItem;
    @Autowired private LiberacaoDePontosService liberacao;
    @Autowired private TabelaNpcService tabelaNpcService;
    @Autowired private RenascimentosAnterioresService anterioresService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long heroi;

    @BeforeEach
    void montar() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        como(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Trava " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        heroi = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", jogador.getId(),
                null, null, null, null, null, false)).getId();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Sem modo escolhido vale por nível: fórmula fixa cobra em todo nível")
    void porNivelPorPadrao() {
        var v = comprar(npc(true), "4", TipoVantagem.VANTAGEM);
        assertThat(subir(v).getCustoPago()).isEqualTo(8);
        assertThat(subir(v).getCustoPago()).isEqualTo(12);
    }

    @Test
    @DisplayName("No total e com fórmula zero, a vantagem comum custa ao menos 1; desvantagem não")
    void minimoUm() {
        Long npc = npc(true);
        modo(ModoCustoVantagem.TOTAL);
        var fixa = comprar(npc, "4", TipoVantagem.VANTAGEM);
        assertThat(subir(fixa).getCustoPago()).isEqualTo(5);
        var zero = comprar(npc, "0", TipoVantagem.VANTAGEM);
        assertThat(zero.getCustoPago()).isEqualTo(1);
        assertThat(subir(zero).getCustoPago()).isEqualTo(2);
        assertThat(comprar(npc, "0", TipoVantagem.DESVANTAGEM).getCustoPago()).isZero();
    }

    @Test
    @DisplayName("Nível 4 pago 4 no modo antigo: baixar não aumenta o pago e subir de novo cobra")
    void naoCobraOPassado() {
        var v = comprar(npc(true), "4", TipoVantagem.VANTAGEM);
        jdbc.update("UPDATE ficha_vantagens SET nivel_atual = 4, custo_pago = 4 WHERE id = ?", v.getId());

        assertThat(vantagemService.baixarNivel(v.getFicha().getId(), v.getId()).getCustoPago()).isEqualTo(4);
        assertThat(subir(v).getCustoPago()).isEqualTo(8);
    }

    @Test
    @DisplayName("NPC e companheiro são travados; o interruptor do Mestre libera")
    void npcTravado() {
        Long npc = npc(false);
        int total = resumoService.getResumo(npc).pontos().atributo().total();
        var demais = List.of(new AtualizarAtributoRequest(atributo(), total + 3, 0, null));
        jdbc.update("UPDATE niveis_config SET limitador_atributo = 999 WHERE jogo_id = ?", jogo.getId());

        assertThatThrownBy(() -> fichaService.atualizarAtributos(npc, demais))
                .isInstanceOf(BusinessException.class).hasMessage("Faltam 3 pontos de atributo.");

        fichaService.atualizar(npc, liberar(true));
        fichaService.atualizarAtributos(npc, demais);
        assertThat(resumoService.getResumo(npc).pontos().atributo().saldo()).isEqualTo(-3);

        // Ligado de novo: pode tirar, nunca pôr
        fichaService.atualizar(npc, liberar(false));
        fichaService.atualizarAtributos(npc, List.of(new AtualizarAtributoRequest(atributo(), total + 1, 0, null)));
        assertThatThrownBy(() -> fichaService.atualizarAtributos(npc, demais))
                .hasMessage("Faltam 3 pontos de atributo.");
    }

    @Test
    @DisplayName("Na subida, uma vez, quem já passa dos pontos fica sem limite; os outros, não")
    void subida() {
        Long passou = npc(false);
        Long dentro = npc(false);
        jdbc.update("UPDATE fichas SET sem_limite_de_pontos = NULL WHERE id IN (?, ?, ?)", passou, dentro, heroi);
        jdbc.update("UPDATE ficha_atributos SET base = 500 WHERE ficha_id = ? AND atributo_config_id = ?",
                passou, atributo());

        liberacao.liberarQuemJaPassa();

        assertThat(semLimite(passou)).isTrue();
        assertThat(semLimite(dentro)).isFalse();
        assertThat(semLimite(heroi)).isNull();
    }

    @Test
    @DisplayName("Quanto o NPC tem a mais aparece só para o Mestre e conta os ciclos")
    void aMais() {
        Long npc = npc(true);
        int doNivel = resumoService.getResumo(npc).pontos().atributo().doJogador();
        fichaService.atualizarAtributos(npc, List.of(new AtualizarAtributoRequest(atributo(), doNivel + 5, 0, null)));

        var atributo = resumoService.getResumo(npc).pontos().atributo();
        assertThat(atributo.gastos()).isEqualTo(doNivel + 5);
        assertThat(atributo.aMais()).isEqualTo(5);

        jdbc.update("UPDATE fichas SET renascimentos = 1 WHERE id = ?", npc);
        assertThat(resumoService.getResumo(npc).pontos().atributo().doJogador()).isGreaterThan(doNivel);

        como(jogador);
        assertThat(resumoService.getResumo(heroi).pontos().atributo().doJogador()).isNull();
    }

    @Test
    @DisplayName("A prévia do NPC sem dificuldade já diz o que o jogador teria")
    void previa() {
        var previa = tabelaNpcService.valores(jogo.getId(), 1, 0, 0, null, null, null);
        assertThat(previa.pontos().atributo().doJogador())
                .isEqualTo(resumoService.getResumo(heroi).pontos().atributo().total());
        assertThat(previa.atributos()).isEmpty();
    }

    @Test
    @DisplayName("Renascido cumpre o nível do item pelo maior já alcançado, se a regra estiver ligada")
    void nivelDoItem() {
        anterioresService.informar(heroi,
                new RenascimentosAnterioresRequest(1, 0, 20, null, null, null, null, false));
        assertThat(nivelDeItem.nivelQueVale(heroi)).isEqualTo(20);

        regrasService.atualizar(jogo.getId(), AtualizarRegrasJogoRequest.renascidoCumpreNivel(false));
        assertThat(nivelDeItem.nivelQueVale(heroi)).isEqualTo(1);
    }

    // ==================== APOIO ====================

    private Long npc(boolean semLimite) {
        como(mestre);
        return fichaService.criar(new CreateFichaRequest(jogo.getId(), "NPC " + UUID.randomUUID(), null,
                null, null, null, null, null, true, semLimite)).getId();
    }

    private FichaVantagem comprar(Long ficha, String formula, TipoVantagem tipo) {
        VantagemConfig config = vantagemRepository.save(VantagemConfig.builder().jogo(jogo)
                .nome("V " + UUID.randomUUID()).tipoVantagem(tipo).formulaCusto(formula).nivelMaximo(10)
                .permiteEscolhaJogador(true).build());
        return vantagemService.comprar(ficha, config.getId());
    }

    private FichaVantagem subir(FichaVantagem v) {
        return vantagemService.aumentarNivel(v.getFicha().getId(), v.getId());
    }

    private void modo(ModoCustoVantagem modo) {
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, modo));
    }

    private Long atributo() {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId();
    }

    private Boolean semLimite(Long ficha) {
        return jdbc.queryForObject("SELECT sem_limite_de_pontos FROM fichas WHERE id = ?", Boolean.class, ficha);
    }

    private static UpdateFichaRequest liberar(boolean semLimite) {
        return new UpdateFichaRequest(null, null, null, null, null, null, null, null, null, null, semLimite);
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder().nome(role).email(id + "@test.com")
                .provider("google").providerId(id).role(role).build());
    }

    private void como(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }
}
