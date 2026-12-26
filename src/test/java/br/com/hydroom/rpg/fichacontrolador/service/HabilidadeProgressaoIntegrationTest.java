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
        guerreiro = classe("Guerreiro");
        mago = classe("Mago");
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

    private void entrega(EntregaHabilidade entrega) {
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                null, null, null, null, null, null, null, null, null, null, null, entrega));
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

    private ClassePersonagem classe(String nome) {
        return classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals(nome)).findFirst().orElseThrow();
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
