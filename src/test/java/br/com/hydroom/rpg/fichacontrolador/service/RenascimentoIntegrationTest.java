package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest.BaseMantida;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest.GanhoBase;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest.PontoOutros;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoPreviaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// A prévia desfaz a transação de verdade: por isso o teste não abre uma, e tem um banco só dele
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:renascer;DB_CLOSE_DELAY=-1;"
        + "MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("BE-111: renascer, ascender e desfazer")
class RenascimentoIntegrationTest {

    @Autowired private RenascimentoService service;
    @Autowired private FichaService fichaService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaXpService xpService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private RacaBonusAtributoRepository racaBonusRepository;
    @Autowired private RacaVantagemPreDefinidaRepository racaVantagemRepository;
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
        ganhos(0, 0, 0);
        kael = personagem("Kael", false);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Kael no 35 renasce: 104 → 31 de vida, 67 → 4 de essência, 38 → 9 de ameaça e 3, 78 e 9 pontos")
    void kaelRenasce() {
        var previa = service.renascer(kael, pedido(1, true));
        assertThat(jdbc.queryForObject("SELECT nivel FROM fichas WHERE id = ?", Integer.class, kael)).isEqualTo(35);
        assertThat(service.listar(kael)).isEmpty();
        assertThat(xpService.historico(kael).lancamentos()).isEmpty();

        var ato = service.renascer(kael, pedido(1, false));

        assertThat(previa.atoId()).isNull();
        assertThat(ato.atoId()).isNotNull();
        for (var r : List.of(previa, ato)) {
            assertThat(r.antes()).isEqualTo(new RenascimentoPreviaResponse.Retrato(35, 640_000, 104, 67, 38, 0, 75, 17));
            assertThat(r.depois()).isEqualTo(new RenascimentoPreviaResponse.Retrato(1, 0, 31, 4, 9, 3, 78, 23));
            assertThat(r.encheu()).isTrue();
            assertThat(r.limite()).isEqualTo(5);
            assertThat(r.dado().faces()).isEqualTo(4);
            assertThat(r.prospeccoes()).isEqualTo(4);
            assertThat(r.avisos()).isEmpty();
            assertThat(r.atributos()).filteredOn(a -> a.nome().equals("Vigor")).singleElement().satisfies(a -> {
                assertThat(List.of(a.baseAntes(), a.nivelAntes(), a.totalAntes())).containsExactly(2, 40, 44);
                assertThat(List.of(a.baseDepois(), a.nivelDepois(), a.totalDepois())).containsExactly(2, 0, 4);
            });
        }
        assertThat(jdbc.queryForObject("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", Integer.class, kael))
                .isEqualTo(31);
        var linha = xpService.historico(kael).lancamentos().getFirst();
        assertThat(linha.tipo()).isEqualTo(TipoLancamentoXp.RENASCIMENTO);
        assertThat(linha.xp()).isEqualTo(-640_000);
        assertThat(linha.id()).isEqualTo(service.listar(kael).getFirst().lancamentoXpId());
        assertThat(resumoService.getResumo(kael).renascimento().renascimentos()).isEqualTo(1);
    }

    @Test
    @DisplayName("Ganhos de fábrica: d6 na base sem gastar ponto, 20 de vantagem e 20 para Outros; desfazer devolve tudo")
    void ganhos() {
        ganhos(6, 20, 20);
        Long bba = jdbc.queryForObject("SELECT id FROM bonus_config WHERE jogo_id = ? ORDER BY id LIMIT 1", Long.class, jogo.getId());
        int bonusAntes = outrosDoBonus(bba);
        var antes = estado();

        var vazio = service.renascer(kael, pedido(1, true));
        assertThat(vazio.avisos()).anyMatch(a -> a.startsWith("Falta anotar o d6 de "))
                .contains("Faltam distribuir 20 de 20 pontos para Outros.");

        var ato = service.renascer(kael, new RenascerRequest(TipoRenascimento.RENASCIMENTO, 1, "Fim do arco", null, null,
                List.of(new GanhoBase(atributo("VIG"), 6), new GanhoBase(atributo("SAB"), 0)),
                List.of(new PontoOutros(atributo("VIG"), null, 5), new PontoOutros(null, bba, 7)), null));

        assertThat(List.of(ato.dadoBase(), ato.pontosVantagemGanhos(), ato.pontosOutros(), ato.pontosOutrosUsados()))
                .containsExactly(6, 20, 20, 12);
        assertThat(ato.depois().pontosAtributo()).isEqualTo(3);
        assertThat(ato.depois().pontosVantagem()).isEqualTo(43);
        assertThat(ato.avisos()).contains("Faltam distribuir 8 de 20 pontos para Outros.");
        assertThat(ato.atributos()).filteredOn(a -> a.nome().equals("Vigor")).singleElement()
                .satisfies(a -> assertThat(List.of(a.baseDepois(), a.totalDepois())).containsExactly(8, 15));
        assertThat(outrosDoBonus(bba)).isEqualTo(bonusAntes + 7);
        fichaService.recalcularFicha(kael);
        assertThat(resumoService.getResumo(kael).atributosTotais().get("VIG")).isEqualTo(15);
        var origens = resumoService.getResumoComOrigens(kael).origens().atributos().stream()
                .filter(o -> o.total() == 15).findFirst().orElseThrow();
        assertThat(origens.origens().stream().mapToInt(o -> o.valor()).sum()).isEqualTo(15);

        // Ficha copiada leva os números, e não o ato
        Long copia = fichaService.duplicar(kael, "Cópia", true).getId();
        assertThat(resumoService.getResumo(copia).atributosTotais().get("VIG")).isEqualTo(15);
        assertThat(resumoService.getResumo(copia).pontosVantagemDisponiveis())
                .isEqualTo(resumoService.getResumo(kael).pontosVantagemDisponiveis());
        assertThat(service.listar(copia)).isEmpty();
        assertThatThrownBy(() -> service.desfazer(copia, ato.atoId(), false)).hasMessageContaining("não encontrado");

        var desfeito = service.desfazer(kael, ato.atoId(), false);
        assertThat(desfeito.depois().nivel()).isEqualTo(35);
        assertThat(estado()).isEqualTo(antes);
        assertThat(outrosDoBonus(bba)).isEqualTo(bonusAntes);
        assertThat(service.listar(kael)).singleElement().satisfies(a -> {
            assertThat(a.desfeitoEm()).isNotNull();
            assertThat(a.podeDesfazer()).isFalse();
            assertThat(a.motivo()).isEqualTo("Fim do arco");
        });
        assertThat(xpService.historico(kael).lancamentos().getFirst().motivo()).isEqualTo("Renascimento desfeito");
    }

    @Test
    @DisplayName("Valores fora do combinado são recusados")
    void valoresRecusados() {
        ganhos(6, 20, 20);
        Long vig = atributo("VIG");
        recusa(ganho(new GanhoBase(vig, 7)), "O ganho de Vigor vai de 0 a 6.");
        recusa(ganho(new GanhoBase(vig, 1), new GanhoBase(vig, 1)), "Vigor veio mais de uma vez.");
        recusa(outros(new PontoOutros(vig, null, 21)), "São 20 pontos para Outros, e foram usados 21.");
        recusa(outros(new PontoOutros(vig, 1L, 1)), "Em Outros, escolha um atributo ou um bônus.");
        recusa(outros(new PontoOutros(null, null, 1)), "Em Outros, escolha um atributo ou um bônus.");
        recusa(outros(new PontoOutros(null, -1L, 1)), "Este bônus não existe nesta ficha.");
        recusa(base(vig, 43), "A base de Vigor vai até 42.");
        recusa(base(-1L, 0), "Este atributo não existe nesta ficha.");
        ganhos(0, 0, 0);
        recusa(ganho(new GanhoBase(vig, 1)), "Aqui não se ganha base.");
        recusa(outros(new PontoOutros(vig, null, 1)), "Aqui não se ganha ponto em Outros.");
        assertThat(service.renascer(kael, base(vig, 0)).depois().vidaTotal()).isEqualTo(29);
    }

    @Test
    @DisplayName("Segundo ciclo: a base não cresce, aptidão e vantagem somam, e o teto acumula")
    void segundoCiclo() {
        assertThat(resumoService.getResumo(kael).limitadorAtributo()).isEqualTo(120);
        var primeiro = service.renascer(kael, pedido(1, false));
        assertThat(resumoService.getResumo(kael).limitadorAtributo()).isEqualTo(130);
        fichaService.concederXp(kael, new ConcederXpRequest(1_000L, null));
        assertThat(nivel()).isEqualTo(1);
        fichaService.concederXp(kael, new ConcederXpRequest(2_000L, null));
        assertThat(nivel()).isEqualTo(2);
        fichaService.concederXp(kael, new ConcederXpRequest(627_000L, null));
        assertThat(resumoService.getResumo(kael).limitadorAtributo()).isEqualTo(240);
        fichaService.atualizarAtributos(kael, List.of(new AtualizarAtributoRequest(atributo("SAB"), 5, 101, null)));

        var segundo = service.renascer(kael, pedido(2, false));

        assertThat(segundo.avisos()).containsExactly("A base tem 4 pontos a mais que no último renascimento.");
        assertThat(segundo.dado().faces()).isEqualTo(6);
        // 105 + 105 + 3 de aptidão, menos 30; 67 + 67 + 6 de vantagem, menos 50
        assertThat(segundo.depois().pontosAptidao()).isEqualTo(183);
        assertThat(segundo.depois().pontosVantagem()).isEqualTo(90);
        assertThat(segundo.depois().pontosAtributo()).isEqualTo(3);

        assertThatThrownBy(() -> service.desfazer(kael, primeiro.atoId(), false))
                .isInstanceOf(ConflictException.class).hasMessage("Só dá para desfazer o último.");
        service.desfazer(kael, segundo.atoId(), false);
        assertThat(resumoService.getResumo(kael).renascimento().renascimentos()).isEqualTo(1);
        assertThat(service.listar(kael).get(1).podeDesfazer()).isTrue();
    }

    @Test
    @DisplayName("Desvantagem que devolve pontos não conta em dobro, e vantagem da raça não se repete")
    void devolvidosEVantagemDaRaca() {
        VantagemConfig doNivel = vantagemConfigRepository.save(VantagemConfig.builder().jogo(jogo).nome("Da raça")
                .formulaCusto("1").nivelMaximo(1).tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(91).build());
        racaVantagemRepository.save(RacaVantagemPreDefinida.builder().raca(raca).nivel(2).vantagemConfig(doNivel).build());
        jdbc.update("UPDATE ficha_vantagens SET pontos_devolvidos = 4 WHERE ficha_id = ?", kael);
        assertThat(resumoService.getResumo(kael).pontosVantagemDisponiveis()).isEqualTo(21);

        assertThat(service.renascer(kael, pedido(1, false)).depois().pontosVantagem()).isEqualTo(27);

        fichaService.concederXp(kael, new ConcederXpRequest(3_000L, null));
        var ato = service.listar(kael).getFirst();
        service.desfazer(kael, ato.id(), false);
        service.renascer(kael, pedido(1, false));
        fichaService.concederXp(kael, new ConcederXpRequest(3_000L, null));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ficha_vantagens WHERE ficha_id = ? "
                + "AND vantagem_config_id = ?", Integer.class, kael, doNivel.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Desfazer com XP do ciclo novo soma o XP e avisa o saldo negativo; simular não grava")
    void desfazerDepoisDeJogar() {
        var ato = service.renascer(kael, pedido(1, false));
        fichaService.concederXp(kael, new ConcederXpRequest(3_000L, null));
        jdbc.update("UPDATE ficha_vantagens SET custo_pago = 72 WHERE ficha_id = ?", kael);

        var previa = service.desfazer(kael, ato.atoId(), true);
        assertThat(nivel()).isEqualTo(2);
        assertThat(previa.depois().xp()).isEqualTo(643_000);
        assertThat(previa.depois().nivel()).isEqualTo(35);
        assertThat(previa.avisos()).contains("Sobram 5 pontos de vantagem gastos a mais.");

        service.desfazer(kael, ato.atoId(), false);
        assertThat(resumoService.getResumo(kael).xp()).isEqualTo(643_000);
        assertThatThrownBy(() -> service.desfazer(kael, ato.atoId(), false)).isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Quem não pode: nível, situação, pedido repetido, fim da escada e parte desligada")
    void recusas() {
        jdbc.update("UPDATE fichas SET nivel = 30 WHERE id = ?", kael);
        recusa(pedido(1, false), "Neste jogo se renasce a partir do nível 31.");
        var renascimento = resumoService.getResumo(kael).renascimento();
        assertThat(renascimento.proximo()).isEqualTo(TipoRenascimento.RENASCIMENTO);
        assertThat(renascimento.abreNoNivel()).isEqualTo(31);
        assertThat(renascimento.pode()).isFalse();
        jdbc.update("UPDATE niveis_config SET permitir_renascimento = FALSE WHERE jogo_id = ?", jogo.getId());
        recusa(pedido(1, false), "Nenhum nível deste jogo permite renascer.");
        assertThat(resumoService.getResumo(kael).renascimento().abreNoNivel()).isNull();
        jdbc.update("UPDATE niveis_config SET permitir_renascimento = TRUE WHERE jogo_id = ?", jogo.getId());
        assertThat(resumoService.getResumo(kael).renascimento().pode()).isTrue();

        for (String status : List.of("RASCUNHO", "MORTA", "ABANDONADA")) {
            jdbc.update("UPDATE fichas SET status = ? WHERE id = ?", status, kael);
            recusa(pedido(1, false), "Só um personagem em jogo pode renascer.");
        }
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", kael);

        assertThatThrownBy(() -> service.renascer(kael, pedido(2, false))).isInstanceOf(ConflictException.class);
        service.renascer(kael, pedido(1, false));
        assertThatThrownBy(() -> service.renascer(kael, pedido(1, false))).isInstanceOf(ConflictException.class)
                .hasMessage("A ficha mudou. Confira de novo antes de confirmar.");

        regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(
                List.of(new EscadaRequest.Etapa(null, null)), List.of(), null));
        recusa(pedido(2, false), "Kael já fez todos os renascimentos e ascensões deste jogo.");
        assertThat(resumoService.getResumo(kael).renascimento().proximo()).isNull();

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        assertThatThrownBy(() -> service.renascer(kael, pedido(2, false)))
                .hasMessage(ParteDoJogo.RENASCIMENTO.getRecusa());
    }

    @Test
    @DisplayName("Anotado como 5º segue para a ascensão, sem os ganhos do renascimento; anotar depois do ato é 409")
    void ascender() {
        ganhos(6, 20, 20);
        service.anotar(kael, new AnotarRenascimentosRequest(5, 0, null));
        assertThat(resumoService.getResumo(kael).renascimento().proximo()).isEqualTo(TipoRenascimento.ASCENSAO);

        var primeira = service.renascer(kael, ascensao(1, null, false));
        assertThat(List.of(primeira.dadoBase(), primeira.pontosVantagemGanhos(), primeira.pontosOutros(),
                primeira.prospeccoes())).containsExactly(0, 0, 0, 0);
        assertThat(primeira.depois().pontosVantagem()).isEqualTo(23);
        assertThatThrownBy(() -> service.anotar(kael, new AnotarRenascimentosRequest(5, 2, null)))
                .isInstanceOf(ConflictException.class);

        jdbc.update("UPDATE fichas SET nivel = 35 WHERE id = ?", kael);
        assertThat(service.renascer(kael, ascensao(2, null, true)).avisos())
                .contains("A 1ª ascensão tem 0 de 10 de Glória.");
        assertThatThrownBy(() -> service.renascer(kael, ascensao(2, null, false)))
                .isInstanceOf(BusinessException.class).hasMessage("A 1ª ascensão tem 0 de 10 de Glória.");
        assertThat(service.renascer(kael, ascensao(2, true, false)).numero()).isEqualTo(2);
        assertThat(resumoService.getResumo(kael).renascimento().ascensoes()).isEqualTo(2);
    }

    @Test
    @DisplayName("XP de antes do renascimento não se corrige até ele ser desfeito")
    void corrigirXpAntigo() {
        fichaService.concederXp(kael, new ConcederXpRequest(100L, null));
        Long antigo = xpService.historico(kael).lancamentos().getFirst().id();
        var ato = service.renascer(kael, pedido(1, false));
        Long doAto = service.listar(kael).getFirst().lancamentoXpId();
        for (Long id : List.of(antigo, doAto)) {
            assertThatThrownBy(() -> xpService.corrigir(kael, new CorrigirXpRequest(-1L, "Erro", id, null)))
                    .hasMessage("Este XP é de antes do renascimento.");
        }
        fichaService.concederXp(kael, new ConcederXpRequest(100L, null));
        Long novo = xpService.historico(kael).lancamentos().getFirst().id();
        xpService.corrigir(kael, new CorrigirXpRequest(-1L, "Erro", novo, null));

        service.desfazer(kael, ato.atoId(), false);
        xpService.corrigir(kael, new CorrigirXpRequest(-100L, "Erro", antigo, null));
        assertThatThrownBy(() -> xpService.corrigir(kael, new CorrigirXpRequest(1L, "Erro", doAto, null)))
                .hasMessage("Este XP é de antes do renascimento.");
    }

    @Test
    @DisplayName("Ferido com a regra ligada sai cheio; desligada, só respeita o máximo novo")
    void vidaAtual() {
        jdbc.update("UPDATE ficha_vida SET vida_atual = 10 WHERE ficha_id = ?", kael);
        jdbc.update("INSERT INTO regras_jogo (jogo_id, subir_nivel_recupera, created_at, updated_at) "
                + "SELECT ?, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP WHERE NOT EXISTS "
                + "(SELECT 1 FROM regras_jogo WHERE jogo_id = ?)", jogo.getId(), jogo.getId());
        jdbc.update("UPDATE regras_jogo SET subir_nivel_recupera = FALSE WHERE jogo_id = ?", jogo.getId());
        assertThat(service.renascer(kael, pedido(1, true)).encheu()).isFalse();
        var ato = service.renascer(kael, pedido(1, false));
        assertThat(resumoService.getResumo(kael).vidaAtual()).isEqualTo(10);
        service.desfazer(kael, ato.atoId(), false);

        jdbc.update("UPDATE regras_jogo SET subir_nivel_recupera = TRUE WHERE jogo_id = ?", jogo.getId());
        var cheio = service.renascer(kael, pedido(1, false));
        assertThat(resumoService.getResumo(kael).vidaAtual()).isEqualTo(31);
        // Pontos do nível 1 distribuídos agora entram no atual
        fichaService.atualizarAtributos(kael, List.of(new AtualizarAtributoRequest(atributo("VIG"), 2, 3, null)));
        assertThat(resumoService.getResumo(kael).vidaAtual()).isEqualTo(34);
        service.desfazer(kael, cheio.atoId(), false);
        assertThat(resumoService.getResumo(kael).vidaAtual()).isEqualTo(34);
        assertThat(resumoService.getResumo(kael).vidaTotal()).isEqualTo(104);
    }

    @Test
    @DisplayName("Desfazer logo em seguida devolve a vida e a essência atuais; se uma mudou, ficam as de agora, com aviso")
    void desfazerDevolveAtuais() {
        String mudou = "A vida ou a essência mudou depois do renascimento: as atuais não voltam ao que eram.";
        jdbc.update("UPDATE ficha_vida SET vida_atual = 80 WHERE ficha_id = ?", kael);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 60 WHERE ficha_id = ?", kael);
        Long ato = service.renascer(kael, pedido(1, false)).atoId();
        assertThat(atuais()).containsExactly(31, 4);

        assertThat(service.desfazer(kael, ato, true).avisos()).doesNotContain(mudou);
        assertThat(atuais()).containsExactly(31, 4);
        service.desfazer(kael, ato, false);
        assertThat(atuais()).containsExactly(80, 60);

        ato = service.renascer(kael, pedido(1, false)).atoId();
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 3 WHERE ficha_id = ?", kael);
        assertThat(service.desfazer(kael, ato, true).avisos()).contains(mudou);
        service.desfazer(kael, ato, false);
        assertThat(atuais()).containsExactly(31, 3);
    }

    @Test
    @DisplayName("Editar a ficha com outro XP depois do ato é 409; o XP igual passa, e desfeito volta a poder")
    void editarXpDepoisDoAto() {
        service.anotar(kael, new AnotarRenascimentosRequest(5, 0, null));
        Long ato = service.renascer(kael, ascensao(1, null, false)).atoId();
        assertThatThrownBy(() -> fichaService.atualizar(kael, comXp(640_000L))).isInstanceOf(ConflictException.class)
                .hasMessage("Este personagem já renasceu aqui. Para mudar o XP, use Conceder XP.");
        assertThat(nivel()).isEqualTo(1);
        fichaService.atualizar(kael, comXp(0L));
        service.desfazer(kael, ato, false);
        fichaService.atualizar(kael, comXp(640_001L));
        assertThat(resumoService.getResumo(kael).xp()).isEqualTo(640_001);
    }

    private static UpdateFichaRequest comXp(long xp) {
        return new UpdateFichaRequest(null, null, null, null, null, null, xp, null, null);
    }

    private List<Integer> atuais() {
        var r = resumoService.getResumo(kael);
        return List.of(r.vidaAtual(), r.essenciaAtual());
    }

    @Test
    @DisplayName("Companheiro acompanha na ida e na volta e não renasce; NPC sem limite renasce sem pontos")
    void companheiroENpc() {
        Long aguia = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Águia", jogador.getId(), null, null, null, null, null, false)).getId();
        jdbc.update("UPDATE fichas SET dono_ficha_id = ?, status = 'ATIVA', nivel = 35, xp = 640000 WHERE id = ?", kael, aguia);
        jdbc.update("UPDATE fichas SET sem_limite_de_pontos = TRUE WHERE id = ?", aguia);
        recusa(aguia, pedido(1, false), "Um companheiro acompanha o dono e não renasce.");

        assertThat(service.renascer(kael, pedido(1, true)).companheiros()).containsExactly("Águia");
        assertThat(nivelDe(aguia)).isEqualTo(35);
        var ato = service.renascer(kael, pedido(1, false));
        assertThat(nivelDe(aguia)).isEqualTo(1);
        service.desfazer(kael, ato.atoId(), false);
        assertThat(nivelDe(aguia)).isEqualTo(35);
        assertThat(resumoService.getResumo(aguia).limitadorAtributo()).isNull();

        Long vilao = personagem("Vilão", true);
        jdbc.update("UPDATE fichas SET sem_limite_de_pontos = TRUE WHERE id = ?", vilao);
        var doNpc = service.renascer(vilao, pedido(1, false));
        assertThat(doNpc.depois()).isEqualTo(new RenascimentoPreviaResponse.Retrato(1, 0, 31, 4, 9, 0, 0, 0));
        como(jogador);
        assertThatThrownBy(() -> service.listar(vilao)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Só o Mestre aprovado deste jogo escreve; o dono lê")
    void acesso() {
        Long ato = service.renascer(kael, pedido(1, false)).atoId();
        como(jogador);
        assertThat(service.listar(kael)).hasSize(1);
        recusadoAQuemEsta(ato);
        Usuario outroMestre = usuario("MESTRE");
        como(outroMestre);
        jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        recusadoAQuemEsta(ato);
        assertThatThrownBy(() -> service.listar(kael)).isInstanceOf(ForbiddenException.class);
        jdbc.update("UPDATE jogo_participantes SET status = 'BANIDO' WHERE jogo_id = ? AND usuario_id = ?",
                jogo.getId(), mestre.getId());
        como(mestre);
        recusadoAQuemEsta(ato);
    }

    @Test
    @DisplayName("Os três ganhos gravam zero, exportam, importam, duplicam e voltam ao padrão")
    void regrasDoGanho() {
        regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(null, null, true));
        // Só o 0 de XP a mais, que difere do jogo novo
        assertThat(regrasJogoService.exportarEscada(jogo.getId())).isEqualTo(new ConfigExportResponse.RenascimentoExport(
                null, null, null, null, null, null, null, null, null, 0));
        var padrao = regrasJogoService.escada(jogo.getId());
        assertThat(List.of(padrao.renascerDadoBase(), padrao.renascerPontosVantagem(), padrao.renascerPontosOutros()))
                .containsExactly(6, 20, 20);
        ganhos(0, 7, 0);
        assertThat(regrasJogoService.escada(jogo.getId()).padrao()).isFalse();
        Long copia = jogoService.criarJogo(CriarJogoRequest.builder().nome("Cópia " + UUID.randomUUID()).build()).getId();
        regrasJogoService.importarEscada(copia, regrasJogoService.exportarEscada(jogo.getId()));
        var escada = regrasJogoService.escada(copia);
        assertThat(List.of(escada.renascerDadoBase(), escada.renascerPontosVantagem(), escada.renascerPontosOutros()))
                .containsExactly(0, 7, 0);
        assertThatThrownBy(() -> ganhos(101, 0, 0)).isInstanceOf(BusinessException.class);
    }

    // ==================== APOIO ====================

    private void recusadoAQuemEsta(Long ato) {
        assertThatThrownBy(() -> service.renascer(kael, pedido(2, true))).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.desfazer(kael, ato, true)).isInstanceOf(ForbiddenException.class);
    }

    private void recusa(RenascerRequest pedido, String mensagem) {
        recusa(kael, pedido, mensagem);
    }

    private void recusa(Long ficha, RenascerRequest pedido, String mensagem) {
        assertThatThrownBy(() -> service.renascer(ficha, pedido)).isInstanceOf(ValidationException.class)
                .hasMessage(mensagem);
    }

    private static RenascerRequest pedido(int numero, boolean simular) {
        return new RenascerRequest(TipoRenascimento.RENASCIMENTO, numero, null, null, simular, null, null, null);
    }

    private static RenascerRequest ascensao(int numero, Boolean passar, boolean simular) {
        return new RenascerRequest(TipoRenascimento.ASCENSAO, numero, null, null, simular, null, null, passar);
    }

    private static RenascerRequest ganho(GanhoBase... ganhos) {
        return new RenascerRequest(TipoRenascimento.RENASCIMENTO, 1, null, null, true, List.of(ganhos), null, null);
    }

    private static RenascerRequest outros(PontoOutros... pontos) {
        return new RenascerRequest(TipoRenascimento.RENASCIMENTO, 1, null, null, true, null, List.of(pontos), null);
    }

    private static RenascerRequest base(Long atributo, int base) {
        return new RenascerRequest(TipoRenascimento.RENASCIMENTO, 1, null,
                List.of(new BaseMantida(atributo, base)), true, null, null, null);
    }

    private void ganhos(int dado, int vantagem, int outros) {
        regrasJogoService.salvarEscada(jogo.getId(),
                new EscadaRequest(null, null, null, null, null, null, null, dado, vantagem, outros, 0));
    }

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

    private int outrosDoBonus(Long bonus) {
        return jdbc.queryForObject("SELECT outros FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?",
                Integer.class, kael, bonus);
    }

    private int nivel() {
        return nivelDe(kael);
    }

    private int nivelDe(Long ficha) {
        return jdbc.queryForObject("SELECT nivel FROM fichas WHERE id = ?", Integer.class, ficha);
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
