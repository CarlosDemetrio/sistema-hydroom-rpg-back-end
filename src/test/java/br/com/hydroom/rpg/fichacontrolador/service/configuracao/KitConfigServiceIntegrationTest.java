package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.KitConfigResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.KitConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitItem;
import br.com.hydroom.rpg.fichacontrolador.model.RaridadeItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.TipoItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.KitConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RaridadeItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.TipoItemConfigRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Kits de aventureiro")
class KitConfigServiceIntegrationTest
        extends BaseConfiguracaoServiceIntegrationTest<KitConfig, KitConfigService, KitConfigRepository> {

    @PersistenceContext private EntityManager entityManager;
    @Autowired private KitConfigService kitService;
    @Autowired private KitConfigRepository kitRepository;
    @Autowired private KitConfigMapper mapper;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private ItemConfigService itemService;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private TipoItemConfigRepository tipoRepository;

    @Override
    protected KitConfigService getService() {
        return kitService;
    }

    @Override
    protected KitConfigRepository getRepository() {
        return kitRepository;
    }

    @Override
    protected KitConfig criarConfiguracaoValida(Jogo jogo) {
        String nome = "Kit " + getUniqueSuffix();
        return kit(jogo, nome, peca(item(jogo, "Peça de " + nome, "1.50", 10), 2));
    }

    @Override
    protected KitConfig criarConfiguracaoComNomeDuplicado(Jogo jogo, KitConfig existente) {
        return kit(jogo, existente.getNome(), peca(item(jogo, "Outra " + getUniqueSuffix(), "1.00", 1), 1));
    }

    @Override
    protected void atualizarCamposParaTeste(KitConfig kit) {
        kit.setNome("Kit renomeado");
        kit.setDescricao("Outra descrição");
    }

    @Override
    protected void verificarCamposAtualizados(KitConfig kit) {
        assertThat(kit.getNome()).isEqualTo("Kit renomeado");
        assertThat(kit.getDescricao()).isEqualTo("Outra descrição");
    }

    @Test
    @DisplayName("Peso e preço são a soma das peças; mudar o preço de uma muda o do kit")
    void totaisCalculados() {
        ItemConfig corda = item(jogo, "Corda", "1.50", 10);
        ItemConfig tocha = item(jogo, "Tocha", "0.20", 1);
        KitConfig kit = kitService.criar(kit(jogo, "Exploração", peca(corda, 2), peca(tocha, 5)));

        KitConfigResponse resposta = mapper.toResponse(kit);
        assertThat(resposta.pesoTotal()).isEqualByComparingTo("4.00");
        assertThat(resposta.valorTotal()).isEqualTo(25L);
        assertThat(resposta.jogadorPodeAbrir()).isTrue();
        assertThat(resposta.pecas()).extracting(KitConfigResponse.Peca::nome).containsExactly("Corda", "Tocha");

        corda.setValor(100);
        assertThat(mapper.toResponse(kit).valorTotal()).isEqualTo(205L);
        corda.setValor(null);
        assertThat(mapper.toResponse(kit).valorTotal()).isNull();
        corda.getRaridade().setPodeJogadorAdicionar(false);
        assertThat(mapper.toResponse(kit).jogadorPodeAbrir()).isFalse();
    }

    @Test
    @DisplayName("Na edição, sem peças mantém; com peças, substitui")
    void pecasNaEdicao() {
        ItemConfig corda = item(jogo, "Corda", "1.50", 10);
        ItemConfig tocha = item(jogo, "Tocha", "0.20", 1);
        ItemConfig mochila = item(jogo, "Mochila", "0.60", 5);
        Long id = kitService.criar(kit(jogo, "Exploração", peca(corda, 2), peca(tocha, 5))).getId();

        KitConfig semPecas = KitConfig.builder().jogo(jogo).descricao("Nova").pecas(null).build();
        assertThat(kitService.atualizar(id, semPecas).getPecas()).hasSize(2);

        KitConfig comPecas = KitConfig.builder().jogo(jogo)
                .pecas(new ArrayList<>(List.of(peca(mochila, 1), peca(corda, 3)))).build();
        assertThat(mapper.toResponse(kitService.atualizar(id, comPecas)).pecas())
                .extracting(KitConfigResponse.Peca::nome, KitConfigResponse.Peca::quantidade)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Mochila", 1),
                        org.assertj.core.groups.Tuple.tuple("Corda", 3));
    }

    @Test
    @DisplayName("Item repetido, kit sem peça, mais de 40 e quantidade fora de 1 a 99 são recusados")
    void pecasInvalidas() {
        ItemConfig corda = item(jogo, "Corda", "1.50", 10);
        List<KitItem> demais = new ArrayList<>();
        for (int i = 0; i < 41; i++) {
            demais.add(peca(item(jogo, "Item " + i, "0.10", 1), 1));
        }

        for (KitConfig invalido : List.of(
                kit(jogo, "Repetido", peca(corda, 1), peca(corda, 2)),
                kit(jogo, "Vazio"),
                kit(jogo, "Zero", peca(corda, 0)),
                kit(jogo, "Cem", peca(corda, 100)),
                kit(jogo, "Demais", demais.toArray(KitItem[]::new)))) {
            assertThatThrownBy(() -> kitService.criar(invalido)).as(invalido.getNome())
                    .isInstanceOf(ValidationException.class);
        }
    }

    @Test
    @DisplayName("Item de outro jogo é 404; item usado em kit não se exclui, e a mensagem diz o kit")
    void itemDeOutroJogoEItemEmUso() {
        ItemConfig alheio = item(outroJogo, "Alheio", "1.00", 1);
        assertThatThrownBy(() -> kitService.criar(kit(jogo, "Misturado", peca(alheio, 1))))
                .isInstanceOf(ResourceNotFoundException.class);

        ItemConfig corda = item(jogo, "Corda", "1.50", 10);
        kitService.criar(kit(jogo, "Exploração", peca(corda, 1)));
        assertThatThrownBy(() -> itemService.deletar(corda.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("1 kit (Exploração)");
    }

    @Test
    @DisplayName("Cadastrar de novo o nome de um kit excluído restaura com as peças novas")
    void restaurarExcluido() {
        ItemConfig corda = item(jogo, "Corda", "1.50", 10);
        ItemConfig tocha = item(jogo, "Tocha", "0.20", 1);
        Long id = kitService.criar(kit(jogo, "Exploração", peca(corda, 1))).getId();
        kitService.deletar(id);
        // Como num pedido novo: nada do kit antigo fica na memória
        entityManager.flush();
        entityManager.clear();
        jogo = jogoRepository.findById(jogo.getId()).orElseThrow();
        tocha = itemRepository.findById(tocha.getId()).orElseThrow();

        KitConfig deNovo = kitService.criar(kit(jogo, "Exploração", peca(tocha, 4)));

        assertThat(deNovo.getId()).isEqualTo(id);
        assertThat(deNovo.getPecas()).extracting(p -> p.getItemConfig().getNome()).containsExactly("Tocha");
    }

    @Test
    @DisplayName("Item excluído por fora some do kit sem derrubar a lista")
    void itemExcluidoPorFora() {
        ItemConfig corda = item(jogo, "Corda", "1.50", 10);
        ItemConfig tocha = item(jogo, "Tocha", "0.20", 1);
        kitService.criar(kit(jogo, "Exploração", peca(corda, 1), peca(tocha, 1)));
        entityManager.flush();
        entityManager.createNativeQuery("update item_configs set deleted_at = current_timestamp where id = ?1")
                .setParameter(1, tocha.getId()).executeUpdate();
        entityManager.clear();

        assertThat(kitService.listar(jogo.getId())).extracting(mapper::toResponse).singleElement()
                .satisfies(k -> assertThat(k.pecas()).extracting(KitConfigResponse.Peca::nome)
                        .containsExactly("Corda"));
    }

    @Test
    @DisplayName("Preço total acima do limite do inteiro sai certo")
    void totalGrande() {
        ItemConfig coroa = item(jogo, "Coroa", "1.00", 50_000_000);

        KitConfig kit = kitService.criar(kit(jogo, "Tesouro", peca(coroa, 99)));

        assertThat(mapper.toResponse(kit).valorTotal()).isEqualTo(4_950_000_000L);
    }

    @Test
    @DisplayName("Kit que ficou sem nenhuma peça não aparece como 'jogador pode abrir'")
    void semPecaValida() {
        ItemConfig tocha = item(jogo, "Tocha", "0.20", 1);
        kitService.criar(kit(jogo, "Luz", peca(tocha, 1)));
        entityManager.flush();
        entityManager.createNativeQuery("update item_configs set deleted_at = current_timestamp where id = ?1")
                .setParameter(1, tocha.getId()).executeUpdate();
        entityManager.clear();

        assertThat(kitService.listar(jogo.getId())).extracting(mapper::toResponse).singleElement()
                .satisfies(k -> {
                    assertThat(k.pecas()).isEmpty();
                    assertThat(k.jogadorPodeAbrir()).isFalse();
                });
    }

    private KitConfig kit(Jogo dono, String nome, KitItem... pecas) {
        KitConfig kit = KitConfig.builder().jogo(dono).nome(nome).ordemExibicao(1)
                .pecas(new ArrayList<>(Arrays.asList(pecas))).build();
        kit.getPecas().forEach(p -> p.setKit(kit));
        return kit;
    }

    private static KitItem peca(ItemConfig item, int quantidade) {
        return KitItem.builder().itemConfig(item).quantidade(quantidade).build();
    }

    private ItemConfig item(Jogo dono, String nome, String peso, Integer valor) {
        RaridadeItemConfig raridade = raridadeRepository.save(RaridadeItemConfig.builder().jogo(dono)
                .nome("Comum " + getUniqueSuffix()).cor("#999999").ordemExibicao(1).podeJogadorAdicionar(true).build());
        TipoItemConfig tipo = tipoRepository.save(TipoItemConfig.builder().jogo(dono)
                .nome("Tipo " + getUniqueSuffix()).categoria(CategoriaItem.AVENTURA).requerDuasMaos(false)
                .ordemExibicao(1).build());
        return itemRepository.save(ItemConfig.builder().jogo(dono).nome(nome).raridade(raridade).tipo(tipo)
                .peso(new BigDecimal(peso)).valor(valor).nivelMinimo(1).ordemExibicao(1).build());
    }
}
