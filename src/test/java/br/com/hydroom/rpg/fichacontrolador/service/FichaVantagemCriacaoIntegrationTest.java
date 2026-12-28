package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.MovimentoCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.DinheiroInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ClasseEquipamentoInicialService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.DinheiroInicialService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Desfazer vantagem durante a criação")
class FichaVantagemCriacaoIntegrationTest {

    private static final String FINALIZADA = "A ficha já foi finalizada. Peça ao Mestre.";

    @Autowired private FichaVantagemService vantagens;
    @Autowired private FichaService fichaService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;
    @Autowired private PontosVantagemConfigRepository pontosRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private FichaVidaRepository vidaRepository;
    @Autowired private FichaEssenciaRepository essenciaRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private KitInicialFichaService kitService;
    @Autowired private ClasseEquipamentoInicialService classeKitService;
    @Autowired private DinheiroInicialService dinheiroInicialService;
    @Autowired private CarteiraService carteiraService;
    @Autowired private CarteiraLancamentos carteira;
    @Autowired private FichaItemService itemService;

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outro;
    private Jogo jogo;
    private Ficha ficha;

    @BeforeEach
    void setUp() {
        mestre = usuario("mestre");
        jogador = usuario("jogador");
        outro = usuario("outro");
        como(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Criação " + UUID.randomUUID()).build());
        for (Usuario u : List.of(jogador, outro)) {
            participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(u)
                    .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        }
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Personagem", jogador.getId(), null, null, null, null, null, false));
        PontosVantagemConfig pontos = pontosRepository.findByJogoIdOrderByNivel(jogo.getId()).stream()
                .filter(p -> p.getNivel() == 1).findFirst()
                .orElseGet(() -> PontosVantagemConfig.builder().jogo(jogo).nivel(1).build());
        pontos.setPontosGanhos(30);
        pontosRepository.save(pontos);
        entityManager.flush();
        entityManager.clear();
        como(jogador);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Jogador compra e retira em rascunho: saldo, vida e essência voltam")
    void compraERetira() {
        int saldo = saldo();
        int vida = vidaAtual();
        int essencia = essenciaAtual();
        FichaVantagem comprada = vantagens.comprar(ficha.getId(), nova("Qualquer", "4").getId());
        assertThat(saldo()).isEqualTo(saldo - 4);

        vantagens.revogarVantagem(ficha.getId(), comprada.getId());

        assertThat(saldo()).isEqualTo(saldo);
        assertThat(vidaAtual()).isEqualTo(vida);
        assertThat(essenciaAtual()).isEqualTo(essencia);
        assertThat(fichaVantagemRepository.findIncluindoRevogada(ficha.getId(),
                comprada.getVantagemConfig().getId())).isEmpty();
    }

    @Test
    @DisplayName("Baixar um de três níveis no custo por nível devolve o que o terceiro custou")
    void baixaNoCustoPorNivel() {
        modo(ModoCustoVantagem.POR_NIVEL);
        FichaVantagem comprada = ateONivel(nova("Degraus", "2 * nivel_vantagem"), 3);
        assertThat(comprada.getCustoPago()).isEqualTo(12);

        FichaVantagem baixada = vantagens.baixarNivel(ficha.getId(), comprada.getId());

        assertThat(baixada.getNivelAtual()).isEqualTo(2);
        assertThat(baixada.getCustoPago()).isEqualTo(6);
        assertThat(saldo()).isEqualTo(24);
    }

    @Test
    @DisplayName("Baixar um de três níveis no custo total volta ao total do segundo")
    void baixaNoCustoTotal() {
        modo(ModoCustoVantagem.TOTAL);
        FichaVantagem comprada = ateONivel(nova("Total", "3 * nivel_vantagem"), 3);
        assertThat(comprada.getCustoPago()).isEqualTo(9);

        FichaVantagem baixada = vantagens.baixarNivel(ficha.getId(), comprada.getId());

        assertThat(baixada.getCustoPago()).isEqualTo(6);
        assertThat(saldo()).isEqualTo(24);
    }

    @Test
    @DisplayName("No nível 1 não se baixa: retira")
    void naoBaixaDoNivelUm() {
        FichaVantagem comprada = vantagens.comprar(ficha.getId(), nova("Uma", "1").getId());

        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), comprada.getId()))
                .isInstanceOf(ValidationException.class)
                .hasMessage("'Uma' já está no nível 1. Retire a vantagem.");
    }

    @Test
    @DisplayName("Baixar desvantagem tira o que devolvia, se os pontos não foram gastos")
    void baixaDesvantagem() {
        VantagemConfig fraqueza = vantagemRepository.save(VantagemConfig.builder().jogo(jogo)
                .nome("Fraqueza").tipoVantagem(TipoVantagem.DESVANTAGEM).formulaCusto("0")
                .pontosDevolvidos(4).permiteEscolhaJogador(true).nivelMaximo(3).build());
        FichaVantagem escolhida = ateONivel(fraqueza, 2);
        FichaVantagem gasto = vantagens.comprar(ficha.getId(), nova("Cara", "36").getId());

        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), escolhida.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Você já usou os pontos desta desvantagem. Peça ao Mestre para baixá-la.");
        vantagens.revogarVantagem(ficha.getId(), gasto.getId());
        assertThat(vantagens.baixarNivel(ficha.getId(), escolhida.getId()).getPontosDevolvidos()).isEqualTo(4);
        assertThat(saldo()).isEqualTo(34);
    }

    @Test
    @DisplayName("A da classe ou raça o jogador não retira, e baixa só o que ele mesmo subiu")
    void daOrigemBaixaSoOQueSubiu() {
        VantagemConfig herdada = nova("Herdada", "2 * nivel_vantagem");
        FichaVantagem daOrigem = fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(fichaRepository.findById(ficha.getId()).orElseThrow()).vantagemConfig(herdada)
                .nivelAtual(1).custoPago(0).origem(OrigemVantagem.SISTEMA).build());
        int saldo = saldo();
        vantagens.aumentarNivel(ficha.getId(), daOrigem.getId());

        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), daOrigem.getId()))
                .isInstanceOf(ForbiddenException.class);
        FichaVantagem baixada = vantagens.baixarNivel(ficha.getId(), daOrigem.getId());

        assertThat(baixada.getNivelAtual()).isEqualTo(1);
        assertThat(baixada.getCustoPago()).isZero();
        assertThat(saldo()).isEqualTo(saldo);
        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), daOrigem.getId()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("Jogador não retira nem baixa a que o Mestre deu")
    void naoMexeNaDoMestre() {
        VantagemConfig config = nova("Presente", "1");
        FichaVantagem dada = fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(fichaRepository.findById(ficha.getId()).orElseThrow()).vantagemConfig(config)
                .nivelAtual(2).custoPago(0).concedidoPeloMestre(true).origem(OrigemVantagem.MESTRE).build());

        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), dada.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), dada.getId()))
                .isInstanceOf(ForbiddenException.class);
        como(mestre);
        assertThat(vantagens.baixarNivel(ficha.getId(), dada.getId()).getNivelAtual()).isEqualTo(1);
    }

    @Test
    @DisplayName("O que outra comprada exige não sai nem baixa; o Mestre pode")
    void dependenteBarra() {
        VantagemConfig base = nova("Base", "1");
        VantagemConfig alta = nova("Alta", "1");
        preRequisitoRepository.save(VantagemPreRequisito.builder().vantagem(alta)
                .tipo(TipoPreRequisito.VANTAGEM).requisito(base).nivelMinimo(2).build());
        FichaVantagem daBase = ateONivel(base, 3);
        vantagens.comprar(ficha.getId(), alta.getId());

        // Do 3 para o 2 o requisito continua atendido
        vantagens.baixarNivel(ficha.getId(), daBase.getId());
        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), daBase.getId()))
                .isInstanceOf(ValidationException.class).hasMessage("Retire antes: Alta");
        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), daBase.getId()))
                .isInstanceOf(ValidationException.class).hasMessage("Retire antes: Alta");

        como(mestre);
        vantagens.revogarVantagem(ficha.getId(), daBase.getId());
    }

    @Test
    @DisplayName("Ficha finalizada recusa retirar e baixar")
    void finalizadaRecusa() {
        FichaVantagem comprada = ateONivel(nova("Fixa", "1"), 2);
        status(FichaStatus.ATIVA);

        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), comprada.getId()))
                .isInstanceOf(ForbiddenException.class).hasMessage(FINALIZADA);
        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), comprada.getId()))
                .isInstanceOf(ForbiddenException.class).hasMessage(FINALIZADA);
    }

    @Test
    @DisplayName("Jogador não mexe na ficha de outro")
    void fichaDeOutro() {
        FichaVantagem comprada = ateONivel(nova("Alheia", "1"), 2);
        como(outro);

        assertThatThrownBy(() -> vantagens.revogarVantagem(ficha.getId(), comprada.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> vantagens.baixarNivel(ficha.getId(), comprada.getId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Só o Mestre reabre a criação, e o jogador volta a desfazer")
    void reabrir() {
        FichaVantagem comprada = vantagens.comprar(ficha.getId(), nova("Volta", "3").getId());
        status(FichaStatus.ATIVA);
        // Conta aberta por uma subida de nível: não pode sobreviver à reabertura
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        vida.setGanhoNivel(10);
        vidaRepository.saveAndFlush(vida);

        assertThatThrownBy(() -> fichaService.reabrirCriacao(ficha.getId()))
                .isInstanceOf(ForbiddenException.class);
        como(mestre);
        assertThat(fichaService.reabrirCriacao(ficha.getId()).getStatus()).isEqualTo(FichaStatus.RASCUNHO);
        assertThat(vidaRepository.findByFichaId(ficha.getId()).orElseThrow().getGanhoNivel()).isNull();
        assertThat(fichaService.reabrirCriacao(ficha.getId()).getStatus()).isEqualTo(FichaStatus.RASCUNHO);
        como(jogador);
        vantagens.revogarVantagem(ficha.getId(), comprada.getId());
        assertThat(saldo()).isEqualTo(30);
    }

    @Test
    @DisplayName("Não reabre morta, abandonada nem quem já renasceu")
    void naoReabre() {
        como(mestre);
        for (FichaStatus encerrada : List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA)) {
            status(encerrada);
            assertThatThrownBy(() -> fichaService.reabrirCriacao(ficha.getId()))
                    .isInstanceOf(ValidationException.class);
        }
        status(FichaStatus.ATIVA);
        Ficha renascida = fichaRepository.findById(ficha.getId()).orElseThrow();
        renascida.setRenascimentos(1);
        fichaRepository.saveAndFlush(renascida);
        assertThatThrownBy(() -> fichaService.reabrirCriacao(ficha.getId()))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("Reaberta e finalizada de novo sem mexer no kit: mesmos itens e mesmo dinheiro")
    void refinalizaSemMexerNoKit() {
        Long comKit = fichaComKitFinalizada();
        List<String> itens = mochila(comKit);
        Map<Long, Long> dinheiro = carteira.saldos(comKit);
        assertThat(itens).hasSizeGreaterThanOrEqualTo(2);
        assertThat(dinheiro).isNotEmpty();

        reabrirEFinalizar(comKit);

        assertThat(mochila(comKit)).isEqualTo(itens);
        assertThat(carteira.saldos(comKit)).isEqualTo(dinheiro);
    }

    @Test
    @DisplayName("Kit gasto em jogo não volta nem é pedido de novo ao refinalizar")
    void refinalizaDepoisDeUsarOKit() {
        Long comKit = fichaComKitFinalizada();
        como(mestre);
        for (FichaItem item : itensDa(comKit)) {
            itemService.removerItem(comKit, item.getId(), mestre.getId());
        }
        Long moeda = carteira.saldos(comKit).keySet().iterator().next();
        carteiraService.movimentar(comKit, new MovimentoCarteiraRequest(UUID.randomUUID().toString(), null,
                List.of(new MovimentoCarteiraRequest.Item(moeda, -3L))), mestre.getId());
        entityManager.flush();
        entityManager.clear();
        List<String> itens = mochila(comKit);
        Map<Long, Long> dinheiro = carteira.saldos(comKit);

        reabrirEFinalizar(comKit);

        assertThat(mochila(comKit)).isEqualTo(itens);
        assertThat(carteira.saldos(comKit)).isEqualTo(dinheiro);
    }

    @Test
    @DisplayName("O que o Mestre revogou não volta de graça depois de o jogador comprar e retirar")
    void revogadaPeloMestreNaoVoltaDeGraca() {
        como(mestre);
        Jogo atual = entityManager.find(Jogo.class, jogo.getId());
        ClassePersonagem classe = ClassePersonagem.builder().jogo(atual).nome("Que dá").ordemExibicao(91).build();
        entityManager.persist(classe);
        VantagemConfig dada = nova("Dada", "4");
        entityManager.persist(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).vantagemConfig(dada).nivel(1).build());
        entityManager.flush();
        Long id = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Da classe", jogador.getId(),
                null, classe.getId(), null, null, null, false)).getId();
        entityManager.flush();
        entityManager.clear();
        vantagens.revogarVantagem(id, daConfig(id, dada).orElseThrow().getId());
        entityManager.flush();
        entityManager.clear();
        como(jogador);
        // Duas voltas: a marca do Mestre não se gasta na primeira
        for (int volta = 0; volta < 2; volta++) {
            FichaVantagem comprada = vantagens.comprar(id, dada.getId());
            assertThat(comprada.getCustoPago()).isEqualTo(4);
            vantagens.revogarVantagem(id, comprada.getId());
            entityManager.flush();
            entityManager.clear();
            assertThat(daConfig(id, dada).map(FichaVantagem::getOrigem)).isEmpty();
        }
    }

    @Test
    @DisplayName("No custo total, fórmula que diminui com o nível não rende ponto ao baixar")
    void formulaQueDiminuiNaoRendePontoAoBaixar() {
        modo(ModoCustoVantagem.TOTAL);
        FichaVantagem comprada = ateONivel(nova("Desce", "10 - 2 * nivel_vantagem"), 2);
        int noDois = saldo();
        vantagens.aumentarNivel(ficha.getId(), comprada.getId());

        FichaVantagem baixada = vantagens.baixarNivel(ficha.getId(), comprada.getId());

        assertThat(baixada.getCustoPago()).isEqualTo(9);
        assertThat(saldo()).isEqualTo(noDois);
    }

    @ParameterizedTest(name = "subir de nível recupera: {0}")
    @ValueSource(booleans = {true, false})
    @DisplayName("Retirar e recomprar em ficha reaberta não cura o personagem ferido")
    void retirarERecomprarNaoCura(boolean recupera) {
        como(mestre);
        regrasService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(null, null, null, null, null, null, recupera));
        como(jogador);
        VantagemConfig config = nova("Fôlego", "1");
        entityManager.persist(VantagemEfeito.builder().vantagemConfig(config)
                .tipoEfeito(TipoEfeito.BONUS_VIDA).valorFixo(BigDecimal.valueOf(5)).build());
        entityManager.flush();
        entityManager.clear();
        FichaVantagem comprada = vantagens.comprar(ficha.getId(), config.getId());
        status(FichaStatus.ATIVA);
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        vida.setVidaAtual(1);
        vidaRepository.saveAndFlush(vida);
        como(mestre);
        fichaService.reabrirCriacao(ficha.getId());
        como(jogador);

        vantagens.revogarVantagem(ficha.getId(), comprada.getId());
        assertThat(vidaAtual()).isZero();
        entityManager.flush();
        entityManager.clear();
        vantagens.comprar(ficha.getId(), config.getId());

        assertThat(vidaAtual()).isEqualTo(1);
    }

    private Optional<FichaVantagem> daConfig(Long fichaId, VantagemConfig config) {
        return fichaVantagemRepository.findByFichaIdWithConfig(fichaId).stream()
                .filter(v -> v.getVantagemConfig().getId().equals(config.getId())).findFirst();
    }

    /** Classe com item fixo, um grupo de escolha e dinheiro; kit escolhido e ficha finalizada. */
    private Long fichaComKitFinalizada() {
        como(mestre);
        Jogo atual = entityManager.find(Jogo.class, jogo.getId());
        ClassePersonagem classe = ClassePersonagem.builder().jogo(atual).nome("Do kit").ordemExibicao(90).build();
        entityManager.persist(classe);
        int ordem = 0;
        for (Integer grupo : new Integer[] {null, 1, 1}) {
            ItemConfig item = ItemConfig.builder().jogo(atual).nome("Peça " + ++ordem)
                    .raridade(primeiro(RaridadeItemConfig.class)).tipo(primeiro(TipoItemConfig.class))
                    .peso(BigDecimal.ONE).nivelMinimo(1).build();
            entityManager.persist(item);
            classeKitService.criar(classe.getId(),
                    new ClasseEquipamentoInicialRequest(item.getId(), grupo == null, grupo, 2));
        }
        dinheiroInicialService.trocarDaClasse(classe.getId(), new DinheiroInicialRequest(
                List.of(new DinheiroInicialRequest.Item(primeiro(MoedaConfig.class).getId(), 10L))));
        entityManager.flush();
        entityManager.clear();

        Long id = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Com kit", jogador.getId(),
                primeiro(Raca.class).getId(), classe.getId(), primeiro(GeneroConfig.class).getId(),
                primeiro(IndoleConfig.class).getId(), primeiro(PresencaConfig.class).getId(), false)).getId();
        entityManager.flush();
        FichaDescricaoFisica fisica = entityManager.createQuery(
                        "select d from FichaDescricaoFisica d where d.ficha.id = :id", FichaDescricaoFisica.class)
                .setParameter("id", id).getSingleResult();
        fisica.setAltura(170);
        fisica.setIdade(25);
        fisica.setDescricaoOlhos("castanhos");
        fisica.setDescricaoCabelos("preto");
        fisica.setForaDaRacaLiberado(true);
        entityManager.flush();
        entityManager.clear();
        KitDeTeste.escolher(kitService, id, mestre.getId());
        entityManager.flush();
        entityManager.clear();
        como(jogador);
        fichaService.completar(id);
        entityManager.flush();
        entityManager.clear();
        return id;
    }

    private void reabrirEFinalizar(Long id) {
        como(mestre);
        fichaService.reabrirCriacao(id);
        entityManager.flush();
        entityManager.clear();
        como(jogador);
        assertThat(fichaService.completar(id).getStatus()).isEqualTo(FichaStatus.ATIVA);
        entityManager.flush();
        entityManager.clear();
    }

    private List<FichaItem> itensDa(Long id) {
        return entityManager.createQuery(
                        "select i from FichaItem i where i.ficha.id = :id order by i.id", FichaItem.class)
                .setParameter("id", id).getResultList();
    }

    private List<String> mochila(Long id) {
        return itensDa(id).stream()
                .map(i -> i.getId() + " " + i.getNome() + " x" + i.getQuantidade() + " " + i.isEquipado()).toList();
    }

    private <T> T primeiro(Class<T> tipo) {
        return entityManager.createQuery("select e from " + tipo.getSimpleName()
                        + " e where e.jogo.id = :j order by e.id", tipo)
                .setParameter("j", jogo.getId()).setMaxResults(1).getSingleResult();
    }

    private FichaVantagem ateONivel(VantagemConfig config, int nivel) {
        FichaVantagem comprada = vantagens.comprar(ficha.getId(), config.getId());
        for (int n = 1; n < nivel; n++) {
            comprada = vantagens.aumentarNivel(ficha.getId(), comprada.getId());
        }
        return comprada;
    }

    private VantagemConfig nova(String nome, String formula) {
        return vantagemRepository.save(VantagemConfig.builder().jogo(jogo).nome(nome)
                .tipoVantagem(TipoVantagem.VANTAGEM).formulaCusto(formula).nivelMaximo(5).build());
    }

    private void modo(ModoCustoVantagem modo) {
        como(mestre);
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, modo));
        como(jogador);
    }

    private void status(FichaStatus status) {
        Ficha atual = fichaRepository.findById(ficha.getId()).orElseThrow();
        atual.setStatus(status);
        fichaRepository.saveAndFlush(atual);
    }

    private int saldo() {
        return resumoService.getResumo(ficha.getId()).pontosVantagemDisponiveis();
    }

    private int vidaAtual() {
        return vidaRepository.findByFichaId(ficha.getId()).orElseThrow().getVidaAtual();
    }

    private int essenciaAtual() {
        return essenciaRepository.findByFichaId(ficha.getId()).orElseThrow().getEssenciaAtual();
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
