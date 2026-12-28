package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.BalanceamentoRunner;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;

/** Com commit de verdade, um jogo por transação: banco próprio porque nada é desfeito. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:balanco;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Entrega do balanceamento aos jogos que já existiam")
class BalanceamentoIntegrationTest {

    private static final String VANTAGEM_ANTIGA = "+1 em Bloqueio e 1 dado de redução de dano (RD) natural "
            + "por nível. O dado começa em D3 e sobe um tipo a cada nível";

    @Autowired private BalanceamentoRunner subida;
    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private RecalculoFichasService recalculo;

    private Usuario mestre;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        entrar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Jogo antigo recebe os cinco grupos e as fichas saem recalculadas")
    void entregaAosAntigos() {
        Long jogo = novoJogo();
        Long ficha = ficha(jogo);
        String novo = valores(jogo);
        voltarAosAntigos(jogo);
        jdbc.update("update ficha_vida set vida_total = 0, teto = 0, inicial = null, vida_atual = 0 "
                + "where ficha_id = ?", ficha);

        subir();

        assertThat(valores(jogo)).isEqualTo(novo);
        assertThat(marcado(jogo)).isTrue();
        assertThat(vida(ficha).get(1)).isGreaterThanOrEqualTo(15);
    }

    @Test
    @DisplayName("O que o Mestre editou fica; o resto muda")
    void editadoFica() {
        Long jogo = novoJogo();
        voltarAosAntigos(jogo);
        jdbc.update("update bonus_config set formula_base = 'VIG / 2' where jogo_id = ? and sigla = 'BLO'", jogo);
        jdbc.update("update pontos_vantagem_config set pontos_ganhos = 5 where jogo_id = ? and nivel = 25", jogo);
        jdbc.update("update habilidade_config set descricao = 'Texto do Mestre' where jogo_id = ? and nome = ?",
                jogo, "Troféu");
        bonusDaClasse(jogo, "B.B.M", 3);

        subir();

        assertThat(formula(jogo, "BLO")).isEqualTo("VIG / 2");
        assertThat(formula(jogo, "REF")).isEqualTo("AGI / 3 + nivel * 1.5");
        assertThat(pontos(jogo, 25)).isEqualTo(5);
        assertThat(pontos(jogo, 35)).isEqualTo(10);
        assertThat(habilidade(jogo, "Troféu")).containsExactly("+5d10 de dano", "Texto do Mestre");
        assertThat(habilidade(jogo, "Lufernion").get(0)).isEqualTo("+12d10 de dano");
        assertThat(habilidade(jogo, "Ataque Letal").get(1)).contains("arma + 9d10", "1d10 por ponto de Medida");
        assertThat(valorDoBonus(jogo, "B.B.M")).isEqualTo(3);
        assertThat(valorDoBonus(jogo, "Raciocínio")).isEqualTo(2);
        assertThat(treinamento(jogo)).isEqualTo(2);
    }

    @Test
    @DisplayName("Segunda subida não muda nada, nem o que voltou ao valor antigo, e a versão não soma")
    void segundaSubida() {
        Long jogo = novoJogo();
        voltarAosAntigos(jogo);
        subir();
        jdbc.update("update bonus_config set formula_base = 'VIG / 3' where jogo_id = ? and sigla = 'BLO'", jogo);
        jdbc.update("update pontos_vantagem_config set pontos_ganhos = 3 where jogo_id = ? and nivel = 25", jogo);
        String antes = valores(jogo);
        long versao = versao(jogo);

        subir();

        assertThat(valores(jogo)).isEqualTo(antes);
        assertThat(versao(jogo)).isEqualTo(versao);
    }

    @Test
    @DisplayName("Cheia continua cheia, 0 de 0 vira cheia, ferida fica com o número e morta não é tocada")
    void vidaCheia() {
        Long jogo = novoJogo();
        Long cheia = ficha(jogo);
        Long zerada = ficha(jogo);
        Long ferida = ficha(jogo);
        Long morta = ficha(jogo);
        voltarAosAntigos(jogo);
        jdbc.update("update ficha_vida set vida_total = 4, teto = 4, inicial = null, vida_atual = 4 "
                + "where ficha_id in (?, ?, ?)", cheia, ferida, morta);
        jdbc.update("update ficha_vida set vida_atual = 1 where ficha_id = ?", ferida);
        jdbc.update("update ficha_vida set vida_total = 0, teto = 0, inicial = null, vida_atual = 0 "
                + "where ficha_id = ?", zerada);
        jdbc.update("update fichas set status = 'MORTA' where id = ?", morta);

        subir();

        assertThat(vida(cheia).get(1)).isGreaterThan(4);
        assertThat(vida(cheia).get(0)).isEqualTo(vida(cheia).get(1));
        assertThat(vida(zerada).get(1)).isPositive();
        assertThat(vida(zerada).get(0)).isEqualTo(vida(zerada).get(1));
        assertThat(vida(ferida).get(0)).isEqualTo(1);
        assertThat(vida(ferida).get(1)).isGreaterThan(4);
        assertThat(vida(morta)).containsExactly(4, 4);
    }

    @Test
    @DisplayName("Jogo novo nasce marcado e com os valores novos")
    void jogoNovo() {
        Long jogo = novoJogo();

        assertThat(marcado(jogo)).isTrue();
        assertThat(formula(jogo, "BLO")).isEqualTo("VIG / 3 + nivel * 1.5");
        assertThat(formula(jogo, "REF")).isEqualTo("AGI / 3 + nivel * 1.5");
        assertThat(pontos(jogo, 25)).isEqualTo(10);
        assertThat(pontos(jogo, 35)).isEqualTo(10);
        assertThat(treinamento(jogo)).isEqualTo(2);
        assertThat(valorDoBonus(jogo, "B.B.M")).isEqualTo(2);
        assertThat(valorDoBonus(jogo, "Raciocínio")).isEqualTo(1);
        for (String golpe : List.of("Troféu", "Nenhum Dono", "Última Gota", "Obra de uma Vida", "Lufernion",
                "O Caminho de Alteruz", "Flecha da Última Fronteira", "A Folha que Decide")) {
            assertThat(habilidade(jogo, golpe).get(0)).as(golpe).isEqualTo("+12d10 de dano");
        }
        assertThat(habilidade(jogo, "Ataque Letal").get(0)).isEqualTo("+12d10 de dano com 3 de Medida");
    }

    @Test
    @DisplayName("A falha num jogo desfaz só o dele e não impede o seguinte")
    void falhaNumJogo() {
        Long ruim = novoJogo();
        Long bom = novoJogo();
        voltarAosAntigos(ruim);
        voltarAosAntigos(bom);
        String antes = valores(ruim);
        doThrow(new IllegalStateException("falha de teste")).when(recalculo).recalcular(ruim);

        subir();

        assertThat(marcado(ruim)).isFalse();
        assertThat(valores(ruim)).isEqualTo(antes);
        assertThat(marcado(bom)).isTrue();
        assertThat(formula(bom, "BLO")).isEqualTo("VIG / 3 + nivel * 1.5");

        reset(recalculo);
        subir();
        assertThat(marcado(ruim)).isTrue();
    }

    /** Como está no ar: os valores de antes e sem a marca. */
    private void voltarAosAntigos(Long jogo) {
        jdbc.update("update bonus_config set formula_base = 'VIG / 3', descricao = "
                + "'Capacidade de absorver impactos com escudo ou arma, derivado do Vigor' "
                + "where jogo_id = ? and sigla = 'BLO'", jogo);
        jdbc.update("update bonus_config set formula_base = 'AGI / 3', descricao = "
                + "'Velocidade de reação a eventos imprevistos ou ataques surpresa, derivado da Agilidade' "
                + "where jogo_id = ? and sigla = 'REF'", jogo);
        jdbc.update("update pontos_vantagem_config set pontos_ganhos = 3 where jogo_id = ? and nivel in (25, 35)",
                jogo);
        assertThat(jdbc.update("update vantagem_efeito set valor_por_nivel = 1, "
                + "descricao_efeito = '+1 Bloqueio por nível de vantagem' where valor_por_nivel is not null "
                + "and vantagem_config_id = (select id from vantagem_config where jogo_id = ? and sigla = 'VTCD')",
                jogo)).isEqualTo(1);
        jdbc.update("update vantagem_config set descricao_efeito = ? where jogo_id = ? and sigla = 'VTCD'",
                VANTAGEM_ANTIGA, jogo);
        bonusDaClasse(jogo, "B.B.M", 1);
        bonusDaClasse(jogo, "Raciocínio", 2);
        jdbc.update("update habilidade_config set dano_efeito = replace(dano_efeito, '12d10', '5d10'), "
                + "descricao = replace(descricao, 'arma + 12d10', 'arma + 5d10') where jogo_id = ? and nome in "
                + "('Troféu', 'Nenhum Dono', 'Última Gota', 'Obra de uma Vida', 'Lufernion', "
                + "'O Caminho de Alteruz')", jogo);
        jdbc.update("update habilidade_config set dano_efeito = '+6d8 de dano', "
                + "descricao = replace(descricao, 'arma + 12d10', 'arma + 6d8') where jogo_id = ? and nome in "
                + "('Flecha da Última Fronteira', 'A Folha que Decide')", jogo);
        jdbc.update("update habilidade_config set dano_efeito = '+5d10 de dano com 3 de Medida', "
                + "descricao = replace(descricao, 'arma + 9d10', 'arma + 2d10') where jogo_id = ? and nome = ?",
                jogo, "Ataque Letal");
        jdbc.update("update jogos set balanceamento_em = null where id = ?", jogo);
    }

    private String valores(Long jogo) {
        return jdbc.queryForList("select sigla, formula_base, descricao from bonus_config "
                        + "where jogo_id = ? and sigla in ('BLO', 'REF') order by sigla", jogo).toString()
                + pontos(jogo, 25) + " " + pontos(jogo, 35) + " " + treinamento(jogo)
                + jdbc.queryForList("select descricao_efeito from vantagem_config where jogo_id = ? "
                        + "and sigla = 'VTCD'", jogo)
                + valorDoBonus(jogo, "B.B.M") + " " + valorDoBonus(jogo, "Raciocínio")
                + jdbc.queryForList("select nome, dano_efeito, descricao from habilidade_config "
                        + "where jogo_id = ? and nivel_minimo = 35 order by nome", jogo);
    }

    private String formula(Long jogo, String sigla) {
        return jdbc.queryForObject("select formula_base from bonus_config where jogo_id = ? and sigla = ?",
                String.class, jogo, sigla);
    }

    private int pontos(Long jogo, int nivel) {
        return jdbc.queryForObject("select pontos_ganhos from pontos_vantagem_config "
                + "where jogo_id = ? and nivel = ?", Integer.class, jogo, nivel);
    }

    private int treinamento(Long jogo) {
        return jdbc.queryForObject("select e.valor_por_nivel from vantagem_efeito e join vantagem_config v "
                + "on v.id = e.vantagem_config_id where v.jogo_id = ? and v.sigla = 'VTCD' "
                + "and e.valor_por_nivel is not null", Integer.class, jogo);
    }

    private static final String DA_CLASSE = " from classe_bonus c join classes_personagem p on p.id = c.classe_id "
            + "join bonus_config b on b.id = c.bonus_id where p.jogo_id = ? and p.nome = 'Tecnomancer' and b.nome = ?";

    private int valorDoBonus(Long jogo, String nome) {
        return jdbc.queryForObject("select c.valor_por_nivel" + DA_CLASSE, Integer.class, jogo, nome);
    }

    private void bonusDaClasse(Long jogo, String nome, int valor) {
        Long id = jdbc.queryForObject("select c.id" + DA_CLASSE, Long.class, jogo, nome);
        jdbc.update("update classe_bonus set valor_por_nivel = ? where id = ?", valor, id);
    }

    private List<String> habilidade(Long jogo, String nome) {
        return jdbc.queryForObject("select dano_efeito, descricao from habilidade_config "
                        + "where jogo_id = ? and nome = ?",
                (linha, n) -> List.of(linha.getString(1), linha.getString(2)), jogo, nome);
    }

    private List<Integer> vida(Long ficha) {
        return jdbc.queryForObject("select vida_atual, vida_total from ficha_vida where ficha_id = ?",
                (linha, n) -> List.of(linha.getInt(1), linha.getInt(2)), ficha);
    }

    private boolean marcado(Long jogo) {
        return jdbc.queryForObject("select balanceamento_em is not null from jogos where id = ?",
                Boolean.class, jogo);
    }

    private long versao(Long jogo) {
        return jdbc.queryForObject("select coalesce(versao_regras, 0) from jogos where id = ?", Long.class, jogo);
    }

    private Long novoJogo() {
        entrar();
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build()).getId();
    }

    private Long ficha(Long jogo) {
        entrar();
        Long ficha = fichaService.criar(new CreateFichaRequest(jogo, "Ficha " + UUID.randomUUID(), null,
                null, null, null, null, null, true)).getId();
        jdbc.update("update fichas set status = 'ATIVA' where id = ?", ficha);
        return ficha;
    }

    private void subir() {
        SecurityContextHolder.clearContext();
        subida.run(null);
    }

    private void entrar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
