package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemEfeitoMapper;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoDuplicacaoService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Efeito de fórmula e de dado em item")
class ItemEfeitoServiceIntegrationTest {

    @Autowired private ItemEfeitoService service;
    @Autowired private ItemEfeitoMapper mapper;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;

    private Jogo jogo;
    private Long itemId;
    private Long forca;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder().nome("Mestre").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Efeitos " + id).build());
        itemId = item("Anel de teste").getId();
        forca = entityManager.createQuery(
                        "select a.id from AtributoConfig a where a.jogo.id = :j and a.abreviacao = 'FOR'", Long.class)
                .setParameter("j", jogo.getId()).getSingleResult();
    }

    @Test
    @DisplayName("Fórmula aceita nivel e siglas, com exatamente um alvo, e zera os campos dos outros tipos")
    void formulaValida() {
        ItemEfeito efeito = service.adicionarEfeito(itemId, formula("nivel * 2 + for", null, AlvoEfeito.VIDA));

        assertThat(efeito.getAlvoFormula()).isEqualTo(AlvoEfeito.VIDA);
        assertThat(efeito.getValorFixo()).isNull();
        assertThat(efeito.getDadoFaces()).isNull();
        assertThat(mapper.toResponse(efeito).problema()).isNull();

        ItemEfeito trocado = service.atualizarEfeito(itemId, efeito.getId(), new ItemEfeitoRequest(
                TipoItemEfeito.BONUS_VIDA, null, null, null, 3, "nivel", null, AlvoEfeito.VIDA, "Fogo", 6, 2));
        assertThat(trocado.getFormula()).isNull();
        assertThat(trocado.getAlvoFormula()).isNull();
        assertThat(trocado.getDadoNome()).isNull();
        assertThat(trocado.getDadoFaces()).isNull();
        assertThat(trocado.getDadoQuantidade()).isNull();
    }

    @Test
    @DisplayName("Sem alvo, com dois alvos, sigla inexistente, total ou faces fora dão 422")
    void recusas() {
        for (ItemEfeitoRequest request : List.of(
                formula("nivel", null, null),
                formula("nivel", forca, AlvoEfeito.VIDA),
                formula("nivel", null, AlvoEfeito.AMEACA),
                formula("XYZ + 1", null, AlvoEfeito.VIDA),
                formula("total", null, AlvoEfeito.VIDA),
                formula("base", null, AlvoEfeito.VIDA),
                formula("nivel +", null, AlvoEfeito.VIDA),
                dado(null, 1), dado(1, 1), dado(101, 1), dado(6, 0), dado(6, 21))) {
            assertThat(org.assertj.core.api.Assertions.catchThrowable(
                    () -> service.adicionarEfeito(itemId, request)))
                    .as(request.toString()).isInstanceOf(BusinessException.class);
        }
        assertThat(service.listarEfeitos(itemId)).isEmpty();
    }

    @Test
    @DisplayName("Dado não pede valor fixo e a quantidade em branco vale 1")
    void dadoValido() {
        ItemEfeito efeito = service.adicionarEfeito(itemId, dado(6, null));

        assertThat(efeito.getDadoQuantidade()).isEqualTo(1);
        assertThat(efeito.getValorFixo()).isNull();
    }

    @Test
    @DisplayName("Registro antigo incompleto volta com o problema escrito")
    void registroAntigo() {
        ItemConfig item = entityManager.find(ItemConfig.class, itemId);
        ItemEfeito semAlvo = antigo(item, TipoItemEfeito.FORMULA_CUSTOMIZADA, "nivel", null);
        ItemEfeito comTotal = antigo(item, TipoItemEfeito.FORMULA_CUSTOMIZADA, "total + 1", AlvoEfeito.VIDA);
        ItemEfeito semFaces = antigo(item, TipoItemEfeito.EFEITO_DADO, null, null);

        assertThat(List.of(semAlvo, comTotal, semFaces)).extracting(e -> mapper.toResponse(e).problema())
                .containsExactly("Falta escolher onde a fórmula soma.", "A fórmula usa uma sigla que não existe.",
                        "Falta informar as faces do dado.");
    }

    @Test
    @DisplayName("Duplicar o jogo e exportar e importar levam os campos novos; arquivo antigo entra com o problema")
    void copias() {
        service.adicionarEfeito(itemId, formula("nivel * 2", null, AlvoEfeito.ESSENCIA));
        service.adicionarEfeito(itemId, new ItemEfeitoRequest(
                TipoItemEfeito.EFEITO_DADO, null, null, null, null, null, null, null, "Fogo", 6, 2));
        antigo(entityManager.find(ItemConfig.class, itemId), TipoItemEfeito.FORMULA_CUSTOMIZADA, "total + base", null);
        antigo(entityManager.find(ItemConfig.class, itemId), TipoItemEfeito.EFEITO_DADO, null, null);
        sincronizar();

        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();
        conferirCampos(copia);

        var arquivo = exportService.exportar(jogo.getId());
        Long importado = jogoService.criarJogo(CriarJogoRequest.builder()
                .nome("Importado " + UUID.randomUUID()).build()).getId();
        sincronizar();
        exportService.importar(importado, new ConfigImportRequest(
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), null, null, arquivo.raridades(), arquivo.tiposItem(),
                arquivo.itens().stream().filter(i -> i.nome().equals("Anel de teste")).toList(), null, null, null));
        sincronizar();
        conferirCampos(importado);
    }

    private void conferirCampos(Long jogoId) {
        List<ItemEfeito> efeitos = entityManager.createQuery(
                        "select e from ItemEfeito e where e.itemConfig.jogo.id = :j "
                                + "and e.itemConfig.nome = 'Anel de teste' order by e.id", ItemEfeito.class)
                .setParameter("j", jogoId).getResultList();
        assertThat(efeitos).extracting(ItemEfeito::getFormula, ItemEfeito::getAlvoFormula, ItemEfeito::getDadoNome,
                        ItemEfeito::getDadoFaces, ItemEfeito::getDadoQuantidade)
                .containsExactlyInAnyOrder(
                        tuple("nivel * 2", AlvoEfeito.ESSENCIA, null, null, null),
                        tuple(null, null, "Fogo", 6, 2),
                        tuple("total + base", null, null, null, null),
                        tuple(null, null, null, null, null));
    }

    private ItemEfeito antigo(ItemConfig item, TipoItemEfeito tipo, String formula, AlvoEfeito alvo) {
        ItemEfeito efeito = ItemEfeito.builder().itemConfig(item).tipoEfeito(tipo).formula(formula)
                .alvoFormula(alvo).build();
        entityManager.persist(efeito);
        return efeito;
    }

    private static ItemEfeitoRequest formula(String formula, Long atributo, AlvoEfeito alvo) {
        return new ItemEfeitoRequest(TipoItemEfeito.FORMULA_CUSTOMIZADA, atributo, null, null, null, formula,
                null, alvo, null, null, null);
    }

    private static ItemEfeitoRequest dado(Integer faces, Integer quantidade) {
        return new ItemEfeitoRequest(TipoItemEfeito.EFEITO_DADO, null, null, null, null, null,
                null, null, null, faces, quantidade);
    }

    private ItemConfig item(String nome) {
        RaridadeItemConfig raridade = RaridadeItemConfig.builder().jogo(jogo).nome("Raridade " + nome)
                .cor("#999999").ordemExibicao(90).podeJogadorAdicionar(true).build();
        entityManager.persist(raridade);
        TipoItemConfig tipo = TipoItemConfig.builder().jogo(jogo).nome("Tipo " + nome)
                .categoria(CategoriaItem.ACESSORIO).requerDuasMaos(false).ordemExibicao(90).build();
        entityManager.persist(tipo);
        ItemConfig item = ItemConfig.builder().jogo(jogo).nome(nome).raridade(raridade).tipo(tipo)
                .peso(java.math.BigDecimal.ZERO).nivelMinimo(1).ordemExibicao(90).build();
        entityManager.persist(item);
        return item;
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
