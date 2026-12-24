package br.com.hydroom.rpg.fichacontrolador.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Eventos — quem recebe, o quê e quando")
class EventosDestinatariosTest extends EventosHttpTestBase {

    @Autowired private Eventos eventos;
    @Autowired private FichaVisibilidadeRepository visibilidadeRepository;
    @Autowired private PlatformTransactionManager transactionManager;

    private Usuario mestre;
    private Usuario dono;
    private Usuario outro;
    private Usuario pendente;
    private Jogo jogo;
    private final List<Canal> canais = new ArrayList<>();
    private Canal doMestre;
    private Canal doDono;
    private Canal doOutro;
    private Canal doPendente;

    @BeforeEach
    void setUp() throws Exception {
        mestre = usuario("Mestre");
        dono = usuario("Dono");
        outro = usuario("Outro");
        pendente = usuario("Pendente");
        jogo = jogo();
        participa(jogo, mestre, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        participa(jogo, dono, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participa(jogo, outro, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participa(jogo, pendente, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        doMestre = canal(mestre);
        doDono = canal(dono);
        doOutro = canal(outro);
        doPendente = canal(pendente);
    }

    @AfterEach
    void fechar() throws Exception {
        for (Canal canal : canais) {
            canal.close();
        }
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("Ficha de jogador: só o Mestre e o dono, com quem fez, o que mudou e a origem")
    void fichaDeJogador() throws Exception {
        Ficha ficha = ficha(jogo, dono, false);
        como(mestre);
        MockHttpServletRequest requisicao = new MockHttpServletRequest();
        requisicao.addHeader("X-Cliente-Id", "aba-1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(requisicao));

        gravar(() -> eventos.ficha(ficha, Parte.ESTADO, "deu 5 de dano"));

        for (Canal canal : List.of(doMestre, doDono)) {
            assertThat(canal.proximo())
                    .contains("\"tipo\":\"ficha\"", "\"jogoId\":" + jogo.getId(), "\"fichaId\":" + ficha.getId(),
                            "\"parte\":\"estado\"", "\"v\":", "\"origem\":\"aba-1\"",
                            "\"autor\":\"MESTRE\"", "\"resumo\":\"O Mestre deu 5 de dano\"")
                    .doesNotContain(ficha.getNome());
        }
        semMaisNada(doOutro, doPendente);
    }

    @Test
    @DisplayName("NPC oculto: só o Mestre fica sabendo")
    void npcOculto() throws Exception {
        Ficha npc = ficha(jogo, null, true);
        como(mestre);

        gravar(() -> {
            eventos.ficha(npc, Parte.ESTADO, "deu 5 de dano");
            eventos.fichas(npc, "criou um NPC");
        });

        assertThat(doMestre.proximo()).contains("\"tipo\":\"ficha\"");
        assertThat(doMestre.proximo()).contains("\"tipo\":\"fichas\"");
        semMaisNada(doDono, doOutro, doPendente);
    }

    @Test
    @DisplayName("NPC revelado: quem pode ver recebe só ficha e estado, sem texto")
    void npcRevelado() throws Exception {
        Ficha npc = ficha(jogo, null, true);
        visibilidadeRepository.save(FichaVisibilidade.builder().ficha(npc).jogadorId(dono.getId()).build());
        como(mestre);

        gravar(() -> {
            eventos.ficha(npc, Parte.VANTAGENS, "deu uma vantagem");
            eventos.ficha(npc, Parte.ESTADO, "deu 5 de dano");
        });

        assertThat(doMestre.proximo()).contains("\"parte\":\"vantagens\"");
        assertThat(doDono.proximo()).contains("\"parte\":\"estado\"").doesNotContain("resumo", "dano");
        semMaisNada(doOutro, doPendente);
    }

    @Test
    @DisplayName("Anotação que o dono não vê fica só com o Mestre")
    void anotacaoEscondida() throws Exception {
        Ficha ficha = ficha(jogo, dono, false);
        como(mestre);

        gravar(() -> eventos.anotacao(ficha, false, "mudou uma anotação"));
        assertThat(doMestre.proximo()).contains("\"parte\":\"anotacoes\"");
        semMaisNada(doDono, doOutro);

        gravar(() -> eventos.anotacao(ficha, true, "mudou uma anotação"));
        assertThat(doDono.proximo()).contains("\"parte\":\"anotacoes\"");
    }

    @Test
    @DisplayName("Participantes: o Mestre e a pessoa afetada, mesmo fora do jogo")
    void participantes() throws Exception {
        como(mestre);

        gravar(() -> eventos.participantes(jogo.getId(), pendente.getId(), "recusou um pedido"));

        assertThat(doMestre.proximo()).contains("\"tipo\":\"participantes\"");
        assertThat(doPendente.proximo()).contains("\"tipo\":\"participantes\"");
        semMaisNada(doDono, doOutro);
    }

    @Test
    @DisplayName("Banido ou removido do jogo para de receber na hora, inclusive da própria ficha")
    void banidoOuRemovidoNaoRecebe() throws Exception {
        Ficha doBanido = ficha(jogo, dono, false);
        Ficha doRemovido = ficha(jogo, outro, false);
        JogoParticipante banido = participacao(dono);
        banido.setStatus(StatusParticipante.BANIDO);
        participanteRepository.save(banido);
        JogoParticipante removido = participacao(outro);
        removido.delete();
        participanteRepository.save(removido);
        como(mestre);

        gravar(() -> {
            eventos.ficha(doBanido, Parte.ESTADO, "deu 5 de dano");
            eventos.ficha(doRemovido, Parte.ESTADO, "deu 5 de dano");
            eventos.jogo(jogo.getId(), "mudou o jogo");
        });

        assertThat(doMestre.proximo()).contains("\"tipo\":\"ficha\"");
        semMaisNada(doDono, doOutro);

        gravar(() -> eventos.participantes(jogo.getId(), dono.getId(), "baniu um jogador"));
        assertThat(doDono.proximo()).contains("\"tipo\":\"participantes\"");
    }

    private JogoParticipante participacao(Usuario usuario) {
        return participanteRepository.findByJogoIdAndUsuarioId(jogo.getId(), usuario.getId()).orElseThrow();
    }

    @Test
    @DisplayName("Jogo e regras chegam a todos os aprovados; regras soma a versão gravada no jogo")
    void jogoERegras() throws Exception {
        como(dono);

        gravar(() -> eventos.jogo(jogo.getId(), "mudou o jogo"));
        gravar(() -> eventos.regras(jogo.getId()));
        gravar(() -> eventos.regras(jogo.getId()));

        for (Canal canal : List.of(doMestre, doDono, doOutro)) {
            assertThat(canal.proximo()).contains("\"tipo\":\"jogo\"", "O jogador mudou o jogo");
            assertThat(canal.proximo()).contains("\"tipo\":\"regras\"", "\"v\":1,");
            assertThat(canal.proximo()).contains("\"tipo\":\"regras\"", "\"v\":2,");
        }
        semMaisNada(doPendente);
    }

    @Test
    @DisplayName("Alterar o jogo depois não volta a versão das regras")
    void versaoNaoVolta() {
        como(mestre);
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        tx.executeWithoutResult(status -> {
            Jogo carregado = jogoRepository.findById(jogo.getId()).orElseThrow();
            eventos.regras(jogo.getId());
            carregado.setDescricao("mudada na mesma transação");
        });

        assertThat(jogoRepository.findVersaoRegras(jogo.getId())).contains(1L);
    }

    @Test
    @DisplayName("Transação desfeita não envia nada")
    void transacaoDesfeita() throws Exception {
        Ficha ficha = ficha(jogo, dono, false);
        como(mestre);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            eventos.ficha(ficha, Parte.FICHA, "mudou a ficha");
            eventos.regras(jogo.getId());
            status.setRollbackOnly();
        });

        semMaisNada(doMestre, doDono);
        assertThat(jogoRepository.findVersaoRegras(jogo.getId())).contains(0L);
    }

    @Test
    @DisplayName("Nada sai antes do commit")
    void soDepoisDoCommit() throws Exception {
        Ficha ficha = ficha(jogo, dono, false);
        como(mestre);

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            eventos.ficha(ficha, Parte.FICHA, "mudou a ficha");
            try {
                assertThat(doMestre.proximo()).isNull();
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        });

        assertThat(doMestre.proximo()).contains("\"tipo\":\"ficha\"");
    }

    private Canal canal(Usuario usuario) throws Exception {
        Canal canal = abrirCanal(usuario);
        canais.add(canal);
        return canal;
    }

    private void como(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a", List.of()));
    }

    private void gravar(Runnable acao) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> acao.run());
    }

    /** O envio é local: meio segundo sobra para algo indevido aparecer. */
    private void semMaisNada(Canal... quem) throws InterruptedException {
        for (Canal canal : quem) {
            assertThat(canal.proximoSeChegar()).isNull();
        }
    }
}
