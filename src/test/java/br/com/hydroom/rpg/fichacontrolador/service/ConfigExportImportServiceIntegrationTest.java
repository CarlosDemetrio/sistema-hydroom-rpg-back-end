package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("ConfigExportImportService — Testes de Integração")
class ConfigExportImportServiceIntegrationTest {

    @Autowired private ConfigExportImportService configExportImportService;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private JogoParticipanteRepository jogoParticipanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private GeneroConfigRepository generoRepository;
    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private EntityManager entityManager;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RegrasJogoRepository regrasJogoRepository;
    @Autowired private PartesDoJogoService partesDoJogoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.repository.MembroCorpoConfigRepository membroCorpoRepository;

    private static final AtomicInteger counter = new AtomicInteger();

    private Usuario mestre;
    private Jogo jogoA;
    private Jogo jogoB;

    @BeforeEach
    void setUp() {
        int id = counter.incrementAndGet();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Export " + id)
                .email("mestre-exp-" + id + "@test.com")
                .provider("google")
                .providerId("google-exp-" + id)
                .build());

        setAuthentication(mestre.getEmail(), "ROLE_MESTRE");

        jogoA = jogoRepository.save(Jogo.builder().nome("Jogo A").jogoAtivo(true).build());
        jogoParticipanteRepository.save(JogoParticipante.builder()
                .jogo(jogoA).usuario(mestre).role(RoleJogo.MESTRE)
                .status(StatusParticipante.APROVADO).build());

        jogoB = jogoRepository.save(Jogo.builder().nome("Jogo B").jogoAtivo(false).build());
        jogoParticipanteRepository.save(JogoParticipante.builder()
                .jogo(jogoB).usuario(mestre).role(RoleJogo.MESTRE)
                .status(StatusParticipante.APROVADO).build());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("deve exportar configurações do jogo com nome correto")
    void deveExportarConfiguracoesDoJogo() {
        generoRepository.save(GeneroConfig.builder()
                .jogo(jogoA).nome("Masculino").ordemExibicao(1).build());

        ConfigExportResponse export = configExportImportService.exportar(jogoA.getId());

        assertThat(export).isNotNull();
        assertThat(export.jogoNome()).isEqualTo("Jogo A");
        assertThat(export.generos()).hasSize(1);
        assertThat(export.generos().get(0).nome()).isEqualTo("Masculino");
    }

    @Test
    @DisplayName("deve importar configurações de um jogo para outro")
    void deveImportarConfiguracoesParaOutroJogo() {
        atributoRepository.save(AtributoConfig.builder()
                .jogo(jogoA).nome("Força").abreviacao("FOR").ordemExibicao(1).build());

        ConfigExportResponse export = configExportImportService.exportar(jogoA.getId());

        ConfigImportRequest importRequest = new ConfigImportRequest(
                export.atributos(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                null, null, null, null, null, null, null);

        configExportImportService.importar(jogoB.getId(), importRequest);

        List<AtributoConfig> atributosB = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoB.getId());
        assertThat(atributosB).hasSize(1);
        assertThat(atributosB.get(0).getNome()).isEqualTo("Força");
    }

    @Test
    @DisplayName("deve ignorar itens com nome duplicado na importação")
    void deveIgnorarNomesDuplicadosNaImportacao() {
        atributoRepository.save(AtributoConfig.builder()
                .jogo(jogoA).nome("Força").abreviacao("FOR").ordemExibicao(1).build());

        ConfigExportResponse export = configExportImportService.exportar(jogoA.getId());
        ConfigImportRequest importRequest = new ConfigImportRequest(
                export.atributos(), List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
                null, null, null, null, null, null, null);

        // Importar duas vezes
        configExportImportService.importar(jogoB.getId(), importRequest);
        configExportImportService.importar(jogoB.getId(), importRequest);

        List<AtributoConfig> atributosB = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoB.getId());
        assertThat(atributosB).hasSize(1); // Não deve duplicar
    }

    @Test
    @DisplayName("exportar e importar em jogo vazio deve manter a contagem de cada tipo de configuração")
    void deveImportarTodasAsConfiguracoesDoJogoPadrao() {
        Jogo origem = jogoService.criarJogo(CriarJogoRequest.builder().nome("Padrão completo").build());
        entityManager.flush();
        ContagemConfiguracoes.completar(entityManager, origem.getId());
        Map<String, Long> esperado = ContagemConfiguracoes.contar(entityManager, origem.getId());

        // Passa por JSON, como o arquivo que o Mestre baixa e envia de volta
        String arquivo = objectMapper.writeValueAsString(configExportImportService.exportar(origem.getId()));
        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(ContagemConfiguracoes.contar(entityManager, jogoB.getId())).isEqualTo(esperado);
    }

    @Test
    @DisplayName("importação recusa pontos devolvidos fora de 0 a 100")
    void deveRecusarPontosDevolvidosForaDaFaixa() {
        for (int pontos : new int[] {-1, 101}) {
            String arquivo = """
                    {"jogoNome":"Faixa","atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],"classes":[],
                     "dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],
                     "presencas":[],"racas":[],
                     "vantagens":[{"nome":"Manco","sigla":"DMAN","nivelMaximo":1,"formulaCusto":"0",
                                   "tipoVantagem":"DESVANTAGEM","pontosDevolvidos":%d}]}
                    """.formatted(pontos);
            ConfigImportRequest pedido = objectMapper.readValue(arquivo, ConfigImportRequest.class);

            assertThatThrownBy(() -> configExportImportService.importar(jogoB.getId(), pedido))
                    .isInstanceOf(ValidationException.class)
                    .hasMessage("Pontos devolvidos de 'Manco': use um valor de 0 a 100");
        }
    }

    @Test
    @DisplayName("arquivo exportado no formato antigo continua importável")
    void deveImportarArquivoNoFormatoAntigo() {
        String antigo = """
                {"jogoNome":"Antigo","atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],
                 "classes":[{"nome":"Guerreiro","descricao":null,"ordemExibicao":1}],
                 "dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],
                 "niveis":[{"nivel":1,"xpNecessaria":0,"pontosAtributo":3,"pontosAptidao":3,"limitadorAtributo":10}],
                 "presencas":[],"racas":[{"nome":"Humano","descricao":null,"ordemExibicao":1}],
                 "vantagens":[{"nome":"Sorte","descricao":null,"sigla":null,"nivelMaximo":1,
                               "formulaCusto":"custo_base","descricaoEfeito":null,"ordemExibicao":1}]}
                """;

        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(ContagemConfiguracoes.contar(entityManager, jogoB.getId()))
                .containsEntry("ClassePersonagem", 1L)
                .containsEntry("Raca", 1L)
                .containsEntry("VantagemConfig", 1L)
                .containsEntry("NivelConfig", 1L);
    }

    @Test
    @DisplayName("as partes desligadas vão no arquivo e valem no jogo que importa")
    void deveLevarAsRegrasNoArquivo() {
        regrasJogoRepository.save(RegrasJogo.builder().jogo(jogoA)
                .partesDesligadas(Set.of("ESSENCIA", "PESO_CARGA"))
                .danoMembroAfetaVidaTotal(false).danoExcedenteContinua(true).build());
        membroCorpoRepository.save(br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig.builder()
                .jogo(jogoA).nome("Cauda").porcentagemVida(new java.math.BigDecimal("0.10"))
                .posicao(br.com.hydroom.rpg.fichacontrolador.model.enums.PosicaoNoCorpo.PE_DIREITO).build());

        String arquivo = objectMapper.writeValueAsString(configExportImportService.exportar(jogoA.getId()));
        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        PartesDoJogo partes = partesDoJogoService.doJogo(jogoB.getId());
        assertThat(partes.desligadas())
                .containsExactlyInAnyOrder(ParteDoJogo.ESSENCIA, ParteDoJogo.PESO_CARGA, ParteDoJogo.INFLUENCIA, ParteDoJogo.BADALARES, ParteDoJogo.MESA_ONLINE);
        assertThat(partes.danoMembroAfetaVidaTotal()).isFalse();
        assertThat(partes.danoExcedenteContinua()).isTrue();
        assertThat(regrasJogoService.buscar(jogoB.getId()).danoExcedenteContinua()).isTrue();
        assertThat(membroCorpoRepository.findByJogoIdOrderByOrdemExibicao(jogoB.getId()))
                .extracting(br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig::getPosicao)
                .containsExactly(br.com.hydroom.rpg.fichacontrolador.model.enums.PosicaoNoCorpo.PE_DIREITO);
    }

    @Test
    @DisplayName("arquivo sem as regras não mexe nas partes do jogo")
    void arquivoSemRegrasNaoMexe() {
        regrasJogoRepository.save(RegrasJogo.builder().jogo(jogoB)
                .partesDesligadas(Set.of("AMEACA")).danoExcedenteContinua(true).build());
        String antigo = """
                {"jogoNome":"Antigo","atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],"classes":[],
                 "dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],
                 "presencas":[],"racas":[],"vantagens":[]}
                """;

        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(partesDoJogoService.doJogo(jogoB.getId()).desligadas())
                .containsExactlyInAnyOrder(ParteDoJogo.AMEACA, ParteDoJogo.INFLUENCIA, ParteDoJogo.BADALARES, ParteDoJogo.MESA_ONLINE);
        assertThat(partesDoJogoService.doJogo(jogoB.getId()).danoExcedenteContinua()).isTrue();
    }

    @Test
    @DisplayName("as regras do jogador vão no arquivo; arquivo sem os campos não muda nada")
    void deveLevarAsRegrasDoJogadorNoArquivo() {
        regrasJogoRepository.save(RegrasJogo.builder().jogo(jogoA)
                .jogadorRedistribuiPontos(false).modoPegarItem(ModoPegarItem.SO_O_MESTRE).jogadorSomaDinheiro(false)
                .jogadorCuraTudo(false).jogadorVeItensDoMestre(false).numeroSorteTravado(true).build());

        String arquivo = objectMapper.writeValueAsString(configExportImportService.exportar(jogoA.getId()));
        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();
        conferirRegrasDoJogadorTrocadas(jogoB.getId());

        String antigo = arquivo.replaceAll(
                ",\"(jogadorRedistribuiPontos|modoPegarItem|jogadorSomaDinheiro|jogadorCuraTudo|"
                        + "jogadorVeItensDoMestre|numeroSorteTravado)\":(true|false|\"[A-Z_]+\")", "");
        assertThat(antigo).doesNotContain("jogadorRedistribuiPontos", "modoPegarItem", "numeroSorteTravado");
        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();
        conferirRegrasDoJogadorTrocadas(jogoB.getId());
    }

    private void conferirRegrasDoJogadorTrocadas(Long jogoId) {
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        assertThat(partes.jogadorRedistribuiPontos()).isFalse();
        assertThat(partes.modoPegarItem()).isEqualTo(ModoPegarItem.SO_O_MESTRE);
        assertThat(partes.jogadorSomaDinheiro()).isFalse();
        assertThat(partes.jogadorCuraTudo()).isFalse();
        assertThat(partes.jogadorVeItensDoMestre()).isFalse();
        assertThat(partes.numeroSorteTravado()).isTrue();
    }

    @Test
    @DisplayName("o excedente nasce desligado, grava e não muda quando vem nulo")
    void regraDoExcedente() {
        assertThat(regrasJogoService.buscar(jogoA.getId()).danoExcedenteContinua()).isFalse();

        regrasJogoService.atualizar(jogoA.getId(), new br.com.hydroom.rpg.fichacontrolador.dto.request
                .AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, null, null, true, null));
        regrasJogoService.atualizar(jogoA.getId(), new br.com.hydroom.rpg.fichacontrolador.dto.request
                .AtualizarRegrasJogoRequest(null, null));
        entityManager.flush();
        entityManager.clear();

        assertThat(regrasJogoService.buscar(jogoA.getId()).danoExcedenteContinua()).isTrue();
    }

    @Test
    @DisplayName("importação deve recusar sigla já usada no jogo, como no cadastro")
    void deveRecusarSiglaRepetidaNaImportacao() {
        atributoRepository.save(AtributoConfig.builder()
                .jogo(jogoB).nome("Força").abreviacao("FOR").ordemExibicao(1).build());

        assertThatThrownBy(() -> configExportImportService.importar(jogoB.getId(), comBonus("For", "nivel")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("importação deve recusar fórmula com variável desconhecida, como no cadastro")
    void deveRecusarFormulaInvalidaNaImportacao() {
        assertThatThrownBy(() -> configExportImportService.importar(jogoB.getId(), comBonus("BBA", "XYZ + 1")))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("importação deve copiar custo e efeito customizado como estão na origem")
    void deveCopiarCustoEEfeitoCustomizadoComoEstaoNaOrigem() {
        configExportImportService.importar(jogoB.getId(), comVantagem(null));
        entityManager.flush();
        entityManager.clear();

        var vantagem = entityManager.createQuery(
                        "SELECT v FROM VantagemConfig v WHERE v.jogo.id = :id", VantagemConfig.class)
                .setParameter("id", jogoB.getId()).getSingleResult();
        assertThat(vantagem.getFormulaCusto()).isEqualTo("nivel * 2");
        assertThat(vantagem.getEfeitos()).singleElement()
                .satisfies(e -> assertThat(e.getFormula()).isNull());
    }

    @Test
    @DisplayName("importação deve recusar sigla de vantagem já usada no jogo")
    void deveRecusarSiglaDeVantagemRepetidaNaImportacao() {
        atributoRepository.save(AtributoConfig.builder()
                .jogo(jogoB).nome("Força").abreviacao("FOR").ordemExibicao(1).build());

        assertThatThrownBy(() -> configExportImportService.importar(jogoB.getId(), comVantagem("For")))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("importação deve restaurar registro excluído de qualquer tipo que esteja no arquivo")
    void deveRestaurarExcluidosDeQualquerTipo() {
        Jogo origem = jogoService.criarJogo(CriarJogoRequest.builder().nome("Com excluídos").build());
        entityManager.flush();
        ContagemConfiguracoes.completar(entityManager, origem.getId());
        Map<String, Long> esperado = ContagemConfiguracoes.contar(entityManager, origem.getId());
        ConfigExportResponse arquivo = configExportImportService.exportar(origem.getId());

        for (Class<? extends BaseEntity> tipo : List.of(AtributoConfig.class, TipoAptidao.class,
                AptidaoConfig.class, BonusConfig.class, ClassePersonagem.class, DadoProspeccaoConfig.class,
                GeneroConfig.class, IndoleConfig.class, MembroCorpoConfig.class, NivelConfig.class,
                PresencaConfig.class, Raca.class, VantagemConfig.class, CategoriaVantagem.class,
                PontosVantagemConfig.class, RaridadeItemConfig.class, TipoItemConfig.class, ItemConfig.class,
                HabilidadeConfig.class, NpcDificuldadeConfig.class)) {
            excluirPrimeiro(tipo, origem.getId());
        }

        configExportImportService.importar(origem.getId(), comoArquivo(arquivo));
        entityManager.flush();
        entityManager.clear();

        assertThat(ContagemConfiguracoes.contar(entityManager, origem.getId())).isEqualTo(esperado);
    }

    @Test
    @DisplayName("registro restaurado recebe os dados do arquivo, sem os sub-registros antigos")
    void deveRestaurarComDadosDoArquivoSemSubRegistrosAntigos() {
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Item excluído").build());
        entityManager.flush();
        ContagemConfiguracoes.completar(entityManager, jogo.getId());
        ItemConfig item = excluirPrimeiro(ItemConfig.class, jogo.getId());
        CategoriaVantagem categoria = excluirPrimeiro(CategoriaVantagem.class, jogo.getId());
        String raridade = nomeLigado(item.getId(), "raridade_item_configs", "raridade_id");
        String tipo = nomeLigado(item.getId(), "tipo_item_configs", "tipo_id");

        configExportImportService.importar(jogo.getId(), objectMapper.readValue("""
                {"atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],"classes":[],"dadosProspeccao":[],
                 "generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],"presencas":[],"racas":[],"vantagens":[],
                 "categoriasVantagem":[{"nome":"%s","cor":"#000000"}],
                 "itens":[{"nome":"%s","raridadeNome":"%s","tipoNome":"%s","peso":9.5,"nivelMinimo":3,"efeitos":[],"requisitos":[]}]}
                """.formatted(categoria.getNome(), item.getNome(), raridade, tipo), ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(CategoriaVantagem.class, categoria.getId()).getCor()).isEqualTo("#000000");
        ItemConfig restaurado = entityManager.find(ItemConfig.class, item.getId());
        assertThat(restaurado.getDeletedAt()).isNull();
        assertThat(restaurado.getPeso()).isEqualByComparingTo("9.5");
        assertThat(restaurado.getEfeitos()).isEmpty();
        assertThat(restaurado.getRequisitos()).isEmpty();
    }

    @Test
    @DisplayName("fórmula ruim em efeito de item diz o item e a fórmula")
    void deveDizerOItemDaFormulaRuim() {
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Item com fórmula").build());
        entityManager.flush();
        String raridade = primeiroNome("RaridadeItemConfig", jogo.getId());
        String tipo = primeiroNome("TipoItemConfig", jogo.getId());
        ConfigImportRequest pedido = objectMapper.readValue("""
                {"atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],"classes":[],"dadosProspeccao":[],
                 "generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],"presencas":[],"racas":[],"vantagens":[],
                 "itens":[{"nome":"Anel torto","raridadeNome":"%s","tipoNome":"%s","peso":1,"requisitos":[],
                           "efeitos":[{"tipoEfeito":"FORMULA_CUSTOMIZADA","formula":"nivel +"}]}]}
                """.formatted(raridade, tipo), ConfigImportRequest.class);

        assertThatThrownBy(() -> configExportImportService.importar(jogo.getId(), pedido))
                .isInstanceOf(ValidationException.class)
                .hasMessage("Fórmula inválida no item 'Anel torto': 'nivel +'");
    }

    private String primeiroNome(String entidade, Long jogoId) {
        return entityManager.createQuery("SELECT e.nome FROM " + entidade
                        + " e WHERE e.jogo.id = :id ORDER BY e.id", String.class)
                .setParameter("id", jogoId).setMaxResults(1).getSingleResult();
    }

    @Test
    @DisplayName("importação que falha não grava nada")
    void naoDeveGravarNadaQuandoAImportacaoFalha() {
        // encerra a transação do teste para a importação abrir e desfazer a própria
        TestTransaction.flagForCommit();
        TestTransaction.end();
        try {
            ConfigImportRequest pedido = objectMapper.readValue("""
                    {"atributos":[{"nome":"Força","abreviacao":"FOR"}],"tiposAptidao":[],"aptidoes":[],
                     "bonus":[{"nome":"Ataque","sigla":"BBA","formulaBase":"XYZ"}],"classes":[],
                     "dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],
                     "presencas":[],"racas":[],"vantagens":[]}
                    """, ConfigImportRequest.class);

            assertThatThrownBy(() -> configExportImportService.importar(jogoB.getId(), pedido))
                    .isInstanceOf(ValidationException.class);

            assertThat(atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoB.getId())).isEmpty();
        } finally {
            jogoParticipanteRepository.deleteAll();
            jogoRepository.deleteById(jogoA.getId());
            jogoRepository.deleteById(jogoB.getId());
            usuarioRepository.deleteById(mestre.getId());
        }
    }

    @Test
    @DisplayName("arquivo no formato antigo restaura sem apagar o que ele não traz")
    void deveRestaurarPeloFormatoAntigoSemApagarSubRegistros() {
        Jogo jogo = jogoCompleto("Formato antigo");
        Map<String, Long> esperado = ContagemConfiguracoes.contar(entityManager, jogo.getId());
        ClassePersonagem classe = excluir(porNome(ClassePersonagem.class, jogo.getId(), "Classe Extra"));
        Raca raca = excluirPrimeiro(Raca.class, jogo.getId());
        VantagemConfig vantagem = excluir(porNome(VantagemConfig.class, jogo.getId(), "Insólitus Extra"));

        configExportImportService.importar(jogo.getId(), objectMapper.readValue("""
                {"atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],
                 "classes":[{"nome":"Classe Extra","ordemExibicao":1}],"dadosProspeccao":[],
                 "generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],"presencas":[],
                 "racas":[{"nome":"%s","ordemExibicao":1}],
                 "vantagens":[{"nome":"Insólitus Extra","formulaCusto":"custo_base"}]}
                """.formatted(raca.getNome()), ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(ContagemConfiguracoes.contar(entityManager, jogo.getId())).isEqualTo(esperado);
        assertThat(entityManager.find(ClassePersonagem.class, classe.getId()).getDeletedAt()).isNull();
        VantagemConfig restaurada = entityManager.find(VantagemConfig.class, vantagem.getId());
        assertThat(restaurada.getTipoVantagem()).isEqualTo(TipoVantagem.INSOLITUS);
        assertThat(restaurada.getCategoriaVantagem()).isNotNull();
        assertThat(restaurada.getSigla()).isEqualTo("ZZZ");
    }

    @Test
    @DisplayName("vantagem excluída usada por ficha volta como estava e os números não mudam")
    void deveRestaurarComoEstavaAVantagemUsadaPorFicha() {
        Jogo jogo = jogoCompleto("Ficha com vantagem");
        VantagemConfig vantagem = porNome(VantagemConfig.class, jogo.getId(), "Insólitus Extra");
        Long fichaId = fichaCom(jogo, vantagem);
        List<String> antes = numeros(fichaId);
        excluir(vantagem);

        configExportImportService.importar(jogo.getId(), arquivoDeVantagem("Insólitus Extra", "QQQ"));

        assertThat(numeros(fichaId)).isEqualTo(antes);
        VantagemConfig restaurada = entityManager.find(VantagemConfig.class, vantagem.getId());
        assertThat(restaurada.getDeletedAt()).isNull();
        assertThat(restaurada.getSigla()).isEqualTo("ZZZ");
        assertThat(restaurada.getFormulaCusto()).isEqualTo("custo_base");
        assertThat(restaurada.getEfeitos()).singleElement()
                .satisfies(e -> assertThat(e.getTipoEfeito()).isEqualTo(TipoEfeito.BONUS_ATRIBUTO));
    }

    @Test
    @DisplayName("registro usado por ficha achado pela sigla volta com o próprio nome")
    void naoDeveRenomearRegistroUsadoAchadoPelaSigla() {
        Jogo jogo = jogoCompleto("Sigla usada");
        VantagemConfig vantagem = porNome(VantagemConfig.class, jogo.getId(), "Insólitus Extra");
        fichaCom(jogo, vantagem);
        excluir(vantagem);

        configExportImportService.importar(jogo.getId(), arquivoDeVantagem("Outro Nome", "ZZZ"));
        entityManager.flush();
        entityManager.clear();

        VantagemConfig restaurada = entityManager.find(VantagemConfig.class, vantagem.getId());
        assertThat(restaurada.getDeletedAt()).isNull();
        assertThat(restaurada.getNome()).isEqualTo("Insólitus Extra");
    }

    @Test
    @DisplayName("atributo só conta como usado quando alguma ficha distribuiu valor nele")
    void deveContarAtributoComoUsadoApenasComValorDistribuido() {
        Jogo jogo = jogoCompleto("Atributo usado");
        List<AtributoConfig> atributos = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        AtributoConfig comValor = atributos.get(0);
        AtributoConfig semValor = atributos.get(1);
        Long fichaId = fichaCom(jogo, porNome(VantagemConfig.class, jogo.getId(), "Insólitus Extra"));
        entityManager.createQuery("UPDATE FichaAtributo a SET a.base = 5 "
                        + "WHERE a.ficha.id = :ficha AND a.atributoConfig.id = :atributo")
                .setParameter("ficha", fichaId)
                .setParameter("atributo", comValor.getId())
                .executeUpdate();
        entityManager.clear();
        excluir(entityManager.find(AtributoConfig.class, comValor.getId()));
        excluir(entityManager.find(AtributoConfig.class, semValor.getId()));

        configExportImportService.importar(jogo.getId(), objectMapper.readValue("""
                {"atributos":[{"nome":"%s","abreviacao":"%s","descricao":"do arquivo"},
                              {"nome":"%s","abreviacao":"%s","descricao":"do arquivo"}],
                 "tiposAptidao":[],"aptidoes":[],"bonus":[],"classes":[],"dadosProspeccao":[],"generos":[],
                 "indoles":[],"membrosCorpo":[],"niveis":[],"presencas":[],"racas":[],"vantagens":[]}
                """.formatted(comValor.getNome(), comValor.getAbreviacao(),
                semValor.getNome(), semValor.getAbreviacao()), ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(AtributoConfig.class, comValor.getId()).getDescricao())
                .isNotEqualTo("do arquivo");
        assertThat(entityManager.find(AtributoConfig.class, semValor.getId()).getDescricao())
                .isEqualTo("do arquivo");
    }

    @Test
    @DisplayName("sigla presa a um registro excluído é recusada dizendo que ele está excluído")
    void deveAvisarQueODonoDaSiglaEstaExcluido() {
        Jogo jogo = jogoCompleto("Duas excluídas");
        excluir(porNome(VantagemConfig.class, jogo.getId(), "Requisito Extra"));
        excluir(porNome(VantagemConfig.class, jogo.getId(), "Insólitus Extra"));

        assertThatThrownBy(() -> configExportImportService.importar(
                jogo.getId(), arquivoDeVantagem("Requisito Extra", "ZZZ")))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("excluído")
                .hasMessageContaining("Insólitus Extra");
    }

    @Test
    @DisplayName("condições de aptidão vão e voltam com os grupos")
    void condicoesDeAptidaoVaoEVoltam() {
        Jogo origem = jogoCompleto("Origem das condições");
        entityManager.flush();
        entityManager.clear();
        ConfigExportResponse arquivo = configExportImportService.exportar(origem.getId());

        configExportImportService.importar(jogoB.getId(), comoArquivo(arquivo));
        entityManager.flush();
        entityManager.clear();

        assertThat(condicoes(jogoB.getId())).isNotEmpty().isEqualTo(condicoes(origem.getId()));
    }

    @Test
    @DisplayName("alvo que falta fica de fora, arquivo antigo não apaga e o impossível entra sem condições")
    void condicoesComAlvoQueFalta() {
        String arquivo = """
                {"atributos":[],"tiposAptidao":[{"nome":"Física"}],"aptidoes":[
                   {"nome":"A","tipoAptidaoNome":"Física","requisitos":[
                      {"grupo":0,"tipo":"NIVEL","valorMinimo":2},
                      {"grupo":1,"tipo":"ATRIBUTO","atributoNome":"Não existe","valorMinimo":3}]},
                   {"nome":"B","tipoAptidaoNome":"Física","requisitos":[
                      {"grupo":0,"tipo":"APTIDAO","aptidaoNome":"C","valorMinimo":1}]},
                   {"nome":"C","tipoAptidaoNome":"Física","requisitos":[
                      {"grupo":0,"tipo":"APTIDAO","aptidaoNome":"B","valorMinimo":1}]}],
                 "bonus":[],"classes":[],"dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],
                 "niveis":[],"presencas":[],"racas":[],"vantagens":[]}
                """;

        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        // B entra enquanto C ainda não pede nada; C fecharia o ciclo e entra sem condições
        assertThat(condicoes(jogoB.getId())).containsExactly("A 0 NIVEL 2", "B 0 APTIDAO 1");

        excluir(porNome(AptidaoConfig.class, jogoB.getId(), "A"));
        String antigo = """
                {"atributos":[],"tiposAptidao":[],"aptidoes":[{"nome":"A","tipoAptidaoNome":"Física"}],
                 "bonus":[],"classes":[],"dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],
                 "niveis":[],"presencas":[],"racas":[],"vantagens":[]}
                """;
        configExportImportService.importar(jogoB.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        assertThat(condicoes(jogoB.getId())).contains("A 0 NIVEL 2");
    }

    private List<String> condicoes(Long jogoId) {
        return entityManager.createQuery("SELECT r FROM AptidaoRequisito r WHERE r.aptidaoConfig.jogo.id = :id "
                        + "ORDER BY r.aptidaoConfig.nome, r.grupo, r.tipo", AptidaoRequisito.class)
                .setParameter("id", jogoId).getResultList().stream()
                .map(r -> r.getAptidaoConfig().getNome() + " " + r.getGrupo() + " " + r.getTipo() + " "
                        + (r.getValorMinimo() != null ? r.getValorMinimo() : r.getNivelMinimo()))
                .toList();
    }

    private Jogo jogoCompleto(String nome) {
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome(nome).build());
        entityManager.flush();
        ContagemConfiguracoes.completar(entityManager, jogo.getId());
        return jogo;
    }

    private Long fichaCom(Jogo jogo, VantagemConfig vantagem) {
        Long racaId = entityManager.createQuery("SELECT MIN(r.id) FROM Raca r WHERE r.jogo.id = :id", Long.class)
                .setParameter("id", jogo.getId()).getSingleResult();
        Long classeId = porNome(ClassePersonagem.class, jogo.getId(), "Classe Extra").getId();
        Ficha ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Personagem", null, racaId, classeId, null, null, null, false));
        entityManager.persist(FichaVantagem.builder().ficha(ficha)
                .vantagemConfig(entityManager.getReference(VantagemConfig.class, vantagem.getId()))
                .nivelAtual(1).custoPago(0).build());
        entityManager.flush();
        entityManager.clear();
        return ficha.getId();
    }

    private List<String> numeros(Long fichaId) {
        entityManager.flush();
        entityManager.clear();
        fichaService.recalcularFicha(fichaId);
        entityManager.flush();
        entityManager.clear();
        List<String> numeros = new ArrayList<>();
        entityManager.createQuery("SELECT a FROM FichaAtributo a WHERE a.ficha.id = :id ORDER BY a.id",
                        FichaAtributo.class)
                .setParameter("id", fichaId)
                .getResultList()
                .forEach(a -> numeros.add("atributo " + a.getOutros() + "/" + a.getTotal()));
        entityManager.createQuery("SELECT v FROM FichaVida v WHERE v.ficha.id = :id", FichaVida.class)
                .setParameter("id", fichaId)
                .getResultList()
                .forEach(v -> numeros.add("vida " + v.getVidaTotal()));
        return numeros;
    }

    private ConfigImportRequest arquivoDeVantagem(String nome, String sigla) {
        return objectMapper.readValue("""
                {"atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],"classes":[],"dadosProspeccao":[],
                 "generos":[],"indoles":[],"membrosCorpo":[],"niveis":[],"presencas":[],"racas":[],
                 "vantagens":[{"nome":"%s","sigla":"%s","formulaCusto":"nivel * 9","tipoVantagem":"VANTAGEM",
                               "efeitos":[{"tipoEfeito":"BONUS_VIDA","valorFixo":50}]}]}
                """.formatted(nome, sigla), ConfigImportRequest.class);
    }

    private <T extends BaseEntity> T porNome(Class<T> tipo, Long jogoId, String nome) {
        return entityManager.createQuery("SELECT e FROM " + tipo.getSimpleName()
                        + " e WHERE e.jogo.id = :jogoId AND e.nome = :nome AND e.deletedAt IS NULL", tipo)
                .setParameter("jogoId", jogoId)
                .setParameter("nome", nome)
                .getSingleResult();
    }

    private <T extends BaseEntity> T excluir(T registro) {
        registro.delete();
        entityManager.merge(registro);
        entityManager.flush();
        entityManager.clear();
        return registro;
    }

    private ConfigImportRequest comoArquivo(ConfigExportResponse arquivo) {
        return objectMapper.readValue(objectMapper.writeValueAsString(arquivo), ConfigImportRequest.class);
    }

    private <T extends BaseEntity> T excluirPrimeiro(Class<T> tipo, Long jogoId) {
        T registro = entityManager.createQuery("SELECT e FROM " + tipo.getSimpleName()
                        + " e WHERE e.jogo.id = :jogoId AND e.deletedAt IS NULL ORDER BY e.id", tipo)
                .setParameter("jogoId", jogoId)
                .setMaxResults(1)
                .getSingleResult();
        registro.delete();
        entityManager.flush();
        entityManager.clear();
        return registro;
    }

    private String nomeLigado(Long itemId, String tabela, String coluna) {
        return (String) entityManager.createNativeQuery("select t.nome from item_configs i join " + tabela
                        + " t on t.id = i." + coluna + " where i.id = " + itemId)
                .getSingleResult();
    }

    private ConfigImportRequest comVantagem(String sigla) {
        return objectMapper.readValue("""
                {"atributos":[],"tiposAptidao":[],"aptidoes":[],"bonus":[],
                 "classes":[],"dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],
                 "niveis":[],"presencas":[],"racas":[],
                 "vantagens":[{"nome":"Sorte","sigla":%s,"formulaCusto":"nivel * 2",
                               "efeitos":[{"tipoEfeito":"FORMULA_CUSTOMIZADA"}]}]}
                """.formatted(sigla == null ? "null" : "\"" + sigla + "\""), ConfigImportRequest.class);
    }

    private ConfigImportRequest comBonus(String sigla, String formula) {
        return objectMapper.readValue("""
                {"atributos":[],"tiposAptidao":[],"aptidoes":[],
                 "bonus":[{"nome":"Ataque","sigla":"%s","formulaBase":"%s"}],
                 "classes":[],"dadosProspeccao":[],"generos":[],"indoles":[],"membrosCorpo":[],
                 "niveis":[],"presencas":[],"racas":[],"vantagens":[]}
                """.formatted(sigla, formula), ConfigImportRequest.class);
    }

    private void setAuthentication(String email, String role) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, null,
                        List.of(new SimpleGrantedAuthority(role))));
    }

    @Test
    @DisplayName("habilidades vão com classe, nível e anterior por nome; arquivo antigo não limpa a restaurada")
    void deveLevarProgressaoDasHabilidades() {
        Jogo origem = jogoService.criarJogo(CriarJogoRequest.builder().nome("Com progressão").build());
        Jogo destino = jogoService.criarJogo(CriarJogoRequest.builder().nome("Recebe progressão").build());
        ClassePersonagem guerreiro = porNome(ClassePersonagem.class, origem.getId(), "Caçador");
        ClassePersonagem extinta = ClassePersonagem.builder().jogo(origem).nome("Zz Extinta").build();
        entityManager.persist(extinta);
        HabilidadeConfig anterior = HabilidadeConfig.builder().jogo(origem).nome("Zz Firme")
                .classeIds(List.of(guerreiro.getId())).nivelMinimo(1).ordemExibicao(902).build();
        entityManager.persist(anterior);
        entityManager.persist(HabilidadeConfig.builder().jogo(origem).nome("Zz Quebra")
                .classeIds(List.of(guerreiro.getId())).nivelMinimo(8).evoluiDe(anterior).ordemExibicao(901).build());
        entityManager.persist(HabilidadeConfig.builder().jogo(origem).nome("Zz Órfã")
                .classeIds(List.of(extinta.getId())).nivelMinimo(3).ordemExibicao(903).build());
        extinta.delete();
        entityManager.flush();
        entityManager.clear();

        configExportImportService.importar(destino.getId(),
                comoArquivo(configExportImportService.exportar(origem.getId())));
        entityManager.flush();
        entityManager.clear();

        Long classeDoDestino = porNome(ClassePersonagem.class, destino.getId(), "Caçador").getId();
        HabilidadeConfig quebra = porNome(HabilidadeConfig.class, destino.getId(), "Zz Quebra");
        assertThat(quebra.getClasseIds()).containsExactly(classeDoDestino);
        assertThat(quebra.getNivelMinimo()).isEqualTo(8);
        assertThat(quebra.getEvoluiDe().getNome()).isEqualTo("Zz Firme");
        HabilidadeConfig orfa = porNome(HabilidadeConfig.class, destino.getId(), "Zz Órfã");
        assertThat(orfa.getClasseIds()).isEmpty();
        assertThat(orfa.getNivelMinimo()).isNull();

        excluir(quebra);
        entityManager.flush();
        entityManager.clear();
        @SuppressWarnings("unchecked")
        Map<String, Object> antigo = objectMapper.convertValue(
                configExportImportService.exportar(origem.getId()), Map.class);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> semProgressao = (List<Map<String, Object>>) antigo.get("habilidades");
        semProgressao.forEach(h -> h.keySet().removeAll(List.of("classes", "nivelMinimo", "evoluiDe")));
        configExportImportService.importar(destino.getId(),
                objectMapper.convertValue(antigo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();

        HabilidadeConfig voltou = porNome(HabilidadeConfig.class, destino.getId(), "Zz Quebra");
        assertThat(voltou.getClasseIds()).containsExactly(classeDoDestino);
        assertThat(voltou.getNivelMinimo()).isEqualTo(8);
        assertThat(voltou.getEvoluiDe().getNome()).isEqualTo("Zz Firme");
    }
}
