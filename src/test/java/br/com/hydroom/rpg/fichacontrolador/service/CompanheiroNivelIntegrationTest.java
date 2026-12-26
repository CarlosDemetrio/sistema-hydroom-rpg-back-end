package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CorrigirXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Companheiro acompanha o nível do dono")
class CompanheiroNivelIntegrationTest {

    private static final String RECUSA = "Este companheiro acompanha o nível do dono.";
    private static final String AVISO = "acompanhou o nível";

    @Autowired private FichaService fichaService;
    @Autowired private FichaXpService xpService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private RecalculoFichasService recalculoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private Eventos eventos;

    private Usuario mestre;
    private Jogo jogo;
    private Long kael;
    private Long iris;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@teste.local").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Matilha " + id).build());
        kael = novaFicha("Kael", false);
        conceder(kael, xpDoNivel(3));
        iris = companheiro(kael, "Íris");
        ferir(iris);
        assertThat(nivel(iris)).isEqualTo(3);
        clearInvocations(eventos);
    }

    @Test
    @DisplayName("O dono sobe: o companheiro copia XP e nível e sai cheio, com um lançamento só no dono")
    void sobeJunto() {
        conceder(kael, xpDoNivel(4) - xp(kael));

        assertThat(nivel(kael)).isEqualTo(4);
        assertThat(nivel(iris)).isEqualTo(4);
        assertThat(xp(iris)).isEqualTo(xpDoNivel(4));
        assertThat(vidaAtual(iris)).isEqualTo(vidaTotal(iris));
        assertThat(lancamentos(kael)).isEqualTo(2);
        assertThat(lancamentos(iris)).isZero();
        verify(eventos).ficha(ficha(iris), eq(Parte.FICHA), eq(AVISO));
    }

    @Test
    @DisplayName("Dois níveis de uma vez")
    void doisNiveis() {
        conceder(kael, xpDoNivel(5) - xp(kael));

        assertThat(nivel(iris)).isEqualTo(5);
        assertThat(vidaAtual(iris)).isEqualTo(vidaTotal(iris));
    }

    @Test
    @DisplayName("XP que não muda o nível copia o XP e não enche")
    void mesmoNivel() {
        conceder(kael, 1);

        assertThat(xp(iris)).isEqualTo(xpDoNivel(3) + 1);
        assertThat(nivel(iris)).isEqualTo(3);
        assertThat(vidaAtual(iris)).isEqualTo(2);
        verify(eventos).ficha(ficha(iris), eq(Parte.FICHA), eq(AVISO));
    }

    @Test
    @DisplayName("Editar o XP do dono pela ficha também leva o companheiro")
    void pelaEdicaoDaFicha() {
        fichaService.atualizar(kael, edicao("Kael", xpDoNivel(4)));
        sincronizar();

        assertThat(nivel(iris)).isEqualTo(4);
        assertThat(xp(iris)).isEqualTo(xpDoNivel(4));
        assertThat(vidaAtual(iris)).isEqualTo(vidaTotal(iris));
    }

    @Test
    @DisplayName("Correção que baixa o nível baixa o companheiro sem encher")
    void correcaoBaixa() {
        corrigir(kael, xpDoNivel(2) - xp(kael), false);

        assertThat(nivel(iris)).isEqualTo(2);
        assertThat(xp(iris)).isEqualTo(xpDoNivel(2));
        assertThat(vidaAtual(iris)).isEqualTo(2);
    }

    @Test
    @DisplayName("Morto e abandonado não acompanham")
    void foraDeJogoNaoAcompanha() {
        Long nala = companheiro(kael, "Nala");
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", iris);
        jdbc.update("UPDATE fichas SET status = 'ABANDONADA' WHERE id = ?", nala);
        entityManager.clear();

        conceder(kael, xpDoNivel(4) - xp(kael));

        for (Long parado : List.of(iris, nala)) {
            assertThat(nivel(parado)).isEqualTo(3);
            assertThat(xp(parado)).isEqualTo(xpDoNivel(3));
        }
    }

    @Test
    @DisplayName("Morto ou abandonado que volta pela cópia já vem com o XP e o nível do dono, cheio")
    void voltaPelaCopia() {
        for (String situacao : List.of("MORTA", "ABANDONADA")) {
            Long parado = companheiro(kael, situacao);
            jdbc.update("UPDATE fichas SET status = ? WHERE id = ?", situacao, parado);
            entityManager.clear();
            long xpParado = xp(parado);
            int nivelParado = nivel(parado);
            conceder(kael, xpDoNivel(nivelParado + 1) - xp(kael));

            Long volta = fichaService.duplicar(parado, "De volta " + situacao, true).getId();
            sincronizar();

            assertThat(xp(volta)).isEqualTo(xp(kael));
            assertThat(nivel(volta)).isEqualTo(nivelParado + 1);
            assertThat(vidaAtual(volta)).isEqualTo(vidaTotal(volta));
            assertThat(xp(parado)).isEqualTo(xpParado);
            assertThat(nivel(parado)).isEqualTo(nivelParado);
        }
    }

    @Test
    @DisplayName("Com a regra de recuperar desligada, sobe sem encher")
    void regraDesligada() {
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, false));
        sincronizar();

        conceder(kael, xpDoNivel(4) - xp(kael));

        assertThat(nivel(iris)).isEqualTo(4);
        assertThat(vidaAtual(iris)).isEqualTo(2);
    }

    @Test
    @DisplayName("Mudar a tabela de níveis deixa os dois iguais")
    void mudarATabela() {
        jdbc.update("UPDATE niveis_config SET xp_necessaria = ? WHERE jogo_id = ? AND nivel = 3",
                xpDoNivel(3) + 1, jogo.getId());
        entityManager.clear();

        recalculoService.recalcularRefazendoNivel(jogo.getId());
        sincronizar();

        assertThat(nivel(kael)).isEqualTo(2);
        assertThat(nivel(iris)).isEqualTo(2);
    }

    @Test
    @DisplayName("Simular a correção não muda o companheiro nem avisa")
    void simular() {
        long antes = xp(iris);

        corrigir(kael, xpDoNivel(4) - xp(kael), true);

        // A regra do dono chama o aviso mesmo na simulação, e o desfazer o segura; do companheiro, nem isso
        verify(eventos, never()).ficha(ficha(iris), any(), any());
        // A simulação desfaz a transação, que aqui é a do teste: o que sobrou dela não se grava
        entityManager.clear();
        assertThat(xp(iris)).isEqualTo(antes);
    }

    @Test
    @DisplayName("XP direto no companheiro é recusado; o mesmo valor passa")
    void xpProprioRecusado() {
        assertThatThrownBy(() -> fichaService.concederXp(iris, new ConcederXpRequest(10L, null)))
                .isInstanceOf(BusinessException.class).hasMessage(RECUSA);
        assertThatThrownBy(() -> corrigir(iris, -10, false))
                .isInstanceOf(BusinessException.class).hasMessage(RECUSA);
        assertThatThrownBy(() -> fichaService.atualizar(iris, edicao("Outra", xp(iris) + 1)))
                .isInstanceOf(BusinessException.class).hasMessage(RECUSA);

        fichaService.atualizar(iris, edicao("Íris II", xp(iris)));
        sincronizar();

        assertThat(jdbc.queryForObject("SELECT nome FROM fichas WHERE id = ?", String.class, iris))
                .isEqualTo("Íris II");
        assertThat(xp(iris)).isEqualTo(xpDoNivel(3));
    }

    @Test
    @DisplayName("Dono NPC leva o companheiro junto")
    void donoNpc() {
        Long lobo = novaFicha("Lobo", true);
        Long cria = companheiro(lobo, "Cria");

        conceder(lobo, xpDoNivel(4));

        assertThat(nivel(cria)).isEqualTo(4);
        assertThat(xp(cria)).isEqualTo(xpDoNivel(4));
        assertThat(xp(iris)).isEqualTo(xpDoNivel(3));
    }

    private Long novaFicha(String nome, boolean npc) {
        Long id = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), nome, npc ? null : mestre.getId(), null, null, null, null, null, npc)).getId();
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", id);
        entityManager.clear();
        return id;
    }

    private Long companheiro(Long dono, String nome) {
        Long id = fichaService.criarCompanheiro(dono,
                new CriarCompanheiroRequest(nome, "Águia", null, null)).getId();
        sincronizar();
        return id;
    }

    /** Deixa 2 de vida, com um máximo de pelo menos 7. */
    private void ferir(Long fichaId) {
        jdbc.update("UPDATE ficha_atributos SET base = 7 WHERE ficha_id = ?", fichaId);
        entityManager.clear();
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 2 WHERE ficha_id = ?", fichaId);
        assertThat(vidaTotal(fichaId)).isGreaterThanOrEqualTo(7);
    }

    private void conceder(Long fichaId, long xp) {
        fichaService.concederXp(fichaId, new ConcederXpRequest(xp, null));
        sincronizar();
    }

    private void corrigir(Long fichaId, long xp, boolean simular) {
        xpService.corrigir(fichaId, new CorrigirXpRequest(xp, "ajuste", null, simular));
        if (!simular) {
            sincronizar();
        }
    }

    private static UpdateFichaRequest edicao(String nome, long xp) {
        return new UpdateFichaRequest(nome, null, null, null, null, null, xp, null, null, null);
    }

    private static Ficha ficha(Long id) {
        return argThat(f -> f != null && id.equals(f.getId()));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private long xpDoNivel(int nivel) {
        return jdbc.queryForObject("SELECT xp_necessaria FROM niveis_config WHERE jogo_id = ? AND nivel = ?",
                Long.class, jogo.getId(), nivel);
    }

    private long xp(Long fichaId) {
        return jdbc.queryForObject("SELECT xp FROM fichas WHERE id = ?", Long.class, fichaId);
    }

    private int nivel(Long fichaId) {
        return jdbc.queryForObject("SELECT nivel FROM fichas WHERE id = ?", Integer.class, fichaId);
    }

    private int vidaAtual(Long fichaId) {
        return jdbc.queryForObject("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private int vidaTotal(Long fichaId) {
        return jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, fichaId);
    }

    private long lancamentos(Long fichaId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM ficha_xp_lancamentos WHERE ficha_id = ?",
                Long.class, fichaId);
    }
}
