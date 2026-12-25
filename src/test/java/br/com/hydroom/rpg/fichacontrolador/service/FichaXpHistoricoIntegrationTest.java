package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// Grava de verdade (a simulação desfaz a própria transação): por isso tem um banco só dela.
@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:xp-historico;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@DisplayName("Histórico de XP")
class FichaXpHistoricoIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaXpLancamentoRepository lancamentos;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;
    private MockMvc mockMvc;

    @Autowired private WebApplicationContext context;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ConfiguracaoNivelRepository niveis;
    @Autowired private FichaVidaRepository vidas;
    @Autowired private ConfiguracaoClasseRepository classes;
    @Autowired private VantagemConfigRepository vantagens;
    @Autowired private ClasseVantagemPreDefinidaRepository predefinidas;
    @Autowired private FichaAtributoRepository atributos;
    @Autowired private FichaAptidaoRepository aptidoes;
    @Autowired private FichaVantagemRepository fichaVantagens;
    @MockitoSpyBean private CanalEventos canal;

    @BeforeEach
    void montar() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mestre = usuario("Mestre XP", "MESTRE");
        jogador = usuario("Jogador XP", "JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("XP " + UUID.randomUUID()).build());
        participar(jogador);
        fichaId = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Herói", jogador.getId(),
                null, null, null, null, null, false)).getId();
    }

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("cada concessão vira um lançamento com motivo, autor, total e níveis")
    void concessaoRegistra() {
        fichaService.concederXp(fichaId, new ConcederXpRequest(500L, "Venceu o chefe"));
        int nivel = ficha().getNivel();
        fichaService.concederXp(fichaId, new ConcederXpRequest(100L, "  "));

        List<FichaXpLancamento> todos = lancamentos.findByFichaIdOrderByIdDesc(fichaId);
        assertThat(todos).extracting(FichaXpLancamento::getTipo)
                .containsOnly(TipoLancamentoXp.CONCESSAO).hasSize(2);
        assertThat(todos).extracting(FichaXpLancamento::getXp).containsExactly(100L, 500L);
        assertThat(todos).extracting(FichaXpLancamento::getTotalDepois).containsExactly(600L, 500L);
        assertThat(todos.get(1).getMotivo()).isEqualTo("Venceu o chefe");
        assertThat(todos.get(0).getMotivo()).isNull();
        assertThat(todos.get(1).getAutorNome()).isEqualTo("Mestre XP");
        assertThat(todos.get(1).getNivelAntes()).isEqualTo(1);
        assertThat(todos.get(1).getNivelDepois()).isEqualTo(nivel);
    }

    @Test
    @DisplayName("mudar o XP na edição registra a diferença; mesmo valor não; jogador não muda")
    void edicaoRegistra() {
        fichaService.atualizar(fichaId, edicao(null, 800L));
        fichaService.atualizar(fichaId, edicao("Outro", 800L));
        fichaService.atualizar(fichaId, edicao(null, 300L));

        autenticar(jogador);
        assertThatThrownBy(() -> fichaService.atualizar(fichaId, edicao(null, 9000L)))
                .isInstanceOf(ForbiddenException.class);

        List<FichaXpLancamento> todos = lancamentos.findByFichaIdOrderByIdDesc(fichaId);
        assertThat(todos).extracting(FichaXpLancamento::getTipo).containsOnly(TipoLancamentoXp.EDICAO);
        assertThat(todos).extracting(FichaXpLancamento::getXp).containsExactly(-500L, 800L);
        assertThat(ficha().getXp()).isEqualTo(300L);
    }

    @Test
    @DisplayName("o jogador lê o da própria; não o de outro nem o de NPC; XP antigo aparece sem registro")
    void leitura() throws Exception {
        fichaService.concederXp(fichaId, new ConcederXpRequest(500L, "Sessão 1"));
        jdbc.update("UPDATE fichas SET xp = 700 WHERE id = ?", fichaId);
        Long npc = criarNpc(false);
        Long outra = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Outro", null,
                null, null, null, null, null, false)).getId();

        ler(jogador, fichaId).andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(700))
                .andExpect(jsonPath("$.nivel").value(ficha().getNivel()))
                .andExpect(jsonPath("$.xpSemRegistro").value(200))
                .andExpect(jsonPath("$.lancamentos[0].tipo").value("CONCESSAO"))
                .andExpect(jsonPath("$.lancamentos[0].motivo").value("Sessão 1"))
                .andExpect(jsonPath("$.lancamentos[0].autorNome").value("Mestre XP"))
                .andExpect(jsonPath("$.lancamentos[0].criadoEm").isNotEmpty())
                .andExpect(jsonPath("$.lancamentos[0].corrigido").value(false));
        ler(jogador, outra).andExpect(status().isForbidden());
        ler(jogador, npc).andExpect(status().isNotFound());
        ler(mestre, npc).andExpect(status().isOk());

        autenticar(mestre);
        fichaService.atualizarVisivelGlobalmente(npc, true);
        ler(jogador, npc).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("a correção desce o nível, marca o original e soma o lançamento contrário")
    void correcaoDesceNivel() throws Exception {
        long xpDoNivel3 = xpDoNivel(3);
        fichaService.concederXp(fichaId, new ConcederXpRequest(xpDoNivel3, "Engano"));
        int vidaNoNivel3 = vidaTotal();
        Long original = lancamentos.findByFichaIdOrderByIdDesc(fichaId).getFirst().getId();

        corrigir(mestre, fichaId, -xpDoNivel3, original, false).andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(0))
                .andExpect(jsonPath("$.nivelAntes").value(3))
                .andExpect(jsonPath("$.nivelDepois").value(1))
                .andExpect(jsonPath("$.lancamento.tipo").value("CORRECAO"))
                .andExpect(jsonPath("$.lancamento.xp").value(-xpDoNivel3))
                .andExpect(jsonPath("$.lancamento.corrigeId").value(original));

        assertThat(ficha().getXp()).isZero();
        assertThat(ficha().getNivel()).isEqualTo(1);
        assertThat(vidaTotal()).isEqualTo(vidaNoNivel3 - 2);
        ler(mestre, fichaId).andExpect(jsonPath("$.lancamentos.length()").value(2))
                .andExpect(jsonPath("$.lancamentos[1].id").value(original))
                .andExpect(jsonPath("$.lancamentos[1].xp").value(xpDoNivel3))
                .andExpect(jsonPath("$.lancamentos[1].corrigido").value(true))
                .andExpect(jsonPath("$.xpSemRegistro").value(0));
    }

    @Test
    @DisplayName("a correção que sobe de nível dá as vantagens dos níveis alcançados")
    void correcaoSobe() throws Exception {
        corrigir(mestre, fichaId, xpDoNivel(3), null, false).andExpect(status().isOk())
                .andExpect(jsonPath("$.nivelDepois").value(3))
                .andExpect(jsonPath("$.avisos").isEmpty());
        assertThat(ficha().getNivel()).isEqualTo(3);
    }

    @Test
    @DisplayName("simular não grava nada nem avisa ninguém; gravar avisa")
    void simularNaoGrava() throws Exception {
        fichaService.concederXp(fichaId, new ConcederXpRequest(xpDoNivel(3), "Engano"));
        Ficha antes = ficha();
        int vida = vidaTotal();
        clearInvocations(canal);

        corrigir(mestre, fichaId, -antes.getXp(), null, true).andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(0))
                .andExpect(jsonPath("$.nivelDepois").value(1))
                .andExpect(jsonPath("$.lancamento").value(nullValue()));

        verifyNoInteractions(canal);
        assertThat(ficha().getXp()).isEqualTo(antes.getXp());
        assertThat(ficha().getNivel()).isEqualTo(3);
        assertThat(vidaTotal()).isEqualTo(vida);
        assertThat(lancamentos.findByFichaIdOrderByIdDesc(fichaId)).hasSize(1);

        corrigir(mestre, fichaId, -1L, null, false).andExpect(status().isOk());
        assertThat(mockingDetails(canal).getInvocations()).isNotEmpty();
    }

    @Test
    @DisplayName("recusas: duas vezes, correção de correção, total negativo, teto, zero, motivo, morta, jogador")
    void recusas() throws Exception {
        fichaService.concederXp(fichaId, new ConcederXpRequest(500L, null));
        Long original = lancamentos.findByFichaIdOrderByIdDesc(fichaId).getFirst().getId();
        corrigir(mestre, fichaId, -100L, original, false).andExpect(status().isOk());
        Long correcao = lancamentos.findByFichaIdOrderByIdDesc(fichaId).getFirst().getId();

        corrigir(mestre, fichaId, -100L, original, false).andExpect(status().isUnprocessableEntity());
        corrigir(mestre, fichaId, -100L, correcao, false).andExpect(status().isUnprocessableEntity());
        corrigir(mestre, fichaId, -401L, null, false).andExpect(status().isUnprocessableEntity());
        corrigir(mestre, fichaId, Long.MIN_VALUE, null, false).andExpect(status().isUnprocessableEntity());
        corrigir(mestre, fichaId, Long.MAX_VALUE, null, false).andExpect(status().isBadRequest());
        corrigir(mestre, fichaId, 0L, null, false).andExpect(status().isBadRequest());
        corrigir(mestre, fichaId, -1L, 999_999L, false).andExpect(status().isNotFound());
        como(mestre, post("/api/v1/fichas/{id}/xp/correcoes", fichaId).content("{\"xp\":1,\"motivo\":\" \"}"))
                .andExpect(status().isBadRequest());
        como(mestre, post("/api/v1/fichas/{id}/xp/correcoes", fichaId).content("{\"xp\":1.5,\"motivo\":\"a\"}"))
                .andExpect(status().isBadRequest());
        corrigir(jogador, fichaId, 10L, null, false).andExpect(status().isForbidden());
        Long npc = criarNpc(false);
        corrigir(jogador, npc, 10L, null, true).andExpect(status().isForbidden());

        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        corrigir(mestre, fichaId, -1L, null, false).andExpect(status().isUnprocessableEntity());
        assertThat(ficha().getXp()).isEqualTo(400L);
    }

    @Test
    @DisplayName("correções ao mesmo tempo do mesmo lançamento: só uma vale")
    void corrigirAoMesmoTempo() throws Exception {
        fichaService.concederXp(fichaId, new ConcederXpRequest(500L, null));
        Long original = lancamentos.findByFichaIdOrderByIdDesc(fichaId).getFirst().getId();

        try (var executor = Executors.newFixedThreadPool(4)) {
            var tentativas = IntStream.range(0, 4).mapToObj(i -> executor.submit(
                    () -> corrigir(mestre, fichaId, -100L, original, false).andReturn().getResponse().getStatus()))
                    .toList();
            List<Integer> respostas = new ArrayList<>();
            for (var tentativa : tentativas) {
                respostas.add(tentativa.get(30, TimeUnit.SECONDS));
            }
            assertThat(respostas).containsExactlyInAnyOrder(200, 422, 422, 422);
        }
        assertThat(ficha().getXp()).isEqualTo(400L);
    }

    @Test
    @DisplayName("ao descer, avisa o que ficou sobrando, igual na simulação, e não retira nada")
    void avisosAoDescer() throws Exception {
        ClassePersonagem classe = classes.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        List<VantagemConfig> cadastradas = vantagens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.VANTAGEM).toList();
        // Uma que a classe ainda não dá em nível nenhum
        Set<Long> jaDadas = predefinidas.findAcimaDoNivel(classe.getId(), 0).stream()
                .map(p -> p.getVantagemConfig().getId()).collect(Collectors.toSet());
        VantagemConfig daClasse = cadastradas.stream()
                .filter(v -> !jaDadas.contains(v.getId())).findFirst().orElseThrow();
        predefinidas.save(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).nivel(3).vantagemConfig(daClasse).build());
        fichaService.atualizar(fichaId, new UpdateFichaRequest(null, null, classe.getId(),
                null, null, null, null, null, null));
        fichaService.concederXp(fichaId, new ConcederXpRequest(xpDoNivel(3), null));

        // No nível 1, um ponto de cada e teto 1; o nível 3 dá mais
        jdbc.update("UPDATE niveis_config SET pontos_atributo = CASE nivel WHEN 3 THEN 6 ELSE 0 END, "
                + "pontos_aptidao = CASE nivel WHEN 3 THEN 4 ELSE 0 END, "
                + "limitador_atributo = CASE nivel WHEN 1 THEN 1 ELSE 50 END WHERE jogo_id = ?", jogo.getId());
        jdbc.update("DELETE FROM classe_pontos_config WHERE classe_personagem_id = ?", classe.getId());
        FichaAtributo atributo = atributos.findByFichaIdWithConfig(fichaId).getFirst();
        fichaService.atualizarAtributos(fichaId,
                List.of(new AtualizarAtributoRequest(atributo.getAtributoConfig().getId(), 6, null, null)));
        Long aptidao = aptidoes.findByFichaIdWithConfig(fichaId).getFirst().getAptidaoConfig().getId();
        fichaService.atualizarAptidoes(fichaId, List.of(new AtualizarAptidaoRequest(aptidao, 1, null, null)));
        int vantagensAntes = fichaVantagens.findByFichaIdWithConfig(fichaId).size();

        String[] esperados = {
                "Sobram 6 pontos de atributo gastos a mais.",
                "Sobra 1 ponto de aptidão gasto a mais.",
                atributo.getAtributoConfig().getNome() + " passa do limite do nível 1.",
                "A vantagem " + daClasse.getNome() + " veio com o nível 3 e continua na ficha."};
        for (boolean simular : new boolean[]{true, false}) {
            corrigir(mestre, fichaId, -xpDoNivel(3), null, simular).andExpect(status().isOk())
                    .andExpect(jsonPath("$.avisos", containsInAnyOrder(esperados)));
        }
        assertThat(fichaVantagens.findByFichaIdWithConfig(fichaId)).hasSize(vantagensAntes);

        // Ficha ATIVA com pontos a mais continua editável
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", fichaId);
        autenticar(jogador);
        fichaService.atualizar(fichaId, edicao("Renomeado", ficha().getXp()));
        assertThat(ficha().getNome()).isEqualTo("Renomeado");
    }

    private long xpDoNivel(int nivel) {
        return niveis.findByJogoIdAndNivel(jogo.getId(), nivel).orElseThrow().getXpNecessaria();
    }

    private int vidaTotal() {
        return vidas.findByFichaId(fichaId).orElseThrow().getVidaTotal();
    }

    private ResultActions corrigir(Usuario quem, Long id, Long xp, Long corrigeId, boolean simular) throws Exception {
        return como(quem, post("/api/v1/fichas/{id}/xp/correcoes", id).content(
                "{\"xp\":%d,\"motivo\":\"Acerto\",\"corrigeId\":%s,\"simular\":%s}".formatted(xp, corrigeId, simular)));
    }

    private Long criarNpc(boolean visivel) {
        autenticar(mestre);
        return fichaService.criar(new CreateFichaRequest(jogo.getId(), "Vilão", null,
                null, null, null, null, null, true)).getId();
    }

    private ResultActions ler(Usuario quem, Long id) throws Exception {
        return como(quem, get("/api/v1/fichas/{id}/xp", id));
    }

    private ResultActions como(Usuario quem, MockHttpServletRequestBuilder pedido) throws Exception {
        var token = new UsernamePasswordAuthenticationToken(quem.getEmail(), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + quem.getRole())));
        return mockMvc.perform(pedido.with(authentication(token)).contentType("application/json"));
    }

    private Ficha ficha() {
        return fichaRepository.findById(fichaId).orElseThrow();
    }

    private static UpdateFichaRequest edicao(String nome, Long xp) {
        return new UpdateFichaRequest(nome, null, null, null, null, null, xp, null, null);
    }

    private Usuario usuario(String nome, String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void participar(Usuario quem) {
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(quem)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
    }

    private void autenticar(Usuario quem) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(quem.getEmail(), null, List.of()));
    }
}
