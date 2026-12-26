package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAnotacao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoAnotacao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Busca nas anotações do jogo")
class BuscaAnotacoesContratoIntegrationTest extends ContratoMvcTestBase {

    private Ficha npc;
    private Ficha heroi;
    private Ficha bicho;

    @BeforeEach
    void anotar() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        npc = ficha("Coveiro Anselmo", true, null, "Guarda a chave do portão");
        heroi = ficha("Lia", false, null, null);
        bicho = ficha("Faísca", false, heroi.getId(), null);
        anotar(npc, "Segredo", "Enterrou o **baú** no [Cemitério](http://x.test) velho");
        anotar(heroi, "Diário", "Fui ao cemiterio");
        anotar(bicho, "Faro", "Cheiro de CEMITÉRIO");
    }

    @Test
    @DisplayName("Ignora acento e maiúscula, e o trecho vem sem marcação")
    void acentoEMaiuscula() throws Exception {
        buscar("CEMITERIO", "TODOS").andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.resultados[*].fichaNome",
                        containsInAnyOrder("Coveiro Anselmo", "Lia", "Faísca")))
                .andExpect(jsonPath("$.resultados[?(@.fichaNome == 'Coveiro Anselmo')].trecho")
                        .value("Enterrou o baú no Cemitério velho"));
    }

    @Test
    @DisplayName("Palavras separadas somam nome, título e texto, em qualquer ordem")
    void palavrasSeparadas() throws Exception {
        buscar("bau anselmo segredo", "TODOS").andExpect(jsonPath("$.total").value(1));
        buscar("bau lia", "TODOS").andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.resultados", empty()));
    }

    @Test
    @DisplayName("A descrição da ficha entra, sem id de anotação")
    void descricao() throws Exception {
        buscar("portao", "TODOS").andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.resultados[0].fichaId").value(npc.getId().intValue()))
                .andExpect(jsonPath("$.resultados[0].anotacaoId").value((Object) null))
                .andExpect(jsonPath("$.resultados[0].titulo").value("Descrição"));
    }

    @Test
    @DisplayName("Filtro por tipo")
    void porTipo() throws Exception {
        for (String[] caso : new String[][]{
                {"NPC", "Coveiro Anselmo"}, {"PERSONAGEM", "Lia"}, {"COMPANHEIRO", "Faísca"}}) {
            buscar("cemiterio", caso[0])
                    .andExpect(jsonPath("$.resultados[*].fichaNome", contains(caso[1])))
                    .andExpect(jsonPath("$.resultados[0].tipoFicha").value(caso[0]));
        }
    }

    @Test
    @DisplayName("No máximo 50 resultados, com o total inteiro")
    void limite() throws Exception {
        for (int i = 0; i < 55; i++) {
            anotar(npc, "Nota " + i, "repetida");
        }
        buscar("repetida", "TODOS").andExpect(jsonPath("$.total").value(55))
                .andExpect(jsonPath("$.resultados.length()").value(50));
    }

    @Test
    @DisplayName("Texto curto, longo ou ausente é 400 com mensagem")
    void textoInvalido() throws Exception {
        for (String texto : new String[]{"a", " a ", "x".repeat(101)}) {
            buscar(texto, "TODOS").andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("A busca precisa ter de 2 a 100 letras."));
        }
        como(mestre, get(rota(), jogo.getId())).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Jogador, Mestre de outro jogo e Mestre banido recebem 403")
    void acesso() throws Exception {
        var deFora = criarUsuario("De fora", "MESTRE");
        criarJogo(deFora, "Outro " + UUID.randomUUID());
        var banido = criarUsuario("Banido", "MESTRE");
        participar(jogo, banido, RoleJogo.MESTRE, StatusParticipante.BANIDO);

        for (var quem : java.util.List.of(jogador, deFora, banido)) {
            como(quem, get(rota(), jogo.getId()).param("texto", "cemiterio"))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    @DisplayName("Ficha e anotação excluídas ficam fora; jogo excluído não responde")
    void excluidos() throws Exception {
        entityManager.find(Ficha.class, npc.getId()).delete();
        entityManager.createQuery("select a from FichaAnotacao a where a.ficha.id = :f", FichaAnotacao.class)
                .setParameter("f", heroi.getId()).getResultList().forEach(FichaAnotacao::delete);

        buscar("cemiterio", "TODOS").andExpect(jsonPath("$.resultados[*].fichaNome", contains("Faísca")));

        entityManager.find(br.com.hydroom.rpg.fichacontrolador.model.Jogo.class, jogo.getId()).delete();
        buscar("cemiterio", "TODOS").andExpect(status().isNotFound());
    }

    private String rota() {
        return "/api/v1/jogos/{j}/anotacoes/busca";
    }

    private ResultActions buscar(String texto, String tipo) throws Exception {
        return como(mestre, get(rota(), jogo.getId()).param("texto", texto).param("tipo", tipo));
    }

    private Ficha ficha(String nome, boolean isNpc, Long dono, String descricao) {
        Ficha nova = Ficha.builder().jogo(entityManager.getReference(jogo.getClass(), jogo.getId()))
                .nome(nome).isNpc(isNpc).donoFichaId(dono).descricao(descricao).build();
        entityManager.persist(nova);
        return nova;
    }

    private void anotar(Ficha ficha, String titulo, String conteudo) {
        entityManager.persist(FichaAnotacao.builder()
                .ficha(entityManager.getReference(Ficha.class, ficha.getId()))
                .autor(entityManager.getReference(mestre.getClass(), mestre.getId()))
                .titulo(titulo).conteudo(conteudo).tipoAnotacao(TipoAnotacao.MESTRE).build());
    }
}
