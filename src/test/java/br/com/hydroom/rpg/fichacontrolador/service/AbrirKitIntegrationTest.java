package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.KitConfigService;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.stream.Stream;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Abrir um kit na mochila")
class AbrirKitIntegrationTest {

    private static final String AVENTUREIRO = "Kit de Aventureiro";
    private static final String RACAO = "Ração de Viagem";

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private CargaService cargaService;
    @Autowired private JogoService jogoService;
    @Autowired private KitConfigService kitService;
    @Autowired private KitConfigRepository kitRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long ficha;

    @BeforeEach
    void montar() {
        mestre = usuario("Mestre", "MESTRE");
        jogador = usuario("Jogador", "JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Kit " + UUID.randomUUID()).build());
        participar(jogo, jogador);
        ficha = ficha(jogo, jogador);
    }

    @Test
    @DisplayName("Kit de Aventureiro numa ficha vazia: cada peça numa linha, 4,2 kg")
    void fichaVazia() {
        List<FichaItem> tocados = abrir(AVENTUREIRO, jogador);

        assertThat(tocados).hasSize(6).allSatisfy(i -> {
            assertThat(i.isEquipado()).isFalse();
            assertThat(i.getOrigemKit()).isNull();
            assertThat(i.getKitEquipamentoId()).isNull();
            assertThat(i.getAdicionadoPor()).isEqualTo("Jogador");
        });
        assertThat(mochila()).hasSize(6);
        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(3);
        assertThat(cargaService.pesoTotal(mochila())).isEqualByComparingTo("4.2");
    }

    @Test
    @DisplayName("Consumível soma na linha que já existe; linha com anotação fica à parte")
    void consumivelSoma() {
        dar(RACAO, 2, null);

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(5);
    }

    @Test
    @DisplayName("Linha anotada não recebe soma")
    void linhaAnotada() {
        dar(RACAO, 2, "da despensa do rei");

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade, FichaItem::getNotas)
                .containsExactlyInAnyOrder(tuple(2, "da despensa do rei"), tuple(3, null));
    }

    @Test
    @DisplayName("Usar uma ração baixa de 3 para 2")
    void usarRacao() {
        abrir(AVENTUREIRO, jogador);
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", ficha);
        sincronizar();
        Long racao = racoes().getFirst().getId();

        autenticar(jogador);
        vidaService.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(
                UUID.randomUUID().toString(), TipoAcaoSessao.ITEM, -1, null, null, racao, null)));
        sincronizar();

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(2);
    }

    @Test
    @DisplayName("Jogador não abre kit com peça rara: nada entra. O Mestre abre")
    void pecaRara() {
        RaridadeItemConfig rara = raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(r -> !r.isPodeJogadorAdicionar()).findFirst().orElseThrow();
        jdbc.update("UPDATE item_configs SET raridade_id = ? WHERE jogo_id = ? AND nome = ?",
                rara.getId(), jogo.getId(), RACAO);
        sincronizar();

        assertThatThrownBy(() -> abrir(AVENTUREIRO, jogador))
                .isInstanceOf(ForbiddenException.class).hasMessageContaining(RACAO);
        assertThat(mochila()).isEmpty();

        assertThat(abrir(AVENTUREIRO, mestre)).hasSize(6);
    }

    @Test
    @DisplayName("Kit de outro jogo não existe aqui; ficha de outro jogador é recusada")
    void outroJogoEOutraFicha() {
        Jogo outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        Long deLa = kit(outro, AVENTUREIRO);
        Usuario intruso = usuario("Intruso", "JOGADOR");
        participar(jogo, intruso);
        sincronizar();

        autenticar(jogador);
        assertThatThrownBy(() -> itemService.adicionarKit(ficha, deLa, jogador.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> abrir(AVENTUREIRO, intruso)).isInstanceOf(ForbiddenException.class);
        assertThat(mochila()).isEmpty();
    }

    @Test
    @DisplayName("Força 1: o Kit do Viajante cabe; uma peça a mais custa 2 de Agilidade")
    void pesoNoLimite() {
        jdbc.update("UPDATE ficha_atributos SET base = 1 WHERE ficha_id = ? AND atributo_config_id = ?",
                ficha, atributo("FOR"));
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ? AND atributo_config_id = ?",
                ficha, atributo("AGI"));
        sincronizar();
        fichaService.recalcularFicha(ficha);
        sincronizar();
        int antes = total("AGI");

        abrir("Kit do Viajante", jogador);
        sincronizar();
        assertThat(cargaService.pesoTotal(mochila())).isEqualByComparingTo("8.0");
        assertThat(total("AGI")).isEqualTo(antes);

        dar(RACAO, 1, "a mais");
        assertThat(total("AGI")).isEqualTo(antes - 2);
    }

    @Test
    @DisplayName("Editar o kit depois não muda a mochila")
    void editarOKitNaoMudaAMochila() {
        abrir(AVENTUREIRO, jogador);
        autenticar(mestre);
        KitConfig atual = kitService.buscarPorId(kit(jogo, AVENTUREIRO));
        ItemConfig item = atual.getPecas().getFirst().getItemConfig();
        kitService.atualizar(atual.getId(), KitConfig.builder().jogo(atual.getJogo()).nome(atual.getNome())
                .pecas(new ArrayList<>(List.of(KitItem.builder().itemConfig(item).quantidade(9).ordem(1).build())))
                .build());
        sincronizar();

        assertThat(mochila()).hasSize(6);
        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(3);
    }

    @Test
    @DisplayName("Passando de 9999 a peça entra em outra linha: nada se perde")
    void acimaDoTeto() {
        dar(RACAO, 9998, null);

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactlyInAnyOrder(9998, 3);
    }

    @Test
    @DisplayName("Linha que já passa do teto, até a maior possível, não diminui nem estoura")
    void linhaEnorme() {
        dar(RACAO, Integer.MAX_VALUE, null);

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade)
                .containsExactlyInAnyOrder(Integer.MAX_VALUE, 3);
    }

    @Test
    @DisplayName("Consumível equipado não recebe soma")
    void equipado() {
        dar(RACAO, 2, null);
        jdbc.update("UPDATE ficha_itens SET equipado = TRUE WHERE ficha_id = ?", ficha);
        sincronizar();

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade, FichaItem::isEquipado)
                .containsExactlyInAnyOrder(tuple(2, true), tuple(3, false));
    }

    @Test
    @DisplayName("Dois kits: a peça que não é consumível também soma na linha igual")
    void doisKits() {
        abrir(AVENTUREIRO, jogador);

        abrir("Kit do Viajante", jogador);

        assertThat(linhas("Cantil")).extracting(FichaItem::getQuantidade).containsExactly(2);
        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(10);
    }

    @Test
    @DisplayName("Arma, armadura, escudo e acessório não somam: cada peça tem desgaste e botão próprios")
    void pecaQueSeEquipa() {
        List<String> nomes = List.of("Adaga", primeiroDoTipo("Armadura Leve"), primeiroDoTipo("Escudo"),
                primeiroDoTipo("Anel"));
        List<KitItem> pecas = new ArrayList<>();
        for (String nome : nomes) {
            pecas.add(KitItem.builder().itemConfig(itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                    .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow()).quantidade(1).build());
        }
        autenticar(mestre);
        kitService.criar(KitConfig.builder().jogo(jogo).nome("Arsenal").pecas(pecas).ordemExibicao(99).build());
        sincronizar();

        abrir("Arsenal", mestre);
        abrir("Arsenal", mestre);

        for (String nome : nomes) {
            assertThat(linhas(nome)).as(nome).extracting(FichaItem::getQuantidade).containsExactly(1, 1);
        }
    }

    @Test
    @DisplayName("Foco e ferramenta com desgaste ou efeito ficam à parte; o resto soma")
    void focoEFerramenta() {
        ItemConfig escrivaninha = doCatalogo("Escrivaninha de Viagem");
        String foco = primeiroDoTipo("Foco");
        autenticar(mestre);
        itemRepository.save(ItemConfig.builder().jogo(jogo).nome("Foco Liso").raridade(escrivaninha.getRaridade())
                .tipo(doCatalogo(foco).getTipo()).peso(escrivaninha.getPeso()).build());
        sincronizar();
        String consumivelComEfeito = jdbc.queryForObject("SELECT i.nome FROM item_configs i "
                + "JOIN tipo_item_configs t ON t.id = i.tipo_id WHERE i.jogo_id = ? AND t.categoria = 'CONSUMIVEL' "
                + "AND EXISTS (SELECT 1 FROM item_efeitos e WHERE e.item_config_id = i.id) "
                + "ORDER BY i.ordem_exibicao LIMIT 1", String.class, jogo.getId());
        List<String> aParte = List.of("Foco Liso", foco, "Armadilha de Caça", "Luneta");
        List<String> somam = List.of("Escrivaninha de Viagem", consumivelComEfeito);
        List<KitItem> pecas = new ArrayList<>();
        Stream.concat(aParte.stream(), somam.stream()).forEach(nome ->
                pecas.add(KitItem.builder().itemConfig(doCatalogo(nome)).quantidade(1).build()));
        autenticar(mestre);
        kitService.criar(KitConfig.builder().jogo(jogo).nome("Oficina").pecas(pecas).ordemExibicao(99).build());
        sincronizar();

        abrir("Oficina", mestre);
        abrir("Oficina", mestre);

        for (String nome : aParte) {
            assertThat(linhas(nome)).as(nome).extracting(FichaItem::getQuantidade).containsExactly(1, 1);
        }
        for (String nome : somam) {
            assertThat(linhas(nome)).as(nome).extracting(FichaItem::getQuantidade).containsExactly(2);
        }
    }

    private ItemConfig doCatalogo(String nome) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow();
    }

    private String primeiroDoTipo(String tipo) {
        return jdbc.queryForObject("SELECT i.nome FROM item_configs i JOIN tipo_item_configs t ON t.id = i.tipo_id "
                + "WHERE i.jogo_id = ? AND t.nome = ? ORDER BY i.ordem_exibicao LIMIT 1", String.class,
                jogo.getId(), tipo);
    }

    @Test
    @DisplayName("Linha com desgaste não recebe soma")
    void linhaGasta() {
        dar(RACAO, 2, null);
        jdbc.update("UPDATE ficha_itens SET duracao_atual = 3 WHERE ficha_id = ?", ficha);
        sincronizar();

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactlyInAnyOrder(2, 3);
    }

    @Test
    @DisplayName("Linha com efeito próprio não recebe soma")
    void linhaComEfeito() {
        dar(RACAO, 2, null);
        jdbc.update("INSERT INTO ficha_item_efeitos (ficha_item_id, alvo, valor, nome, created_at, updated_at) "
                + "SELECT id, 'VIDA', 1, 'Bênção', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP FROM ficha_itens WHERE ficha_id = ?", ficha);
        sincronizar();

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactlyInAnyOrder(2, 3);
    }

    @Test
    @DisplayName("Equipamento inicial em rascunho fica à parte: o assistente ainda troca essa linha")
    void kitInicialEmRascunho() {
        dar(RACAO, 3, null);
        jdbc.update("UPDATE ficha_itens SET origem_kit = 'CLASSE' WHERE ficha_id = ?", ficha);
        sincronizar();

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(3, 3);
    }

    @Test
    @DisplayName("Equipamento inicial de ficha concluída recebe a soma")
    void kitInicialConcluida() {
        dar(RACAO, 3, null);
        jdbc.update("UPDATE ficha_itens SET origem_kit = 'CLASSE' WHERE ficha_id = ?", ficha);
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", ficha);
        sincronizar();

        abrir(AVENTUREIRO, jogador);

        assertThat(racoes()).extracting(FichaItem::getQuantidade).containsExactly(6);
    }

    private List<FichaItem> linhas(String nome) {
        return mochila().stream().filter(i -> i.getNome().equals(nome)).toList();
    }

    private List<FichaItem> abrir(String nome, Usuario quem) {
        autenticar(quem);
        List<FichaItem> tocados = itemService.adicionarKit(ficha, kit(jogo, nome), quem.getId());
        entityManager.flush();
        return tocados;
    }

    private Long kit(Jogo dono, String nome) {
        return kitRepository.findByJogoIdOrderByOrdemExibicao(dono.getId()).stream()
                .filter(k -> k.getNome().equals(nome)).findFirst().orElseThrow().getId();
    }

    private void dar(String nome, int quantidade, String notas) {
        autenticar(mestre);
        Long item = itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow().getId();
        itemService.adicionarItem(ficha, new FichaItemAdicionarRequest(item, quantidade, notas, null), mestre.getId());
        sincronizar();
    }

    private List<FichaItem> mochila() {
        autenticar(mestre);
        return itemService.listarItens(ficha, mestre.getId());
    }

    private List<FichaItem> racoes() {
        return mochila().stream().filter(i -> i.getNome().equals(RACAO)).toList();
    }

    private Long atributo(String sigla) {
        return jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND abreviacao = ?",
                Long.class, jogo.getId(), sigla);
    }

    private int total(String sigla) {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, ficha, atributo(sigla));
    }

    private Long ficha(Jogo dono, Usuario de) {
        Long id = fichaService.criar(new CreateFichaRequest(dono.getId(), "Herói", null, null, null, null, null,
                null, false)).getId();
        sincronizar();
        jdbc.update("UPDATE fichas SET jogador_id = ? WHERE id = ?", de.getId(), id);
        return id;
    }

    private Usuario usuario(String nome, String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder().nome(nome).email(id + "@test.com")
                .provider("google").providerId(id).role(papel).build());
    }

    private void participar(Jogo dono, Usuario quem) {
        entityManager.persist(JogoParticipante.builder().jogo(dono).usuario(quem)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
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
