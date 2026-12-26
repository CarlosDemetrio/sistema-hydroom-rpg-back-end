package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import jakarta.persistence.EntityManager;
import org.hibernate.engine.spi.SessionImplementor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;

/** Banco próprio: os testes gravam de verdade, para provar o tudo ou nada. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:recalculo;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Recálculo de todas as fichas do jogo")
class RecalculoEmMassaIntegrationTest {

    @Autowired private RecalculoFichasService recalculo;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private FichaAjusteService ajusteService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemEfeitoRepository vantagemEfeitoRepository;
    @Autowired private ItemConfigRepository itemConfigRepository;
    @Autowired private RacaBonusAtributoRepository racaBonusRepository;
    @Autowired private ClasseBonusRepository classeBonusRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PlatformTransactionManager transactionManager;

    @MockitoSpyBean private EfeitosTemporariosService efeitosTemporarios;

    private TransactionTemplate tx;
    private Long jogoId;
    private Long racaId;
    private List<Long> fichas;

    @BeforeEach
    void montar() {
        tx = new TransactionTemplate(transactionManager);
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogoId = jogoService.criarJogo(CriarJogoRequest.builder().nome("Massa " + id).build()).getId();
        tx.executeWithoutResult(t -> povoar(mestre));
    }

    private void povoar(Usuario mestre) {
        Jogo jogo = jogoRepository.findById(jogoId).orElseThrow();
        AtributoConfig atributo = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).getFirst();
        BonusConfig bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId).getFirst();
        Raca raca = racaRepository.save(Raca.builder().jogo(jogo).nome("Anão de teste").build());
        racaId = raca.getId();
        racaBonusRepository.save(RacaBonusAtributo.builder().raca(raca).atributo(atributo).bonus(3).build());
        ClassePersonagem classe = classeRepository.save(
                ClassePersonagem.builder().jogo(jogo).nome("Guarda de teste").build());
        classeBonusRepository.save(ClasseBonus.builder()
                .classe(classe).bonus(bonus).valorPorNivel(new BigDecimal("2")).build());

        List<VantagemConfig> vantagens = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        VantagemConfig vantagem = vantagens.stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.VANTAGEM).findFirst().orElseThrow();
        VantagemConfig desvantagem = vantagens.stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.DESVANTAGEM).findFirst().orElseThrow();
        vantagemEfeitoRepository.save(VantagemEfeito.builder().vantagemConfig(vantagem)
                .tipoEfeito(TipoEfeito.BONUS_ATRIBUTO).atributoAlvo(atributo).valorFixo(new BigDecimal("4")).build());
        vantagemEfeitoRepository.save(VantagemEfeito.builder().vantagemConfig(desvantagem)
                .tipoEfeito(TipoEfeito.BONUS_DERIVADO).bonusAlvo(bonus).valorFixo(new BigDecimal("-1")).build());
        ItemConfig item = itemConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId).getFirst();

        fichas = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Ficha ficha = fichaService.criar(new CreateFichaRequest(jogoId, "F" + i, null, raca.getId(),
                    classe.getId(), null, null, null, i == 3));
            fichas.add(ficha.getId());
            for (VantagemConfig config : List.of(vantagem, desvantagem)) {
                fichaVantagemRepository.save(FichaVantagem.builder().ficha(ficha).vantagemConfig(config)
                        .nivelAtual(1).custoPago(0).origem(OrigemVantagem.JOGADOR).build());
            }
            itemService.adicionarItem(ficha.getId(),
                    new FichaItemAdicionarRequest(item.getId(), 1, null, true), mestre.getId());
            ajusteService.criar(ficha.getId(),
                    new FichaAjusteRequest(AlvoEfeito.ATRIBUTO, atributo.getId(), i + 1, "Treino", null));
        }
        entityManager.flush();
        jdbc.update("UPDATE ficha_atributos SET base = 12 WHERE ficha_id IN (SELECT id FROM fichas WHERE jogo_id = ?)",
                jogoId);
        // Peso muito acima do limite na primeira: entra a penalidade
        jdbc.update("UPDATE ficha_itens SET peso = 999 WHERE ficha_id = ?", fichas.getFirst());
        jdbc.update("UPDATE fichas SET xp = 100000 WHERE id = ?", fichas.get(1));
        entityManager.clear();
        fichas.forEach(fichaService::recalcularFicha);
        entityManager.flush();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 1 WHERE ficha_id = ?", fichas.get(2));
        jdbc.update("UPDATE ficha_vida_membros SET dano_recebido = 3 WHERE ficha_id = ?", fichas.get(2));
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 1 WHERE ficha_id = ?", fichas.get(2));
    }

    @Test
    @DisplayName("Os números são os mesmos de recalcular ficha por ficha, com tudo ligado e com partes desligadas")
    void mesmosNumeros() {
        compararComFichaPorFicha();
        regrasService.atualizar(jogoId, new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.APTIDOES, false, ParteDoJogo.PESO_CARGA, false), null));
        compararComFichaPorFicha();
    }

    private void compararComFichaPorFicha() {
        tx.executeWithoutResult(t -> {
            // O recálculo grava o devido do nível e a vida atual: as duas passadas partem dos mesmos valores
            List<Object[]> vida = jdbc.query("SELECT vida_atual, devido_nivel, ficha_id FROM ficha_vida",
                    (linha, n) -> new Object[]{linha.getObject(1), linha.getObject(2), linha.getObject(3)});
            desatualizar(vida);
            for (Long id : fichas) {
                fichaService.refazerNivelPeloXp(id);
                entityManager.flush();
                entityManager.clear();
            }
            Map<String, List<String>> umaAUma = retrato();

            desatualizar(vida);
            recalculo.recalcularRefazendoNivel(jogoId);
            entityManager.flush();

            assertThat(retrato()).isEqualTo(umaAUma);
            assertThat(umaAUma.get("ficha_vida")).hasSize(4).noneMatch(linha -> linha.contains("7777"));
            assertThat(umaAUma.get("ficha_vantagens")).isNotEmpty();
            t.setRollbackOnly();
        });
    }

    /** Estraga o que o recálculo tem de refazer: nível, vantagens dadas pelo sistema e totais. */
    private void desatualizar(List<Object[]> vida) {
        entityManager.flush();
        entityManager.clear();
        jdbc.update("UPDATE fichas SET nivel = 1 WHERE jogo_id = ?", jogoId);
        String doJogo = " ficha_id IN (SELECT id FROM fichas WHERE jogo_id = " + jogoId + ")";
        jdbc.update("DELETE FROM ficha_vantagens WHERE origem = 'SISTEMA' AND" + doJogo);
        jdbc.update("UPDATE ficha_atributos SET total = 7777 WHERE" + doJogo);
        jdbc.update("UPDATE ficha_bonus SET total = 7777 WHERE" + doJogo);
        jdbc.update("UPDATE ficha_vida SET vida_total = 7777 WHERE" + doJogo);
        jdbc.batchUpdate("UPDATE ficha_vida SET vida_atual = ?, devido_nivel = ? WHERE ficha_id = ?", vida);
    }

    /** Tudo o que está gravado das fichas deste jogo, sem identificador nem data. */
    private Map<String, List<String>> retrato() {
        Map<String, List<String>> tabelas = new TreeMap<>();
        for (String tabela : jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_name LIKE 'ficha%'", String.class)) {
            tabelas.put(tabela, jdbc.queryForList("SELECT * FROM " + tabela).stream()
                    .filter(linha -> {
                        Object dono = linha.get(tabela.equals("fichas") ? "id" : "ficha_id");
                        return dono == null || fichas.contains(((Number) dono).longValue());
                    })
                    .map(linha -> {
                        Map<String, Object> dados = new TreeMap<>(linha);
                        Stream.of("id", "created_at", "updated_at", "created_by", "updated_by")
                                .filter(coluna -> !tabela.equals("fichas") || !coluna.equals("id"))
                                .forEach(dados::remove);
                        return dados.toString();
                    })
                    .sorted()
                    .toList());
        }
        return tabelas;
    }

    @Test
    @DisplayName("O contexto não acumula as fichas, e o que o chamador já tinha continua nele")
    void contextoNaoCresce() {
        tx.executeWithoutResult(t -> {
            entityManager.clear();
            Raca doChamador = racaRepository.findById(racaId).orElseThrow();
            Ficha fichaDoChamador = entityManager.find(Ficha.class, fichas.getFirst());

            recalculo.recalcular(jogoId);

            List<Object> deFicha = Arrays.stream(((SessionImplementor) entityManager.getDelegate())
                            .getPersistenceContextInternal().reentrantSafeEntityEntries())
                    .<Object>map(Map.Entry::getKey)
                    .filter(e -> e.getClass().getSimpleName().startsWith("Ficha"))
                    .toList();
            // Só conta e identidade: o equals do Lombok percorre as relações
            assertThat(deFicha.size()).as("entidades de ficha no contexto").isEqualTo(1);
            assertThat(deFicha.getFirst() == fichaDoChamador).isTrue();
            assertThat(entityManager.contains(doChamador)).isTrue();
            assertThat(doChamador.getBonusAtributos()).hasSize(1);
        });
    }

    @Test
    @DisplayName("Falha na última ficha desfaz a regra e todas as fichas")
    void tudoOuNada() {
        jdbc.update("UPDATE ficha_vida SET vida_total = 7777");
        doThrow(new IllegalStateException("falhou")).when(efeitosTemporarios).daFicha(fichas.getLast());

        assertThatThrownBy(() -> regrasService.atualizar(jogoId,
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.ESSENCIA, false), null)))
                .hasMessage("falhou");

        assertThat(jdbc.queryForList("SELECT vida_total FROM ficha_vida WHERE ficha_id IN "
                + "(SELECT id FROM fichas WHERE jogo_id = ?)", Integer.class, jogoId))
                .hasSize(4).containsOnly(7777);
        assertThat(regrasService.buscar(jogoId).partes()).containsEntry(ParteDoJogo.ESSENCIA, true);
    }
}
