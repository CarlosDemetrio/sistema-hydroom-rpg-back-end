package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaPreviewRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("FichaPreviewService - preview sem mudanças igual ao gravado")
class FichaPreviewServiceIntegrationTest {

    @Autowired private FichaPreviewService previewService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService fichaItemService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoConfigRepository;
    @Autowired private ConfiguracaoAptidaoRepository aptidaoConfigRepository;
    @Autowired private BonusConfigRepository bonusConfigRepository;
    @Autowired private MembroCorpoConfigRepository membroConfigRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaAtributoRepository fichaAtributoRepository;
    @Autowired private FichaAptidaoRepository fichaAptidaoRepository;
    @Autowired private FichaBonusRepository fichaBonusRepository;
    @Autowired private FichaVidaRepository fichaVidaRepository;
    @Autowired private FichaVidaMembroRepository fichaVidaMembroRepository;
    @Autowired private FichaEssenciaRepository fichaEssenciaRepository;
    @Autowired private FichaAmeacaRepository fichaAmeacaRepository;
    @Autowired private EntityManager em;

    @Test
    @DisplayName("simular(id, {}) devolve os totais gravados com raça, classe, vantagem e item equipado")
    void previewVazioIgualAoGravado() {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre " + sufixo).email(sufixo + "@test.com")
                .provider("google").providerId(sufixo).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null));
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + sufixo).build());

        AtributoConfig atributo = atributoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        AptidaoConfig aptidao = aptidaoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        BonusConfig bonus = bonusConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);
        MembroCorpoConfig membro = membroConfigRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(0);

        Raca raca = Raca.builder().jogo(jogo).nome("Raça " + sufixo).build();
        em.persist(raca);
        em.persist(RacaBonusAtributo.builder().raca(raca).atributo(atributo).bonus(2).build());

        ClassePersonagem classe = ClassePersonagem.builder().jogo(jogo).nome("Classe " + sufixo).build();
        em.persist(classe);
        em.persist(ClasseBonus.builder().classe(classe).bonus(bonus).valorPorNivel(new BigDecimal("3")).build());
        em.persist(ClasseAptidaoBonus.builder().classe(classe).aptidao(aptidao).bonus(4).build());

        VantagemConfig vantagem = VantagemConfig.builder()
                .jogo(jogo).nome("Vantagem " + sufixo).formulaCusto("1").build();
        em.persist(vantagem);
        em.persist(efeito(vantagem, TipoEfeito.BONUS_ATRIBUTO).atributoAlvo(atributo)
                .valorFixo(BigDecimal.valueOf(3)).build());
        em.persist(efeito(vantagem, TipoEfeito.BONUS_DERIVADO).bonusAlvo(bonus)
                .valorFixo(BigDecimal.valueOf(5)).build());
        em.persist(efeito(vantagem, TipoEfeito.BONUS_VIDA).valorFixo(BigDecimal.valueOf(6)).build());
        em.persist(efeito(vantagem, TipoEfeito.BONUS_VIDA_MEMBRO).membroAlvo(membro)
                .valorFixo(BigDecimal.valueOf(7)).build());
        em.persist(efeito(vantagem, TipoEfeito.BONUS_ESSENCIA).valorFixo(BigDecimal.valueOf(8)).build());

        RaridadeItemConfig raridade = RaridadeItemConfig.builder().jogo(jogo).nome("Rara " + sufixo)
                .cor("#9d9d9d").ordemExibicao(90).podeJogadorAdicionar(true).build();
        em.persist(raridade);
        TipoItemConfig tipo = TipoItemConfig.builder().jogo(jogo).nome("Tipo " + sufixo)
                .categoria(CategoriaItem.ARMA).requerDuasMaos(false).ordemExibicao(90).build();
        em.persist(tipo);
        ItemConfig item = ItemConfig.builder().jogo(jogo).nome("Item " + sufixo).raridade(raridade).tipo(tipo)
                .peso(BigDecimal.ONE).nivelMinimo(1).ordemExibicao(90).build();
        em.persist(item);
        em.persist(ItemEfeito.builder().itemConfig(item).tipoEfeito(TipoItemEfeito.BONUS_ATRIBUTO)
                .atributoAlvo(atributo).valorFixo(9).build());
        em.persist(ItemEfeito.builder().itemConfig(item).tipoEfeito(TipoItemEfeito.BONUS_VIDA)
                .valorFixo(10).build());
        em.persist(ItemEfeito.builder().itemConfig(item).tipoEfeito(TipoItemEfeito.BONUS_ESSENCIA)
                .valorFixo(11).build());
        em.persist(ItemEfeito.builder().itemConfig(item).tipoEfeito(TipoItemEfeito.BONUS_DERIVADO)
                .bonusAlvo(bonus).valorFixo(12).build());
        em.flush();
        em.clear();

        Long id = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Ficha " + sufixo,
                null, raca.getId(), classe.getId(), null, null, null, false)).getId();
        em.persist(FichaVantagem.builder().ficha(em.getReference(Ficha.class, id))
                .vantagemConfig(em.getReference(VantagemConfig.class, vantagem.getId()))
                .nivelAtual(1).custoPago(1).build());
        fichaAtributoRepository.findByFichaIdWithConfig(id).forEach(a -> a.setBase(5));
        em.flush();
        em.clear();
        FichaItem fichaItem = fichaItemService.adicionarItem(id,
                new FichaItemAdicionarRequest(item.getId(), 1, null, false), mestre.getId());
        em.flush();
        em.clear();
        fichaItemService.equiparItem(id, fichaItem.getId(), mestre.getId());
        em.flush();
        em.clear();

        FichaPreviewResponse preview = previewService.simular(id, new FichaPreviewRequest(null, null, null));
        em.clear();

        Ficha ficha = fichaRepository.findById(id).orElseThrow();
        assertThat(preview.nivel()).isEqualTo(ficha.getNivel());
        assertThat(preview.xp()).isEqualTo(ficha.getXp());

        var atributos = fichaAtributoRepository.findByFichaIdWithConfig(id);
        assertThat(preview.atributos())
                .extracting(a -> tuple(a.fichaAtributoId(), a.base(), a.nivel(), a.outros(), a.total(), a.impeto()))
                .containsExactlyInAnyOrderElementsOf(atributos.stream()
                        .map(a -> tuple(a.getId(), a.getBase(), a.getNivel(), a.getOutros(), a.getTotal(), a.getImpeto()))
                        .toList());

        var bonusGravados = fichaBonusRepository.findByFichaIdWithConfig(id);
        assertThat(preview.bonus())
                .extracting(b -> tuple(b.fichaBonusId(), b.base(), b.vantagens(), b.classe(), b.itens(),
                        b.gloria(), b.outros(), b.total()))
                .containsExactlyInAnyOrderElementsOf(bonusGravados.stream()
                        .map(b -> tuple(b.getId(), b.getBase(), b.getVantagens(), b.getClasse(), b.getItens(),
                                b.getGloria(), b.getOutros(), b.getTotal()))
                        .toList());

        FichaVida vida = fichaVidaRepository.findByFichaId(id).orElseThrow();
        assertThat(preview.vida().vt()).isEqualTo(vida.getVt());
        assertThat(preview.vida().outros()).isEqualTo(vida.getOutros());
        assertThat(preview.vida().vidaTotal()).isEqualTo(vida.getVidaTotal());
        var membros = fichaVidaMembroRepository.findByFichaIdWithConfig(id);
        assertThat(preview.vida().membros())
                .extracting(m -> tuple(m.fichaVidaMembroId(), m.vida()))
                .containsExactlyInAnyOrderElementsOf(membros.stream()
                        .map(m -> tuple(m.getId(), m.getVida())).toList());

        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(id).orElseThrow();
        assertThat(preview.essencia()).isEqualTo(new FichaPreviewResponse.EssenciaPreview(
                essencia.getVantagens(), essencia.getOutros(), essencia.getTotal(),
                preview.essencia().origens(), essencia.getAjuste()));
        FichaAmeaca ameaca = fichaAmeacaRepository.findByFichaId(id).orElseThrow();
        assertThat(preview.ameaca()).isEqualTo(new FichaPreviewResponse.AmeacaPreview(
                ameaca.getItens(), ameaca.getTitulos(), ameaca.getRenascimentos(),
                ameaca.getOutros(), ameaca.getTotal(), preview.ameaca().origens(), ameaca.getAjuste()));

        // Garante que raça, classe, vantagem e item entraram de fato na comparação
        assertThat(atributos).filteredOn(a -> a.getAtributoConfig().getId().equals(atributo.getId()))
                .extracting(FichaAtributo::getTotal).containsExactly(5 + 2 + 3 + 9);
        assertThat(bonusGravados).filteredOn(b -> b.getBonusConfig().getId().equals(bonus.getId()))
                .extracting(FichaBonus::getVantagens, FichaBonus::getClasse, FichaBonus::getItens)
                .containsExactly(tuple(5, 3, 12));
        assertThat(vida.getVt()).isEqualTo(6);
        assertThat(vida.getItens()).isEqualTo(10);
        assertThat(membros).filteredOn(m -> m.getMembroCorpoConfig().getId().equals(membro.getId()))
                .extracting(FichaVidaMembro::getBonusVantagens).containsExactly(7);
        assertThat(essencia.getVantagens()).isEqualTo(8);
        assertThat(essencia.getItens()).isEqualTo(11);
        assertThat(fichaAptidaoRepository.findByFichaIdWithConfig(id))
                .filteredOn(a -> a.getAptidaoConfig().getId().equals(aptidao.getId()))
                .extracting(FichaAptidao::getClasse).containsExactly(4);
    }

    private VantagemEfeito.VantagemEfeitoBuilder efeito(VantagemConfig vantagem, TipoEfeito tipo) {
        return VantagemEfeito.builder().vantagemConfig(vantagem).tipoEfeito(tipo);
    }
}
