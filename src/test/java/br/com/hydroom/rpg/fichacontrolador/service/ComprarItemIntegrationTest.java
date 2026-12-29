package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.MovimentoCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CarteiraResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ExtratoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.KitItem;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FormaDePegar;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import br.com.hydroom.rpg.fichacontrolador.repository.KitConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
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
@DisplayName("Comprei ou Ganhei, e somar dinheiro")
class ComprarItemIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private CarteiraService carteiraService;
    @Autowired private JogoService jogoService;
    @Autowired private KitConfigRepository kitRepository;
    @Autowired private MoedaConfigRepository moedaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long ficha;
    private MoedaConfig moeda;
    private ItemConfig item;

    @BeforeEach
    void montar() {
        mestre = usuario("Mestre", "MESTRE");
        jogador = usuario("Jogador", "JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Compra " + UUID.randomUUID()).build());
        entityManager.persist(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        ficha = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", null, null, null, null, null,
                null, false)).getId();
        sincronizar();
        jdbc.update("UPDATE fichas SET jogador_id = ? WHERE id = ?", jogador.getId(), ficha);
        jdbc.update("DELETE FROM ficha_moeda_movimentos WHERE ficha_id = ?", ficha);
        jdbc.update("DELETE FROM ficha_moedas WHERE ficha_id = ?", ficha);

        moeda = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogo.getId()).stream()
                .filter(MoedaConfig::isPrecoCatalogo).findFirst().orElseThrow();
        item = kitRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .flatMap(k -> k.getPecas().stream()).map(KitItem::getItemConfig)
                .filter(i -> i.getRaridade().isPodeJogadorAdicionar()).findFirst().orElseThrow();
        preco(item.getId(), 60);
    }

    @Test
    @DisplayName("Comprar tira do dinheiro e vai ao Extrato")
    void compraDesconta() {
        saldo(100);

        comprar(jogador, 1, compra());

        assertThat(mochila()).hasSize(1);
        assertThat(saldoAtual()).isEqualTo(40);
        assertThat(gastos()).singleElement().satisfies(m -> {
            assertThat(m.delta()).isEqualTo(-60);
            assertThat(m.motivo()).isEqualTo("Comprou 1 " + item.getNome());
        });
    }

    @Test
    @DisplayName("Sem saldo recusa com a conta, sem item e sem lançamento")
    void semSaldo() {
        saldo(20);

        assertThatThrownBy(() -> comprar(jogador, 1, compra()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Faltam 40 de " + moeda.getNome() + ": custa 60 e você tem 20.");

        assertThat(mochila()).isEmpty();
        assertThat(gastos()).isEmpty();
    }

    @Test
    @DisplayName("O mesmo número de compra vale uma vez só")
    void compraRepetida() {
        saldo(200);
        String numero = compra();
        comprar(jogador, 1, numero);

        assertThatThrownBy(() -> comprar(jogador, 1, numero))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Esta compra já foi registrada.");

        assertThat(mochila()).hasSize(1);
        assertThat(gastos()).hasSize(1);
        assertThat(saldoAtual()).isEqualTo(140);
    }

    @ParameterizedTest(name = "{0} {1} {2}")
    @CsvSource(nullValues = "-", value = {
            "LIVRE, JOGADOR, -, -",
            "LIVRE, JOGADOR, GANHEI, -",
            "LIVRE, JOGADOR, COMPREI, desconta",
            "PAGANDO, JOGADOR, -, 'Neste jogo, o jogador compra o item.'",
            "PAGANDO, JOGADOR, GANHEI, 'Neste jogo, o jogador compra o item.'",
            "PAGANDO, JOGADOR, COMPREI, desconta",
            "SO_O_MESTRE, JOGADOR, -, 'Neste jogo, só o Mestre entrega itens.'",
            "SO_O_MESTRE, JOGADOR, GANHEI, 'Neste jogo, só o Mestre entrega itens.'",
            "SO_O_MESTRE, JOGADOR, COMPREI, 'Neste jogo, só o Mestre entrega itens.'",
            "LIVRE, MESTRE, -, -",
            "PAGANDO, MESTRE, -, -",
            "PAGANDO, MESTRE, GANHEI, -",
            "SO_O_MESTRE, MESTRE, -, -",
            "SO_O_MESTRE, MESTRE, COMPREI, desconta",
    })
    void modos(ModoPegarItem modo, String quem, FormaDePegar forma, String esperado) {
        jdbc.update("UPDATE regras_jogo SET modo_pegar_item = ? WHERE jogo_id = ?", modo.name(), jogo.getId());
        saldo(100);
        Usuario usuario = quem.equals("MESTRE") ? mestre : jogador;
        String numero = forma == FormaDePegar.COMPREI ? compra() : null;

        if (esperado == null || esperado.equals("desconta")) {
            pegar(usuario, 1, forma, numero);
            assertThat(mochila()).hasSize(1);
            assertThat(saldoAtual()).isEqualTo(esperado == null ? 100 : 40);
        } else {
            assertThatThrownBy(() -> pegar(usuario, 1, forma, numero))
                    .isInstanceOf(BusinessException.class).hasMessage(esperado);
            assertThat(mochila()).isEmpty();
            assertThat(saldoAtual()).isEqualTo(100);
        }
    }

    @Test
    @DisplayName("Sem número da compra ou sem preço não compra; preço zero entra sem lançamento")
    void recusasEPrecoZero() {
        saldo(100);
        assertThatThrownBy(() -> comprar(jogador, 1, null))
                .hasMessage("Falta o número da compra.");

        jdbc.update("UPDATE item_configs SET valor = NULL WHERE id = ?", item.getId());
        sincronizar();
        assertThatThrownBy(() -> comprar(jogador, 1, compra()))
                .hasMessage(item.getNome() + " não tem preço. Peça ao Mestre.");
        assertThat(mochila()).isEmpty();

        preco(item.getId(), 0);
        comprar(jogador, 1, compra());
        assertThat(mochila()).hasSize(1);
        assertThat(gastos()).isEmpty();
    }

    @Test
    @DisplayName("Jogo sem moeda de preço não compra")
    void semMoedaDePreco() {
        jdbc.update("UPDATE moedas_config SET preco_catalogo = FALSE WHERE jogo_id = ?", jogo.getId());
        sincronizar();

        assertThatThrownBy(() -> comprar(jogador, 1, compra()))
                .hasMessage("Este jogo não tem moeda para os preços.");
        assertThat(mochila()).isEmpty();
    }

    @Test
    @DisplayName("Kit custa a soma das peças; uma peça sem preço recusa tudo")
    void kit() {
        var kit = kitRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(k -> k.getPecas().stream().allMatch(p -> p.getItemConfig().getRaridade().isPodeJogadorAdicionar()))
                .findFirst().orElseThrow();
        Long kitId = kit.getId();
        String nome = kit.getNome();
        List<KitItem> pecas = List.copyOf(kit.getPecas());
        List<Long> itens = pecas.stream().map(p -> p.getItemConfig().getId()).toList();
        long total = pecas.stream().mapToLong(p -> 5L * p.getQuantidade()).sum();
        String ultimo = pecas.getLast().getItemConfig().getNome();
        itens.forEach(id -> preco(id, 5));
        jdbc.update("UPDATE item_configs SET valor = NULL WHERE id = ?", itens.getLast());
        sincronizar();
        saldo(10_000);
        autenticar(jogador);

        assertThatThrownBy(() -> itemService.adicionarKit(ficha, kitId, FormaDePegar.COMPREI, compra(), jogador.getId()))
                .hasMessage(ultimo + " não tem preço. Peça ao Mestre.");
        assertThat(mochila()).isEmpty();
        assertThat(gastos()).isEmpty();

        preco(itens.getLast(), 5);
        autenticar(jogador);
        itemService.adicionarKit(ficha, kitId, FormaDePegar.COMPREI, compra(), jogador.getId());
        sincronizar();

        assertThat(mochila()).hasSameSizeAs(pecas);
        assertThat(saldoAtual()).isEqualTo(10_000 - total);
        assertThat(gastos()).singleElement().extracting(ExtratoResponse::motivo).isEqualTo("Comprou " + nome);
    }

    @Test
    @DisplayName("Com a regra desligada o jogador só gasta; o Mestre põe")
    void somarDinheiro() {
        jdbc.update("UPDATE regras_jogo SET jogador_soma_dinheiro = FALSE WHERE jogo_id = ?", jogo.getId());
        saldo(100);

        autenticar(jogador);
        assertThatThrownBy(() -> mover(jogador, 10))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Neste jogo, só o Mestre põe dinheiro.");
        assertThat(saldoAtual()).isEqualTo(100);

        assertThat(mover(jogador, -30).podeSomar()).isFalse();
        assertThat(saldoAtual()).isEqualTo(70);
        assertThat(mover(mestre, 10).podeSomar()).isTrue();
        assertThat(saldoAtual()).isEqualTo(80);
    }

    @Test
    @DisplayName("Com a regra ligada o jogador soma, como hoje")
    void somarDinheiroLigado() {
        assertThat(mover(jogador, 10).podeSomar()).isTrue();
        assertThat(saldoAtual()).isEqualTo(10);
    }

    private void comprar(Usuario quem, int quantidade, String numero) {
        pegar(quem, quantidade, FormaDePegar.COMPREI, numero);
    }

    private void pegar(Usuario quem, int quantidade, FormaDePegar forma, String numero) {
        autenticar(quem);
        itemService.adicionarItem(ficha,
                new FichaItemAdicionarRequest(item.getId(), quantidade, null, false, forma, numero), quem.getId());
        entityManager.flush();
    }

    private CarteiraResponse mover(Usuario quem, long valor) {
        autenticar(quem);
        CarteiraResponse resposta = carteiraService.movimentar(ficha, new MovimentoCarteiraRequest(compra(), null,
                List.of(new MovimentoCarteiraRequest.Item(moeda.getId(), valor))), quem.getId());
        sincronizar();
        return resposta;
    }

    private void saldo(long valor) {
        sincronizar();
        mover(mestre, valor);
    }

    private long saldoAtual() {
        autenticar(mestre);
        return carteiraService.obter(ficha, mestre.getId()).moedas().stream()
                .filter(m -> m.moedaId().equals(moeda.getId())).findFirst().orElseThrow().quantidade();
    }

    private List<ExtratoResponse> gastos() {
        autenticar(mestre);
        return carteiraService.extrato(ficha, 0, 50, mestre.getId()).getContent().stream()
                .filter(m -> m.tipo() == TipoMovimentoMoeda.GASTO).toList();
    }

    private List<FichaItem> mochila() {
        autenticar(mestre);
        return itemService.listarItens(ficha, mestre.getId());
    }

    private void preco(Long itemId, int valor) {
        jdbc.update("UPDATE item_configs SET valor = ? WHERE id = ?", valor, itemId);
        sincronizar();
    }

    private static String compra() {
        return UUID.randomUUID().toString();
    }

    private Usuario usuario(String nome, String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder().nome(nome).email(id + "@test.com")
                .provider("google").providerId(id).role(papel).build());
    }

    private void autenticar(Usuario quem) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(quem.getEmail(), null, List.of()));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
