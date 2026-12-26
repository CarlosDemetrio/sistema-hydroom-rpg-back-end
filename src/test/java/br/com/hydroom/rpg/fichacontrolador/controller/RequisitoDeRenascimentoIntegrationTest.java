package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoDuplicacaoService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@DisplayName("BE-91 - Vantagem que exige renascimento ou ascensão")
class RequisitoDeRenascimentoIntegrationTest extends ContratoMvcTestBase {

    private static final String VANTAGENS = "/api/v1/configuracoes/vantagens";
    private static final String DO_JOGO = "/api/v1/jogos/{j}/regras/renascimento/vantagens";

    @Autowired private VantagemConfigRepository vantagens;
    @Autowired private ConfigExportImportService exportacao;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private ObjectMapper json;

    private Long previsao;
    private Long ficha;

    @BeforeEach
    void montar() throws Exception {
        participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        entityManager.createQuery("update PontosVantagemConfig p set p.pontosGanhos = 100 where p.jogo.id = :jogo")
                .setParameter("jogo", jogo.getId()).executeUpdate();
        entityManager.createQuery("update NivelConfig n set n.pontosAptidao = 100 where n.jogo.id = :jogo")
                .setParameter("jogo", jogo.getId()).executeUpdate();
        previsao = daSigla("VPCO");
        ficha = criarFicha();
    }

    // ---------- apoio ----------

    private Long id(String consulta) {
        return entityManager.createQuery(consulta, Long.class).setParameter("jogo", jogo.getId())
                .setMaxResults(1).getSingleResult();
    }

    private Long daSigla(String sigla) {
        return id("select v.id from VantagemConfig v where v.jogo.id = :jogo and v.sigla = '" + sigla + "'");
    }

    private Long criarFicha() throws Exception {
        ClassePersonagem classe = ClassePersonagem.builder().jogo(jogo).nome("Sem Kit X").build();
        entityManager.persist(classe);
        String corpo = "{\"jogoId\":%d,\"nome\":\"Heroi\",\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d}"
                .formatted(jogo.getId(),
                        id("select r.id from Raca r where r.jogo.id = :jogo and r.nome = 'Humano'"), classe.getId(),
                        id("select g.id from GeneroConfig g where g.jogo.id = :jogo order by g.id"),
                        id("select i.id from IndoleConfig i where i.jogo.id = :jogo order by i.id"),
                        id("select p.id from PresencaConfig p where p.jogo.id = :jogo order by p.id"));
        return ((Number) ler(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(corpo))
                .andExpect(status().isCreated()), "$.id")).longValue();
    }

    private void naFicha(String campo, int valor) {
        sincronizar();
        entityManager.createQuery("update Ficha f set f." + campo + " = :v where f.id = :ficha")
                .setParameter("v", valor).setParameter("ficha", ficha).executeUpdate();
        entityManager.clear();
    }

    private Long vantagem(String nome, String descricao) {
        Long criada = vantagens.save(VantagemConfig.builder().jogo(jogo).nome(nome).descricao(descricao)
                .formulaCusto("0").nivelMaximo(3).tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(200).build())
                .getId();
        sincronizar();
        return criada;
    }

    private ResultActions exigir(Long vantagem, String tipo, Integer quanto) throws Exception {
        return como(mestre, post(VANTAGENS + "/{id}/prerequisitos", vantagem)
                .content("{\"tipo\":\"%s\",\"valorMinimo\":%d}".formatted(tipo, quanto)));
    }

    private ResultActions comprar(Long vantagem) throws Exception {
        return como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(vantagem)));
    }

    private void recusada(Long vantagem, String falta) throws Exception {
        comprar(vantagem).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", endsWith(falta)));
    }

    private static String daVantagem(Long vantagem) {
        return "$[?(@.vantagemConfigId == %d)]".formatted(vantagem);
    }

    private ResultActions disponiveis() throws Exception {
        return como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha)).andExpect(status().isOk());
    }

    private void irregular(Long vantagem, boolean esperado) throws Exception {
        disponiveis().andExpect(jsonPath(daVantagem(vantagem) + ".irregular").value(contains(esperado)));
    }

    private void parte(boolean ligada) throws Exception {
        como(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId())
                .content("{\"partes\":{\"RENASCIMENTO\":%b}}".formatted(ligada))).andExpect(status().isOk());
    }

    private long requisitosDeRenascimento(Long jogoId) {
        sincronizar();
        return entityManager.createQuery("select count(p) from VantagemPreRequisito p "
                        + "where p.vantagem.jogo.id = :jogo and p.tipo = :tipo", Long.class)
                .setParameter("jogo", jogoId).setParameter("tipo", TipoPreRequisito.RENASCIMENTO).getSingleResult();
    }

    /** O jogo como era antes: só a descrição diz que exige. */
    private void jogoAntigo() {
        sincronizar();
        entityManager.createQuery("delete from VantagemPreRequisito p where p.tipo = :tipo")
                .setParameter("tipo", TipoPreRequisito.RENASCIMENTO).executeUpdate();
        entityManager.clear();
    }

    private ResultActions doJogo(Usuario quem, boolean simular, Long... ids) throws Exception {
        return como(quem, post(DO_JOGO, jogo.getId()).content("{\"simular\":%b,\"vantagemIds\":%s}"
                .formatted(simular, java.util.Arrays.toString(ids))));
    }

    // ---------- requisito ----------

    @Test
    @DisplayName("Previsão em Combate pede 2 renascimentos")
    void previsaoEmCombate() throws Exception {
        naFicha("renascimentos", 1);
        recusada(previsao, "Requer 2 renascimentos (você tem 1)");
        naFicha("renascimentos", 2);
        comprar(previsao).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Ascensão: conta as ascensões da ficha")
    void ascensao() throws Exception {
        Long alada = vantagem("Alada X", null);
        exigir(alada, "ASCENSAO", 1).andExpect(status().isCreated());
        recusada(alada, "Requer 1 ascensão (você tem 0)");
        naFicha("ascensoes", 1);
        comprar(alada).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Junto de nível pede os dois; dois do mesmo tipo, qualquer um")
    void gruposDeRequisito() throws Exception {
        Long dupla = vantagem("Dupla X", null);
        exigir(dupla, "RENASCIMENTO", 3).andExpect(status().isCreated());
        exigir(dupla, "RENASCIMENTO", 1).andExpect(status().isCreated());
        exigir(dupla, "NIVEL", 5).andExpect(status().isCreated());
        naFicha("renascimentos", 1);
        recusada(dupla, "Requer nível 5 (você está no 1)");
        naFicha("nivel", 5);
        comprar(dupla).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Quantidade vai de 1 a 20")
    void limites() throws Exception {
        Long alvo = vantagem("Limite X", null);
        for (Integer quanto : new Integer[] {null, 21}) {
            exigir(alvo, "RENASCIMENTO", quanto).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Informe quantos renascimentos exigir."));
            exigir(alvo, "ASCENSAO", quanto).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Informe quantas ascensões exigir."));
        }
        exigir(alvo, "RENASCIMENTO", 20).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("O Mestre dá Insólitus sem conferir")
    void insolitusDoMestre() throws Exception {
        Long marca = vantagem("Marca X", null);
        entityManager.createQuery("update VantagemConfig v set v.tipoVantagem = :t where v.id = :id")
                .setParameter("t", TipoVantagem.INSOLITUS).setParameter("id", marca).executeUpdate();
        exigir(marca, "RENASCIMENTO", 4).andExpect(status().isCreated());
        como(mestre, post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", ficha, marca))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Parte desligada esconde a vantagem, mantém a comprada e a compra segue recusada")
    void parteDesligada() throws Exception {
        naFicha("renascimentos", 2);
        comprar(previsao).andExpect(status().isCreated());
        Long outra = daSigla("VCDA");
        naFicha("renascimentos", 0);
        disponiveis().andExpect(jsonPath(daVantagem(outra), hasSize(1)));
        parte(false);
        disponiveis().andExpect(jsonPath(daVantagem(outra), empty()))
                .andExpect(jsonPath(daVantagem(previsao), hasSize(1)));
        recusada(outra, "Requer 1 renascimento (você tem 0)");
    }

    @Test
    @DisplayName("Depois de renascer, falta de nível não marca a comprada; sem renascer, marca")
    void irregularDepoisDeRenascer() throws Exception {
        Long veterana = vantagem("Veterana X", null);
        exigir(veterana, "NIVEL", 20).andExpect(status().isCreated());
        naFicha("nivel", 20);
        comprar(veterana).andExpect(status().isCreated());
        naFicha("nivel", 1);
        irregular(veterana, true);
        naFicha("renascimentos", 1);
        irregular(veterana, false);
        disponiveis().andExpect(jsonPath(daVantagem(veterana) + ".motivos[*]")
                .value(hasItem("Requer nível 20 (você está no 1)")));
        naFicha("renascimentos", 0);
        naFicha("ascensoes", 1);
        irregular(veterana, false);
    }

    @Test
    @DisplayName("Aptidão pode exigir renascimento")
    void aptidao() throws Exception {
        Long tipo = id("select t.id from TipoAptidao t where t.jogo.id = :jogo order by t.id");
        Long aptidao = ((Number) ler(como(mestre, post("/api/v1/configuracoes/aptidoes").content(
                ("{\"jogoId\":%d,\"tipoAptidaoId\":%d,\"nome\":\"Voo X\",\"requisitos\":"
                        + "[{\"grupo\":0,\"tipo\":\"RENASCIMENTO\",\"valorMinimo\":1}]}").formatted(jogo.getId(), tipo)))
                .andExpect(status().isCreated()), "$.id")).longValue();
        String pontos = "[{\"aptidaoConfigId\":%d,\"base\":1}]".formatted(aptidao);
        naFicha("renascimentos", 1);
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha).content(pontos)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Aptidão que exige renascimento é recusada sem ele")
    void aptidaoRecusada() throws Exception {
        Long tipo = id("select t.id from TipoAptidao t where t.jogo.id = :jogo order by t.id");
        Long aptidao = ((Number) ler(como(mestre, post("/api/v1/configuracoes/aptidoes").content(
                ("{\"jogoId\":%d,\"tipoAptidaoId\":%d,\"nome\":\"Voo X\",\"requisitos\":"
                        + "[{\"grupo\":0,\"tipo\":\"ASCENSAO\",\"valorMinimo\":2}]}").formatted(jogo.getId(), tipo)))
                .andExpect(status().isCreated()), "$.id")).longValue();
        como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha)
                .content("[{\"aptidaoConfigId\":%d,\"base\":1}]".formatted(aptidao)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Voo X requer 2 ascensões (você tem 0)."));
    }

    // ---------- jogo novo, cópias e jogo antigo ----------

    @Test
    @DisplayName("Jogo novo nasce com os 20 requisitos; exportar, importar e duplicar os levam")
    void jogoNovoECopias() throws Exception {
        assertThat(requisitosDeRenascimento(jogo.getId())).isEqualTo(20);
        Long alada = vantagem("Alada X", null);
        exigir(alada, "ASCENSAO", 2).andExpect(status().isCreated());

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        Jogo copia = duplicacao.duplicar(jogo.getId(), "Cópia X");
        Jogo vazio = Jogo.builder().nome("Vazio X").jogoAtivo(false).build();
        entityManager.persist(vazio);
        participar(vazio, mestre, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        String arquivo = json.writeValueAsString(exportacao.exportar(jogo.getId()));
        exportacao.importar(vazio.getId(), json.readValue(arquivo, ConfigImportRequest.class));
        SecurityContextHolder.clearContext();

        for (Long outro : List.of(copia.getId(), vazio.getId())) {
            assertThat(requisitosDeRenascimento(outro)).isEqualTo(20);
            assertThat(entityManager.createQuery("select p.valorMinimo from VantagemPreRequisito p "
                            + "where p.vantagem.jogo.id = :jogo and p.tipo = :tipo", Integer.class)
                    .setParameter("jogo", outro).setParameter("tipo", TipoPreRequisito.ASCENSAO)
                    .getResultList()).containsExactly(2);
        }
    }

    @Test
    @DisplayName("Jogo antigo: simular não grava, gravar cria o escolhido e repetir não duplica")
    void jogoAntigoPassaAExigir() throws Exception {
        jogoAntigo();
        Long editada = daSigla("VCDA");
        entityManager.createQuery("update VantagemConfig v set v.descricao = 'Texto do Mestre' where v.id = :id")
                .setParameter("id", editada).executeUpdate();
        naFicha("renascimentos", 0);
        comprar(previsao).andExpect(status().isCreated());

        doJogo(mestre, true).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(19)))
                .andExpect(jsonPath("$[?(@.id == %d)].exige".formatted(previsao)).value(contains(2)))
                .andExpect(jsonPath("$[?(@.id == %d)].personagensQueTem".formatted(previsao)).value(contains(1)))
                .andExpect(jsonPath("$[?(@.id == %d)]".formatted(editada), empty()));
        assertThat(requisitosDeRenascimento(jogo.getId())).isZero();

        doJogo(mestre, false, previsao).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        doJogo(mestre, false, previsao).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
        assertThat(requisitosDeRenascimento(jogo.getId())).isEqualTo(1);
        doJogo(mestre, true).andExpect(jsonPath("$", hasSize(18)));
    }

    @Test
    @DisplayName("Mortos e abandonados não contam entre quem tem")
    void mortosNaoContam() throws Exception {
        naFicha("renascimentos", 2);
        comprar(previsao).andExpect(status().isCreated());
        jogoAntigo();
        entityManager.createQuery("update Ficha f set f.status = :s where f.id = :ficha")
                .setParameter("s", FichaStatus.MORTA).setParameter("ficha", ficha).executeUpdate();
        doJogo(mestre, true)
                .andExpect(jsonPath("$[?(@.id == %d)].personagensQueTem".formatted(previsao)).value(contains(0)));
    }

    @Test
    @DisplayName("Id fora da lista achada: 404, sem gravar nenhum")
    void idForaDaLista() throws Exception {
        jogoAntigo();
        Long sem = vantagem("Sem texto X", "Nada a exigir");
        doJogo(mestre, false, previsao, sem).andExpect(status().isNotFound());
        assertThat(requisitosDeRenascimento(jogo.getId())).isZero();
    }

    @Test
    @DisplayName("Id vazio na lista é pedido errado, sem gravar")
    void idVazio() throws Exception {
        jogoAntigo();
        como(mestre, post(DO_JOGO, jogo.getId()).content("{\"simular\":false,\"vantagemIds\":[null]}"))
                .andExpect(status().isBadRequest());
        assertThat(requisitosDeRenascimento(jogo.getId())).isZero();
    }

    @Test
    @DisplayName("Arquivo sem a quantidade: o requisito fica de fora e a lista segue abrindo")
    void arquivoSemQuantidade() throws Exception {
        Long veterana = vantagem("Veterana X", null);
        exigir(veterana, "NIVEL", 5).andExpect(status().isCreated());
        exigir(veterana, "ASCENSAO", 1).andExpect(status().isCreated());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        String arquivo = json.writeValueAsString(exportacao.exportar(jogo.getId()));
        String semQuantidade = arquivo.replaceAll(
                "(\"tipo\":\"(?:RENASCIMENTO|ASCENSAO|NIVEL)\"[^}]*\"valorMinimo\":)\\d+", "$1null");
        assertThat(semQuantidade).isNotEqualTo(arquivo);
        Jogo vazio = Jogo.builder().nome("Vazio X").jogoAtivo(false).build();
        entityManager.persist(vazio);
        participar(vazio, mestre, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        exportacao.importar(vazio.getId(), json.readValue(semQuantidade, ConfigImportRequest.class));
        SecurityContextHolder.clearContext();

        sincronizar();
        assertThat(entityManager.createQuery("select count(p) from VantagemPreRequisito p "
                        + "where p.vantagem.jogo.id = :jogo and p.tipo <> :vantagem and p.valorMinimo is null "
                        + "and p.tipo in :tipos", Long.class)
                .setParameter("jogo", vazio.getId()).setParameter("vantagem", TipoPreRequisito.VANTAGEM)
                .setParameter("tipos", List.of(TipoPreRequisito.RENASCIMENTO, TipoPreRequisito.ASCENSAO,
                        TipoPreRequisito.NIVEL))
                .getSingleResult()).isZero();
        Object nova = ler(como(mestre, post("/api/v1/jogos/{j}/fichas", vazio.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"}".formatted(vazio.getId())))
                .andExpect(status().isCreated()), "$.id");
        como(mestre, get("/api/v1/fichas/{f}/vantagens/disponiveis", nova)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Jogador não passa a exigir")
    void soOMestre() throws Exception {
        doJogo(jogador, true).andExpect(status().isForbidden());
        doJogo(jogador, false, previsao).andExpect(status().isForbidden());
    }
}
