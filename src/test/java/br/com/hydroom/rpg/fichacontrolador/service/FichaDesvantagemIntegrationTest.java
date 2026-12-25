package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.VantagemDisponivelResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ClasseConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Desvantagens na ficha")
class FichaDesvantagemIntegrationTest {

    @Autowired private FichaVantagemService vantagens;
    @Autowired private FichaService fichaService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService jogoDuplicacaoService;
    @Autowired private ConfigExportImportService exportImport;
    @Autowired private VantagemConfiguracaoService configService;
    @Autowired private ClasseConfiguracaoService classeService;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemEfeitoRepository efeitoRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;
    @Autowired private PontosVantagemConfigRepository pontosRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaAtributoRepository atributoRepository;
    @Autowired private FichaAptidaoRepository aptidaoRepository;
    @Autowired private FichaBonusRepository bonusRepository;
    @Autowired private FichaVidaRepository vidaRepository;
    @Autowired private FichaEssenciaRepository essenciaRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;
    @MockitoSpyBean private Eventos eventos;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Ficha ficha;

    @BeforeEach
    void setUp() {
        mestre = usuario("mestre");
        jogador = usuario("jogador");
        como(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Desvantagens " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Personagem", jogador.getId(), null, null, null, null, null, false));
        pontosDoNivelUm(10);
        // O jogo nasceu nesta transação: sem isto a vantagem vem do cache sem os efeitos
        entityManager.flush();
        entityManager.clear();
        como(jogador);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("-2 de Vigor derruba o atributo, e vida e essência não ficam abaixo de zero")
    void efeitoNegativoNoAtributo() {
        vantagens.comprar(ficha.getId(), config("DCFR").getId());

        assertThat(atributo("VIG")).isEqualTo(-2);
        assertThat(vidaRepository.findByFichaId(ficha.getId()).orElseThrow().getVidaTotal()).isNotNegative();
        assertThat(essencia().getTotal()).isNotNegative();
    }

    @Test
    @DisplayName("Essência negativa por vantagem grava sem erro")
    void essenciaNegativa() {
        como(mestre);
        FichaVantagem maldicao = vantagens.comprar(ficha.getId(), config("DMAL").getId());
        vantagens.aumentarNivel(ficha.getId(), maldicao.getId());
        entityManager.flush();

        assertThat(essencia().getVantagens()).isEqualTo(-10);
        assertThat(essencia().getTotal()).isNotNegative();
    }

    @Test
    @DisplayName("Jogador escolhe a permitida em rascunho e o saldo sobe o que ela devolve")
    void jogadorEscolhe() {
        VantagemConfig corpoFraco = devolvendo("DCFR", 4);

        FichaVantagem escolhida = vantagens.comprar(ficha.getId(), corpoFraco.getId());

        assertThat(escolhida.getCustoPago()).isZero();
        assertThat(escolhida.getPontosDevolvidos()).isEqualTo(4);
        assertThat(escolhida.getOrigem()).isEqualTo(OrigemVantagem.JOGADOR);
        assertThat(saldo()).isEqualTo(14);
    }

    @Test
    @DisplayName("Jogador não escolhe a proibida, nem escolhe depois da criação")
    void jogadorRecusado() {
        assertThatThrownBy(() -> vantagens.comprar(ficha.getId(), config("DMAL").getId()))
                .isInstanceOf(BusinessException.class).hasMessage("Só o Mestre pode dar esta desvantagem");

        ativar();
        assertThatThrownBy(() -> vantagens.comprar(ficha.getId(), config("DCFR").getId()))
                .isInstanceOf(BusinessException.class).hasMessage("Desvantagem só pode ser escolhida na criação");
    }

    @Test
    @DisplayName("Subir de nível multiplica o devolvido; mudar a configuração não mexe na ficha")
    void nivelMultiplica() {
        VantagemConfig fragil = devolvendo("DSFR", 3);
        FichaVantagem escolhida = vantagens.comprar(ficha.getId(), fragil.getId());

        vantagens.aumentarNivel(ficha.getId(), escolhida.getId());
        assertThat(escolhida.getPontosDevolvidos()).isEqualTo(6);
        assertThat(escolhida.getCustoPago()).isZero();

        devolvendo("DSFR", 50);
        assertThat(saldo()).isEqualTo(16);
    }

    @Test
    @DisplayName("Jogador retira a própria em rascunho, menos quando já gastou os pontos")
    void jogadorRetira() {
        pontosDoNivelUm(0);
        como(jogador);
        VantagemConfig corpoFraco = devolvendo("DCFR", 5);
        FichaVantagem escolhida = vantagens.comprar(ficha.getId(), corpoFraco.getId());
        VantagemConfig cara = vantagemRepository.save(VantagemConfig.builder().jogo(jogo)
                .nome("Gasta os pontos").formulaCusto("5").nivelMaximo(1).build());
        FichaVantagem gasta = vantagens.comprar(ficha.getId(), cara.getId());

        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), escolhida.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Você já usou os pontos desta desvantagem. Peça ao Mestre para retirá-la.");
        // Vantagem comum continua só do Mestre
        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), gasta.getId()))
                .isInstanceOf(ForbiddenException.class);

        como(mestre);
        vantagens.revogarVantagem(ficha.getId(), gasta.getId());
        como(jogador);
        vantagens.revogarVantagem(ficha.getId(), escolhida.getId());
        assertThat(saldo()).isZero();
        assertThat(atributo("VIG")).isZero();
    }

    @Test
    @DisplayName("Jogador não retira a desvantagem dada pelo Mestre nem a própria depois da criação")
    void jogadorNaoRetira() {
        FichaVantagem propria = vantagens.comprar(ficha.getId(), config("DDES").getId());
        como(mestre);
        FichaVantagem dada = vantagens.comprar(ficha.getId(), config("DCFR").getId());

        como(jogador);
        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), dada.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> vantagens.aumentarNivel(ficha.getId(), dada.getId()))
                .isInstanceOf(BusinessException.class);
        ativar();
        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), propria.getId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Mestre dá em ficha ativa sem pré-requisito e retira, mesmo deixando o saldo negativo")
    void mestreDaERetira() {
        pontosDoNivelUm(0);
        VantagemConfig corpoFraco = devolvendo("DCFR", 5);
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(corpoFraco).tipo(TipoPreRequisito.NIVEL).valorMinimo(30).build());
        ativar();
        como(mestre);

        FichaVantagem dada = vantagens.comprar(ficha.getId(), corpoFraco.getId());
        assertThat(dada.getOrigem()).isEqualTo(OrigemVantagem.MESTRE);
        assertThat(dada.getConcedidoPeloMestre()).isTrue();
        assertThat(saldo()).isEqualTo(5);

        VantagemConfig cara = vantagemRepository.save(VantagemConfig.builder().jogo(jogo)
                .nome("Gasta os pontos").formulaCusto("5").nivelMaximo(1).build());
        vantagens.comprar(ficha.getId(), cara.getId());
        vantagens.revogarVantagem(ficha.getId(), dada.getId());
        assertThat(saldo()).isEqualTo(-5);
    }

    @Test
    @DisplayName("Ficha duplicada mantém o saldo")
    void duplicadaMantemSaldo() {
        vantagens.comprar(ficha.getId(), devolvendo("DCFR", 4).getId());
        como(mestre);

        Ficha copia = fichaService.duplicar(ficha.getId(), "Cópia", true);

        assertThat(resumoService.getResumo(copia.getId()).pontosVantagemDisponiveis()).isEqualTo(14);
    }

    @Test
    @DisplayName("Lista de disponíveis: custo zero, só as permitidas para o jogador e 'Só na criação' depois")
    void listaDisponiveis() {
        List<VantagemDisponivelResponse> linhas = vantagens.listarDisponiveis(ficha.getId());
        assertThat(linha(linhas, "DCFR").custoProximoNivel()).isZero();
        assertThat(linha(linhas, "DCFR").podeComprar()).isTrue();
        assertThat(linhas).noneMatch(l -> l.vantagemConfigId().equals(config("DMAL").getId()));

        ativar();
        assertThat(linha(vantagens.listarDisponiveis(ficha.getId()), "DCFR").motivos()).containsExactly("Só na criação");

        como(mestre);
        assertThat(linha(vantagens.listarDisponiveis(ficha.getId()), "DMAL").podeComprar()).isTrue();
    }

    @Test
    @DisplayName("Lista de disponíveis: a dada pelo Mestre não aparece como comprável para o jogador")
    void listaDadaPeloMestre() {
        como(mestre);
        vantagens.comprar(ficha.getId(), config("DSFR").getId());

        como(jogador);
        VantagemDisponivelResponse linha = linha(vantagens.listarDisponiveis(ficha.getId()), "DSFR");

        assertThat(linha.podeComprar()).isFalse();
        assertThat(linha.motivos()).containsExactly("Só o Mestre pode dar esta desvantagem");
    }

    @Test
    @DisplayName("Aviso ao vivo diz 'pegou' para o jogador e 'deu' para o Mestre")
    void avisoDaDesvantagem() {
        vantagens.comprar(ficha.getId(), config("DCFR").getId());
        como(mestre);
        vantagens.comprar(ficha.getId(), config("DDES").getId());

        verify(eventos).ficha(any(), eq(Parte.VANTAGENS), eq("pegou a desvantagem Corpo Fraco"));
        verify(eventos).ficha(any(), eq(Parte.VANTAGENS), eq("deu a desvantagem Desajeitado"));
    }

    @Test
    @DisplayName("Configuração: fórmula forçada a '0', outro tipo zera os campos e tipo em uso é recusado")
    void configuracao() {
        como(mestre);
        VantagemConfig nova = configService.criar(VantagemConfig.builder().jogo(jogo).nome("Manco")
                .tipoVantagem(TipoVantagem.DESVANTAGEM).formulaCusto("9").nivelMaximo(1)
                .pontosDevolvidos(2).build());
        assertThat(nova.getFormulaCusto()).isEqualTo("0");
        assertThat(nova.getPermiteEscolhaJogador()).isFalse();

        VantagemConfig comum = configService.criar(VantagemConfig.builder().jogo(jogo).nome("Comum")
                .formulaCusto("2").nivelMaximo(1).pontosDevolvidos(2).permiteEscolhaJogador(true).build());
        assertThat(comum.getPontosDevolvidos()).isZero();
        assertThat(comum.getPermiteEscolhaJogador()).isFalse();

        vantagens.comprar(ficha.getId(), nova.getId());
        entityManager.flush();
        entityManager.clear();
        VantagemConfig mudanca = configService.buscarPorId(nova.getId());
        mudanca.setTipoVantagem(TipoVantagem.VANTAGEM);
        assertThatThrownBy(() -> configService.atualizar(nova.getId(), mudanca))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Classe aceita bônus negativo, que entra no cálculo; zero é recusado")
    void classeComBonusNegativo() {
        como(mestre);
        ClassePersonagem classe = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Classe penalizada").build());
        FichaBonus bonus = bonusRepository.findByFichaIdWithConfig(ficha.getId()).get(0);
        FichaAptidao aptidao = aptidaoRepository.findByFichaIdWithConfig(ficha.getId()).get(0);
        int bonusAntes = bonus.getTotal();
        int aptidaoAntes = aptidao.getTotal();

        assertThatThrownBy(() -> classeService.adicionarBonus(classe.getId(), bonus.getBonusConfig().getId(), BigDecimal.ZERO))
                .isInstanceOf(BusinessException.class).hasMessage("Informe um valor diferente de zero");
        classeService.adicionarBonus(classe.getId(), bonus.getBonusConfig().getId(), BigDecimal.valueOf(-3));
        classeService.adicionarAptidaoBonus(classe.getId(), aptidao.getAptidaoConfig().getId(), -2);
        Ficha atual = fichaRepository.findById(ficha.getId()).orElseThrow();
        atual.setClasse(classe);
        fichaRepository.save(atual);
        fichaService.recalcularFicha(ficha.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(bonusRepository.findById(bonus.getId()).orElseThrow().getTotal()).isEqualTo(bonusAntes - 3);
        assertThat(aptidaoRepository.findById(aptidao.getId()).orElseThrow().getTotal()).isEqualTo(aptidaoAntes - 2);
    }

    @Test
    @DisplayName("Jogo novo, cópia do jogo e arquivo exportado levam as cinco desvantagens")
    void copiaDoJogo() {
        como(mestre);
        devolvendo("DCFR", 4);
        entityManager.flush();
        List<String> esperado = desvantagensDe(jogo.getId());
        assertThat(esperado).hasSize(5);

        Jogo copia = jogoDuplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());
        entityManager.flush();
        assertThat(desvantagensDe(copia.getId())).isEqualTo(esperado);

        Jogo destino = jogoRepository.save(Jogo.builder().nome("Destino " + UUID.randomUUID()).jogoAtivo(false).build());
        participanteRepository.save(JogoParticipante.builder().jogo(destino).usuario(mestre)
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());
        String arquivo = objectMapper.writeValueAsString(exportImport.exportar(jogo.getId()));
        exportImport.importar(destino.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        entityManager.flush();
        entityManager.clear();
        assertThat(desvantagensDe(destino.getId())).isEqualTo(esperado);
    }

    @Test
    @DisplayName("Retirar antes de escolher a raça não livra da desvantagem dela")
    void retirarAntesNaoLivraDaRaca() {
        Raca fraca = raca("Fraca", "DCFR");
        FichaVantagem escolhida = pegar("DCFR");
        vantagens.revogarVantagem(ficha.getId(), escolhida.getId());
        sincronizar();

        trocarRaca(fraca);

        assertThat(daFicha("DCFR")).isPresent();
        assertThat(atributo("VIG")).isEqualTo(-2);
    }

    @Test
    @DisplayName("Jogador que retira a própria recebe de volta a que a raça dá; a do Mestre não volta")
    void retirarDevolveADaRaca() {
        Raca fraca = raca("Fraca", "DCFR", "DDES");
        como(mestre);
        trocarRaca(fraca);
        vantagens.revogarVantagem(ficha.getId(), daFicha("DDES").orElseThrow().getId());
        sincronizar();
        como(jogador);
        // Escolhida antes de a raça passar a dar: a linha é do jogador
        FichaVantagem escolhida = pegar("DSFR");
        entityManager.persist(RacaVantagemPreDefinida.builder()
                .raca(entityManager.find(Raca.class, fraca.getId())).nivel(1).vantagemConfig(config("DSFR")).build());
        sincronizar();

        vantagens.revogarVantagem(ficha.getId(), escolhida.getId());

        assertThat(daFicha("DSFR").orElseThrow().getOrigem()).isEqualTo(OrigemVantagem.SISTEMA);
        assertThat(daFicha("DCFR")).isPresent();
        assertThat(daFicha("DDES")).isEmpty();
    }

    @Test
    @DisplayName("A escolhida que a raça também dá vira da raça, sem pontos, e sai com ela")
    void escolhidaViraDaRaca() {
        Raca fraca = raca("Fraca", "DCFR");
        Raca outra = raca("Outra");
        devolvendo("DCFR", 5);
        sincronizar();
        pegar("DCFR");

        trocarRaca(fraca);

        FichaVantagem daRaca = daFicha("DCFR").orElseThrow();
        assertThat(daRaca.getOrigem()).isEqualTo(OrigemVantagem.SISTEMA);
        assertThat(daRaca.getPontosDevolvidos()).isZero();
        assertThat(saldo()).isEqualTo(10);
        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), daRaca.getId()))
                .isInstanceOf(ForbiddenException.class);

        trocarRaca(outra);

        assertThat(daFicha("DCFR")).isEmpty();
    }

    @Test
    @DisplayName("Jogador não sobe a desvantagem que deixou de ser permitida")
    void naoSobeAQueDeixouDeSerPermitida() {
        FichaVantagem escolhida = pegar("DSFR");
        VantagemConfig config = config("DSFR");
        config.setPermiteEscolhaJogador(false);
        vantagemRepository.save(config);
        sincronizar();

        assertThatThrownBy(() -> vantagens.aumentarNivel(ficha.getId(), escolhida.getId()))
                .isInstanceOf(BusinessException.class).hasMessage("Só o Mestre pode dar esta desvantagem");
        VantagemDisponivelResponse linha = linha(vantagens.listarDisponiveis(ficha.getId()), "DSFR");
        assertThat(linha.podeComprar()).isFalse();
        assertThat(linha.motivos()).containsExactly("Só o Mestre pode dar esta desvantagem");
    }

    @Test
    @DisplayName("Subir não deixa o saldo negativo quando o Mestre baixou a devolução")
    void subirNaoDeixaSaldoNegativo() {
        devolvendo("DSFR", 5);
        sincronizar();
        FichaVantagem escolhida = pegar("DSFR");
        vantagens.comprar(ficha.getId(), comum(15).getId());
        devolvendo("DSFR", 1);
        sincronizar();

        assertThatThrownBy(() -> vantagens.aumentarNivel(ficha.getId(), escolhida.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Subir esta desvantagem deixaria o saldo de pontos negativo. Peça ao Mestre.");
        sincronizar();
        assertThat(saldo()).isZero();
        VantagemDisponivelResponse linha = linha(vantagens.listarDisponiveis(ficha.getId()), "DSFR");
        assertThat(linha.podeComprar()).isFalse();
        assertThat(linha.motivos())
                .containsExactly("Subir esta desvantagem deixaria o saldo de pontos negativo. Peça ao Mestre.");
    }

    @Test
    @DisplayName("Desvantagem importada chega sem custo, mesmo com fórmula no arquivo")
    void importadaChegaSemCusto() {
        como(mestre);
        VantagemConfig comFormula = vantagemRepository.save(VantagemConfig.builder().jogo(jogo).nome("Vinda de arquivo")
                .tipoVantagem(TipoVantagem.DESVANTAGEM).formulaCusto("9").nivelMaximo(2).build());
        sincronizar();
        Jogo destino = jogoRepository.save(Jogo.builder().nome("Destino " + UUID.randomUUID()).jogoAtivo(false).build());
        participanteRepository.save(JogoParticipante.builder().jogo(destino).usuario(mestre)
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());

        String arquivo = objectMapper.writeValueAsString(exportImport.exportar(jogo.getId()));
        exportImport.importar(destino.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();

        assertThat(vantagemRepository.findByJogoIdOrderByOrdemExibicao(destino.getId()).stream()
                .filter(v -> v.getNome().equals(comFormula.getNome())).findFirst().orElseThrow().getFormulaCusto())
                .isEqualTo("0");
    }

    @Test
    @DisplayName("A que a raça já dá não é escolhida pelo jogador, nem quando o Mestre a retirou")
    void jogadorNaoEscolheADaRaca() {
        devolvendo("DCFR", 5);
        sincronizar();
        trocarRaca(raca("Fraca", "DCFR"));
        como(mestre);
        vantagens.revogarVantagem(ficha.getId(), daFicha("DCFR").orElseThrow().getId());
        sincronizar();
        como(jogador);

        VantagemDisponivelResponse linha = linha(vantagens.listarDisponiveis(ficha.getId()), "DCFR");
        assertThat(linha.podeComprar()).isFalse();
        assertThat(linha.motivos()).containsExactly("Sua raça ou classe já dá esta desvantagem");
        assertThatThrownBy(() -> vantagens.comprar(ficha.getId(), config("DCFR").getId()))
                .isInstanceOf(BusinessException.class).hasMessage("Sua raça ou classe já dá esta desvantagem");
        assertThat(saldo()).isEqualTo(10);

        como(mestre);
        assertThat(pegar("DCFR").getOrigem()).isEqualTo(OrigemVantagem.MESTRE);
    }

    @Test
    @DisplayName("A escolhida que vira da raça volta ao nível 1")
    void escolhidaDaRacaVoltaAoNivelUm() {
        Raca fraca = raca("Fraca", "DSFR");
        FichaVantagem escolhida = pegar("DSFR");
        vantagens.aumentarNivel(ficha.getId(), escolhida.getId());
        sincronizar();
        vantagens.aumentarNivel(ficha.getId(), escolhida.getId());
        sincronizar();

        trocarRaca(fraca);

        assertThat(daFicha("DSFR").orElseThrow().getNivelAtual()).isEqualTo(1);
    }

    // ==================== apoio ====================

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private Raca raca(String nome, String... siglas) {
        Raca raca = Raca.builder().jogo(jogoRepository.findById(jogo.getId()).orElseThrow())
                .nome(nome + UUID.randomUUID()).build();
        entityManager.persist(raca);
        for (String sigla : siglas) {
            entityManager.persist(RacaVantagemPreDefinida.builder().raca(raca).nivel(1).vantagemConfig(config(sigla)).build());
        }
        sincronizar();
        return raca;
    }

    private void trocarRaca(Raca raca) {
        fichaService.atualizar(ficha.getId(),
                new UpdateFichaRequest(null, raca.getId(), null, null, null, null, null, null, null));
        sincronizar();
    }

    private Optional<FichaVantagem> daFicha(String sigla) {
        sincronizar();
        return vantagens.listar(ficha.getId()).stream()
                .filter(v -> sigla.equals(v.getVantagemConfig().getSigla())).findFirst();
    }

    private FichaVantagem pegar(String sigla) {
        FichaVantagem pega = vantagens.comprar(ficha.getId(), config(sigla).getId());
        sincronizar();
        return pega;
    }

    private VantagemConfig comum(int custo) {
        VantagemConfig comum = vantagemRepository.save(VantagemConfig.builder().jogo(jogo)
                .nome("Comum " + UUID.randomUUID()).formulaCusto(String.valueOf(custo)).nivelMaximo(1).build());
        sincronizar();
        return comum;
    }

    private List<String> desvantagensDe(Long jogoId) {
        return vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.DESVANTAGEM)
                .map(v -> String.join("|", v.getSigla(), v.getFormulaCusto(),
                        String.valueOf(v.getPermiteEscolhaJogador()), String.valueOf(v.getPontosDevolvidos()),
                        String.valueOf(efeitoRepository.findByVantagemConfigId(v.getId()).size())))
                .toList();
    }

    private VantagemConfig config(String sigla) {
        return vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> sigla.equals(v.getSigla())).findFirst().orElseThrow();
    }

    private VantagemConfig devolvendo(String sigla, int pontos) {
        VantagemConfig config = config(sigla);
        config.setPontosDevolvidos(pontos);
        return vantagemRepository.save(config);
    }

    private VantagemDisponivelResponse linha(List<VantagemDisponivelResponse> linhas, String sigla) {
        Long id = config(sigla).getId();
        return linhas.stream().filter(l -> l.vantagemConfigId().equals(id)).findFirst().orElseThrow();
    }

    private int saldo() {
        return resumoService.getResumo(ficha.getId()).pontosVantagemDisponiveis();
    }

    private int atributo(String abreviacao) {
        return atributoRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                .filter(a -> abreviacao.equals(a.getAtributoConfig().getAbreviacao()))
                .findFirst().orElseThrow().getTotal();
    }

    private FichaEssencia essencia() {
        return essenciaRepository.findByFichaId(ficha.getId()).orElseThrow();
    }

    private void ativar() {
        Ficha atual = fichaRepository.findById(ficha.getId()).orElseThrow();
        atual.setStatus(FichaStatus.ATIVA);
        fichaRepository.save(atual);
    }

    private void pontosDoNivelUm(int pontos) {
        PontosVantagemConfig nivelUm = pontosRepository.findByJogoIdOrderByNivel(jogo.getId()).stream()
                .filter(p -> p.getNivel() == 1).findFirst()
                .orElseGet(() -> PontosVantagemConfig.builder().jogo(jogo).nivel(1).build());
        nivelUm.setPontosGanhos(pontos);
        pontosRepository.save(nivelUm);
    }

    private Usuario usuario(String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(papel).email(papel + id + "@test.com").provider("google").providerId(id).build());
    }

    private void como(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a", List.of()));
    }
}
