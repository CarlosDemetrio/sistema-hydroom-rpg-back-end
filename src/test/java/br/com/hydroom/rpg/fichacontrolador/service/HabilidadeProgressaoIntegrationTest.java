package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import jakarta.persistence.EntityManager;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import tools.jackson.databind.ObjectMapper;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.HabilidadesEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CorrigirXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest;
import br.com.hydroom.rpg.fichacontrolador.model.NivelConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import org.junit.jupiter.api.AfterEach;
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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Habilidades por classe, nível e evolução")
class HabilidadeProgressaoIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private HabilidadeConfigService cadastro;
    @Autowired private HabilidadeConfigRepository habilidades;
    @Autowired private ConfiguracaoClasseRepository classes;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private RegrasJogoService regras;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private ConfigExportImportService arquivo;
    @Autowired private ObjectMapper json;
    @Autowired private FichaHabilidadeService naFicha;
    @Autowired private ConfiguracaoNivelRepository niveis;
    @Autowired private FichaXpService fichaXp;
    @Autowired private RenascimentoService renascimento;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Ficha ficha;
    private ClassePersonagem guerreiro;
    private ClassePersonagem mago;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Progressão " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        // Os casos montam o próprio catálogo, com os nomes que quiserem
        habilidades.deleteAll(habilidades.findByJogoIdOrderByOrdemExibicao(jogo.getId()));
        guerreiro = novaClasse("Guerreiro");
        mago = novaClasse("Mago");
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, guerreiro.getId(), null, null, null, false));
        sincronizar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Cadastro: círculo recusado, classe de outro jogo é 404 e zero ou lista vazia limpam")
    void cadastroEmCirculo() {
        HabilidadeConfig primeira = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig segunda = noCadastro("Golpe Quebra-Guarda", 8, primeira, guerreiro);
        sincronizar();

        assertThatThrownBy(() -> mudar(primeira.getId(), null, null, segunda.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta evolução dá a volta e chega nela mesma.");
        assertThatThrownBy(() -> mudar(primeira.getId(), null, null, primeira.getId()))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> mudar(primeira.getId(), List.of(-1L), null, null))
                .isInstanceOf(ResourceNotFoundException.class);

        mudar(segunda.getId(), List.of(), 0, 0L);
        sincronizar();
        HabilidadeConfig limpa = cadastro.buscarPorId(segunda.getId());
        assertThat(limpa.getClasseIds()).isEmpty();
        assertThat(limpa.getNivelMinimo()).isNull();
        assertThat(limpa.getEvoluiDe()).isNull();
    }

    @Test
    @DisplayName("Jogador cria e edita habilidade, mas não muda classe, nível nem evolução")
    void soOMestreDefine() {
        HabilidadeConfig golpe = noCadastro("Golpe Firme", 1, null, guerreiro);
        sincronizar();
        autenticarComo(jogador);

        assertThatThrownBy(() -> mudar(golpe.getId(), null, 2, null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Só o Mestre define classe, nível e evolução.");
        // Mandar o que já está não é mudar
        mudar(golpe.getId(), List.of(guerreiro.getId()), 1, null);
    }

    @Test
    @DisplayName("A anterior de uma evolução não se exclui")
    void anteriorEmUso() {
        HabilidadeConfig primeira = noCadastro("Golpe Firme", 1, null, guerreiro);
        noCadastro("Golpe Quebra-Guarda", 8, primeira, guerreiro);
        sincronizar();

        assertThatThrownBy(() -> cadastro.deletar(primeira.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Golpe Quebra-Guarda");
    }

    @Test
    @DisplayName("Quem entrega a habilidade: nasce com o jogador e a troca vai na duplicação e no arquivo")
    void regraDeEntrega() {
        assertThat(regras.buscar(jogo.getId()).entregaHabilidade()).isEqualTo(EntregaHabilidade.JOGADOR_ADICIONA);

        entrega(EntregaHabilidade.MESTRE_ENTREGA);
        sincronizar();
        Long copia = duplicacao.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        Long destino = jogoService.criarJogo(CriarJogoRequest.builder().nome("Destino " + UUID.randomUUID()).build())
                .getId();
        sincronizar();
        arquivo.importar(destino, json.convertValue(arquivo.exportar(jogo.getId()), ConfigImportRequest.class));
        sincronizar();

        assertThat(regras.buscar(copia).entregaHabilidade()).isEqualTo(EntregaHabilidade.MESTRE_ENTREGA);
        assertThat(regras.buscar(destino).entregaHabilidade()).isEqualTo(EntregaHabilidade.MESTRE_ENTREGA);
    }

    @Test
    @DisplayName("Ao pôr a evolução, a linha é a mesma e guarda o nome antigo")
    void evolucaoNaMesmaLinha() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig quebra = noCadastro("Golpe Quebra-Guarda", 8, firme, guerreiro);
        noNivel(8);
        Long linha = naFicha.adicionar(ficha.getId(), daLista(firme)).getId();
        autenticarComo(jogador);
        sincronizar();
        assertThat(naFicha.progressao(ficha.getId()).disponiveis())
                .extracting(HabilidadeConfig::getNome).containsExactly("Golpe Quebra-Guarda");

        naFicha.adicionar(ficha.getId(), daLista(quebra));
        sincronizar();

        assertThat(naFicha.listar(ficha.getId())).singleElement().satisfies(h -> {
            assertThat(h.getId()).isEqualTo(linha);
            assertThat(h.nomeVigente()).isEqualTo("Golpe Quebra-Guarda");
            assertThat(h.getAnteriores()).containsExactly("Golpe Firme");
        });
        assertThatThrownBy(() -> naFicha.adicionar(ficha.getId(), daLista(firme)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("A ficha já tem Golpe Quebra-Guarda, que vem depois desta.");
    }

    @Test
    @DisplayName("Sem nenhuma da corrente, só a mais alta alcançada é oferecida; a de baixo ainda entra")
    void soAMaisAltaDaCorrente() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig quebra = noCadastro("Golpe Quebra-Guarda", 8, firme, guerreiro);
        noCadastro("Arco de Aço", 17, quebra, guerreiro);
        noCadastro("Tempestade", 20, null);
        noNivel(17);
        autenticarComo(jogador);

        var progressao = naFicha.progressao(ficha.getId());
        assertThat(progressao.podeAdicionar()).isTrue();
        assertThat(progressao.disponiveis()).extracting(HabilidadeConfig::getNome).containsExactly("Arco de Aço");
        assertThat(progressao.proximas()).extracting(HabilidadeConfig::getNome).containsExactly("Tempestade");
        naFicha.adicionar(ficha.getId(), daLista(firme));
    }

    @Test
    @DisplayName("Outra classe, nível abaixo e entrega do Mestre barram o jogador, não o Mestre")
    void recusasSoDoJogador() {
        HabilidadeConfig deMago = noCadastro("Faísca", 1, null, mago);
        HabilidadeConfig alta = noCadastro("Arco de Aço", 17, null, guerreiro);
        HabilidadeConfig entregue = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig livre = noCadastro("Assobio", null, null);
        entrega(EntregaHabilidade.MESTRE_ENTREGA);
        sincronizar();
        autenticarComo(jogador);

        assertThat(naFicha.progressao(ficha.getId()).podeAdicionar()).isFalse();
        recusa(deMago, "Essa habilidade é de outra classe.");
        recusa(alta, "Essa habilidade chega no nível 17.");
        recusa(entregue, "Neste jogo, quem entrega as habilidades é o Mestre.");
        naFicha.adicionar(ficha.getId(), daLista(livre));

        autenticarComo(mestre);
        naFicha.adicionar(ficha.getId(), daLista(deMago));
        naFicha.adicionar(ficha.getId(), daLista(alta));
        naFicha.adicionar(ficha.getId(), daLista(entregue));
    }

    @Test
    @DisplayName("SOZINHA: o salto de nível entrega as alcançadas e evolui; a que o Mestre tirou não volta")
    void entraSozinha() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 1, null, guerreiro);
        noCadastro("Entrar na Frente", 3, null, guerreiro);
        noCadastro("Ler o Adversário", 5, null, guerreiro);
        noCadastro("Golpe Quebra-Guarda", 8, firme, guerreiro);
        noCadastro("Muralha", 9, null, guerreiro);
        entrega(EntregaHabilidade.SOZINHA);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Novato", jogador.getId(), null, guerreiro.getId(), null, null, null, false));
        sincronizar();
        assertThat(nomes()).containsExactly("Golpe Firme");

        subirPara(8);
        assertThat(nomes()).containsExactly("Golpe Quebra-Guarda", "Entrar na Frente", "Ler o Adversário");
        assertThat(naFicha.listar(ficha.getId()).getFirst().getAnteriores()).containsExactly("Golpe Firme");

        naFicha.remover(ficha.getId(), naFicha.listar(ficha.getId()).get(1).getId());
        sincronizar();
        subirPara(9);
        assertThat(nomes()).containsExactly("Golpe Quebra-Guarda", "Ler o Adversário", "Muralha");
    }

    @Test
    @DisplayName("Com a regra padrão, a ficha nasce com as de nível 1; subir de nível não põe mais nada")
    void padraoEntregaSoAsIniciais() {
        noCadastro("Golpe Firme", 1, null, guerreiro);
        noCadastro("Entrar na Frente", 3, null, guerreiro);
        sincronizar();
        subirPara(8);
        assertThat(nomes()).isEmpty();

        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Novato", jogador.getId(), null, guerreiro.getId(), null, null, null, false));
        sincronizar();
        assertThat(nomes()).containsExactly("Golpe Firme");
        subirPara(8);
        assertThat(nomes()).containsExactly("Golpe Firme");
    }

    @Test
    @DisplayName("Regra padrão: a classe escolhida no rascunho entrega as iniciais; trocar não acumula")
    void padraoTrocaDeClasseNoRascunho() {
        noCadastro("Golpe Firme", 1, null, guerreiro);
        noCadastro("Faísca", 1, null, mago);
        noCadastro("Chama", 3, null, mago);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Indeciso", jogador.getId(), null, null, null, null, null, false));
        sincronizar();

        trocarPara(guerreiro);
        assertThat(nomes()).containsExactly("Golpe Firme");
        trocarPara(mago);
        assertThat(nomes()).containsExactly("Faísca");
    }

    @Test
    @DisplayName("Entrega pelo Mestre: nada entra sozinho nem sai na troca")
    void mestreEntregaNadaSozinho() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 1, null, guerreiro);
        noCadastro("Faísca", 1, null, mago);
        entrega(EntregaHabilidade.MESTRE_ENTREGA);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Aluno", jogador.getId(), null, guerreiro.getId(), null, null, null, false));
        sincronizar();
        assertThat(nomes()).isEmpty();
        naFicha.adicionar(ficha.getId(), daLista(firme));

        trocarPara(mago);

        assertThat(nomes()).containsExactly("Golpe Firme");
    }

    private void trocarPara(ClassePersonagem classe) {
        fichaService.atualizar(ficha.getId(), new UpdateFichaRequest(
                null, null, classe.getId(), null, null, null, null, null, null));
        sincronizar();
    }

    @Test
    @DisplayName("Trocar a classe mantém o que veio depois do nível 1; a classe excluída não é oferecida a ninguém")
    void trocarEExcluirClasse() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 3, null, guerreiro);
        naFicha.adicionar(ficha.getId(), daLista(firme));
        sincronizar();

        fichaService.atualizar(ficha.getId(), new UpdateFichaRequest(
                null, null, mago.getId(), null, null, null, null, null, null));
        sincronizar();

        assertThat(naFicha.listar(ficha.getId())).singleElement()
                .satisfies(h -> assertThat(h.daClasse()).isFalse());

        HabilidadeConfig orfa = noCadastro("Faísca", 1, null, mago);
        classes.findById(mago.getId()).orElseThrow().delete();
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Outro", jogador.getId(), null, guerreiro.getId(), null, null, null, false));
        sincronizar();
        assertThat(naFicha.progressao(ficha.getId()).disponiveis())
                .extracting(HabilidadeConfig::getNome).doesNotContain(orfa.getNome());
    }

    @Test
    @DisplayName("Próximas não repetem o que o Mestre já entregou antes do nível, nem o que veio antes disso")
    void proximasSemAsQueJaTem() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 3, null, guerreiro);
        HabilidadeConfig quebra = noCadastro("Golpe Quebra-Guarda", 8, firme, guerreiro);
        noCadastro("Arco de Aço", 17, quebra, guerreiro);
        naFicha.adicionar(ficha.getId(), daLista(quebra));
        sincronizar();

        assertThat(naFicha.progressao(ficha.getId()).proximas())
                .extracting(HabilidadeConfig::getNome).containsExactly("Arco de Aço");
    }

    @Test
    @DisplayName("SOZINHA: o XP avulso que sobe de nível entrega as alcançadas")
    void entraPeloXpAvulso() {
        noCadastro("Entrar na Frente", 3, null, guerreiro);
        noCadastro("Ler o Adversário", 5, null, guerreiro);
        entrega(EntregaHabilidade.SOZINHA);
        sincronizar();

        fichaXp.corrigir(ficha.getId(), new CorrigirXpRequest(xpDoNivel(3), "Avulso", null, false));
        sincronizar();

        assertThat(nomes()).containsExactly("Entrar na Frente");
    }

    @Test
    @DisplayName("SOZINHA: desfazer o renascimento entrega o que o personagem só alcançou depois dele")
    void entraAoDesfazerRenascimento() {
        noCadastro("Entrar na Frente", 3, null, guerreiro);
        noCadastro("Muralha", 7, null, guerreiro);
        entrega(EntregaHabilidade.SOZINHA);
        NivelConfig quinto = niveis.findByJogoIdAndNivel(jogo.getId(), 5).orElseThrow();
        quinto.setPermitirRenascimento(true);
        niveis.findByJogoIdOrderByNivel(jogo.getId()).stream().filter(n -> n.getNivel() != 5)
                .forEach(n -> n.setPermitirRenascimento(false));
        Ficha antiga = entityManager.find(Ficha.class, ficha.getId());
        antiga.setNivel(5);
        antiga.setXp(xpDoNivel(5));
        antiga.setStatus(FichaStatus.ATIVA);
        sincronizar();
        var ato = renascimento.renascer(ficha.getId(), new RenascerRequest(
                TipoRenascimento.RENASCIMENTO, 1, null, null, false, null, null, null));
        sincronizar();
        // Depois de renascer não chega ao 7: só ao desfazer os dois XP se somam
        fichaService.concederXp(ficha.getId(), new ConcederXpRequest(xpDoNivel(8) - xpDoNivel(5), null));
        sincronizar();
        assertThat(nomes()).doesNotContain("Muralha");

        renascimento.desfazer(ficha.getId(), ato.atoId(), false);
        sincronizar();

        assertThat(nomes()).contains("Muralha");
    }

    @Test
    @DisplayName("SOZINHA: trocar a classe no rascunho entrega as da nova e tira as iniciais da antiga")
    void entraAoTrocarDeClasse() {
        noCadastro("Golpe Firme", 1, null, guerreiro);
        noCadastro("Faísca", 1, null, mago);
        entrega(EntregaHabilidade.SOZINHA);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Indeciso", jogador.getId(), null, guerreiro.getId(), null, null, null, false));
        sincronizar();

        fichaService.atualizar(ficha.getId(), new UpdateFichaRequest(
                null, null, mago.getId(), null, null, null, null, null, null));
        sincronizar();

        assertThat(nomes()).containsExactly("Faísca");
    }

    @Test
    @DisplayName("Lote no NPC de nível 12 com a regra padrão: fica com exatamente as que foram mandadas")
    void loteNoNpcComARegraPadrao() {
        HabilidadeConfig inicial = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig meio = noCadastro("Entrar na Frente", 5, null, guerreiro);
        HabilidadeConfig alta = noCadastro("Muralha", 12, null, guerreiro);
        noCadastro("Tempestade", 13, null, guerreiro);
        Long npc = npcNoNivel(12);
        assertThat(nomes(npc)).containsExactly(inicial.getNome());

        naFicha.porEmLote(npc, lote(true, inicial, meio, alta));
        sincronizar();

        assertThat(nomes(npc)).containsExactlyInAnyOrder("Golpe Firme", "Entrar na Frente", "Muralha");
    }

    @Test
    @DisplayName("Lote com SOZINHA: a que não veio sai; a anterior e a evolução juntas ficam na evolução")
    void loteTiraAsDeFora() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig quebra = noCadastro("Golpe Quebra-Guarda", 8, firme, guerreiro);
        HabilidadeConfig deFora = noCadastro("Assobio", null, null);
        entrega(EntregaHabilidade.SOZINHA);
        Long npc = npcNoNivel(1);
        naFicha.adicionar(npc, daLista(deFora));
        sincronizar();

        // A evolução vem primeiro no pedido: a ordem da corrente é que manda
        naFicha.porEmLote(npc, lote(true, quebra, firme));
        sincronizar();
        naFicha.porEmLote(npc, lote(true, quebra, firme));
        sincronizar();

        assertThat(naFicha.listar(npc)).singleElement().satisfies(h -> {
            assertThat(h.nomeVigente()).isEqualTo("Golpe Quebra-Guarda");
            assertThat(h.getAnteriores()).containsExactly("Golpe Firme");
        });
    }

    @Test
    @DisplayName("Lote só com a evolução: a linha da anterior é trocada, não apagada")
    void loteTrocaALinhaDaAnterior() {
        HabilidadeConfig firme = noCadastro("Golpe Firme", 1, null, guerreiro);
        HabilidadeConfig quebra = noCadastro("Golpe Quebra-Guarda", 8, firme, guerreiro);
        Long npc = npcNoNivel(8);
        Long linha = naFicha.listar(npc).getFirst().getId();

        naFicha.porEmLote(npc, lote(true, quebra));
        sincronizar();

        assertThat(naFicha.listar(npc)).singleElement().satisfies(h -> {
            assertThat(h.getId()).isEqualTo(linha);
            assertThat(h.getAnteriores()).containsExactly("Golpe Firme");
        });
    }

    private Long npcNoNivel(int nivel) {
        Long npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Vilão", null, null, guerreiro.getId(), null, null, null, true)).getId();
        entityManager.find(Ficha.class, npc).setNivel(nivel);
        sincronizar();
        return npc;
    }

    private List<String> nomes(Long fichaId) {
        return naFicha.listar(fichaId).stream().map(FichaHabilidade::nomeVigente).toList();
    }

    private static HabilidadesEmLoteRequest lote(boolean soEstas, HabilidadeConfig... quais) {
        return new HabilidadesEmLoteRequest(
                java.util.Arrays.stream(quais).map(HabilidadeConfig::getId).toList(), List.of(), soEstas);
    }

    private long xpDoNivel(int nivel) {
        return niveis.findByJogoIdAndNivel(jogo.getId(), nivel).orElseThrow().getXpNecessaria();
    }

    private List<String> nomes() {
        return naFicha.listar(ficha.getId()).stream().map(FichaHabilidade::nomeVigente).toList();
    }

    private void recusa(HabilidadeConfig habilidade, String mensagem) {
        assertThatThrownBy(() -> naFicha.adicionar(ficha.getId(), daLista(habilidade)))
                .isInstanceOf(BusinessException.class).hasMessage(mensagem);
    }

    private static FichaHabilidadeRequest daLista(HabilidadeConfig habilidade) {
        return new FichaHabilidadeRequest(habilidade.getId(), null, null, null, null);
    }

    private void noNivel(int nivel) {
        entityManager.find(Ficha.class, ficha.getId()).setNivel(nivel);
        sincronizar();
    }

    private void subirPara(int nivel) {
        long xp = niveis.findByJogoIdOrderByNivel(jogo.getId()).stream()
                .filter(n -> n.getNivel() == nivel).findFirst().orElseThrow().getXpNecessaria();
        long atual = entityManager.find(Ficha.class, ficha.getId()).getXp();
        fichaService.concederXp(ficha.getId(), new ConcederXpRequest(xp - atual, null));
        sincronizar();
    }

    private void entrega(EntregaHabilidade entrega) {
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                null, null, null, null, null, null, null, null, null, null, null, null, entrega));
    }

    private void mudar(Long id, List<Long> classeIds, Integer nivel, Long evoluiDeId) {
        HabilidadeConfig habilidade = cadastro.buscarPorId(id);
        cadastro.ligar(habilidade, jogo.getId(), classeIds, nivel, evoluiDeId);
        cadastro.atualizar(id, habilidade);
    }

    private HabilidadeConfig noCadastro(String nome, Integer nivel, HabilidadeConfig anterior,
                                        ClassePersonagem... delas) {
        HabilidadeConfig nova = HabilidadeConfig.builder().jogo(jogo).nome(nome).build();
        cadastro.ligar(nova, jogo.getId(), java.util.Arrays.stream(delas).map(ClassePersonagem::getId).toList(),
                nivel, anterior == null ? null : anterior.getId());
        return cadastro.criar(nova);
    }

    private ClassePersonagem novaClasse(String nome) {
        return classes.save(ClassePersonagem.builder().jogo(jogo).nome(nome).build());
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

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))));
    }
}
