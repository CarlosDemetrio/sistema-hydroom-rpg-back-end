package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascimentosAnterioresRequest.Atributo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascimentosAnterioresRequest.Bonus;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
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

// A prévia desfaz a transação de verdade: por isso o teste não abre uma, e tem um banco só dele
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:anteriores;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("BE-90: quem já renasceu antes")
class RenascimentosAnterioresIntegrationTest {

    @Autowired private RenascimentosAnterioresService service;
    @Autowired private RenascimentoService renascimentoService;
    @Autowired private RacaPontosConfigRepository racaPontosRepository;
    @Autowired private FichaService fichaService;
    @Autowired private FichaXpService xpService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private RacaBonusAtributoRepository racaBonusRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Raca raca;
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
        ganhos(0, 0, 0);
        kael = personagem("Kael", false);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Nível 20 com 3 renascimentos: 63 de atributo gastos, 0 livres, e os pontos de três ciclos")
    void tresRenascimentos() {
        int vida = resumoService.getResumo(kael).vidaTotal();
        assertThat(service.informar(kael, pedido(3, 0, true)).vidaTotal()).isEqualTo(vida + 3);

        var r = service.informar(kael, comAtributos(3, 0, false));

        assertThat(List.of(r.pontosAptidaoCalculados(), r.pontosVantagemCalculados())).containsExactly(3 * 105, 3 * 67);
        assertThat(List.of(r.pontosAptidaoGuardados(), r.pontosVantagemGuardados())).containsExactly(3 * 105, 3 * 67);
        assertThat(List.of(r.pontosAtributoLivres(), r.pontosAptidaoLivres(), r.pontosVantagemLivres()))
                .containsExactly(0, 3 * 105 + 60, 3 * 67 + 32);
        assertThat(r.avisos()).isEmpty();
        assertThat(resumoService.getResumo(kael).nivel()).isEqualTo(20);
        assertThat(xpService.historico(kael).lancamentos()).isEmpty();
        assertThat(renascimentoService.listar(kael)).singleElement().satisfies(a -> {
            assertThat(a.informado()).isTrue();
            assertThat(a.podeDesfazer()).isFalse();
            assertThat(a.numero()).isEqualTo(3);
        });
    }

    @Test
    @DisplayName("Mesa em andamento: 5 renascimentos e 4 ascensões de uma vez, e o próximo é a ascensão do d12")
    void mesaEmAndamento() {
        ganhos(6, 20, 20);
        ajuste(3, 5, 4);
        ajuste(90, 5, 1);

        // Vigor já mostra 2 de Outros, que são da raça
        var pedido = new RenascimentosAnterioresRequest(5, 4, null, null, null,
                List.of(new Atributo(atributo("VIG"), 2, 38, 62)), List.of(new Bonus(bonus(), 40)), false);
        var r = service.informar(kael, pedido);

        assertThat(List.of(r.pontosAptidaoGuardados(), r.pontosVantagemGuardados()))
                .containsExactly(9 * 105, 9 * 67 + 5 * 20);
        // 100 de Outros e 90 de Glória são o esperado; os 3 do ciclo atual não contam
        assertThat(r.avisos()).isEmpty();
        assertThat(numero("SELECT outros FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?", kael, bonus()))
                .isEqualTo(40);
        var resumo = resumoService.getResumo(kael);
        assertThat(resumo.atributosTotais().get("VIG")).isEqualTo(2 + 38 + 62);
        assertThat(resumo.renascimento().proximo()).isEqualTo(TipoRenascimento.ASCENSAO);
        assertThat(resumo.limitadorAtributo()).isEqualTo(5 * 120
                + numero("SELECT limitador_atributo FROM niveis_config WHERE jogo_id = ? AND nivel = 20", jogo.getId()));

        // Gravar o mesmo de novo não soma outra vez, e nada de Glória foi lançado
        service.informar(kael, pedido);
        fichaService.recalcularFicha(kael);
        assertThat(resumoService.getResumo(kael).atributosTotais().get("VIG")).isEqualTo(102);
        assertThat(numero("SELECT count(*) FROM ficha_ajustes WHERE ficha_id = ?", kael)).isEqualTo(2);

        jdbc.update("UPDATE fichas SET nivel = 35 WHERE id = ?", kael);
        var previa = renascimentoService.renascer(kael, ascender(5, true));
        assertThat(previa.dado().faces()).isEqualTo(12);
        assertThat(previa.avisos()).contains("A 4ª ascensão tem 3 de 10 de Glória.");
    }

    @Test
    @DisplayName("Glória, Outros, saldo e teto acima do esperado avisam e não barram")
    void avisos() {
        ajuste(11, 0, 0);
        var r = service.informar(kael, new RenascimentosAnterioresRequest(1, 0, 1, 0, 0,
                List.of(new Atributo(atributo("VIG"), 0, 999, 3)), null, false));

        assertThat(r.avisos()).contains("Outros tem 1, e o esperado é até 0.",
                "A Glória dos ciclos passados na ficha é 11, e o esperado é até 10.",
                "Vigor passa do limite do nível 20.");
        assertThat(r.avisos()).anyMatch(a -> a.endsWith("pontos de atributo gastos a mais."));
        assertThat(resumoService.getResumo(kael).renascimento().renascimentos()).isEqualTo(1);
    }

    @Test
    @DisplayName("O digitado vence o calculado, informar de novo corrige e zerar devolve os números de antes")
    void corrigirEZerar() {
        jdbc.update("UPDATE ficha_bonus SET outros = 6 WHERE ficha_id = ? AND bonus_config_id = ?", kael, bonus());
        fichaService.recalcularFicha(kael);
        var antes = estado();
        var digitado = service.informar(kael, new RenascimentosAnterioresRequest(3, 0, 20, 150, 7,
                List.of(new Atributo(atributo("VIG"), 2, 38, 7)), List.of(new Bonus(bonus(), 10)), false));
        assertThat(List.of(digitado.pontosAptidaoGuardados(), digitado.pontosVantagemGuardados())).containsExactly(150, 7);
        assertThat(List.of(digitado.pontosAptidaoCalculados(), digitado.pontosVantagemCalculados()))
                .containsExactly(3 * 60, 3 * 32);

        var corrigido = service.informar(kael, new RenascimentosAnterioresRequest(2, 0, null, null, null, null,
                List.of(new Bonus(bonus(), 9)), false));
        assertThat(corrigido.pontosAptidaoGuardados()).isEqualTo(210);
        assertThat(resumoService.getResumo(kael).atributosTotais().get("VIG")).isEqualTo(2 + 38 + 7);

        service.informar(kael, pedido(0, 0, false));
        assertThat(estado()).isEqualTo(antes);
        assertThat(renascimentoService.listar(kael)).hasSize(2).allMatch(a -> a.desfeitoEm() != null);
    }

    @Test
    @DisplayName("A resposta traz o digitado no último informe gravado, também ao simular; em branco vem nulo")
    void digitados() {
        assertThat(digitadosAoSimular()).containsExactly(null, null);
        var r = service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, 150, null, null, null, false));
        assertThat(java.util.Arrays.asList(r.pontosAptidaoDigitados(), r.pontosVantagemDigitados()))
                .containsExactly(150, null);
        assertThat(digitadosAoSimular()).containsExactly(150, null);
        service.informar(kael, pedido(3, 0, false));
        assertThat(digitadosAoSimular()).containsExactly(null, null);
    }

    private List<Integer> digitadosAoSimular() {
        var r = service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, 7, 7, null, null, true));
        return java.util.Arrays.asList(r.pontosAptidaoDigitados(), r.pontosVantagemDigitados());
    }

    @Test
    @DisplayName("Com ciclos informados, só anotar a etapa é 409; zerado o informe, volta a poder")
    void anotarDepoisDeInformar() {
        service.informar(kael, pedido(3, 0, false));
        assertThatThrownBy(() -> renascimentoService.anotar(kael, new AnotarRenascimentosRequest(4, 0, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Este personagem tem ciclos passados informados. Acerte por Já renasceu antes.");
        assertThatThrownBy(() -> fichaService.atualizar(kael, comRenascimentos(4))).isInstanceOf(ConflictException.class)
                .hasMessage("Este personagem tem ciclos passados informados. Acerte por Já renasceu antes.");
        fichaService.atualizar(kael, comRenascimentos(3));
        service.informar(kael, pedido(0, 0, false));
        renascimentoService.anotar(kael, new AnotarRenascimentosRequest(1, 0, null));
        fichaService.atualizar(kael, comRenascimentos(2));
        assertThat(resumoService.getResumo(kael).renascimento().renascimentos()).isEqualTo(2);
    }

    @Test
    @DisplayName("Zerar aplica base e nível e ignora os Outros que a tela mostrava, de atributo e de bônus")
    void zerarIgnoraOutros() {
        jdbc.update("UPDATE ficha_bonus SET outros = 6 WHERE ficha_id = ? AND bonus_config_id = ?", kael, bonus());
        fichaService.recalcularFicha(kael);
        var antes = estado();
        service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 2, 38, 22)), List.of(new Bonus(bonus(), 26)), false));
        assertThat(resumoService.getResumo(kael).atributosTotais().get("VIG")).isEqualTo(62);

        service.informar(kael, new RenascimentosAnterioresRequest(0, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 2, 38, 22)), List.of(new Bonus(bonus(), 27)), false));
        assertThat(estado()).isEqualTo(antes);
        assertThat(outrosDoBonus(kael)).isEqualTo(6);

        // Zerar de novo não tira outra vez; base e nível do pedido valem
        service.informar(kael, new RenascimentosAnterioresRequest(0, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 3, 37, 22)), List.of(new Bonus(bonus(), 27)), false));
        assertThat(outrosDoBonus(kael)).isEqualTo(6);
        assertThat(resumoService.getResumo(kael).atributosTotais().get("VIG")).isEqualTo(3 + 37 + 2);
    }

    @Test
    @DisplayName("Informar de novo não devolve o ponto que o jogador pôs na base; a base que o Mestre muda não custa")
    void informarDeNovoNaoCriaPonto() {
        var primeiro = service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 2, 0, null)), null, false));
        assertThat(primeiro.pontosAtributoLivres()).isEqualTo(38);
        fichaService.atualizarAtributos(kael, List.of(new AtualizarAtributoRequest(atributo("VIG"), 12, 0, null)));

        assertThat(service.informar(kael, pedido(3, 0, false)).pontosAtributoLivres()).isEqualTo(28);
        assertThat(service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 15, 0, null)), null, false)).pontosAtributoLivres()).isEqualTo(28);
        assertThat(service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 15, 5, null)), null, false)).pontosAtributoLivres()).isEqualTo(23);
    }

    @Test
    @DisplayName("Informar de novo com a base certa devolve ao jogador os pontos que ele tinha posto nela")
    void baixarABaseDevolveOsPontos() {
        var baseCerta = new RenascimentosAnterioresRequest(3, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 2, 0, null)), null, false);
        assertThat(service.informar(kael, baseCerta).pontosAtributoLivres()).isEqualTo(38);
        fichaService.atualizarAtributos(kael, List.of(new AtualizarAtributoRequest(atributo("VIG"), 12, 0, null)));
        assertThat(resumoService.getResumo(kael).pontosAtributoDisponiveis()).isEqualTo(28);

        assertThat(service.informar(kael, baseCerta).pontosAtributoLivres()).isEqualTo(38);
        assertThat(numero("SELECT pontos_atributo_guardados FROM fichas WHERE id = ?", kael)).isEqualTo(3);
    }

    @Test
    @DisplayName("A cópia leva o registro do informe: zerar nela devolve o de antes e não mexe na original")
    void zerarACopia() {
        int vigor = resumoService.getResumo(kael).atributosTotais().get("VIG");
        service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, 150, null,
                List.of(new Atributo(atributo("VIG"), 2, 38, 22)), List.of(new Bonus(bonus(), 7)), false));
        Long copia = fichaService.duplicar(kael, "Cópia", true).getId();
        assertThat(renascimentoService.listar(copia)).singleElement().satisfies(a -> {
            assertThat(a.informado()).isTrue();
            assertThat(a.renascimentos()).isEqualTo(3);
        });
        assertThat(service.informar(copia, pedido(3, 0, true)).pontosAptidaoDigitados()).isEqualTo(150);

        service.informar(copia, pedido(0, 0, false));
        assertThat(outrosDoBonus(copia)).isZero();
        assertThat(resumoService.getResumo(copia).atributosTotais().get("VIG")).isEqualTo(vigor);
        assertThat(outrosDoBonus(kael)).isEqualTo(7);
        assertThat(renascimentoService.listar(kael).getFirst().desfeitoEm()).isNull();
    }

    private int outrosDoBonus(Long ficha) {
        return numero("SELECT outros FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?", ficha, bonus());
    }

    @Test
    @DisplayName("Na lista, o informado traz os dois totais; o ato feito aqui não traz nenhum")
    void doisTotaisNaLista() {
        service.informar(kael, pedido(5, 4, false));
        jdbc.update("UPDATE fichas SET nivel = 35 WHERE id = ?", kael);
        renascimentoService.renascer(kael, new RenascerRequest(
                TipoRenascimento.ASCENSAO, 5, null, null, false, null, null, true));
        var linhas = renascimentoService.listar(kael);
        assertThat(java.util.Arrays.asList(linhas.get(0).renascimentos(), linhas.get(0).ascensoes()))
                .containsExactly(null, null);
        assertThat(List.of(linhas.get(1).renascimentos(), linhas.get(1).ascensoes())).containsExactly(5, 4);
    }

    private static UpdateFichaRequest comRenascimentos(int renascimentos) {
        return new UpdateFichaRequest(null, null, null, null, null, null, null, renascimentos, null);
    }

    @Test
    @DisplayName("Simular não grava, e o atual não enche mas respeita o máximo novo")
    void simular() {
        var antes = estado();
        service.informar(kael, comAtributos(5, 4, true));
        assertThat(estado()).isEqualTo(antes);
        assertThat(renascimentoService.listar(kael)).isEmpty();

        jdbc.update("UPDATE ficha_vida SET vida_atual = 10 WHERE ficha_id = ?", kael);
        service.informar(kael, pedido(3, 0, false));
        assertThat(resumoService.getResumo(kael).vidaAtual()).isEqualTo(10);
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", kael);
        var menor = service.informar(kael, new RenascimentosAnterioresRequest(3, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 0, 0, null)), null, false));
        assertThat(resumoService.getResumo(kael).vidaAtual()).isEqualTo(menor.vidaTotal());
    }

    @Test
    @DisplayName("Renascer depois vira o 4º; com ele feito, informar é 409; desfazer volta ao informado")
    void renascerDepois() {
        service.informar(kael, comAtributos(3, 0, false));
        jdbc.update("UPDATE fichas SET nivel = 35, xp = 640000 WHERE id = ?", kael);
        fichaService.recalcularFicha(kael);
        var informado = estado();

        assertThatThrownBy(() -> renascimentoService.desfazer(kael,
                renascimentoService.listar(kael).getFirst().id(), false)).isInstanceOf(ConflictException.class);
        var ato = renascimentoService.renascer(kael, new RenascerRequest(
                TipoRenascimento.RENASCIMENTO, 4, null, null, null, null, null, null));
        assertThat(ato.depois().pontosVantagem()).isEqualTo(3 * 67 + 67 + 6);
        assertThatThrownBy(() -> service.informar(kael, pedido(2, 0, false))).isInstanceOf(ConflictException.class)
                .hasMessage("Este personagem já renasceu aqui. Desfaça antes de informar outro número.");

        renascimentoService.desfazer(kael, ato.atoId(), false);
        assertThat(estado()).isEqualTo(informado);
        assertThat(service.informar(kael, pedido(2, 0, false)).renascimentos()).isEqualTo(2);
    }

    @Test
    @DisplayName("Pontos por nível da raça entram na conta de cada ciclo")
    void pontosDaRaca() {
        racaPontosRepository.save(RacaPontosConfig.builder().raca(raca).nivel(10).pontosAtributo(0)
                .pontosVantagem(2).build());
        assertThat(service.informar(kael, pedido(3, 0, true)).pontosVantagemCalculados()).isEqualTo(3 * 69);
    }

    @Test
    @DisplayName("Rascunho e NPC podem; NPC sem limite fica sem pontos")
    void rascunhoENpc() {
        jdbc.update("UPDATE fichas SET status = 'RASCUNHO' WHERE id = ?", kael);
        assertThat(service.informar(kael, pedido(3, 0, false)).pontosAptidaoLivres()).isEqualTo(3 * 105 + 60);

        Long vilao = personagem("Vilão", true);
        jdbc.update("UPDATE fichas SET sem_limite_de_pontos = TRUE WHERE id = ?", vilao);
        var r = service.informar(vilao, comAtributos(2, 0, false));
        assertThat(List.of(r.pontosAptidaoGuardados(), r.pontosVantagemGuardados(), r.pontosAptidaoCalculados(),
                r.pontosVantagemCalculados(), r.pontosAtributoLivres(), r.pontosAptidaoLivres(),
                r.pontosVantagemLivres())).containsOnly(0);
        assertThat(r.renascimentos()).isEqualTo(2);
        assertThat(numero("SELECT count(*) FROM fichas WHERE id = ? AND pontos_aptidao_guardados IS NULL", vilao)).isEqualTo(1);
    }

    @Test
    @DisplayName("Recusa número fora da escada, alvo errado, companheiro, encerrada e quem não é o Mestre")
    void recusas() {
        assertThatThrownBy(() -> service.informar(kael, pedido(6, 0, false))).hasMessage("Este jogo tem 5 renascimentos.");
        assertThatThrownBy(() -> service.informar(kael, pedido(4, 1, false)))
                .hasMessage("A ascensão vem depois do 5º renascimento.");
        assertThatThrownBy(() -> service.informar(kael, new RenascimentosAnterioresRequest(1, 0, null, null, null,
                List.of(new Atributo(-1L, 0, 0, null)), null, false))).hasMessage("Este atributo não existe nesta ficha.");
        assertThatThrownBy(() -> service.informar(kael, new RenascimentosAnterioresRequest(1, 0, null, null, null,
                null, List.of(new Bonus(-1L, 0)), false))).hasMessage("Este bônus não existe nesta ficha.");
        assertThatThrownBy(() -> service.informar(kael, new RenascimentosAnterioresRequest(1, 0, null, null, null,
                List.of(new Atributo(atributo("VIG"), 2, 38, 1)), null, false))).isInstanceOf(ValidationException.class)
                .hasMessage("Outros de Vigor começa em 2, que vem da raça, dos itens e dos efeitos.");
        for (String status : List.of("MORTA", "ABANDONADA")) {
            jdbc.update("UPDATE fichas SET status = ? WHERE id = ?", status, kael);
            assertThatThrownBy(() -> service.informar(kael, pedido(1, 0, false))).hasMessage("Esta ficha está encerrada.");
        }
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", kael);
        Long aguia = personagem("Águia", false);
        jdbc.update("UPDATE fichas SET dono_ficha_id = ? WHERE id = ?", kael, aguia);
        assertThatThrownBy(() -> service.informar(aguia, pedido(1, 0, false)))
                .hasMessage("Um companheiro acompanha o dono e não renasce.");
        como(jogador);
        assertThatThrownBy(() -> service.informar(kael, pedido(1, 0, true))).isInstanceOf(ForbiddenException.class);
    }

    // ==================== APOIO ====================

    private static RenascimentosAnterioresRequest pedido(int renascimentos, int ascensoes, boolean simular) {
        return new RenascimentosAnterioresRequest(renascimentos, ascensoes, null, null, null, null, null, simular);
    }

    /** Bases 2, 1 e 0 com 60 de nível: tudo o que o nível 20 dá. */
    private RenascimentosAnterioresRequest comAtributos(int renascimentos, int ascensoes, boolean simular) {
        return new RenascimentosAnterioresRequest(renascimentos, ascensoes, null, null, null, List.of(
                new Atributo(atributo("VIG"), 2, 30, null), new Atributo(atributo("SAB"), 1, 20, null),
                new Atributo(atributo("INT"), 0, 10, null)), null, simular);
    }

    private static RenascerRequest ascender(int numero, boolean simular) {
        return new RenascerRequest(TipoRenascimento.ASCENSAO, numero, null, null, simular, null, null, null);
    }

    private Long bonus() {
        return jdbc.queryForObject("SELECT min(id) FROM bonus_config WHERE jogo_id = ?", Long.class, jogo.getId());
    }

    private int numero(String sql, Object... valores) {
        return jdbc.queryForObject(sql, Integer.class, valores);
    }

    /** Glória que o Mestre já tinha anotado num ciclo. */
    private void ajuste(int valor, int renascimentos, int ascensoes) {
        jdbc.update("INSERT INTO ficha_ajustes (ficha_id, alvo, alvo_config_id, valor, nome, categoria, "
                + "ciclo_renascimentos, ciclo_ascensoes, created_at, updated_at) VALUES (?, 'BONUS', ?, ?, 'Feito', "
                + "'GLORIA', ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", kael, bonus(), valor, renascimentos, ascensoes);
    }

    private void ganhos(int dado, int vantagem, int outros) {
        regrasJogoService.salvarEscada(jogo.getId(),
                new EscadaRequest(null, null, null, null, null, null, null, dado, vantagem, outros, 0));
    }

    /** Nível 20, bases 2/1/0 e níveis 38/20/2, sem aptidão nem vantagem gasta. */
    private Long personagem(String nome, boolean npc) {
        Long id = npc
                ? fichaService.criar(new CreateFichaRequest(jogo.getId(), nome, null, null, null, null, null, null, true)).getId()
                : fichaService.criar(new CreateFichaRequest(jogo.getId(), nome, jogador.getId(), null, null, null,
                null, null, false)).getId();
        jdbc.update("UPDATE fichas SET raca_id = ?, nivel = 20, status = 'ATIVA' WHERE id = ?", raca.getId(), id);
        pontos(id, "VIG", 2, 38);
        pontos(id, "SAB", 1, 20);
        pontos(id, "INT", 0, 2);
        fichaService.recalcularFicha(id);
        return id;
    }

    private void pontos(Long ficha, String sigla, int base, int nivel) {
        jdbc.update("UPDATE ficha_atributos SET base = ?, nivel = ? WHERE ficha_id = ? AND atributo_config_id = ?",
                base, nivel, ficha, atributo(sigla));
    }

    /** Tudo o que desfazer precisa devolver igual. */
    private List<Object> estado() {
        var r = resumoService.getResumo(kael);
        return List.of(r.nivel(), r.xp(), r.atributosTotais(), r.bonusTotais(), r.vidaTotal(), r.essenciaTotal(),
                r.ameacaTotal(), r.pontosAtributoDisponiveis(), r.pontosAptidaoDisponiveis(),
                r.pontosVantagemDisponiveis(), r.renascimento(), jdbc.queryForList(
                        "SELECT atributo_config_id, base, nivel, outros FROM ficha_atributos WHERE ficha_id = ? ORDER BY id", kael),
                jdbc.queryForList("SELECT pontos_atributo_guardados, pontos_aptidao_guardados, "
                        + "pontos_vantagem_guardados FROM fichas WHERE id = ?", kael));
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
