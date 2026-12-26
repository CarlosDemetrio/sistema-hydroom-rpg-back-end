package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse.Situacao;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItensDoPadraoResultado;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Trazer itens do padrão para um jogo existente")
class ItensDoPadraoIntegrationTest {

    @Autowired private ItensDoPadraoService service;
    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager entityManager;

    private Usuario mestre;
    private Long jogo;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder().nome("Mestre").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Padrão " + id).build()).getId();
        sincronizar();
    }

    @Test
    @DisplayName("O que já existe fica igual e o que falta entra, depois do último")
    void trazOQueFalta() {
        jdbc.update("UPDATE item_configs SET descricao = 'Minha adaga', valor = 7 WHERE jogo_id = ? AND nome = 'Adaga'",
                jogo);
        sumir("Tocha");

        assertThat(previa("Adaga").situacao()).isEqualTo(Situacao.JA_EXISTE);
        assertThat(previa("Tocha").situacao()).isEqualTo(Situacao.NOVO);
        ItensDoPadraoResultado resultado = acrescentar("Adaga", "Tocha");

        assertThat(resultado).extracting(ItensDoPadraoResultado::criados, ItensDoPadraoResultado::restaurados,
                ItensDoPadraoResultado::ignorados).containsExactly(1, 0, 1);
        assertThat(item("Adaga")).extracting(ItemConfig::getDescricao, ItemConfig::getValor)
                .containsExactly("Minha adaga", 7);
        assertThat(item("Tocha").getOrdemExibicao()).isGreaterThan(150);
    }

    @Test
    @DisplayName("Item apagado só volta se marcado, e volta como estava")
    void apagado() {
        jdbc.update("UPDATE item_configs SET descricao = 'Da casa', valor = 9, deleted_at = CURRENT_TIMESTAMP "
                + "WHERE jogo_id = ? AND nome = 'Tocha'", jogo);
        sincronizar();

        assertThat(previa("Tocha").situacao()).isEqualTo(Situacao.APAGADO);
        acrescentar("Adaga");
        assertThat(previa("Tocha").situacao()).isEqualTo(Situacao.APAGADO);

        assertThat(acrescentar("Tocha").restaurados()).isEqualTo(1);
        assertThat(item("Tocha")).extracting(ItemConfig::getDescricao, ItemConfig::getValor)
                .containsExactly("Da casa", 9);
    }

    @Test
    @DisplayName("Restaurado sem o efeito cujo alvo foi excluído, com aviso, e a mochila abre")
    void restauraSemAlvo() {
        jdbc.update("UPDATE item_configs SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = ? "
                + "AND nome = 'Placa Completa'", jogo);
        jdbc.update("UPDATE aptidao_config SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = ? "
                + "AND nome = 'Furtividade'", jogo);
        sincronizar();

        assertThat(acrescentar("Placa Completa").avisos()).containsExactly(
                "Placa Completa: Volta sem o bônus em Furtividade: o jogo não tem mais esse alvo.");

        Long ficha = fichaService.criar(new CreateFichaRequest(
                jogo, "Herói", null, null, null, null, null, null, false)).getId();
        itemService.adicionarItem(ficha, new FichaItemAdicionarRequest(item("Placa Completa").getId(), 1, null, null),
                mestre.getId());
        sincronizar();
        assertThat(itemService.listarItens(ficha, mestre.getId())).singleElement().satisfies(linha ->
                assertThat(linha.getItemConfig().getEfeitos())
                        .isNotEmpty()
                        .noneMatch(e -> e.getAptidaoAlvo() != null));
    }

    @Test
    @DisplayName("A prévia avisa quando trazer o item cria a raridade ou o tipo")
    void previaAvisaCriacao() {
        sumir("Adaga");
        String raridade = previa("Adaga").raridade();
        assertThat(previa("Adaga").avisos()).noneMatch(a -> a.startsWith("Cria"));

        jdbc.update("UPDATE raridade_item_configs SET nome = 'Trivial' WHERE jogo_id = ? AND nome = ?",
                jogo, raridade);
        jdbc.update("UPDATE tipo_item_configs SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = ? AND nome = ?",
                jogo, previa("Adaga").tipo());
        sincronizar();

        // O tipo excluído volta em vez de ser criado
        assertThat(previa("Adaga").avisos()).filteredOn(a -> a.startsWith("Cria"))
                .containsExactly("Cria a raridade " + raridade + ".");
    }

    @Test
    @DisplayName("Preço vai para a moeda do jogo, arredondado para cima com aviso")
    void precos() {
        sumir("Placa Completa", "Tocha", "Espada Curta");
        marcar("Ouro");

        assertThat(previa("Tocha")).extracting(ItemDoPadraoResponse::preco, ItemDoPadraoResponse::moeda)
                .containsExactly(1, "Ouro");
        assertThat(previa("Tocha").avisos()).contains("Preço arredondado para 1 Ouro.");
        ItensDoPadraoResultado resultado = acrescentar("Placa Completa", "Tocha", "Espada Curta");

        assertThat(item("Placa Completa").getValor()).isEqualTo(120);
        assertThat(item("Tocha").getValor()).isEqualTo(1);
        assertThat(item("Espada Curta").getValor()).isEqualTo(3);
        assertThat(resultado.avisos()).containsExactlyInAnyOrder("Tocha: Preço arredondado para 1 Ouro.",
                "Espada Curta: Preço arredondado para 3 Ouro.");

        sumir("Tocha");
        marcar("Bronze");
        acrescentar("Tocha");
        assertThat(item("Tocha").getValor()).isEqualTo(100);

        sumir("Tocha");
        jdbc.update("UPDATE moedas_config SET preco_catalogo = FALSE WHERE jogo_id = ?", jogo);
        sincronizar();
        assertThat(acrescentar("Tocha").avisos()).containsExactly("Tocha: Sem moeda de preço no jogo");
        assertThat(item("Tocha").getValor()).isNull();
    }

    @ParameterizedTest(name = "{0}: Espada Longa {1}, Flecha de Prata {2}, Passo Entre Mundos {3}")
    @CsvSource({"Ouro, 5, 1, 125000", "Prata, 500, 60, 12500000", "Bronze, 50000, 6000, 1250000000"})
    @DisplayName("Trazer dá o preço do catálogo na moeda do jogo, com os mágicos arredondados")
    void precoPorMoeda(String moeda, int espada, int flecha, int passo) {
        sumir("Espada Longa", "Flecha de Prata", "Passo Entre Mundos");
        marcar(moeda);

        acrescentar("Espada Longa", "Flecha de Prata", "Passo Entre Mundos");

        assertThat(item("Espada Longa").getValor()).isEqualTo(espada);
        assertThat(item("Flecha de Prata").getValor()).isEqualTo(flecha);
        assertThat(item("Passo Entre Mundos").getValor()).isEqualTo(passo);
    }

    @Test
    @DisplayName("Alvo que o jogo não tem fica de fora, com aviso que diz qual")
    void semAlvo() {
        sumir("Placa Completa");
        jdbc.update("UPDATE aptidao_config SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = ? AND nome = 'Furtividade'",
                jogo);
        sincronizar();

        assertThat(previa("Placa Completa").avisos()).singleElement().asString().contains("Furtividade");
        assertThat(acrescentar("Placa Completa").avisos()).singleElement().asString()
                .startsWith("Placa Completa: ").contains("Furtividade");

        assertThat(item("Placa Completa").getEfeitos())
                .filteredOn(e -> e.getBonusAlvo() != null).extracting(e -> e.getBonusAlvo().getNome())
                .containsExactlyInAnyOrder("Defesa", "Bloqueio", "Esquiva");
        assertThat(item("Placa Completa").getEfeitos()).noneMatch(e -> e.getAptidaoAlvo() != null);
    }

    @Test
    @DisplayName("Tipo e raridade que faltam entram uma vez, e repetir o pedido não duplica nada")
    void repetir() {
        sumir("Tocha");
        jdbc.update("DELETE FROM kit_item WHERE item_config_id IN (SELECT id FROM item_configs WHERE jogo_id = ?)", jogo);
        String tipo = jdbc.queryForObject("SELECT t.nome FROM tipo_item_configs t JOIN item_configs i "
                + "ON i.tipo_id = t.id WHERE i.jogo_id = ? AND i.nome = 'Adaga'", String.class, jogo);
        sumir("Adaga");
        jdbc.update("UPDATE tipo_item_configs SET deleted_at = CURRENT_TIMESTAMP WHERE jogo_id = ? AND nome = ?",
                jogo, tipo);
        sincronizar();

        assertThat(acrescentar("Adaga", "Tocha").criados()).isEqualTo(2);
        ItensDoPadraoResultado outra = acrescentar("Adaga", "Tocha");

        assertThat(outra).extracting(ItensDoPadraoResultado::criados, ItensDoPadraoResultado::ignorados)
                .containsExactly(0, 2);
        for (String tabela : List.of("item_configs", "tipo_item_configs", "raridade_item_configs")) {
            assertThat(jdbc.queryForList("SELECT nome FROM " + tabela
                    + " WHERE jogo_id = ? AND deleted_at IS NULL GROUP BY nome HAVING COUNT(*) > 1", String.class, jogo))
                    .isEmpty();
        }
        assertThat(item("Adaga").getTipo().getNome()).isEqualTo(tipo);
    }

    @Test
    @DisplayName("Nome fora do catálogo é recusado")
    void foraDoCatalogo() {
        assertThatThrownBy(() -> acrescentar("Sabre de Luz"))
                .isInstanceOf(ValidationException.class).hasMessageContaining("Sabre de Luz");
    }

    @Test
    @DisplayName("A ficha com item antigo tem os mesmos totais depois")
    void fichaNaoMuda() {
        Long ficha = fichaService.criar(new CreateFichaRequest(
                jogo, "Herói", null, null, null, null, null, null, false)).getId();
        itemService.adicionarItem(ficha, new FichaItemAdicionarRequest(item("Adaga").getId(), 1, null, null),
                mestre.getId());
        sumir("Tocha");
        fichaService.recalcularFicha(ficha);
        sincronizar();
        var antes = totais(ficha);

        acrescentar("Tocha");
        fichaService.recalcularFicha(ficha);
        sincronizar();

        assertThat(totais(ficha)).isEqualTo(antes);
    }

    private List<Integer> totais(Long ficha) {
        return jdbc.queryForList("SELECT total FROM ficha_atributos WHERE ficha_id = ? UNION ALL "
                + "SELECT total FROM ficha_bonus WHERE ficha_id = ? UNION ALL "
                + "SELECT total FROM ficha_aptidoes WHERE ficha_id = ?", Integer.class, ficha, ficha, ficha);
    }

    /** Como num jogo que nunca teve o item: a linha deixa de usar o nome. */
    private void sumir(String... nomes) {
        for (String nome : nomes) {
            jdbc.update("UPDATE item_configs SET nome = CONCAT('~', id), deleted_at = CURRENT_TIMESTAMP "
                    + "WHERE jogo_id = ? AND nome = ?", jogo, nome);
        }
        sincronizar();
    }

    private void marcar(String moeda) {
        jdbc.update("UPDATE moedas_config SET preco_catalogo = (nome = ?) WHERE jogo_id = ?", moeda, jogo);
        sincronizar();
    }

    private ItemDoPadraoResponse previa(String nome) {
        return service.previa(jogo).stream().filter(i -> i.nome().equals(nome)).findFirst().orElseThrow();
    }

    private ItensDoPadraoResultado acrescentar(String... nomes) {
        ItensDoPadraoResultado resultado = service.acrescentar(jogo, List.of(nomes));
        sincronizar();
        return resultado;
    }

    private ItemConfig item(String nome) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogo).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
