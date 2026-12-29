package br.com.hydroom.rpg.fichacontrolador.service;

import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.ParameterizedTest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse.ResultadoAcaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaEstadoCombateResponse.ItemEstadoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FaixasCargaRequest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SubcategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Usar e repor item")
class FichaItemUsoIntegrationTest {

    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private CargaService cargaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private RegrasJogoService regrasService;
    @MockitoBean private Eventos eventos;

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outroJogador;
    private Jogo jogo;
    private Long fichaId;
    private RaridadeItemConfig raridade;

    @BeforeEach
    void montar() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        outroJogador = usuario("JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Uso " + UUID.randomUUID()).build());
        participar(jogador);
        participar(outroJogador);
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false)).getId();
        raridade = RaridadeItemConfig.builder().jogo(jogo).nome("Comum de uso").cor("#999999")
                .ordemExibicao(90).podeJogadorAdicionar(true).build();
        entityManager.persist(raridade);
        status("COMPLETA");
        autenticar(jogador);
    }

    @Test
    @DisplayName("Usar baixa uma vez só e pode ser desfeito uma vez")
    void usarRepetirDesfazer() {
        Long pocao = item("Poção", 10, CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO);
        AcaoSessaoRequest uso = usar(pocao, -1);

        assertThat(unico(uso)).satisfies(r -> {
            assertThat(r.itemId()).isEqualTo(pocao);
            assertThat(r.item()).isEqualTo(-1);
            assertThat(r.motivo()).isNull();
        });
        assertThat(unico(uso).item()).isEqualTo(-1);
        assertThat(quantidade(pocao)).isEqualTo(9);

        assertThat(unico(desfazer(uso.id())).item()).isEqualTo(1);
        assertThat(quantidade(pocao)).isEqualTo(10);

        assertThat(unico(desfazer(uso.id())).motivo()).isEqualTo("Essa mudança já foi desfeita.");
        assertThat(quantidade(pocao)).isEqualTo(10);
    }

    @Test
    @DisplayName("Em zero avisa que acabou, o item continua listado e dá para repor")
    void usarEmZero() {
        Long pocao = item("Poção", 1, CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO);

        assertThat(unico(usar(pocao, -5)).item()).isEqualTo(-1);
        assertThat(unico(usar(pocao, -1)).motivo()).isEqualTo("Acabou: não há mais Poção.");
        assertThat(vidaService.getEstadoCombate(fichaId).itens())
                .containsExactly(new ItemEstadoResponse(pocao, "Poção", 0));

        assertThat(unico(usar(pocao, 5)).item()).isEqualTo(5);
        assertThat(quantidade(pocao)).isEqualTo(5);
    }

    @ParameterizedTest
    @EnumSource(value = ModoPegarItem.class, names = {"PAGANDO", "SO_O_MESTRE"})
    @DisplayName("Fora do modo livre o jogador usa e desfaz, mas não repõe; o Mestre repõe")
    void reporForaDoModoLivre(ModoPegarItem modo) {
        Long pocao = item("Poção", 3, CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO);
        autenticar(mestre);
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, modo, null, null, null, null));
        autenticar(jogador);

        assertThat(unico(usar(pocao, 5)).motivo()).isEqualTo("Neste jogo, o jogador não repõe itens.");
        assertThat(quantidade(pocao)).isEqualTo(3);
        AcaoSessaoRequest uso = usar(pocao, -1);
        assertThat(unico(uso).item()).isEqualTo(-1);
        assertThat(unico(desfazer(uso.id())).item()).isEqualTo(1);
        assertThat(quantidade(pocao)).isEqualTo(3);

        autenticar(mestre);
        assertThat(unico(usar(pocao, 5)).item()).isEqualTo(5);
        assertThat(quantidade(pocao)).isEqualTo(8);
    }

    @Test
    @DisplayName("Só consumíveis, munição e itens sem catálogo aparecem na sessão; rascunho não lista nada")
    void listaDaSessao() {
        Long pocao = item("Poção", 2, CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO);
        Long flecha = item("Flecha de teste", 20, CategoriaItem.ARMA, SubcategoriaItem.MUNICAO);
        item("Espada", 1, CategoriaItem.ARMA, SubcategoriaItem.ESPADA);
        Long corda = semCatalogo("Corda", 1, BigDecimal.ONE);

        assertThat(vidaService.getEstadoCombate(fichaId).itens()).extracting(ItemEstadoResponse::id)
                .containsExactlyInAnyOrder(pocao, flecha, corda);

        status("RASCUNHO");
        assertThat(vidaService.getEstadoCombate(fichaId).itens()).isEmpty();
    }

    @Test
    @DisplayName("Ficha de outro é negada; rascunho, morta e item removido voltam com motivo")
    void recusas() {
        Long pocao = item("Poção", 3, CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO);
        AcaoSessaoRequest uso = usar(pocao, -1);
        unico(uso);

        autenticar(outroJogador);
        assertThatThrownBy(() -> unico(usar(pocao, -1))).isInstanceOf(ForbiddenException.class);
        autenticar(mestre);
        assertThat(unico(usar(pocao, 1)).item()).isEqualTo(1);
        autenticar(jogador);

        status("RASCUNHO");
        assertThat(unico(usar(pocao, -1)).motivo()).isEqualTo("Este personagem ainda é rascunho.");
        assertThat(unico(desfazer(uso.id())).motivo()).isEqualTo("Este personagem ainda é rascunho.");
        status("MORTA");
        assertThat(unico(usar(pocao, -1)).motivo()).isEqualTo("Esta ficha está morta e não recebe mudanças.");
        status("COMPLETA");
        assertThat(quantidade(pocao)).isEqualTo(3);

        itemService.removerItem(fichaId, pocao, mestre.getId());
        sincronizar();
        assertThat(unico(usar(pocao, -1)).motivo()).isEqualTo("Esse item não está mais na mochila.");
        assertThat(unico(desfazer(uso.id())).motivo()).isEqualTo("Esse item não está mais na mochila.");
    }

    @Test
    @DisplayName("Item de outra ficha não é alcançado")
    void itemDeOutraFicha() {
        autenticar(mestre);
        Long outra = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Outro", outroJogador.getId(), null, null, null, null, null, false)).getId();
        Long alheio = semCatalogoNa(outra, "Tocha", 4, BigDecimal.ONE);
        autenticar(jogador);

        assertThat(unico(usar(alheio, -1)).motivo()).isEqualTo("Esse item não está mais na mochila.");
        assertThat(quantidade(alheio)).isEqualTo(4);
    }

    @Test
    @DisplayName("Valor zero, fora do limite ou sem item é erro do pedido")
    void valorInvalido() {
        Long pocao = item("Poção", 3, CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO);

        for (AcaoSessaoRequest acao : List.of(usar(pocao, 0), usar(pocao, -1000), usar(pocao, 1000), usar(null, -1))) {
            assertThatThrownBy(() -> unico(acao)).isInstanceOf(BusinessException.class);
        }
        assertThat(quantidade(pocao)).isEqualTo(3);
    }

    @Test
    @DisplayName("Usar item equipado não muda nenhum total nem desequipa")
    void equipadoNaoMudaTotais() {
        autenticar(mestre);
        ItemConfig config = config("Amuleto", CategoriaItem.ACESSORIO, SubcategoriaItem.AMULETO);
        entityManager.persist(ItemEfeito.builder().itemConfig(config)
                .tipoEfeito(TipoItemEfeito.BONUS_VIDA).valorFixo(5).build());
        sincronizar();
        Long amuleto = adicionar(fichaId, config, 2);
        itemService.equiparItem(fichaId, amuleto, mestre.getId());
        sincronizar();
        List<String> antes = numeros();

        assertThat(unico(usar(amuleto, -2)).item()).isEqualTo(-2);

        assertThat(numeros()).isEqualTo(antes);
        assertThat(jdbc.queryForObject("SELECT equipado FROM ficha_itens WHERE id = ?", Boolean.class, amuleto))
                .isTrue();
    }

    @Test
    @DisplayName("Repor e usar mudam o peso e recalculam a penalidade na mesma resposta")
    void pesoRecalcula() {
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        int limite = cargaService.limite(fichaId).intValue();
        Long pedra = semCatalogo("Pedra", 1, BigDecimal.ONE);
        List<String> leve = numeros();

        AcaoSessaoRequest repor = usar(pedra, limite);
        var pesado = aplicar(repor);
        assertThat(pesado.estado().carga().faixa()).isNotNull();
        sincronizar();
        assertThat(numeros()).isNotEqualTo(leve);

        var volta = aplicar(desfazer(repor.id()));
        assertThat(volta.estado().carga().faixa()).isNull();
        sincronizar();
        assertThat(numeros()).isEqualTo(leve);
    }

    @Test
    @DisplayName("Penalidade de vida por peso não é anunciada como dano de quem usou um item")
    void pesoNaoViraDano() {
        autenticar(mestre);
        regrasService.salvarFaixasDeCarga(jogo.getId(), new FaixasCargaRequest(List.of(new FaixasCargaRequest.Faixa(
                100, List.of(new FaixasCargaRequest.Penalidade(AlvoEfeito.VIDA, null, 2))))));
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", fichaId);
        int limite = cargaService.limite(fichaId).intValue();
        Long pedra = semCatalogo("Pedra", 1, BigDecimal.ONE);
        clearInvocations(eventos);

        var pesado = aplicar(usar(pedra, limite));

        assertThat(pesado.estado().carga().faixa()).isNotNull();
        verify(eventos).ficha(any(), eq(Parte.ITENS), eq("repôs Pedra"));
        verify(eventos, never()).ficha(any(), eq(Parte.ESTADO), anyString());
    }

    // ==================== APOIO ====================

    private Long item(String nome, int quantidade, CategoriaItem categoria, SubcategoriaItem subcategoria) {
        autenticar(mestre);
        Long id = adicionar(fichaId, config(nome, categoria, subcategoria), quantidade);
        autenticar(jogador);
        return id;
    }

    private ItemConfig config(String nome, CategoriaItem categoria, SubcategoriaItem subcategoria) {
        TipoItemConfig tipo = TipoItemConfig.builder().jogo(jogo).nome("Tipo " + nome).categoria(categoria)
                .subcategoria(subcategoria).requerDuasMaos(false).ordemExibicao(90).build();
        entityManager.persist(tipo);
        ItemConfig config = ItemConfig.builder().jogo(jogo).nome(nome).raridade(raridade).tipo(tipo)
                .peso(BigDecimal.ZERO).nivelMinimo(1).ordemExibicao(90).build();
        entityManager.persist(config);
        return config;
    }

    private Long adicionar(Long ficha, ItemConfig config, int quantidade) {
        FichaItem item = FichaItem.builder().ficha(entityManager.find(Ficha.class, ficha)).itemConfig(config)
                .nome(config.getNome()).quantidade(quantidade).build();
        entityManager.persist(item);
        sincronizar();
        return item.getId();
    }

    private Long semCatalogo(String nome, int quantidade, BigDecimal peso) {
        return semCatalogoNa(fichaId, nome, quantidade, peso);
    }

    private Long semCatalogoNa(Long ficha, String nome, int quantidade, BigDecimal peso) {
        FichaItem item = FichaItem.builder().ficha(entityManager.find(Ficha.class, ficha))
                .nome(nome).quantidade(quantidade).peso(peso).build();
        entityManager.persist(item);
        sincronizar();
        return item.getId();
    }

    private List<String> numeros() {
        return jdbc.queryForList("""
                SELECT CONCAT('atributo ', atributo_config_id, '=', total) FROM ficha_atributos WHERE ficha_id = ?
                UNION ALL SELECT CONCAT('bonus ', bonus_config_id, '=', total) FROM ficha_bonus WHERE ficha_id = ?
                UNION ALL SELECT CONCAT('vida=', vida_total) FROM ficha_vida WHERE ficha_id = ?
                """, String.class, fichaId, fichaId, fichaId).stream().sorted().toList();
    }

    private AcoesSessaoResponse aplicar(AcaoSessaoRequest... acoes) {
        AcoesSessaoResponse resposta = vidaService.aplicarAcoes(fichaId, List.of(acoes));
        entityManager.flush();
        return resposta;
    }

    private ResultadoAcaoResponse unico(AcaoSessaoRequest acao) {
        return aplicar(acao).resultados().getFirst();
    }

    private static AcaoSessaoRequest usar(Long itemId, int valor) {
        return new AcaoSessaoRequest(UUID.randomUUID().toString(), TipoAcaoSessao.ITEM, valor, null, null, itemId);
    }

    private static AcaoSessaoRequest desfazer(String alvo) {
        return new AcaoSessaoRequest(UUID.randomUUID().toString(), TipoAcaoSessao.DESFAZER, null, null, alvo);
    }

    private int quantidade(Long itemId) {
        entityManager.flush();
        return jdbc.queryForObject("SELECT quantidade FROM ficha_itens WHERE id = ?", Integer.class, itemId);
    }

    private void status(String status) {
        entityManager.flush();
        jdbc.update("UPDATE fichas SET status = ? WHERE id = ?", status, fichaId);
        entityManager.clear();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private void participar(Usuario usuario) {
        entityManager.persist(JogoParticipante.builder().jogo(jogo).usuario(usuario)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder().nome(role).email(id + "@test.com")
                .provider("google").providerId(id).role(role).build());
    }

    private void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }
}
