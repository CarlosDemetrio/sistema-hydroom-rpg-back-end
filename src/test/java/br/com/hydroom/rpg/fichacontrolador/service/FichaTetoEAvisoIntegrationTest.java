package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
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
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Penalidade temporária: o teto acompanha a ficha e o aviso diz o que a tela mostra")
class FichaTetoEAvisoIntegrationTest {

    @org.springframework.test.context.bean.override.mockito.MockitoSpyBean
    br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos eventos;
    @Autowired FichaAjusteService ajustes;
    @Autowired FichaService fichas;
    @Autowired FichaVidaService vidas;
    @Autowired JogoService jogos;
    @Autowired UsuarioRepository usuarios;
    @Autowired ConfiguracaoAtributoRepository atributos;
    @Autowired EntityManager em;
    @Autowired JdbcTemplate jdbc;

    Long ficha, vig, sab;

    @BeforeEach
    void montar() {
        String s = UUID.randomUUID().toString();
        Usuario m = usuarios.save(Usuario.builder().nome("Mestre").email(s + "@t.com").provider("google")
                .providerId(s).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(m.getEmail(), "n/a"));
        Jogo j = jogos.criarJogo(CriarJogoRequest.builder().nome("R" + s).build());
        ficha = fichas.criar(new CreateFichaRequest(j.getId(), "Heroi", null, null, null, null, null, null, false)).getId();
        for (AtributoConfig a : atributos.findByJogoIdOrderByOrdemExibicao(j.getId())) {
            if ("VIG".equals(a.getAbreviacao())) vig = a.getId();
            if ("SAB".equals(a.getAbreviacao())) sab = a.getId();
        }
        sinc();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", ficha);
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", ficha);
        recalc(ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", ficha);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = total WHERE ficha_id = ?", ficha);
        sinc();
    }

    String acao(TipoAcaoSessao tipo, Integer valor, String alvo) {
        String id = UUID.randomUUID().toString();
        vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(id, tipo, valor, null, alvo)));
        sinc();
        return id;
    }


    int n(String c) { return jdbc.queryForObject("SELECT " + c + " FROM ficha_vida WHERE ficha_id = ?", Integer.class, ficha); }

    @Test
    void tetoAcompanhaSubirDescerEPerderVida() {
        jdbc.update("UPDATE ficha_vida SET outros = 10 WHERE ficha_id = ?", ficha);
        recalc(ficha);
        int comExtra = n("vida_total");
        assertThat(n("teto")).isEqualTo(comExtra);
        fichas.atualizar(ficha, new UpdateFichaRequest(null, null, null, null, null, null, 60000L, null, null));
        sinc();
        assertThat(n("vida_total")).isGreaterThan(comExtra);
        assertThat(n("teto")).isEqualTo(n("vida_total"));
        Long a = ajustar(AlvoEfeito.VIDA, null, -4);
        assertThat(n("teto")).isEqualTo(n("vida_total") + 4);
        jdbc.update("UPDATE ficha_vida SET outros = 0 WHERE ficha_id = ?", ficha);
        jdbc.update("UPDATE fichas SET nivel = 1, xp = 0 WHERE id = ?", ficha);
        recalc(ficha);
        assertThat(n("vida_total")).isEqualTo(comExtra - 10 - 4);
        assertThat(n("teto")).isEqualTo(comExtra - 10);
        vidas.resetarEstado(ficha);
        sinc();
        assertThat(vida(ficha)).isEqualTo(comExtra - 10);
        ajustes.retirar(ficha, a);
        sinc();
        assertThat(n("teto")).isEqualTo(n("vida_total"));
    }

    @Test
    void tetoNuloDepoisDeSubirDeNivelNaoInfla() {
        jdbc.update("UPDATE ficha_vida SET teto = NULL WHERE ficha_id = ?", ficha);
        sinc();
        fichas.atualizar(ficha, new UpdateFichaRequest(null, null, null, null, null, null, 60000L, null, null));
        sinc();
        vidas.resetarEstado(ficha);
        sinc();
        assertThat(vida(ficha)).isEqualTo(n("vida_total"));
    }

    @Test
    void desfazerTudoDevolveOGravado() {
        for (int semente = 0; semente < 10; semente++) {
            Random r = new Random(semente);
            boolean soDano = semente % 2 == 0;
            int antes = vida(ficha), ess = essencia(ficha);
            List<String> feitas = new ArrayList<>();
            List<Long> pen = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                int op = r.nextInt(4);
                if (op == 0) pen.add(ajustar(r.nextBoolean() ? AlvoEfeito.VIDA : AlvoEfeito.ESSENCIA, null, -1 - r.nextInt(8)));
                else if (op == 1 && !pen.isEmpty()) { ajustes.retirar(ficha, pen.remove(0)); sinc(); }
                else feitas.add(acao(r.nextBoolean() ? TipoAcaoSessao.VIDA : TipoAcaoSessao.ESSENCIA,
                            soDano || r.nextInt(3) > 0 ? -1 - r.nextInt(5) : 1 + r.nextInt(5), null));
            }
            // Só dano: qualquer ordem. Com cura no meio: da última para a primeira.
            if (soDano) Collections.shuffle(feitas, r); else Collections.reverse(feitas);
            for (String id : feitas) acao(TipoAcaoSessao.DESFAZER, null, id);
            for (Long p : pen) { ajustes.retirar(ficha, p); sinc(); }
            assertThat(vida(ficha)).as("vida %s", semente).isEqualTo(antes);
            assertThat(essencia(ficha)).as("essencia %s", semente).isEqualTo(ess);
        }
    }

    @Test
    void avisoDaEssenciaEDoDesfazerTambemDizemOMostrado() {
        ajustar(AlvoEfeito.ESSENCIA, null, -5);
        ajustar(AlvoEfeito.VIDA, null, -5);
        org.mockito.Mockito.clearInvocations(eventos);
        String gasto = acao(TipoAcaoSessao.ESSENCIA, -1, null);
        String dano = acao(TipoAcaoSessao.VIDA, -1, null);
        acao(TipoAcaoSessao.DESFAZER, null, gasto);
        acao(TipoAcaoSessao.DESFAZER, null, dano);
        org.mockito.ArgumentCaptor<String> texto = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(eventos, org.mockito.Mockito.times(4))
                .ficha(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), texto.capture());
        assertThat(texto.getAllValues()).containsExactly(
                "gastou 1 de essência", "deu 1 de dano", "devolveu 1 de essência", "curou 1 de vida");
    }

    @Test
    void avisoDizODanoMostrado() {
        ajustar(AlvoEfeito.VIDA, null, -5);
        org.mockito.Mockito.clearInvocations(eventos);
        acao(TipoAcaoSessao.VIDA, -1, null);
        org.mockito.ArgumentCaptor<String> texto = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.Mockito.verify(eventos).ficha(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), texto.capture());
        assertThat(texto.getValue()).isEqualTo("deu 1 de dano");
    }

    Long ajustar(AlvoEfeito alvo, Long id, int valor) {
        Long novo = ajustes.criar(ficha, new FichaAjusteRequest(alvo, id, valor, "x", null)).id();
        sinc();
        return novo;
    }

    int vida(Long f) { return jdbc.queryForObject("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", Integer.class, f); }
    int essencia(Long f) { return jdbc.queryForObject("SELECT essencia_atual FROM ficha_essencia WHERE ficha_id = ?", Integer.class, f); }
    void recalc(Long f) { fichas.recalcularFicha(f); sinc(); }
    void sinc() { em.flush(); em.clear(); }
}
