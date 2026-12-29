package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoDuplicacaoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-151 - Requisitos que estavam só no texto")
class RequisitosDoTextoIntegrationTest extends ContratoMvcTestBase {

    private static final String DO_JOGO = "/api/v1/jogos/{j}/regras/requisitos-do-texto";
    private static final List<String> SIGLAS = List.of("VTL", "VTMA", "VAA", "VAS", "VCA", "VITC", "VIH", "VDH",
            "VISB", "VRA", "VIN", "VMF", "VSAG", "VSFE", "VSRQ", "VCFM", "VTEN", "VDF", "VSG");
    private static final List<TipoPreRequisito> TIPOS = List.of(TipoPreRequisito.ATRIBUTO, TipoPreRequisito.BONUS);

    @Autowired private ConfigExportImportService exportacao;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private ObjectMapper json;

    @BeforeEach
    void montar() {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        entityManager.createQuery("update PontosVantagemConfig p set p.pontosGanhos = 100 where p.jogo.id = :jogo")
                .setParameter("jogo", jogo.getId()).executeUpdate();
    }

    // ---------- apoio ----------

    private Long id(String consulta) {
        return entityManager.createQuery(consulta, Long.class).setParameter("jogo", jogo.getId())
                .setMaxResults(1).getSingleResult();
    }

    private Long daSigla(String sigla) {
        return id("select v.id from VantagemConfig v where v.jogo.id = :jogo and v.sigla = '" + sigla + "'");
    }

    private Long criarFicha(ClassePersonagem classe) throws Exception {
        String corpo = "{\"jogoId\":%d,\"nome\":\"Heroi\",\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d}"
                .formatted(jogo.getId(),
                        id("select r.id from Raca r where r.jogo.id = :jogo and r.nome = 'Humano'"), classe.getId(),
                        id("select g.id from GeneroConfig g where g.jogo.id = :jogo order by g.id"),
                        id("select i.id from IndoleConfig i where i.jogo.id = :jogo order by i.id"),
                        id("select p.id from PresencaConfig p where p.jogo.id = :jogo order by p.id"));
        return ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(corpo))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    private ClassePersonagem classe() {
        ClassePersonagem classe = ClassePersonagem.builder().jogo(jogo).nome("Sem Kit X").build();
        entityManager.persist(classe);
        return classe;
    }

    private long linhas(Long jogoId) {
        sincronizar();
        return entityManager.createQuery("select count(p) from VantagemPreRequisito p "
                        + "where p.vantagem.jogo.id = :jogo and p.tipo in :tipos", Long.class)
                .setParameter("jogo", jogoId).setParameter("tipos", TIPOS).getSingleResult();
    }

    /** O jogo como era antes: só a descrição diz que exige. */
    private void jogoAntigo() {
        sincronizar();
        entityManager.createQuery("delete from VantagemPreRequisito p where p.tipo in :tipos")
                .setParameter("tipos", TIPOS).executeUpdate();
        entityManager.clear();
    }

    private ResultActions doJogo(Usuario quem, boolean simular, Long... ids) throws Exception {
        return como(quem, post(DO_JOGO, jogo.getId()).content("{\"simular\":%b,\"vantagemIds\":%s}"
                .formatted(simular, Arrays.toString(ids))));
    }

    private static String daResposta(Long vantagem, String campo) {
        return "$[?(@.id == %d)].%s".formatted(vantagem, campo);
    }

    private void comprar(Long ficha, Long vantagem) throws Exception {
        como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(vantagem))).andExpect(status().isCreated());
    }

    // ---------- testes ----------

    @Test
    @DisplayName("Jogo novo já exige as 19, com os alvos certos, e a simulação volta vazia")
    void jogoNovo() throws Exception {
        assertThat(entityManager.createQuery("select concat(p.vantagem.sigla, ' ', p.tipo, ' ', "
                        + "coalesce(a.abreviacao, b.sigla), ' ', p.valorMinimo) from VantagemPreRequisito p "
                        + "left join p.atributo a left join p.bonus b "
                        + "where p.vantagem.jogo.id = :jogo and p.tipo in :tipos", String.class)
                .setParameter("jogo", jogo.getId()).setParameter("tipos", TIPOS).getResultList())
                .containsExactlyInAnyOrder(
                        "VTL BONUS RAC 5", "VTMA BONUS BBM 8", "VAA BONUS BBA 15", "VAA BONUS BBM 15",
                        "VAS BONUS RAC 5", "VCA BONUS BBA 10", "VCA BONUS BBM 10", "VITC BONUS BBA 10",
                        "VITC BONUS BBM 10", "VIH BONUS BBA 18", "VIH BONUS BBM 18", "VDH BONUS BBA 18",
                        "VDH BONUS BBM 18", "VISB BONUS REF 7", "VRA BONUS REF 7", "VIN BONUS RAC 7",
                        "VMF BONUS RAC 10", "VSAG ATRIBUTO SAB 3", "VSFE ATRIBUTO VIG 3", "VSRQ ATRIBUTO AGI 10",
                        "VCFM ATRIBUTO FOR 10", "VTEN ATRIBUTO VIG 10", "VDF ATRIBUTO AGI 10",
                        "VSG ATRIBUTO SAB 10");
        doJogo(mestre, true).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        como(mestre, get("/api/v1/configuracoes/vantagens/{id}", daSigla("VTL")))
                .andExpect(jsonPath("$.preRequisitos[0].bonusNome").value("Raciocínio"))
                .andExpect(jsonPath("$.preRequisitos[0].bonusSigla").value("RAC"))
                .andExpect(jsonPath("$.preRequisitos[0].bonusId").isNumber());
    }

    @Test
    @DisplayName("Jogo antigo: lista as 19 com antes e depois, simular não grava e repetir não duplica")
    void jogoAntigoPassaAExigir() throws Exception {
        jogoAntigo();
        Long contra = daSigla("VCA");
        Long destreza = daSigla("VDF");

        doJogo(mestre, true).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(19)))
                .andExpect(jsonPath("$[*].id", containsInAnyOrder(
                        SIGLAS.stream().map(s -> daSigla(s).intValue()).toArray())))
                .andExpect(jsonPath(daResposta(contra, "nome")).value(contains("Contra-Ataque")))
                .andExpect(jsonPath(daResposta(contra, "antes")).value(contains("Só no texto: Bônus Base 10+")))
                .andExpect(jsonPath(daResposta(contra, "depois")).value(contains("B.B.A 10 ou B.B.M 10")))
                .andExpect(jsonPath(daResposta(destreza, "antes"))
                        .value(contains("Só no texto: Desbloqueada a cada 10 em Agilidade")))
                .andExpect(jsonPath(daResposta(destreza, "depois")).value(contains("Agilidade 10")));
        assertThat(linhas(jogo.getId())).isZero();

        doJogo(mestre, false, contra).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        doJogo(mestre, false, contra).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        assertThat(linhas(jogo.getId())).isEqualTo(2);
        doJogo(mestre, true).andExpect(jsonPath("$", hasSize(18)));
    }

    @Test
    @DisplayName("Descrição mudada pelo Mestre e vantagem que já tem requisito daquele tipo saem da lista")
    void descricaoMudada() throws Exception {
        jogoAntigo();
        Long editada = daSigla("VSFE");
        Long propria = daSigla("VTL");
        entityManager.createQuery("update VantagemConfig v set v.descricao = 'Texto do Mestre' where v.id = :id")
                .setParameter("id", editada).executeUpdate();
        como(mestre, post("/api/v1/configuracoes/vantagens/{id}/prerequisitos", propria)
                .content("{\"tipo\":\"BONUS\",\"valorMinimo\":2,\"bonusId\":%d}".formatted(
                        id("select b.id from BonusConfig b where b.jogo.id = :jogo and b.sigla = 'REF'"))))
                .andExpect(status().isCreated());

        doJogo(mestre, true).andExpect(jsonPath("$", hasSize(17)))
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(editada), empty()))
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(propria), empty()));
        doJogo(mestre, false, daSigla("VCA"), editada).andExpect(status().isNotFound());
        assertThat(linhas(jogo.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Quem tinha a vantagem continua com ela, mas não sobe o nível sem cumprir")
    void quemJaTem() throws Exception {
        jogoAntigo();
        Long saude = daSigla("VSFE");
        Long ficha = criarFicha(classe());
        comprar(ficha, saude);

        doJogo(mestre, false, saude).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].personagensQueTem").value(1))
                .andExpect(jsonPath("$[0].personagensQueNaoCumprem").value(1));

        sincronizar();
        Long comprada = entityManager.createQuery("select v.id from FichaVantagem v "
                        + "where v.ficha.id = :ficha and v.vantagemConfig.id = :v", Long.class)
                .setParameter("ficha", ficha).setParameter("v", saude).getSingleResult();
        como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(jsonPath("$[?(@.vantagemConfigId == %d)].irregular".formatted(saude))
                        .value(contains(true)));
        como(jogador, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, comprada))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", endsWith("Requer Vigor 3 (você tem 0)")));
    }

    @Test
    @DisplayName("Classe que dá Contra-Ataque continua dando")
    void classeContinuaDando() throws Exception {
        jogoAntigo();
        Long contra = daSigla("VCA");
        ClassePersonagem classe = classe();
        entityManager.persist(ClasseVantagemPreDefinida.builder().classePersonagem(classe).nivel(1)
                .vantagemConfig(entityManager.getReference(VantagemConfig.class, contra)).build());
        sincronizar();
        doJogo(mestre, false, contra).andExpect(status().isOk());

        Long ficha = criarFicha(entityManager.getReference(ClassePersonagem.class, classe.getId()));
        como(jogador, get("/api/v1/fichas/{f}/vantagens", ficha))
                .andExpect(jsonPath("$[?(@.vantagemConfigId == %d)]".formatted(contra), hasSize(1)));
    }

    @Test
    @DisplayName("Exportar, importar e copiar levam o requisito de bônus")
    void copias() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        Jogo copia = duplicacao.duplicar(jogo.getId(), "Cópia X");
        Jogo vazio = Jogo.builder().nome("Vazio X").jogoAtivo(false).build();
        entityManager.persist(vazio);
        participar(vazio, mestre, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        String arquivo = json.writeValueAsString(exportacao.exportar(jogo.getId()));
        assertThat(arquivo).contains("\"bonusNome\":\"Raciocínio\"");
        exportacao.importar(vazio.getId(), json.readValue(arquivo, ConfigImportRequest.class));
        SecurityContextHolder.clearContext();

        for (Long outro : List.of(copia.getId(), vazio.getId())) {
            assertThat(linhas(outro)).isEqualTo(24);
            // Religado ao bônus do próprio jogo
            assertThat(entityManager.createQuery("select count(p) from VantagemPreRequisito p "
                            + "where p.vantagem.jogo.id = :jogo and p.bonus.jogo.id = :jogo", Long.class)
                    .setParameter("jogo", outro).getSingleResult()).isEqualTo(17);
        }
    }

    @Test
    @DisplayName("Aptidão não exige bônus")
    void aptidaoNaoExigeBonus() throws Exception {
        Long tipo = id("select t.id from TipoAptidao t where t.jogo.id = :jogo order by t.id");
        como(mestre, post("/api/v1/configuracoes/aptidoes").content(
                ("{\"jogoId\":%d,\"tipoAptidaoId\":%d,\"nome\":\"Voo X\",\"requisitos\":"
                        + "[{\"grupo\":0,\"tipo\":\"BONUS\",\"valorMinimo\":1}]}").formatted(jogo.getId(), tipo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Aptidão não exige bônus."));
    }

    @Test
    @DisplayName("Jogador não passa a exigir, e pedido sem escolha é recusado")
    void soOMestre() throws Exception {
        jogoAntigo();
        doJogo(jogador, true).andExpect(status().isForbidden());
        doJogo(jogador, false, daSigla("VCA")).andExpect(status().isForbidden());
        como(mestre, post(DO_JOGO, jogo.getId()).content("{\"simular\":false}"))
                .andExpect(status().isBadRequest());
        assertThat(linhas(jogo.getId())).isZero();
    }
}
