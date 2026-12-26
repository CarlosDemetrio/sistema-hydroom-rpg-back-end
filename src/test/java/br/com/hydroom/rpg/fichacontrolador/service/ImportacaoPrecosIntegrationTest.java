package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
@ActiveProfiles("test")
@DisplayName("Importar nunca muda quanto um item vale")
class ImportacaoPrecosIntegrationTest {

    private static final String CONVERTIDOS = "Os preços agora estão em Bronze. O valor de cada item continua o mesmo.";

    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private MoedaConfigService moedaService;
    @Autowired private ConfigExportImportService exportacao;
    @Autowired private JsonMapper json;
    @Autowired private JdbcTemplate jdbc;
    @PersistenceContext private EntityManager entityManager;

    private Usuario mestre;
    private Long novo;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder().nome("Mestre").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        novo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Novo " + id).build()).getId();
        sincronizar();
    }

    @Test
    @DisplayName("Jogo antigo importa de um novo: passa para o Bronze e o que ele tinha é convertido")
    void antigoImportaDeNovo() throws Exception {
        Long antigo = jogoAntigo(15);

        assertThat(levar(novo, antigo)).containsExactly(CONVERTIDOS);

        assertThat(marcada(antigo)).isEqualTo("Bronze");
        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(150_000);
        assertThat(preco(antigo, "Adaga")).isEqualTo(6_000);
    }

    @ParameterizedTest(name = "Bronze {0}, destino em {1}: Adaga {2}, Espada Longa {3}")
    @CsvSource({"renomeado, Ouro, 1, 5", "renomeado, Prata, 60, 500"})
    @DisplayName("Sem a moeda do arquivo no destino, converte pelos valores do arquivo")
    void semAMoedaDoArquivo(String bronze, String marca, int adaga, int espada) throws Exception {
        Long antigo = jogoAntigo(15);
        marcar(antigo, marca);
        tirarBronze(antigo, bronze);

        List<String> avisos = levar(novo, antigo);

        assertThat(marcada(antigo)).isEqualTo(marca);
        assertThat(preco(antigo, "Adaga")).isEqualTo(adaga);
        assertThat(preco(antigo, "Espada Longa")).isEqualTo(espada);
        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(15);
        if (marca.equals("Ouro")) {
            assertThat(avisos).singleElement().asString().contains("arredondados para cima em Ouro", "Adaga");
        } else {
            assertThat(avisos).isEmpty();
        }
    }

    @ParameterizedTest(name = "Ouro = 10 Pratas no {0}: Adaga {1}")
    @CsvSource({"destino, 6", "arquivo, 1"})
    @DisplayName("Ouro valendo outra coisa de um lado: o preço é medido pela moeda que os dois têm")
    void mesmaMoedaOutroValorSemAMarcada(String lado, int adaga) throws Exception {
        Long antigo = jogoAntigo(15);
        ObjectNode arquivo;
        if (lado.equals("destino")) {
            jdbc.update("update moedas_config set relacao = 10 where jogo_id = ? and nome = 'Ouro'", antigo);
            moedaService.recalcular(antigo);
            sincronizar();
            tirarBronze(novo, "renomeado");
            arquivo = arquivo(novo);
        } else {
            tirarBronze(antigo, "renomeado");
            arquivo = arquivo(novo);
            relacao(arquivo, "Ouro", 10);
        }

        importar(antigo, arquivo);

        assertThat(marcada(antigo)).isEqualTo("Ouro");
        assertThat(preco(antigo, "Adaga")).isEqualTo(adaga);
        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(15);
    }

    @ParameterizedTest(name = "destino em {0}")
    @CsvSource({"Ouro", "Prata"})
    @DisplayName("Bronze apagado volta ao lugar e o jogo passa para ele, com o mesmo valor")
    void bronzeApagadoVolta(String marca) throws Exception {
        Long antigo = jogoAntigo(15);
        marcar(antigo, marca);
        tirarBronze(antigo, "apagado");
        long antes = emBase(antigo, "Espada do Mestre");

        levar(novo, antigo);

        assertThat(marcada(antigo)).isEqualTo("Bronze");
        assertThat(preco(antigo, "Adaga")).isEqualTo(6_000);
        // A Prata era a básica enquanto o Bronze estava excluído: agora vale 100 dele
        assertThat(emBase(antigo, "Espada do Mestre")).isEqualTo(antes * 100);
    }

    @Test
    @DisplayName("Arquivo em Prata num jogo sem o Bronze: a Adaga vale o mesmo, não cem vezes mais")
    void prataSemBronzeNoDestino() throws Exception {
        marcar(novo, "Prata");
        jdbc.update("update item_configs set valor = valor / 100 where jogo_id = ?", novo);
        sincronizar();
        Long antigo = jogoAntigo(15);
        tirarBronze(antigo, "apagado");

        levar(novo, antigo);

        assertThat(marcada(antigo)).isEqualTo("Prata");
        assertThat(preco(antigo, "Adaga")).isEqualTo(60);
        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(1500);
    }

    @Test
    @DisplayName("Jogo novo importa de um antigo: continua no Bronze e o que entra é convertido")
    void novoImportaDeAntigo() throws Exception {
        Long antigo = jogoAntigo(15);

        assertThat(levar(antigo, novo)).containsExactly(CONVERTIDOS);

        assertThat(marcada(novo)).isEqualTo("Bronze");
        assertThat(preco(novo, "Espada do Mestre")).isEqualTo(150_000);
        assertThat(preco(novo, "Adaga")).isEqualTo(6_000);
    }

    @Test
    @DisplayName("Moedas em uso ficam, e mesmo assim o item que entra vale o que valia")
    void moedaEmUso() throws Exception {
        Long antigo = jogoAntigo(15);
        jdbc.update("update moedas_config set relacao = 50 where jogo_id = ? and nome = 'Joia'", antigo);
        sincronizar();

        assertThat(levar(novo, antigo)).containsExactly(CONVERTIDOS);

        assertThat(moedaService.listar(antigo)).filteredOn(m -> m.getNome().equals("Joia"))
                .extracting(MoedaConfig::getRelacao).containsExactly(50L);
        assertThat(marcada(antigo)).isEqualTo("Bronze");
        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(150_000);
        assertThat(preco(antigo, "Adaga")).isEqualTo(6_000);
    }

    @Test
    @DisplayName("Mesma moeda dos dois lados: nada muda e não há aviso")
    void mesmaMoeda() throws Exception {
        Long outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build())
                .getId();
        sincronizar();

        assertThat(levar(novo, outro)).isEmpty();

        assertThat(preco(outro, "Adaga")).isEqualTo(6_000);
    }

    @Test
    @DisplayName("Arquivo sem moedas: o número fica e há aviso")
    void arquivoSemMoeda() throws Exception {
        Long antigo = jogoAntigo(15);
        ObjectNode arquivo = arquivo(antigo);
        arquivo.putArray("moedas");

        assertThat(importar(novo, arquivo)).singleElement().asString().startsWith("Não foi possível converter");

        assertThat(preco(novo, "Espada do Mestre")).isEqualTo(15);
        assertThat(preco(novo, "Adaga")).isEqualTo(6_000);
        assertThat(marcada(novo)).isEqualTo("Bronze");
    }

    @Test
    @DisplayName("Arquivo sem a moeda dos preços do jogo: as moedas do jogo ficam e nada é convertido")
    void arquivoSemAMoedaDoJogo() throws Exception {
        Long antigo = jogoAntigo(15);
        ObjectNode arquivo = arquivo(antigo);
        ObjectNode cobre = arquivo.putArray("moedas").addObject();
        cobre.put("nome", "Cobre").put("cor", "#aa5500").put("ordemExibicao", 1).put("relacao", 1)
                .put("precoCatalogo", true);

        assertThat(importar(novo, arquivo)).singleElement().asString()
                .contains("sem preço", "Espada do Mestre");

        assertThat(moedaService.listar(novo)).extracting(MoedaConfig::getNome)
                .containsExactly("Bronze", "Prata", "Ouro", "Joia", "Cobre");
        assertThat(marcada(novo)).isEqualTo("Bronze");
        assertThat(preco(novo, "Adaga")).isEqualTo(6_000);
        assertThat(preco(novo, "Espada do Mestre")).isNull();
    }

    @Test
    @DisplayName("Item excluído restaurado pela importação volta ativo e na moeda nova")
    void excluidoRestaurado() throws Exception {
        Long antigo = jogoAntigo(15);
        jdbc.update("update item_configs set deleted_at = current_timestamp, nome = 'Adaga' where jogo_id = ?",
                antigo);
        sincronizar();

        levar(novo, antigo);

        assertThat(preco(antigo, "Adaga")).isEqualTo(6_000);
    }

    @Test
    @DisplayName("Preço do jogo que não cabe na menor moeda: fica a do jogo, e o que entra é arredondado")
    void precoDoJogoAlemDoLimite() throws Exception {
        Long antigo = jogoAntigo(30_000_000);

        List<String> avisos = levar(novo, antigo);

        assertThat(marcada(antigo)).isEqualTo("Ouro");
        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(30_000_000);
        assertThat(preco(antigo, "Adaga")).isEqualTo(1);
        assertThat(preco(antigo, "Passo Entre Mundos")).isEqualTo(125_000);
        assertThat(avisos).singleElement().asString().contains("arredondados para cima em Ouro");
    }

    @Test
    @DisplayName("Preço do arquivo que não cabe na moeda do jogo: entra sem preço, com aviso, e o resto entra")
    void precoDoArquivoAlemDoLimite() throws Exception {
        Long antigo = jogoAntigo(30_000_000);

        List<String> avisos = levar(antigo, novo);

        assertThat(marcada(novo)).isEqualTo("Bronze");
        assertThat(preco(novo, "Adaga")).isEqualTo(6_000);
        assertThat(preco(novo, "Espada do Mestre")).isNull();
        assertThat(avisos).singleElement().asString().contains("sem preço", "Espada do Mestre");
    }

    @Test
    @DisplayName("Moeda de mesmo nome com outro valor no arquivo não muda o preço do jogo")
    void mesmoNomeOutroValor() throws Exception {
        Long antigo = jogoAntigo(15);
        long antes = emBase(antigo, "Espada do Mestre");
        Long outro = jogoAntigo(7);
        jdbc.update("update item_configs set nome = 'Outra' where jogo_id = ?", outro);
        sincronizar();
        ObjectNode arquivo = arquivo(outro);
        relacao(arquivo, "Ouro", 10);

        importar(antigo, arquivo);

        assertThat(emBase(antigo, "Espada do Mestre")).isEqualTo(antes);
        // 7 do Ouro do arquivo, que valia 10 Pratas de 100
        assertThat(emBase(antigo, "Outra")).isEqualTo(7_000);
    }

    @Test
    @DisplayName("Jogo em Bronze importa Ouro com a Prata valendo menos: a Adaga não muda")
    void marcaDiferenteOutroValor() throws Exception {
        Long antigo = jogoAntigo(15);
        long antes = emBase(novo, "Adaga");
        ObjectNode arquivo = arquivo(antigo);
        relacao(arquivo, "Prata", 10);

        importar(novo, arquivo);

        assertThat(emBase(novo, "Adaga")).isEqualTo(antes);
    }

    @Test
    @DisplayName("Arquivo sem moeda marcada não apaga a marca do jogo")
    void arquivoSemMarca() throws Exception {
        ObjectNode arquivo = arquivo(jogoAntigo(15));
        arquivo.get("moedas").forEach(m -> ((ObjectNode) m).put("precoCatalogo", false));

        importar(novo, arquivo);

        assertThat(moedaService.listar(novo)).filteredOn(MoedaConfig::isPrecoCatalogo)
                .extracting(MoedaConfig::getNome).containsExactly("Bronze");
    }

    @Test
    @DisplayName("Importar duas vezes e voltar o arquivo antigo não converte de novo")
    void repetirNaoAcumula() throws Exception {
        Long antigo = jogoAntigo(15);
        ObjectNode velho = arquivo(antigo);

        levar(novo, antigo);
        levar(novo, antigo);
        importar(antigo, velho);

        assertThat(preco(antigo, "Espada do Mestre")).isEqualTo(150_000);
        assertThat(preco(antigo, "Adaga")).isEqualTo(6_000);
        assertThat(moedaService.listar(antigo)).filteredOn(MoedaConfig::isPrecoCatalogo)
                .extracting(MoedaConfig::getNome).containsExactly("Bronze");
    }

    @Test
    @DisplayName("Relações enormes no arquivo não derrubam a importação nem mudam preço")
    void relacoesEnormes() throws Exception {
        Long antigo = jogoAntigo(15);
        long antes = emBase(antigo, "Espada do Mestre");
        ObjectNode arquivo = arquivo(novo);
        for (String moeda : List.of("Prata", "Ouro", "Joia")) {
            relacao(arquivo, moeda, 1_000_000_000_000L);
        }
        arquivo.get("moedas").forEach(m -> ((ObjectNode) m).put("precoCatalogo", false));

        importar(antigo, arquivo);

        assertThat(emBase(antigo, "Espada do Mestre")).isEqualTo(antes);
    }

    private void marcar(Long jogoId, String moeda) {
        jdbc.update("update moedas_config set preco_catalogo = (nome = ?) where jogo_id = ?", moeda, jogoId);
        sincronizar();
    }

    private void tirarBronze(Long jogoId, String como) {
        if (como.equals("renomeado")) {
            jdbc.update("update moedas_config set nome = 'Cobre' where jogo_id = ? and nome = 'Bronze'", jogoId);
            sincronizar();
        } else {
            moedaService.deletar(jdbc.queryForObject(
                    "select id from moedas_config where jogo_id = ? and nome = 'Bronze'", Long.class, jogoId));
            sincronizar();
        }
    }

    private long emBase(Long jogoId, String nome) {
        return (long) preco(jogoId, nome) * moedaService.listar(jogoId).stream().filter(MoedaConfig::isPrecoCatalogo)
                .findFirst().orElseThrow().getValorBase();
    }

    private void relacao(ObjectNode arquivo, String moeda, long relacao) {
        arquivo.get("moedas").forEach(m -> {
            if (m.get("nome").asString().equals(moeda)) {
                ((ObjectNode) m).put("relacao", relacao);
            }
        });
    }

    /** Como um jogo de antes: Ouro marcado, sem uso, e um item próprio. */
    private Long jogoAntigo(int valor) {
        Jogo antigo = Jogo.builder().nome("Antigo " + UUID.randomUUID()).jogoAtivo(false).build();
        entityManager.persist(antigo);
        entityManager.persist(JogoParticipante.builder().jogo(antigo).usuario(mestre)
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());
        moedaService.criarPadrao(antigo);
        var raridade = RaridadeItemConfig.builder().jogo(antigo).nome("Comum").cor("#9d9d9d").ordemExibicao(1).build();
        entityManager.persist(raridade);
        var tipo = TipoItemConfig.builder().jogo(antigo).nome("Espada Longa").categoria(CategoriaItem.ARMA)
                .ordemExibicao(1).build();
        entityManager.persist(tipo);
        entityManager.persist(ItemConfig.builder().jogo(antigo).nome("Espada do Mestre").raridade(raridade).tipo(tipo)
                .peso(BigDecimal.ONE).valor(valor).nivelMinimo(1).ordemExibicao(1).build());
        sincronizar();
        return antigo.getId();
    }

    private ObjectNode arquivo(Long jogoId) throws Exception {
        return (ObjectNode) json.readTree(json.writeValueAsString(exportacao.exportar(jogoId)));
    }

    private List<String> importar(Long jogoId, ObjectNode arquivo) throws Exception {
        List<String> avisos = exportacao.importar(jogoId, json.treeToValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        return avisos;
    }

    private List<String> levar(Long de, Long para) throws Exception {
        return importar(para, arquivo(de));
    }

    private String marcada(Long jogoId) {
        return moedaService.listar(jogoId).stream().filter(MoedaConfig::isPrecoCatalogo)
                .map(MoedaConfig::getNome).findFirst().orElseThrow();
    }

    private Integer preco(Long jogoId, String nome) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(i -> i.getNome().equals(nome)).findFirst().orElseThrow().getValor();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
