package br.com.hydroom.rpg.fichacontrolador.service;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaAparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AparenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Aparência e origem da ficha")
class FichaAparenciaIntegrationTest {

    @Autowired private FichaAparenciaService aparenciaService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private RacaConfiguracaoService racaService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private KitInicialFichaService kitService;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private GeneroConfigRepository generoRepository;
    @Autowired private IndoleConfigRepository indoleRepository;
    @Autowired private PresencaConfigRepository presencaRepository;
    @Autowired private FichaDescricaoFisicaRepository descricaoRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportService;
    @Autowired private ObjectMapper objectMapper;

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outro;
    private Jogo jogo;
    private Raca raca;
    private Raca livre;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        outro = usuario("JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Aparência " + UUID.randomUUID()).build());
        for (Usuario u : List.of(jogador, outro)) {
            participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(u)
                    .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        }
        raca = racaRepository.save(Raca.builder().jogo(jogo).nome("Miúdos").ordemExibicao(20).build());
        livre = racaRepository.save(Raca.builder().jogo(jogo).nome("Sem Regra").ordemExibicao(21).build());
        racaService.atualizarAparencia(raca.getId(), new RacaAparenciaRequest(100, 140, 18, 150,
                new BigDecimal("25"), null, List.of("Âmbar", "cinzentos"), List.of("preto"), List.of()));
        // Toda classe pronta é de uma raça ou insólita: os casos usam a primeira como se fosse de qualquer uma
        var primeira = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        primeira.setRacaIds(new java.util.ArrayList<>());
        classeRepository.save(primeira);
    }

    @Test
    @DisplayName("grava e devolve os 7 campos; nulo e branco limpam")
    void gravaELimpa() {
        Long ficha = ficha(raca);
        autenticar(jogador);

        aparenciaService.salvar(ficha, new AparenciaRequest(120, new BigDecimal("30.50"), 40,
                "cinzentos", "preto", "clara", "Vale do Norte", null));
        AparenciaResponse lida = reler(ficha);

        assertThat(lida.altura()).isEqualTo(120);
        assertThat(lida.peso()).isEqualByComparingTo("30.50");
        assertThat(lida.idade()).isEqualTo(40);
        assertThat(lida.olhos()).isEqualTo("cinzentos");
        assertThat(lida.cabelo()).isEqualTo("preto");
        assertThat(lida.pele()).isEqualTo("clara");
        assertThat(lida.origem()).isEqualTo("Vale do Norte");
        assertThat(lida.foraDaRacaLiberado()).isFalse();
        assertThat(lida.foraDaRaca()).isEmpty();

        aparenciaService.salvar(ficha, new AparenciaRequest(null, null, null, "  ", null, null, null, null));
        lida = reler(ficha);

        assertThat(lida.altura()).isNull();
        assertThat(lida.peso()).isNull();
        assertThat(lida.idade()).isNull();
        assertThat(lida.olhos()).isNull();
        assertThat(lida.cabelo()).isNull();
        assertThat(lida.pele()).isNull();
        assertThat(lida.origem()).isNull();
    }

    @Test
    @DisplayName("ficha sem a linha de descrição abre vazia e o primeiro PUT a cria")
    void linhaAusente() {
        Long ficha = ficha(raca);
        descricaoRepository.delete(descricaoRepository.findByFichaId(ficha).orElseThrow());
        sincronizar();
        autenticar(jogador);

        assertThat(aparenciaService.buscar(ficha).altura()).isNull();
        aparenciaService.salvar(ficha, valores(120, "cinzentos"));

        assertThat(reler(ficha).altura()).isEqualTo(120);
    }

    @Test
    @DisplayName("raça sem limite aceita qualquer valor; com limite acusa com o texto certo; cor sem caixa e sem acento")
    void violacoes() {
        Long semRegra = ficha(livre);
        Long comRegra = ficha(raca);
        autenticar(jogador);

        AparenciaRequest absurdo = new AparenciaRequest(1900, new BigDecimal("500"), 9000,
                "verdes", "lilás", "xadrez", null, null);

        assertThat(aparenciaService.salvar(semRegra, absurdo).foraDaRaca()).isEmpty();
        assertThat(aparenciaService.salvar(comRegra, new AparenciaRequest(190, new BigDecimal("20"), 10,
                "verdes", "preto", "xadrez", null, null)).foraDaRaca())
                .extracting(AparenciaResponse.Violacao::campo, AparenciaResponse.Violacao::mensagem)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("altura",
                                "Altura 1,90 m fora da faixa de Miúdos: de 1,00 a 1,40 m"),
                        org.assertj.core.groups.Tuple.tuple("idade",
                                "Idade 10 anos fora da faixa de Miúdos: de 18 a 150 anos"),
                        org.assertj.core.groups.Tuple.tuple("peso",
                                "Peso 20 kg fora da faixa de Miúdos: a partir de 25 kg"),
                        org.assertj.core.groups.Tuple.tuple("olhos",
                                "Olhos \"verdes\" não existe em Miúdos. Opções: Âmbar, cinzentos"));
        assertThat(aparenciaService.salvar(comRegra, valores(120, "ambar")).foraDaRaca()).isEmpty();
    }

    @Test
    @DisplayName("concluir sem altura, idade, olhos e cabelo falha; peso, pele e origem não impedem")
    void concluirExigeOMinimo() {
        Long ficha = ficha(raca);
        autenticar(jogador);

        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        ValidationException erro = assertThrows(ValidationException.class, () -> fichaService.completar(ficha));
        assertThat(erro.getErrors()).containsEntry("aparencia.altura", "Altura é obrigatória para completar a ficha")
                .containsKeys("aparencia.idade", "aparencia.olhos", "aparencia.cabelo")
                .doesNotContainKeys("aparencia.peso", "aparencia.pele", "aparencia.origem");

        aparenciaService.salvar(ficha, valores(120, "cinzentos"));
        sincronizar();

        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        assertThat(fichaService.completar(ficha).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    @Test
    @DisplayName("NPC conclui sem aparência")
    void npcNaoExige() {
        Long npc = criar(raca, true);
        autenticar(mestre);

        assertThat(fichaService.completar(npc).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    @Test
    @DisplayName("fora da faixa o jogador não conclui; só o Mestre libera")
    void excecaoDoMestre() {
        Long ficha = ficha(raca);
        autenticar(jogador);
        aparenciaService.salvar(ficha, new AparenciaRequest(190, null, 40, "cinzentos", "preto", null, null, true));
        sincronizar();

        assertThat(aparenciaService.buscar(ficha).foraDaRacaLiberado()).isFalse();
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        ValidationException erro = assertThrows(ValidationException.class, () -> fichaService.completar(ficha));
        assertThat(erro.getErrors()).containsOnlyKeys("aparencia.altura");

        autenticar(mestre);
        aparenciaService.salvar(ficha, new AparenciaRequest(190, null, 40, "cinzentos", "preto", null, null, true));
        sincronizar();
        autenticar(jogador);

        // regravar igual, ou mudar só a origem, não derruba a exceção
        aparenciaService.salvar(ficha, new AparenciaRequest(190, null, 40, "Cinzentos", "preto", null, "Sul", null));
        assertThat(reler(ficha).foraDaRacaLiberado()).isTrue();
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        assertThat(fichaService.completar(ficha).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    @Test
    @DisplayName("a exceção cai ao trocar de raça e quando o jogador muda a aparência; os valores ficam")
    void excecaoCai() {
        Long ficha = ficha(raca);
        liberar(ficha, 190);
        autenticar(jogador);
        aparenciaService.salvar(ficha, valores(195, "cinzentos"));
        assertThat(reler(ficha).foraDaRacaLiberado()).isFalse();
        assertThat(reler(ficha).altura()).isEqualTo(195);

        liberar(ficha, 195);
        autenticar(jogador);
        fichaService.atualizar(ficha, new UpdateFichaRequest(
                null, livre.getId(), null, null, null, null, null, null, null));
        sincronizar();

        AparenciaResponse depois = aparenciaService.buscar(ficha);
        assertThat(depois.foraDaRacaLiberado()).isFalse();
        assertThat(depois.altura()).isEqualTo(195);
        assertThat(depois.olhos()).isEqualTo("cinzentos");
    }

    /** Humano (idade de 16 a 90), ficha concluída com a idade 100 liberada pelo Mestre. */
    private Long humanoLiberado() {
        Raca humano = racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(r -> r.getNome().equals("Humano")).findFirst().orElseThrow();
        Long ficha = ficha(humano);
        autenticar(mestre);
        aparenciaService.salvar(ficha, pedido(170, "70", 100, true));
        sincronizar();
        autenticar(jogador);
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        fichaService.completar(ficha);
        sincronizar();
        return ficha;
    }

    private static AparenciaRequest pedido(Integer altura, String peso, Integer idade, Boolean liberado) {
        return new AparenciaRequest(altura, new BigDecimal(peso), idade, "castanhos", "preto", null, null, liberado);
    }

    @Test
    @DisplayName("jogador muda outro campo dentro da raça: a liberação fica")
    void liberacaoFicaComOutroCampoDentroDaRaca() {
        Long ficha = humanoLiberado();

        // O PUT do parecer: peso novo, idade liberada como estava
        AparenciaResponse gravada = aparenciaService.salvar(ficha, pedido(170, "80", 100, true));

        assertThat(gravada.foraDaRacaLiberado()).isTrue();
        AparenciaResponse lida = reler(ficha);
        assertThat(lida.foraDaRacaLiberado()).isTrue();
        assertThat(lida.peso()).isEqualByComparingTo("80");
        assertThat(lida.idade()).isEqualTo(100);
    }

    @Test
    @DisplayName("jogador manda valor novo fora da raça: recusado no campo e nada é gravado")
    void valorNovoForaDaRacaERecusado() {
        Long ficha = humanoLiberado();

        CampoForaDaRegraException erro = assertThrows(CampoForaDaRegraException.class,
                () -> aparenciaService.salvar(ficha, pedido(170, "80", 101, true)));

        assertThat(erro.getErrors()).containsOnlyKeys("aparencia.idade");
        AparenciaResponse lida = reler(ficha);
        assertThat(lida.foraDaRacaLiberado()).isTrue();
        assertThat(lida.peso()).isEqualByComparingTo("70");
        assertThat(lida.idade()).isEqualTo(100);
    }

    @Test
    @DisplayName("jogador traz o campo liberado para dentro: a liberação cai só quando não sobra nenhum fora")
    void liberacaoCaiSemCampoFora() {
        Long ficha = humanoLiberado();
        autenticar(mestre);
        aparenciaService.salvar(ficha, pedido(900, "70", 100, true));
        sincronizar();
        autenticar(jogador);

        assertThat(aparenciaService.salvar(ficha, pedido(900, "70", 40, null)).foraDaRacaLiberado()).isTrue();
        sincronizar();
        assertThat(aparenciaService.salvar(ficha, pedido(170, "70", 40, null)).foraDaRacaLiberado()).isFalse();
    }

    @Test
    @DisplayName("o que o Mestre faz não muda: mantém, retira e grava fora da raça")
    void mestreNaoMuda() {
        Long ficha = humanoLiberado();
        autenticar(mestre);

        assertThat(aparenciaService.salvar(ficha, pedido(170, "80", 101, null)).foraDaRacaLiberado()).isTrue();
        assertThat(aparenciaService.salvar(ficha, pedido(170, "80", 101, false)).foraDaRacaLiberado()).isFalse();
    }

    @Test
    @DisplayName("ficha ativa: jogador não grava valor novo fora da raça, regrava o antigo; o Mestre grava")
    void fichaAtiva() {
        Long ficha = ficha(raca);
        liberar(ficha, 190);
        autenticar(jogador);
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        fichaService.completar(ficha);
        sincronizar();

        aparenciaService.salvar(ficha, valores(190, "cinzentos"));

        CampoForaDaRegraException erro = assertThrows(CampoForaDaRegraException.class,
                () -> aparenciaService.salvar(ficha, valores(200, "cinzentos")));
        assertThat(erro.getErrors()).containsOnlyKeys("aparencia.altura");
        assertThrows(CampoForaDaRegraException.class,
                () -> aparenciaService.salvar(ficha, valores(190, "verdes")));
        assertThat(reler(ficha).altura()).isEqualTo(190);

        autenticar(mestre);
        aparenciaService.salvar(ficha, valores(200, "verdes"));
        assertThat(reler(ficha).altura()).isEqualTo(200);
    }

    @Test
    @DisplayName("ficha alheia e NPC são recusados ao jogador, na leitura e na escrita")
    void acesso() {
        Long ficha = ficha(raca);
        Long npc = criar(raca, true);
        autenticar(outro);

        assertThrows(ForbiddenException.class, () -> aparenciaService.buscar(ficha));
        assertThrows(ForbiddenException.class, () -> aparenciaService.salvar(ficha, valores(120, "cinzentos")));
        assertThrows(ForbiddenException.class, () -> aparenciaService.buscar(npc));
        assertThrows(ForbiddenException.class, () -> aparenciaService.salvar(npc, valores(120, "cinzentos")));
    }

    @Test
    @DisplayName("duplicar leva a aparência, a origem e a exceção")
    void duplicar() {
        Long ficha = ficha(raca);
        autenticar(mestre);
        aparenciaService.salvar(ficha, new AparenciaRequest(190, new BigDecimal("30"), 40,
                "cinzentos", "preto", "clara", "Vale", true));
        sincronizar();

        Long copia = fichaService.duplicar(ficha, "Cópia", true).getId();
        sincronizar();

        assertThat(aparenciaService.buscar(copia)).usingRecursiveComparison()
                .isEqualTo(aparenciaService.buscar(ficha));
        assertThat(aparenciaService.buscar(copia).origem()).isEqualTo("Vale");
        assertThat(aparenciaService.buscar(copia).foraDaRacaLiberado()).isTrue();
    }

    @Test
    @DisplayName("jogo novo traz faixas e cores nas 6 raças padrão")
    void racasPadrao() {
        sincronizar();

        assertThat(racaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(r -> r.getOrdemExibicao() < 20)
                .map(r -> String.join(" | ", r.getNome(), r.getAlturaMin() + "-" + r.getAlturaMax(),
                        r.getIdadeMin() + "-" + r.getIdadeMax(),
                        r.getPesoMin().intValue() + "-" + r.getPesoMax().intValue(),
                        String.join(", ", r.getCoresOlhos()), String.join(", ", r.getCoresCabelo()),
                        String.join(", ", r.getCoresPele()))))
                .containsExactly(
                        "Humano | 150-200 | 16-90 | 45-120 | castanhos, pretos, azuis, verdes, cinzentos, âmbar | preto, castanho, loiro, ruivo, grisalho, branco | clara, morena, parda, negra, bronzeada",
                        "Karzarcryer | 180-230 | 20-300 | 90-200 | âmbar, dourados, vermelhos, laranja | preto, vermelho, cobre, cristas sem cabelo | escamas escarlates, escamas de cobre, escamas de bronze, escamas negras, escamas douradas",
                        "Ikarúz | 100-140 | 18-150 | 25-50 | azul-celeste, prateados, dourados, violeta | branco, prateado, loiro, azul-acinzentado | pálida, clara, dourada, azulada",
                        "Hankráz | 165-200 | 18-200 | 45-75 | violeta, prateados, negros, turquesa | preto, branco, azul, roxo | cinzenta, lilás, azulada, pálida",
                        "Atlas | 240-320 | 18-120 | 180-450 | castanhos, cinzentos, pretos, âmbar | preto, castanho, ruivo, raspado | bronzeada, parda, cinza-pedra, avermelhada",
                        "Anakarys | 160-195 | 15-80 | 50-100 | amarelos, verdes, âmbar, azul-gelo | preto, castanho, dourado, branco, malhado | morena, dourada, negra, parda");
    }

    @Test
    @DisplayName("duplicar o jogo e exportar/importar levam a aparência da raça; arquivo antigo importa")
    void aparenciaDaRacaViaja() {
        autenticar(mestre);
        sincronizar();

        Jogo duplicado = duplicacaoService.duplicar(jogo.getId(), "Duplicado " + UUID.randomUUID());
        sincronizar();
        assertThat(aparencias(duplicado)).isEqualTo(aparencias(jogo));

        String arquivo = objectMapper.writeValueAsString(exportService.exportar(jogo.getId()));
        Jogo importado = jogoVazio();
        exportService.importar(importado.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        assertThat(aparencias(importado)).isEqualTo(aparencias(jogo));

        String antigo = arquivo.replaceAll(",\\s*\"aparencia\":\\{[^}]*}", "");
        assertThat(antigo).doesNotContain("aparencia");
        Jogo semAparencia = jogoVazio();
        exportService.importar(semAparencia.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        sincronizar();
        assertThat(racaRepository.findByJogoIdOrderByOrdemExibicao(semAparencia.getId()))
                .isNotEmpty()
                .allSatisfy(r -> {
                    assertThat(r.getAlturaMin()).isNull();
                    assertThat(r.getCoresOlhos()).isEmpty();
                });
    }

    @Test
    @DisplayName("restaurar raça excluída com arquivo antigo mantém as faixas e cores dela")
    void arquivoAntigoNaoApagaAparencia() {
        autenticar(mestre);
        sincronizar();
        List<String> antes = aparencias(jogo);
        String antigo = objectMapper.writeValueAsString(exportService.exportar(jogo.getId()))
                .replaceAll(",\\s*\"aparencia\":\\{[^}]*}", "");
        racaRepository.findById(raca.getId()).orElseThrow().delete();
        sincronizar();

        exportService.importar(jogo.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        sincronizar();

        assertThat(aparencias(jogo)).isEqualTo(antes);
    }

    @Test
    @DisplayName("depois de concluída, quem não é Mestre não apaga altura, idade, olhos nem cabelo")
    void naoApagaDepoisDeConcluida() {
        Long ficha = ficha(raca);
        autenticar(jogador);
        aparenciaService.salvar(ficha, new AparenciaRequest(120, new BigDecimal("30"), 40,
                "cinzentos", "preto", "clara", "Vale", null));
        sincronizar();
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        fichaService.completar(ficha);
        sincronizar();

        CampoForaDaRegraException erro = assertThrows(CampoForaDaRegraException.class,
                () -> aparenciaService.salvar(ficha,
                        new AparenciaRequest(null, null, null, " ", null, null, null, null)));
        assertThat(erro.getErrors()).containsOnlyKeys(
                "aparencia.altura", "aparencia.idade", "aparencia.olhos", "aparencia.cabelo");
        assertThat(reler(ficha).altura()).isEqualTo(120);

        // peso, pele e origem continuam podendo ser apagados
        aparenciaService.salvar(ficha, valores(120, "cinzentos"));
        assertThat(reler(ficha).peso()).isNull();

        autenticar(mestre);
        aparenciaService.salvar(ficha, new AparenciaRequest(null, null, null, null, null, null, null, null));
        assertThat(reler(ficha).altura()).isNull();
    }

    @Test
    @DisplayName("ficha antiga sem os obrigatórios continua gravando o resto")
    void fichaAntigaSemObrigatorios() {
        Long ficha = ficha(raca);
        entityManager.createNativeQuery("update fichas set status = 'ATIVA' where id = ?1")
                .setParameter(1, ficha).executeUpdate();
        sincronizar();
        autenticar(jogador);

        aparenciaService.salvar(ficha, new AparenciaRequest(null, null, null, null, null, "clara", "Sul", null));

        assertThat(reler(ficha).origem()).isEqualTo("Sul");
    }

    @Test
    @DisplayName("importar arquivo com aparência impossível é recusado com o nome da raça")
    void importacaoConfereAparencia() {
        autenticar(mestre);
        // faixas que nenhuma raça padrão tem, para a troca no arquivo pegar só a do teste
        racaService.atualizarAparencia(raca.getId(), new RacaAparenciaRequest(101, 139, 18, 150,
                new BigDecimal("26"), null, List.of("Âmbar"), List.of("preto"), List.of()));
        sincronizar();
        String arquivo = objectMapper.writeValueAsString(exportService.exportar(jogo.getId()));
        String faixa = "\"alturaMin\":101,\"alturaMax\":139";
        assertThat(arquivo).containsOnlyOnce(faixa).containsOnlyOnce("\"Âmbar\"").containsOnlyOnce("\"pesoMin\":26");

        Map<String, String> ruins = Map.of(
                "alturaMin", arquivo.replace(faixa, "\"alturaMin\":200,\"alturaMax\":100"),
                "alturaMax", arquivo.replace(faixa, "\"alturaMin\":null,\"alturaMax\":-5"),
                "pesoMin", arquivo.replace("\"pesoMin\":26", "\"pesoMin\":5000"),
                "coresOlhos", arquivo.replace("\"Âmbar\"", "\"" + "a".repeat(101) + "\""));

        ruins.forEach((campo, texto) -> {
            Jogo destino = jogoVazio();
            CampoForaDaRegraException erro = assertThrows(CampoForaDaRegraException.class,
                    () -> exportService.importar(destino.getId(),
                            objectMapper.readValue(texto, ConfigImportRequest.class)), campo);
            assertThat(erro.getMessage()).contains("Miúdos");
            assertThat(erro.getErrors()).containsKey(campo);
        });
    }

    @Test
    @DisplayName("importar limpa cores nulas, em branco, repetidas e com quebra de linha")
    void importacaoLimpaCores() {
        autenticar(mestre);
        sincronizar();
        String arquivo = objectMapper.writeValueAsString(exportService.exportar(jogo.getId()))
                .replace("\"Âmbar\"", "null,\"  \",\"Âmbar\",\"ambar\",\"azul\\nmarinho\"");
        Jogo destino = jogoVazio();

        exportService.importar(destino.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();

        assertThat(racaRepository.findByJogoIdOrderByOrdemExibicao(destino.getId()).stream()
                .filter(r -> r.getNome().equals("Miúdos")).findFirst().orElseThrow().getCoresOlhos())
                .containsExactly("Âmbar", "azul marinho", "cinzentos");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"raca", "classe", "genero", "indole", "presenca"})
    @DisplayName("concluir com raça, classe, gênero, índole ou presença excluídos é recusado")
    void concluirComExcluido(String campo) {
        Long ficha = ficha(raca);
        autenticar(jogador);
        aparenciaService.salvar(ficha, valores(120, "cinzentos"));
        sincronizar();
        KitDeTeste.escolher(kitService, ficha, mestre.getId());
        sincronizar();
        // Estado de jogos antigos: excluído por fora, com a ficha ainda apontando
        Ficha gravada = entityManager.find(Ficha.class, ficha);
        BaseEntity alvo = switch (campo) {
            case "raca" -> gravada.getRaca();
            case "classe" -> gravada.getClasse();
            case "genero" -> gravada.getGenero();
            case "indole" -> gravada.getIndole();
            default -> gravada.getPresenca();
        };
        alvo.delete();
        sincronizar();

        ValidationException erro = assertThrows(ValidationException.class, () -> fichaService.completar(ficha));

        assertThat(erro.getErrors()).containsKey(campo);
    }

    // ==================== APOIO ====================

    private List<String> aparencias(Jogo doJogo) {
        return racaRepository.findByJogoIdOrderByOrdemExibicao(doJogo.getId()).stream()
                .map(r -> "" + r.getNome() + r.getAlturaMin() + r.getAlturaMax() + r.getIdadeMin() + r.getIdadeMax()
                        + r.getPesoMin() + r.getPesoMax() + r.getCoresOlhos() + r.getCoresCabelo() + r.getCoresPele())
                .toList();
    }

    private Jogo jogoVazio() {
        Jogo vazio = jogoRepository.save(Jogo.builder().nome("Vazio " + UUID.randomUUID()).jogoAtivo(false).build());
        participanteRepository.save(JogoParticipante.builder().jogo(vazio).usuario(mestre)
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());
        return vazio;
    }

    private static AparenciaRequest valores(Integer altura, String olhos) {
        return new AparenciaRequest(altura, null, 40, olhos, "preto", null, null, null);
    }

    private void liberar(Long ficha, Integer altura) {
        autenticar(mestre);
        aparenciaService.salvar(ficha, new AparenciaRequest(altura, null, 40, "cinzentos", "preto", null, null, true));
        sincronizar();
    }

    private Long ficha(Raca daRaca) {
        return criar(daRaca, false);
    }

    private Long criar(Raca daRaca, boolean npc) {
        autenticar(mestre);
        Long id = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói " + UUID.randomUUID(),
                npc ? null : jogador.getId(), daRaca.getId(),
                classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                generoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                indoleRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                presencaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(), npc)).getId();
        sincronizar();
        return id;
    }

    private AparenciaResponse reler(Long ficha) {
        sincronizar();
        return aparenciaService.buscar(ficha);
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }
}
