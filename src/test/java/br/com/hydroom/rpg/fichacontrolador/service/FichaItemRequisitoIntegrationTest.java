package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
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
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Requisito só bloqueia equipar")
class FichaItemRequisitoIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itemService;
    @Autowired private FichaItemDetalhes detalhes;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;
    private Long forcaId;
    private RaridadeItemConfig raridade;
    private TipoItemConfig tipo;

    @BeforeEach
    void montar() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Requisito " + UUID.randomUUID()).build());
        entityManager.persist(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false)).getId();
        raridade = RaridadeItemConfig.builder().jogo(jogo).nome("Raridade de requisito").cor("#999999")
                .ordemExibicao(90).podeJogadorAdicionar(true).build();
        entityManager.persist(raridade);
        tipo = TipoItemConfig.builder().jogo(jogo).nome("Tipo de requisito").categoria(CategoriaItem.ACESSORIO)
                .requerDuasMaos(false).ordemExibicao(90).build();
        entityManager.persist(tipo);
        forcaId = entityManager.createQuery(
                        "select a.id from AtributoConfig a where a.jogo.id = :j and a.abreviacao = 'FOR'", Long.class)
                .setParameter("j", jogo.getId()).getSingleResult();
        forca(5);
    }

    @Test
    @DisplayName("Receber item acima do nível é permitido; equipar dá o motivo e não muda nada")
    void adicionaMasNaoEquipa() {
        ItemConfig coroa = config("Coroa", 7, 0);
        autenticar(jogador);
        Long item = itemService.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(coroa.getId(), 1, null, false), jogador.getId()).getId();
        sincronizar();
        List<Integer> antes = totais();

        for (Usuario quem : List.of(jogador, mestre)) {
            autenticar(quem);
            assertThatThrownBy(() -> itemService.equiparItem(fichaId, item, quem.getId()))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Não dá para equipar Coroa: Precisa do nível 7. Você está no 1.");
        }
        sincronizar();
        assertThat(equipado(item)).isFalse();
        assertThat(totais()).isEqualTo(antes);
        assertThat(resposta(item)).satisfies(r -> {
            assertThat(r.podeEquipar()).isFalse();
            assertThat(r.motivos()).containsExactly("Precisa do nível 7. Você está no 1.");
        });
    }

    @Test
    @DisplayName("Item que dá o atributo exigido não se habilita sozinho; atendendo, equipa")
    void naoSeHabilitaSozinho() {
        ItemConfig manopla = config("Manopla", 1, 3);
        entityManager.persist(ItemRequisito.builder().itemConfig(entityManager.find(ItemConfig.class, manopla.getId()))
                .tipo(TipoRequisito.ATRIBUTO).alvo("FOR").valorMinimo(total() + 1).build());
        sincronizar();
        Long item = adicionar(manopla);

        assertThatThrownBy(() -> itemService.equiparItem(fichaId, item, mestre.getId()))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Força");

        forca(6);
        itemService.equiparItem(fichaId, item, mestre.getId());
        sincronizar();
        assertThat(equipado(item)).isTrue();
    }

    @Test
    @DisplayName("Deixar de atender mantém equipado e o bônus, com aviso; equipar de novo não dá erro")
    void deixaDeAtender() {
        ItemConfig manopla = config("Manopla", 1, 3);
        int minimo = total();
        entityManager.persist(ItemRequisito.builder().itemConfig(entityManager.find(ItemConfig.class, manopla.getId()))
                .tipo(TipoRequisito.ATRIBUTO).alvo("FOR").valorMinimo(minimo).build());
        sincronizar();
        Long item = adicionar(manopla);
        itemService.equiparItem(fichaId, item, mestre.getId());
        sincronizar();
        assertThat(resposta(item).podeEquipar()).isTrue();
        assertThat(resposta(item).motivos()).isEmpty();

        forca(0);
        assertThat(equipado(item)).isTrue();
        assertThat(total()).isEqualTo(minimo - 5 + 3);
        assertThat(resposta(item).motivos()).containsExactly("Precisa de Força " + minimo + ". Você tem " + total() + ".");

        itemService.equiparItem(fichaId, item, mestre.getId());
        sincronizar();
        assertThat(equipado(item)).isTrue();
    }

    @Test
    @DisplayName("Item sem catálogo não tem requisito")
    void semCatalogo() {
        FichaItem solto = FichaItem.builder().ficha(entityManager.find(Ficha.class, fichaId))
                .nome("Colar").peso(BigDecimal.ZERO).build();
        entityManager.persist(solto);
        sincronizar();

        assertThat(resposta(solto.getId()).podeEquipar()).isTrue();
        assertThat(resposta(solto.getId()).motivos()).isEmpty();
        itemService.equiparItem(fichaId, solto.getId(), mestre.getId());
    }

    // ==================== APOIO ====================

    private ItemConfig config(String nome, int nivelMinimo, int forcaDoItem) {
        ItemConfig config = ItemConfig.builder().jogo(entityManager.find(Jogo.class, jogo.getId())).nome(nome)
                .raridade(entityManager.find(RaridadeItemConfig.class, raridade.getId()))
                .tipo(entityManager.find(TipoItemConfig.class, tipo.getId()))
                .peso(BigDecimal.ZERO).nivelMinimo(nivelMinimo).ordemExibicao(90).build();
        entityManager.persist(config);
        if (forcaDoItem != 0) {
            entityManager.persist(ItemEfeito.builder().itemConfig(config).tipoEfeito(TipoItemEfeito.BONUS_ATRIBUTO)
                    .atributoAlvo(entityManager.find(AtributoConfig.class, forcaId)).valorFixo(forcaDoItem).build());
        }
        sincronizar();
        return config;
    }

    private Long adicionar(ItemConfig config) {
        Long id = itemService.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(config.getId(), 1, null, false), mestre.getId()).getId();
        sincronizar();
        return id;
    }

    private void forca(int base) {
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = ? WHERE ficha_id = ? AND atributo_config_id = ?",
                base, fichaId, forcaId);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
    }

    private int total() {
        return jdbc.queryForObject("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                Integer.class, fichaId, forcaId);
    }

    private List<Integer> totais() {
        return jdbc.queryForList("SELECT total FROM ficha_atributos WHERE ficha_id = ? ORDER BY atributo_config_id",
                Integer.class, fichaId);
    }

    private boolean equipado(Long itemId) {
        return jdbc.queryForObject("SELECT equipado FROM ficha_itens WHERE id = ?", Boolean.class, itemId);
    }

    private FichaItemResponse resposta(Long itemId) {
        sincronizar();
        return detalhes.responder(entityManager.find(FichaItem.class, itemId));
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

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
