package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.ConteudoProntoRunner;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.CatalogoPadraoDeItens;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AtualizacaoDeItensResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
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

/** Com commit de verdade, um jogo por transação: banco próprio porque nada é desfeito. */
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:poratributo;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Itens prontos pedem atributo no lugar do nível")
class ItensPorAtributoIntegrationTest {

    @Autowired private ConteudoProntoRunner subida;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private FichaService fichaService;
    @Autowired private ItensDoPadraoService itensDoPadrao;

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
    @DisplayName("Jogo novo nasce marcado e sem item pronto acima do nível 1")
    void jogoNovo() {
        Long jogo = novoJogo();

        assertThat(jdbc.queryForObject("select count(*) from item_configs where jogo_id = ? and nivel_minimo > 1",
                Long.class, jogo)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from jogos where id = ? and itens_por_atributo_em is null",
                Long.class, jogo)).isZero();
    }

    @Test
    @DisplayName("Jogo atual muda uma vez; editado e criado pelo Mestre ficam; o equipado continua equipado")
    void jogoAtual() {
        Long jogo = jogoNoAr();
        jdbc.update("update item_configs set nivel_minimo = 4 where jogo_id = ? and nome = 'Malho'", jogo);
        jdbc.update("update item_requisitos set valor_minimo = 9 where item_config_id = ?", item(jogo, "Alabarda"));
        jdbc.update("update item_configs set nome = 'Peça do Mestre' where jogo_id = ? and nome = 'Mangual'", jogo);
        Long ficha = ficha(jogo);
        jdbc.update("insert into ficha_itens (ficha_id, item_config_id, nome, equipado, quantidade, created_at, updated_at) "
                + "values (?, ?, 'Placa Completa', true, 1, current_timestamp, current_timestamp)", ficha, item(jogo, "Placa Completa"));

        subir();

        assertThat(situacao(jogo, "Montante")).isEqualTo("1 [ATRIBUTO FOR 5]");
        assertThat(situacao(jogo, "Placa Completa")).isEqualTo("1 [ATRIBUTO FOR 10]");
        assertThat(situacao(jogo, "Cota de Escamas")).isEqualTo("1 [ATRIBUTO FOR 5]");
        assertThat(situacao(jogo, "Anel do Trapaceiro")).isEqualTo("1 [ATRIBUTO AST 3]");
        assertThat(situacao(jogo, "Poção de Sombra")).isEqualTo("1 []");
        assertThat(situacao(jogo, "Rochedo")).isEqualTo("1 [ATRIBUTO FOR 20, CLASSE Caçador null]");
        assertThat(situacao(jogo, "Malho")).isEqualTo("4 [ATRIBUTO FOR 6]");
        assertThat(situacao(jogo, "Alabarda")).isEqualTo("2 [ATRIBUTO FOR 9]");
        assertThat(situacao(jogo, "Peça do Mestre")).isEqualTo("2 []");
        assertThat(jdbc.queryForObject("select equipado from ficha_itens where ficha_id = ? and nome = "
                + "'Placa Completa'", Boolean.class, ficha)).isTrue();

        // O Mestre volta um item ao nível de antes: a próxima subida respeita
        voltar(jogo, "Anel do Trapaceiro");
        subir();
        assertThat(situacao(jogo, "Anel do Trapaceiro")).isEqualTo("3 []");
    }

    @Test
    @DisplayName("Item da primeira versão do catálogo, que só pedia nível, também troca; o editado fica")
    void primeiraVersao() {
        Long jogo = jogoNoAr();
        daPrimeira(jogo, "Malho", "Espada Longa +2", 5);
        daPrimeira(jogo, "Placa Completa", "Placa Completa", 7);
        daPrimeira(jogo, "Poção de Cura Superior", "Poção de Cura Superior", 3);
        daPrimeira(jogo, "Mangual", "Meia Placa", 9);

        subir();

        assertThat(situacao(jogo, "Espada Longa +2")).isEqualTo("1 [ATRIBUTO FOR 5]");
        assertThat(situacao(jogo, "Placa Completa")).isEqualTo("1 [ATRIBUTO FOR 7]");
        assertThat(situacao(jogo, "Poção de Cura Superior")).isEqualTo("1 []");
        assertThat(situacao(jogo, "Meia Placa")).isEqualTo("9 []");
    }

    private void daPrimeira(Long jogo, String de, String nome, int nivel) {
        Long id = item(jogo, de);
        jdbc.update("delete from item_requisitos where item_config_id = ?", id);
        jdbc.update("update item_configs set nome = ?, nivel_minimo = ? where id = ?", nome, nivel, id);
    }

    @Test
    @DisplayName("Jogo sem o atributo da sigla não muda o item")
    void semOAtributo() {
        Long jogo = jogoNoAr();
        jdbc.update("update atributo_config set deleted_at = current_timestamp where jogo_id = ? "
                + "and abreviacao = 'AST'", jogo);

        subir();

        assertThat(situacao(jogo, "Anel do Trapaceiro")).isEqualTo("3 []");
        assertThat(situacao(jogo, "Cota de Escamas")).isEqualTo("1 [ATRIBUTO FOR 5]");
    }

    @Test
    @DisplayName("Quem ainda não atualizou o catálogo continua podendo atualizar depois da troca")
    void atualizacaoContinuaValendo() {
        Long jogo = jogoNoAr();
        String antiga = CatalogoPadraoDeItens.itensAnteriores().stream()
                .filter(i -> i.nome().equals("Lâmina da Maré")).findFirst().orElseThrow().descricao();
        jdbc.update("update item_configs set descricao = ? where jogo_id = ? and nome = 'Lâmina da Maré'",
                antiga, jogo);

        subir();

        entrar();
        assertThat(itensDoPadrao.previaDaAtualizacao(jogo).itens()).singleElement().satisfies(i -> {
            assertThat(i.nome()).isEqualTo("Lâmina da Maré");
            assertThat(i.situacao()).isEqualTo(AtualizacaoDeItensResponse.Situacao.ATUALIZA);
        });
    }

    /** Como está no ar: itens com o nível de antes e o jogo ainda sem a marca. */
    private Long jogoNoAr() {
        Long jogo = novoJogo();
        CatalogoPadraoDeItens.itensPorNivel().forEach(antes -> voltar(jogo, antes.nome()));
        jdbc.update("update jogos set itens_por_atributo_em = null where id = ?", jogo);
        return jogo;
    }

    private void voltar(Long jogo, String nome) {
        var antes = CatalogoPadraoDeItens.itensPorNivel().stream().filter(i -> i.nome().equals(nome))
                .findFirst().orElseThrow();
        Long id = item(jogo, nome);
        jdbc.update("update item_configs set nivel_minimo = ? where id = ?", antes.nivelMinimo(), id);
        jdbc.update("delete from item_requisitos where item_config_id = ?", id);
        antes.requisitos().forEach(r -> jdbc.update("insert into item_requisitos (item_config_id, tipo, alvo, "
                + "valor_minimo) values (?, ?, ?, ?)", id, r.tipo().name(), r.alvo(), r.valorMinimo()));
    }

    private String situacao(Long jogo, String nome) {
        Long id = item(jogo, nome);
        List<String> requisitos = jdbc.queryForList("select tipo, alvo, valor_minimo from item_requisitos "
                        + "where item_config_id = ?", id).stream()
                .map(l -> l.get("tipo") + " " + l.get("alvo") + " " + l.get("valor_minimo")).sorted().toList();
        return jdbc.queryForObject("select nivel_minimo from item_configs where id = ?", Integer.class, id)
                + " " + requisitos;
    }

    private Long item(Long jogo, String nome) {
        return jdbc.queryForObject("select id from item_configs where jogo_id = ? and nome = ?", Long.class,
                jogo, nome);
    }

    private Long ficha(Long jogo) {
        entrar();
        return fichaService.criar(new CreateFichaRequest(jogo, "Ficha", null,
                jdbc.queryForObject("select min(id) from racas where jogo_id = ? and nome = 'Atlas'", Long.class, jogo),
                jdbc.queryForObject("select id from classes_personagem where jogo_id = ? and nome = 'Caçador'",
                        Long.class, jogo), null, null, null, true)).getId();
    }

    private void subir() {
        SecurityContextHolder.clearContext();
        subida.run(null);
    }

    private Long novoJogo() {
        entrar();
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + UUID.randomUUID()).build()).getId();
    }

    private void entrar() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
    }
}
