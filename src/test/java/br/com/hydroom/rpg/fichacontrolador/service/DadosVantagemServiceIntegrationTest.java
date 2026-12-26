package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CriarVantagemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.DadoVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemEfeitoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Dado por vantagem")
class DadosVantagemServiceIntegrationTest {

    @Autowired private DadosVantagemService dadosService;
    @Autowired private VantagemEfeitoService efeitoService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportImportService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private DadoProspeccaoConfigRepository dadoRepository;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;

    private Jogo jogo;
    private Long fichaId;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Dados").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                mestre.getEmail(), "n/a", List.of(new SimpleGrantedAuthority("ROLE_MESTRE"))));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Dados " + id).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", null, null, null, null, null, null, false)).getId();
        sincronizar();
    }

    @Test
    @DisplayName("Sobe um tipo por nível até o D10 e depois soma um novo dado")
    void sequenciaComReinicio() {
        FichaVantagem treino = comprar("VTCO", 1);

        assertThat(doDado(treino)).extracting(DadoVantagemResponse::nome, DadoVantagemResponse::dado,
                        DadoVantagemResponse::proximoDado, DadoVantagemResponse::proximoNivel,
                        DadoVantagemResponse::proximaVantagem)
                .containsExactly(tuple("Dano ofensivo", "1D3", "1D4", 2, nomeDaVantagem("VTCO")));

        nivel(treino, 8);
        assertThat(doDado(treino)).extracting(DadoVantagemResponse::dado).containsExactly("1D10");
        nivel(treino, 9);
        assertThat(doDado(treino)).extracting(DadoVantagemResponse::dado, DadoVantagemResponse::proximoDado)
                .containsExactly(tuple("1D10 + 1D3", "1D10 + 1D4"));
        nivel(treino, 10);
        assertThat(doDado(treino)).extracting(DadoVantagemResponse::proximoDado,
                        DadoVantagemResponse::proximoNivel, DadoVantagemResponse::proximaVantagem)
                .containsExactly(tuple(null, null, null));
    }

    @Test
    @DisplayName("Vantagens do mesmo dado formam um só: vale o maior, em todas")
    void mesmoNomeViraUmDado() {
        FichaVantagem forca = comprar("VCFM", 1);
        assertThat(doDado(forca)).extracting(DadoVantagemResponse::dado, DadoVantagemResponse::proximoDado)
                .containsExactly(tuple("1D3", null));

        FichaVantagem dominio = comprar("VDM", 1);

        assertThat(List.of(doDado(forca), doDado(dominio))).allSatisfy(dados ->
                assertThat(dados).extracting(DadoVantagemResponse::nome, DadoVantagemResponse::dado,
                                DadoVantagemResponse::proximoDado, DadoVantagemResponse::proximaVantagem)
                        .containsExactly(tuple("Força máxima", "1D4", "1D5", nomeDaVantagem("VDM"))));
        assertThat(dadosService.daFicha(fichaId)).hasSize(1);
        assertThat(vidaService.getEstadoCombate(fichaId).dados()).extracting(DadoVantagemResponse::dado)
                .containsExactly("1D4");
    }

    @Test
    @DisplayName("Sem sequência própria, usa os dados do jogo")
    void semFacesUsaOsDadosDoJogo() {
        VantagemConfig vantagem = daSigla("VTCE");
        efeitoService.criar(vantagem.getId(), jogo.getId(), dadoUp(null, null, null));
        sincronizar();
        int primeiro = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getNumeroFaces();

        FichaVantagem evasivo = comprar("VTCE", 1);

        assertThat(doDado(evasivo)).extracting(DadoVantagemResponse::nome, DadoVantagemResponse::dado)
                .containsExactly(tuple(vantagem.getNome(), "1D" + primeiro));
    }

    @Test
    @DisplayName("Faces inválidas são recusadas; fora do DADO_UP os campos não são gravados")
    void validacaoDasFaces() {
        Long vantagemId = daSigla("VTCE").getId();
        for (String faces : List.of("1,3", "3,101", "3,a", "3,,4", "3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23")) {
            assertThatThrownBy(() -> efeitoService.criar(vantagemId, jogo.getId(), dadoUp("D", faces, false)))
                    .as(faces).isInstanceOf(BusinessException.class);
        }

        VantagemEfeito certo = efeitoService.criar(vantagemId, jogo.getId(), dadoUp(" Dano ", "3, 4", true));
        assertThat(certo).extracting(VantagemEfeito::getDadoNome, VantagemEfeito::getDadoFaces,
                VantagemEfeito::getDadoReinicia).containsExactly("Dano", "3,4", true);

        VantagemEfeito vida = efeitoService.criar(vantagemId, jogo.getId(), new CriarVantagemEfeitoRequest(
                TipoEfeito.BONUS_VIDA, null, null, null, null, BigDecimal.ONE, null, null, null,
                "Dano", "3,4", true));
        assertThat(vida).extracting(VantagemEfeito::getDadoNome, VantagemEfeito::getDadoFaces,
                VantagemEfeito::getDadoReinicia).containsExactly(null, null, null);
    }

    @Test
    @DisplayName("Duplicar e exportar/importar levam os três campos; arquivo antigo continua importando")
    void camposViajamComOJogo() throws Exception {
        Jogo copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());
        sincronizar();
        assertThat(dadosDoJogo(copia.getId())).isEqualTo(dadosDoJogo(jogo.getId())).isNotEmpty();

        ConfigExportResponse arquivo = exportImportService.exportar(jogo.getId());
        String json = objectMapper.writeValueAsString(arquivo);
        Jogo vazio = jogoService.criarJogo(CriarJogoRequest.builder().nome("Vazio " + UUID.randomUUID()).build());
        apagarVantagens(vazio.getId());
        exportImportService.importar(vazio.getId(), objectMapper.readValue(json, ConfigImportRequest.class));
        sincronizar();
        assertThat(dadosDoJogo(vazio.getId())).isEqualTo(dadosDoJogo(jogo.getId()));

        String antigo = json.replaceAll(",\"dado(Nome|Faces|Reinicia)\":(\"[^\"]*\"|null|true|false|[0-9]+)", "");
        assertThat(antigo).doesNotContain("dadoFaces");
        assertThat(objectMapper.readValue(antigo, ConfigImportRequest.class)).isNotNull();
    }

    private void apagarVantagens(Long jogoId) {
        entityManager.createNativeQuery("UPDATE vantagem_efeito SET deleted_at = CURRENT_TIMESTAMP WHERE "
                        + "vantagem_config_id IN (SELECT id FROM vantagem_config WHERE jogo_id = :id)")
                .setParameter("id", jogoId).executeUpdate();
        vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).forEach(v -> {
            v.setNome(v.getNome() + " antiga");
            v.setSigla(null);
            v.delete();
        });
        sincronizar();
    }

    private List<String> dadosDoJogo(Long jogoId) {
        return entityManager.createQuery(
                        "SELECT e FROM VantagemEfeito e WHERE e.vantagemConfig.jogo.id = :id AND e.dadoFaces IS NOT NULL "
                                + "AND e.deletedAt IS NULL", VantagemEfeito.class)
                .setParameter("id", jogoId).getResultList().stream()
                .map(e -> e.getVantagemConfig().getNome() + "|" + e.getDadoNome() + "|" + e.getDadoFaces()
                        + "|" + e.getDadoReinicia())
                .sorted().toList();
    }

    private static CriarVantagemEfeitoRequest dadoUp(String nome, String faces, Boolean reinicia) {
        return new CriarVantagemEfeitoRequest(TipoEfeito.DADO_UP, null, null, null, null, null, null, null, null,
                nome, faces, reinicia);
    }

    private VantagemConfig daSigla(String sigla) {
        return vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> sigla.equals(v.getSigla())).findFirst().orElseThrow();
    }

    private String nomeDaVantagem(String sigla) {
        return daSigla(sigla).getNome();
    }

    private FichaVantagem comprar(String sigla, int nivel) {
        FichaVantagem salva = fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(fichaRepository.findById(fichaId).orElseThrow())
                .vantagemConfig(daSigla(sigla)).nivelAtual(nivel).custoPago(0).build());
        sincronizar();
        return salva;
    }

    private void nivel(FichaVantagem vantagem, int nivel) {
        fichaVantagemRepository.findById(vantagem.getId()).orElseThrow().setNivelAtual(nivel);
        sincronizar();
    }

    private List<DadoVantagemResponse> doDado(FichaVantagem vantagem) {
        return dadosService.porVantagem(fichaId).getOrDefault(vantagem.getId(), List.of());
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
