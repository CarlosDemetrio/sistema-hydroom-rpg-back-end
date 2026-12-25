package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ClassePontosConfigRepository classePontosRepository;
    @Autowired private RacaPontosConfigRepository racaPontosRepository;
    @Autowired private RacaVantagemPreDefinidaRepository racaVantagemRepository;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.PacotesProntos prontos;
    @Autowired private ItemConfigRepository itemRepository;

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
    @DisplayName("Mais classes e raças com pontos e vantagens não custam mais idas ao banco")
    void idasNaoCrescemComClassesERacas() throws Exception {
        VantagemConfig comum = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        criarClasseERaca(900, comum);
        long antes = idasDoPacote();

        for (int i = 901; i < 904; i++) criarClasseERaca(i, comum);

        assertThat(idasDoPacote()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Pontos e vantagens saem na ordem das classes e raças e, dentro delas, por nível")
    void ordemDasSubListas() throws Exception {
        VantagemConfig comum = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        // Criadas fora de ordem: a segunda na tela nasce primeiro
        Extra segunda = criarClasseERaca(901, comum);
        Extra primeira = criarClasseERaca(900, comum);

        var resposta = como(mestre, get(URL, jogo.getId()));

        for (String lista : List.of("classePontos", "classeVantagens")) {
            assertThat(donoENivel(resposta, lista, "classePersonagemId", primeira.classeId(), segunda.classeId()))
                    .containsExactly(par(primeira.classeId(), 1), par(primeira.classeId(), 2),
                            par(segunda.classeId(), 1), par(segunda.classeId(), 2));
        }
        for (String lista : List.of("racaPontos", "racaVantagens")) {
            assertThat(donoENivel(resposta, lista, "racaId", primeira.racaId(), segunda.racaId()))
                    .containsExactly(par(primeira.racaId(), 1), par(primeira.racaId(), 2),
                            par(segunda.racaId(), 1), par(segunda.racaId(), 2));
        }
    }

    private record Extra(Long classeId, Long racaId) {}

    private static String par(Long dono, int nivel) {
        return dono + ":" + nivel;
    }

    private List<String> donoENivel(ResultActions resposta, String lista, String campoDono, Long... donos)
            throws Exception {
        List<Map<String, Object>> itens = ler(resposta, "$." + lista);
        Set<Long> procurados = Set.of(donos);
        return itens.stream()
                .filter(i -> procurados.contains(((Number) i.get(campoDono)).longValue()))
                .map(i -> par(((Number) i.get(campoDono)).longValue(), (Integer) i.get("nivel")))
                .toList();
    }

    private Extra criarClasseERaca(int ordem, VantagemConfig vantagem) {
        ClassePersonagem classe = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Extra classe " + ordem).ordemExibicao(ordem).build());
        Raca raca = racaRepository.save(Raca.builder()
                .jogo(jogo).nome("Extra raça " + ordem).ordemExibicao(ordem).build());
        for (int nivel = 2; nivel >= 1; nivel--) {
            classePontosRepository.save(ClassePontosConfig.builder().classePersonagem(classe).nivel(nivel).build());
            classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                    .classePersonagem(classe).vantagemConfig(vantagem).nivel(nivel).build());
            racaPontosRepository.save(RacaPontosConfig.builder().raca(raca).nivel(nivel).build());
            racaVantagemRepository.save(RacaVantagemPreDefinida.builder()
                    .raca(raca).vantagemConfig(vantagem).nivel(nivel).build());
        }
        ItemConfig item = itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).get(ordem % 5);
        entityManager.persist(ClasseEquipamentoInicial.builder().classe(classe).itemConfig(item).build());
        entityManager.persist(RacaEquipamentoInicial.builder().raca(raca).itemConfig(item).build());
        return new Extra(classe.getId(), raca.getId());
    }

    private long idasDoPacote() throws Exception {
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        prontos.limpar();
        idas.clear();
        como(mestre, get(URL, jogo.getId())).andExpect(status().isOk());
        return idas.getPrepareStatementCount();
    }

    @Test
    @DisplayName("Duas vantagens no mesmo nível saem na ordem em que foram cadastradas")
    void empateNoNivelSaiPorId() throws Exception {
        List<VantagemConfig> comuns = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        Long menor = Math.min(comuns.get(0).getId(), comuns.get(1).getId());
        Long maior = Math.max(comuns.get(0).getId(), comuns.get(1).getId());
        ClassePersonagem classe = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Empate").ordemExibicao(900).build());
        Raca raca = racaRepository.save(Raca.builder().jogo(jogo).nome("Empate").ordemExibicao(900).build());
        // A vantagem de id maior entra primeiro: a ordem do índice é a contrária à de cadastro
        List<Long> naClasse = new ArrayList<>();
        List<Long> naRaca = new ArrayList<>();
        for (Long vantagem : List.of(maior, menor)) {
            VantagemConfig config = vantagemRepository.findById(vantagem).orElseThrow();
            naClasse.add(classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                    .classePersonagem(classe).vantagemConfig(config).nivel(1).build()).getId());
            naRaca.add(racaVantagemRepository.save(RacaVantagemPreDefinida.builder()
                    .raca(raca).vantagemConfig(config).nivel(1).build()).getId());
        }

        var pacote = como(mestre, get(URL, jogo.getId()));
        assertThat(ids(pacote, "$.classeVantagens[?(@.classePersonagemId == " + classe.getId() + ")].id"))
                .isEqualTo(naClasse);
        assertThat(ids(pacote, "$.racaVantagens[?(@.racaId == " + raca.getId() + ")].id")).isEqualTo(naRaca);
        // o mesmo nas listas de uma classe ou raça só
        assertThat(ids(como(mestre, get("/api/v1/configuracoes/classes/{id}/vantagens-predefinidas",
                classe.getId())), "$[*].id")).isEqualTo(naClasse);
        assertThat(ids(como(mestre, get("/api/v1/configuracoes/racas/{id}/vantagens-predefinidas",
                raca.getId())), "$[*].id")).isEqualTo(naRaca);
    }

    private List<Long> ids(ResultActions resposta, String caminho) throws Exception {
        List<Number> numeros = ler(resposta, caminho);
        return numeros.stream().map(Number::longValue).toList();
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
