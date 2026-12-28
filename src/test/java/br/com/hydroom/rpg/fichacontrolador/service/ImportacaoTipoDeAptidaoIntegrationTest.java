package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
@ActiveProfiles("test")
@DisplayName("Importar: o tipo de aptidão casa sem olhar acento nem maiúsculas")
class ImportacaoTipoDeAptidaoIntegrationTest {

    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfigExportImportService exportacao;
    @Autowired private JsonMapper json;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private EntityManager entityManager;

    private Long origem;
    private Long destino;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        origem = jogoService.criarJogo(CriarJogoRequest.builder().nome("Origem " + id).build()).getId();
        destino = jogoService.criarJogo(CriarJogoRequest.builder().nome("Destino " + id).build()).getId();
    }

    @Test
    @DisplayName("arquivo com Física num jogo com FISICA: não repete o tipo nem troca o nome")
    void arquivoNovoEmJogoAntigo() throws Exception {
        renomear(destino, "FISICA", "MENTAL");

        importar("Física", "Mental");

        assertThat(tipos(destino)).containsExactly("FISICA", "MENTAL");
        assertThat(tipoDaAptidao(destino, "Malabarismo")).isEqualTo("FISICA");
    }

    @Test
    @DisplayName("arquivo com FISICA num jogo com Física: o mesmo no sentido contrário")
    void arquivoAntigoEmJogoNovo() throws Exception {
        renomear(origem, "FISICA", "MENTAL");

        importar("FISICA", "MENTAL");

        assertThat(tipos(destino)).containsExactly("Física", "Mental");
        assertThat(tipoDaAptidao(destino, "Malabarismo")).isEqualTo("Física");
    }

    @Test
    @DisplayName("tipo excluído no jogo volta com o nome que tinha")
    void excluidoVoltaComONome() throws Exception {
        renomear(destino, "FISICA", "MENTAL");
        jdbc.update("update aptidao_config set deleted_at = current_timestamp where jogo_id = ?", destino);
        jdbc.update("update tipo_aptidao set deleted_at = current_timestamp where jogo_id = ?", destino);
        entityManager.clear();

        importar("Física", "Mental");

        assertThat(tipos(destino)).containsExactly("FISICA", "MENTAL");
        assertThat(tipoDaAptidao(destino, "Malabarismo")).isEqualTo("FISICA");
    }

    /** Exporta a origem, acrescenta uma aptidão nova do primeiro tipo e importa no destino. */
    private void importar(String fisica, String mental) throws Exception {
        entityManager.flush();
        ObjectNode arquivo = (ObjectNode) json.readTree(json.writeValueAsString(exportacao.exportar(origem)));
        assertThat(arquivo.get("tiposAptidao").findValuesAsString("nome")).containsExactly(fisica, mental);
        ArrayNode aptidoes = (ArrayNode) arquivo.get("aptidoes");
        ObjectNode nova = (ObjectNode) aptidoes.get(0).deepCopy();
        nova.put("nome", "Malabarismo").put("tipoAptidaoNome", fisica);
        aptidoes.add(nova);

        exportacao.importar(destino, json.treeToValue(arquivo, ConfigImportRequest.class));
        entityManager.flush();
    }

    private void renomear(Long jogoId, String fisica, String mental) {
        entityManager.flush();
        jdbc.update("update tipo_aptidao set nome = ? where jogo_id = ? and nome = 'Física'", fisica, jogoId);
        jdbc.update("update tipo_aptidao set nome = ? where jogo_id = ? and nome = 'Mental'", mental, jogoId);
        entityManager.clear();
    }

    private List<String> tipos(Long jogoId) {
        return jdbc.queryForList("select nome from tipo_aptidao where jogo_id = ? and deleted_at is null order by id",
                String.class, jogoId);
    }

    private String tipoDaAptidao(Long jogoId, String nome) {
        return jdbc.queryForObject("select t.nome from aptidao_config a join tipo_aptidao t on t.id = a.tipo_aptidao_id "
                + "where a.jogo_id = ? and a.nome = ?", String.class, jogoId, nome);
    }
}
