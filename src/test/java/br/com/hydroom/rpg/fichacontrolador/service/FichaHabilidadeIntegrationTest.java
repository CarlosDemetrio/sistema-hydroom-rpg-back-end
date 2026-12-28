package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.HabilidadesEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import jakarta.persistence.EntityManager;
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
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Habilidades da ficha")
class FichaHabilidadeIntegrationTest {

    private static final String SEM_NOME = "Escolha uma da lista ou dê um nome à sua.";
    private static final String REPETIDA = "Essa habilidade já está na ficha.";

    @Autowired private FichaHabilidadeService service;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private HabilidadeConfigService cadastro;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private RegrasJogoRepository regrasJogoRepository;
    @Autowired private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outroJogador;
    private Jogo jogo;
    private Ficha ficha;
    private HabilidadeConfig corte;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        outroJogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Habilidades " + UUID.randomUUID()).build());
        participar(jogador);
        participar(outroJogador);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false));
        corte = noCadastro(jogo, "Corte", "1D6", 3);
        sincronizar();
        autenticarComo(jogador);
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Da lista é referência: o que o Mestre corrige aparece na ficha; a própria guarda os quatro campos")
    void daListaEPropria() {
        service.adicionar(ficha.getId(), daLista(corte));
        service.adicionar(ficha.getId(), propria(" Grito ", "medo", "alto", 0));
        sincronizar();
        HabilidadeConfig noJogo = cadastro.buscarPorId(corte.getId());
        noJogo.setDanoEfeito("2D6");
        cadastro.atualizar(noJogo.getId(), noJogo);
        sincronizar();

        var lista = service.listar(ficha.getId());

        assertThat(lista).extracting(FichaHabilidade::nomeVigente).containsExactly("Corte", "Grito");
        assertThat(lista.get(0).danoVigente()).isEqualTo("2D6");
        assertThat(lista.get(0).custoVigente()).isEqualTo(3);
        assertThat(lista.get(1).danoVigente()).isEqualTo("medo");
        assertThat(lista.get(1).descricaoVigente()).isEqualTo("alto");
        assertThat(lista.get(1).custoVigente()).isNull();
    }

    @Test
    @DisplayName("Editar só a própria; tirar da ficha tira das duas")
    void editarETirar() {
        Long lista = service.adicionar(ficha.getId(), daLista(corte)).getId();
        Long minha = service.adicionar(ficha.getId(), propria("Grito", null, null, null)).getId();

        assertThat(service.atualizar(ficha.getId(), minha, propria("Grito forte", "2", null, 1)).nomeVigente())
                .isEqualTo("Grito forte");
        recusa(() -> service.atualizar(ficha.getId(), lista, propria("Outro", null, null, null)),
                "Habilidade da lista se edita no cadastro do jogo.");
        recusa(() -> service.atualizar(ficha.getId(), minha, propria("corte", null, null, null)), REPETIDA);
        recusa(() -> service.atualizar(ficha.getId(), minha, propria("  ", null, null, null)), SEM_NOME);

        service.remover(ficha.getId(), lista);
        service.remover(ficha.getId(), minha);
        sincronizar();
        assertThat(service.listar(ficha.getId())).isEmpty();
        assertThatThrownBy(() -> service.remover(ficha.getId(), minha))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Recusas: dois formatos, nenhum, repetida, de outro jogo e mais de 50")
    void recusas() {
        recusa(() -> service.adicionar(ficha.getId(), new FichaHabilidadeRequest(corte.getId(), "X", null, null, null)),
                SEM_NOME);
        recusa(() -> service.adicionar(ficha.getId(), propria(null, "1", null, null)), SEM_NOME);
        service.adicionar(ficha.getId(), daLista(corte));
        recusa(() -> service.adicionar(ficha.getId(), daLista(corte)), REPETIDA);
        recusa(() -> service.adicionar(ficha.getId(), propria("CORTE", null, null, null)), REPETIDA);

        autenticarComo(mestre);
        Jogo outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        Long deFora = noCadastro(outro, "Voo", null, 1).getId();
        recusa(() -> service.adicionar(ficha.getId(), new FichaHabilidadeRequest(deFora, null, null, null, null)),
                "Essa habilidade não é deste jogo.");

        for (int i = 2; i <= 50; i++) {
            service.adicionar(ficha.getId(), propria("H" + i, null, null, null));
        }
        recusa(() -> service.adicionar(ficha.getId(), propria("H51", null, null, null)),
                "A ficha já tem 50 habilidades.");
    }

    @Test
    @DisplayName("Ficha morta ou abandonada não recebe mudanças")
    void encerrada() {
        Long minha = service.adicionar(ficha.getId(), propria("Grito", null, null, null)).getId();
        for (FichaStatus status : List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA)) {
            entityManager.find(Ficha.class, ficha.getId()).setStatus(status);
            sincronizar();
            String texto = status == FichaStatus.MORTA ? "Esta ficha está morta e não recebe mudanças."
                    : "Esta ficha foi abandonada e não recebe mudanças.";
            recusa(() -> service.adicionar(ficha.getId(), daLista(corte)), texto);
            recusa(() -> service.atualizar(ficha.getId(), minha, propria("Y", null, null, null)), texto);
            recusa(() -> service.remover(ficha.getId(), minha), texto);
            assertThat(service.listar(ficha.getId())).hasSize(1);
        }
    }

    @Test
    @DisplayName("Jogador não escreve em ficha alheia nem em NPC; o NPC liberado ele só lê")
    void permissoes() {
        autenticarComo(mestre);
        Ficha npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Vilão", null, null, null, null, null, null, true));
        service.adicionar(npc.getId(), daLista(corte));
        sincronizar();

        autenticarComo(outroJogador);
        for (Long id : List.of(ficha.getId(), npc.getId())) {
            assertThatThrownBy(() -> service.adicionar(id, daLista(corte))).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> service.listar(id)).isInstanceOf(ForbiddenException.class);
        }
        entityManager.persist(br.com.hydroom.rpg.fichacontrolador.model.FichaVisibilidade.builder()
                .ficha(entityManager.find(Ficha.class, npc.getId()))
                .jogadorId(outroJogador.getId()).build());
        // A liberação individual é só para o nome e as imagens
        assertThatThrownBy(() -> service.listar(npc.getId())).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.adicionar(npc.getId(), propria("Z", null, null, null)))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Com Habilidades desligadas a lista vem vazia e nada se grava; religadas, tudo volta")
    void parteDesligada() {
        Long minha = service.adicionar(ficha.getId(), propria("Grito", null, null, null)).getId();
        partesDesligadas(Set.of("HABILIDADES"));
        sincronizar();

        assertThat(service.listar(ficha.getId())).isEmpty();
        String desligadas = "As habilidades estão desligadas neste jogo.";
        recusa(() -> service.adicionar(ficha.getId(), daLista(corte)), desligadas);
        recusa(() -> service.atualizar(ficha.getId(), minha, propria("Y", null, null, null)), desligadas);
        recusa(() -> service.remover(ficha.getId(), minha), desligadas);

        partesDesligadas(Set.of());
        sincronizar();
        assertThat(service.listar(ficha.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Excluir do jogo habilidade em uso dá 409 com os nomes ao Mestre; tirada da ficha, exclui")
    void excluirEmUso() {
        Long naFicha = service.adicionar(ficha.getId(), daLista(corte)).getId();
        sincronizar();
        autenticarComo(mestre);

        assertThatThrownBy(() -> cadastro.deletar(corte.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("1 ficha (Herói)");
        autenticarComo(usuario("ADMIN"), "ROLE_ADMIN");
        assertThatThrownBy(() -> cadastro.deletar(corte.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("1 ficha (Herói)");

        autenticarComo(mestre);
        service.remover(ficha.getId(), naFicha);
        sincronizar();
        cadastro.deletar(corte.getId());
    }

    @Test
    @DisplayName("Ao jogador o 409 não diz nome nem quantidade: o uso pode ser de um NPC escondido")
    void excluirEmUsoPorNpcEscondido() {
        autenticarComo(mestre);
        Ficha npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Segredo", null, null, null, null, null, null, true));
        service.adicionar(npc.getId(), daLista(corte));
        sincronizar();
        autenticarComo(jogador);

        assertThatThrownBy(() -> cadastro.deletar(corte.getId()))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Não é possível excluir: esta habilidade está em uso em fichas do jogo. Peça ao Mestre.");
    }

    @Test
    @DisplayName("Duplicar a ficha leva as habilidades")
    void duplicarLeva() {
        service.adicionar(ficha.getId(), daLista(corte));
        service.adicionar(ficha.getId(), propria("Grito", "medo", "alto", 2));
        sincronizar();
        autenticarComo(mestre);

        Ficha copia = fichaService.duplicar(ficha.getId(), "Cópia", true);
        sincronizar();

        var lista = service.listar(copia.getId());
        assertThat(lista).extracting(FichaHabilidade::nomeVigente).containsExactly("Corte", "Grito");
        assertThat(lista).extracting(FichaHabilidade::custoVigente).containsExactly(3, 2);
        assertThat(lista.get(0).getHabilidadeConfig().getId()).isEqualTo(corte.getId());
    }

    @Test
    @DisplayName("Lote é só do Mestre; id de outro jogo não grava nenhuma; passar de 50 é recusado")
    void loteRecusas() {
        assertThatThrownBy(() -> service.porEmLote(ficha.getId(), lote(List.of(corte.getId()), false)))
                .isInstanceOf(ForbiddenException.class);

        autenticarComo(mestre);
        Jogo outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        Long deFora = noCadastro(outro, "Voo", null, 1).getId();
        recusa(() -> service.porEmLote(ficha.getId(), lote(List.of(corte.getId(), deFora), false, propria("Grito"))),
                "Essa habilidade não é deste jogo.");
        assertThat(service.listar(ficha.getId())).isEmpty();

        var cinquenta = java.util.stream.IntStream.rangeClosed(1, 50).mapToObj(i -> propria("H" + i))
                .toArray(HabilidadesEmLoteRequest.Propria[]::new);
        recusa(() -> service.porEmLote(ficha.getId(), lote(List.of(corte.getId()), false, cinquenta)),
                "A ficha já tem 50 habilidades.");
    }

    @Test
    @DisplayName("Lote: guardar no jogo cria no cadastro e liga; nome que o jogo já tem dá 409")
    void loteGuardaNoJogo() {
        autenticarComo(mestre);
        var guardada = new HabilidadesEmLoteRequest.Propria(" Grito ", "medo", "alto", 0, true);

        service.porEmLote(ficha.getId(), lote(List.of(), false, guardada, propria("Só dele")));
        sincronizar();
        service.porEmLote(ficha.getId(), lote(List.of(), false, guardada, propria("SÓ DELE")));
        sincronizar();

        var lista = service.listar(ficha.getId());
        assertThat(lista).extracting(FichaHabilidade::nomeVigente).containsExactly("Grito", "Só dele");
        assertThat(lista.get(0).daPropriaFicha()).isFalse();
        assertThat(lista.get(0).getHabilidadeConfig().getClasseIds()).isEmpty();
        assertThat(lista.get(0).getHabilidadeConfig().getNivelMinimo()).isNull();
        assertThat(lista.get(1).daPropriaFicha()).isTrue();

        assertThatThrownBy(() -> service.porEmLote(ficha.getId(), lote(List.of(), false,
                new HabilidadesEmLoteRequest.Propria("corte", null, null, null, true))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Lote: sem soEstas nada sai; com soEstas sai a da lista e a própria fica")
    void loteSoEstas() {
        autenticarComo(mestre);
        Long voo = noCadastro(jogo, "Voo", null, 1).getId();
        service.porEmLote(ficha.getId(), lote(List.of(corte.getId()), false, propria("Grito")));
        service.porEmLote(ficha.getId(), lote(List.of(voo), false));
        sincronizar();
        assertThat(service.listar(ficha.getId())).extracting(FichaHabilidade::nomeVigente)
                .containsExactly("Corte", "Grito", "Voo");

        var resultado = service.porEmLote(ficha.getId(), lote(List.of(voo), true));
        sincronizar();
        assertThat(resultado).extracting(FichaHabilidade::getId).hasSize(2);
        assertThat(service.listar(ficha.getId())).extracting(FichaHabilidade::nomeVigente)
                .containsExactly("Grito", "Voo");
    }

    private static HabilidadesEmLoteRequest lote(List<Long> ids, boolean soEstas,
                                                 HabilidadesEmLoteRequest.Propria... proprias) {
        return new HabilidadesEmLoteRequest(ids, List.of(proprias), soEstas);
    }

    private static HabilidadesEmLoteRequest.Propria propria(String nome) {
        return new HabilidadesEmLoteRequest.Propria(nome, null, null, null, false);
    }

    private void partesDesligadas(Set<String> partes) {
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogo.getId())
                .orElseGet(() -> RegrasJogo.builder().jogo(entityManager.find(Jogo.class, jogo.getId())).build());
        regras.setPartesDesligadas(new java.util.HashSet<>(partes));
        regrasJogoRepository.save(regras);
    }

    private HabilidadeConfig noCadastro(Jogo alvo, String nome, String dano, Integer custo) {
        return cadastro.criar(HabilidadeConfig.builder()
                .jogo(alvo).nome(nome).danoEfeito(dano).custoEssencia(custo).build());
    }

    private static FichaHabilidadeRequest daLista(HabilidadeConfig config) {
        return new FichaHabilidadeRequest(config.getId(), null, null, null, null);
    }

    private static FichaHabilidadeRequest propria(String nome, String dano, String descricao, Integer custo) {
        return new FichaHabilidadeRequest(null, nome, dano, descricao, custo);
    }

    private static void recusa(org.assertj.core.api.ThrowableAssert.ThrowingCallable acao, String texto) {
        assertThatThrownBy(acao).isInstanceOf(BusinessException.class).hasMessage(texto);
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

    private void participar(Usuario usuario) {
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(usuario).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    private void autenticarComo(Usuario usuario, String... papeis) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), "n/a",
                java.util.Arrays.stream(papeis).map(SimpleGrantedAuthority::new).toList()));
    }
}
