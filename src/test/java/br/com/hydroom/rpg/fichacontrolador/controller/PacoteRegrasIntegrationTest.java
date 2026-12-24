package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("Pacote de regras do jogo")
class PacoteRegrasIntegrationTest extends ContratoMvcTestBase {

    private static final String URL = "/api/v1/jogos/{jogoId}/pacote-regras";
    private static final String SEGREDO = "Poder Que Ninguém Conhece";

    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository jogoRepository;

    @BeforeEach
    void setUp() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        VantagemConfig insolitus = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(SEGREDO).tipoVantagem(TipoVantagem.INSOLITUS)
                .formulaCusto("0").nivelMaximo(1).ordemExibicao(999).build());
        VantagemConfig comum = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(comum).tipo(TipoPreRequisito.VANTAGEM).requisito(insolitus).nivelMinimo(1).build());
        classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .vantagemConfig(insolitus).nivel(1).build());
        sincronizar();
    }

    @Test
    @DisplayName("Traz todas as listas de regras numa chamada")
    void trazTudo() throws Exception {
        var resposta = como(jogador, get(URL, jogo.getId())).andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value(0))
                .andExpect(jsonPath("$.papel").value("JOGADOR"));
        for (String lista : List.of("atributos", "tiposAptidao", "aptidoes", "bonus", "membrosCorpo", "classes",
                "racas", "niveis", "categoriasVantagem", "vantagens", "generos", "indoles", "presencas",
                "dadosProspeccao")) {
            resposta.andExpect(jsonPath("$." + lista).isNotEmpty());
        }
        for (String lista : List.of("classePontos", "classeVantagens", "racaPontos", "racaVantagens",
                "pontosVantagem", "habilidades")) {
            resposta.andExpect(jsonPath("$." + lista).isArray());
        }
    }

    @Test
    @DisplayName("Jogador não recebe Insólitus, nem pelo nome em pré-requisito ou classe")
    void jogadorSemInsolitus() throws Exception {
        String corpo = como(jogador, get(URL, jogo.getId())).andReturn().getResponse().getContentAsString();

        assertThat(corpo).doesNotContain(SEGREDO, "INSOLITUS");
    }

    @Test
    @DisplayName("Vantagem excluída ainda apontada por classe e pré-requisito não quebra o pacote")
    void referenciaExcluida() throws Exception {
        // Estado de jogos antigos: excluída por fora, com quem aponta para ela ainda ativo
        entityManager.createNativeQuery("update vantagem_config set deleted_at = current_timestamp where nome = ?1")
                .setParameter(1, SEGREDO).executeUpdate();
        sincronizar();

        como(jogador, get(URL, jogo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(SEGREDO))));
        como(mestre, get(URL, jogo.getId())).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Mestre recebe Insólitus")
    void mestreComInsolitus() throws Exception {
        como(mestre, get(URL, jogo.getId()))
                .andExpect(jsonPath("$.papel").value("MESTRE"))
                .andExpect(jsonPath("$.classeVantagens[?(@.vantagemConfigNome == '" + SEGREDO + "')]").isNotEmpty());
    }

    @Test
    @DisplayName("Versão conhecida e igual: 204; depois de mudar a regra, vem de novo")
    void versaoConhecida() throws Exception {
        como(jogador, get(URL + "?conhecida=0", jogo.getId())).andExpect(status().isNoContent());

        // direto no banco: o aviso de regras só soma no commit, e este teste não faz commit
        jogoRepository.somarVersaoRegras(jogo.getId());

        como(jogador, get(URL + "?conhecida=0", jogo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value(1));
    }

    @Test
    @DisplayName("Quem não participa, ou ainda espera aprovação, recebe 403")
    void foraDoJogo() throws Exception {
        Usuario estranho = criarUsuario("Estranho", "JOGADOR");
        como(estranho, get(URL, jogo.getId())).andExpect(status().isForbidden());

        participar(jogo, estranho, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        como(estranho, get(URL + "?conhecida=0", jogo.getId())).andExpect(status().isForbidden());
    }
}
