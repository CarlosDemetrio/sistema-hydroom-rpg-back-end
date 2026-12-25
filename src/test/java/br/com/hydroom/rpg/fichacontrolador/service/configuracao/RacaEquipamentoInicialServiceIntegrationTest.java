package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Equipamentos iniciais da raça e grupo de escolha")
class RacaEquipamentoInicialServiceIntegrationTest {

    @Autowired private RacaEquipamentoInicialService racaService;
    @Autowired private ClasseEquipamentoInicialService classeService;
    @Autowired private EntityManager entityManager;

    private Raca raca;
    private ClassePersonagem classe;
    private ItemConfig item;
    private ItemConfig itemDeFora;

    @BeforeEach
    void montar() {
        Jogo jogo = jogo();
        raca = Raca.builder().jogo(jogo).nome("Anão").ordemExibicao(1).build();
        entityManager.persist(raca);
        classe = ClassePersonagem.builder().jogo(jogo).nome("Ferreiro").ordemExibicao(1).build();
        entityManager.persist(classe);
        item = item(jogo);
        itemDeFora = item(jogo());
    }

    @Test
    @DisplayName("Cria, lista, atualiza e exclui")
    void crud() {
        RacaEquipamentoInicial linha = racaService.criar(raca.getId(),
                new RacaEquipamentoInicialRequest(item.getId(), true, 3, null));
        assertThat(linha.getGrupoEscolha()).isNull();
        assertThat(linha.getQuantidade()).isEqualTo(1);
        assertThat(racaService.listar(raca.getId())).hasSize(1);

        racaService.atualizar(raca.getId(), linha.getId(), new RacaEquipamentoInicialUpdateRequest(false, 2, 5));
        assertThat(linha).extracting(RacaEquipamentoInicial::isObrigatorio, RacaEquipamentoInicial::getGrupoEscolha,
                RacaEquipamentoInicial::getQuantidade).containsExactly(false, 2, 5);

        racaService.atualizar(raca.getId(), linha.getId(), new RacaEquipamentoInicialUpdateRequest(true, null, null));
        assertThat(linha.getGrupoEscolha()).isNull();

        racaService.deletar(raca.getId(), linha.getId());
        entityManager.flush();
        entityManager.clear();
        assertThat(racaService.listar(raca.getId())).isEmpty();
    }

    @Test
    @DisplayName("Item de outro jogo não entra")
    void itemDeOutroJogo() {
        assertThatThrownBy(() -> racaService.criar(raca.getId(),
                new RacaEquipamentoInicialRequest(itemDeFora.getId(), true, null, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Opcional sem grupo é recusado, na classe e na raça, ao criar e ao atualizar")
    void opcionalSemGrupo() {
        for (Integer grupo : new Integer[]{null, 0}) {
            assertThatThrownBy(() -> racaService.criar(raca.getId(),
                    new RacaEquipamentoInicialRequest(item.getId(), false, grupo, 1)))
                    .isInstanceOf(CampoForaDaRegraException.class).hasMessage("Informe o grupo de escolha");
            assertThatThrownBy(() -> classeService.criar(classe.getId(),
                    new ClasseEquipamentoInicialRequest(item.getId(), false, grupo, 1)))
                    .isInstanceOf(CampoForaDaRegraException.class).hasMessage("Informe o grupo de escolha");
        }
        Long daRaca = racaService.criar(raca.getId(),
                new RacaEquipamentoInicialRequest(item.getId(), true, null, 1)).getId();
        Long daClasse = classeService.criar(classe.getId(),
                new ClasseEquipamentoInicialRequest(item.getId(), true, 4, 1)).getId();
        assertThat(entityManager.find(ClasseEquipamentoInicial.class, daClasse).getGrupoEscolha()).isNull();

        assertThatThrownBy(() -> racaService.atualizar(raca.getId(), daRaca,
                new RacaEquipamentoInicialUpdateRequest(false, null, null)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> classeService.atualizar(classe.getId(), daClasse,
                new ClasseEquipamentoInicialUpdateRequest(false, null, null)))
                .isInstanceOf(ValidationException.class);
    }

    private Jogo jogo() {
        Jogo jogo = Jogo.builder().nome("Jogo " + UUID.randomUUID()).build();
        entityManager.persist(jogo);
        return jogo;
    }

    private ItemConfig item(Jogo jogo) {
        RaridadeItemConfig raridade = RaridadeItemConfig.builder().jogo(jogo).nome("Comum").cor("#999999")
                .ordemExibicao(1).podeJogadorAdicionar(true).build();
        entityManager.persist(raridade);
        TipoItemConfig tipo = TipoItemConfig.builder().jogo(jogo).nome("Martelo").categoria(CategoriaItem.ARMA)
                .ordemExibicao(1).build();
        entityManager.persist(tipo);
        ItemConfig novo = ItemConfig.builder().jogo(jogo).nome("Martelo").raridade(raridade).tipo(tipo)
                .peso(BigDecimal.ONE).nivelMinimo(1).ordemExibicao(1).build();
        entityManager.persist(novo);
        return novo;
    }
}
