package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.*;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest @Transactional @ActiveProfiles("test")
@DisplayName("Subir de nível: mexer nos pontos depois nunca cura")
class SubirDeNivelSaldoIntegrationTest {
    @Autowired FichaService fichas; @Autowired FichaVidaService vidas; @Autowired FichaXpService xps; @Autowired JogoService jogos; @Autowired RegrasJogoService regras;
    @Autowired UsuarioRepository usuarios; @Autowired JogoParticipanteRepository participantes; @Autowired ConfiguracaoAtributoRepository atributos;
    @Autowired EntityManager em; @Autowired JdbcTemplate jdbc;
    Usuario mestre, jogador; Jogo jogo; Long vigor, sab, ficha;

    Usuario novo(String nome) { String id = UUID.randomUUID().toString(); return usuarios.save(Usuario.builder().nome(nome).email(id + "@teste.local").provider("google").providerId(id).role("MESTRE").build()); }
    void entrar(Usuario u) { SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u.getEmail(), "n/a")); }
    void sinc() { em.flush(); em.clear(); }
    Long criar(boolean npc) {
        Long id = fichas.criar(new CreateFichaRequest(jogo.getId(), "Alvo", npc ? null : jogador.getId(), null, null, null, null, null, npc)).getId(); em.flush();
        jdbc.update("update ficha_atributos set base=7 where ficha_id=? and atributo_config_id=?", id, vigor);
        jdbc.update("update fichas set status='ATIVA' where id=?", id); em.clear(); fichas.recalcularFicha(id); sinc();
        jdbc.update("update ficha_vida set vida_atual=vida_total where ficha_id=?", id); jdbc.update("update ficha_essencia set essencia_atual=total where ficha_id=?", id); return id;
    }
    @BeforeEach void montar() {
        mestre = novo("Mestre"); jogador = novo("Jogador"); entrar(mestre);
        jogo = jogos.criarJogo(CriarJogoRequest.builder().nome("Saldo " + UUID.randomUUID()).build());
        participantes.save(JogoParticipante.builder().jogo(jogo).usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        var as = atributos.findByJogoIdOrderByOrdemExibicao(jogo.getId());
        vigor = as.stream().filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow().getId();
        sab = as.stream().filter(a -> "SAB".equals(a.getAbreviacao())).findFirst().orElseThrow().getId();
        jdbc.update("update niveis_config set pontos_atributo=20, limitador_atributo=100 where jogo_id=?", jogo.getId());
        // Jogo novo nasce sem redistribuir pontos, e os casos daqui tiram e repõem pelo jogador
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, true, null, null, null, null, null));
        ficha = criar(false);
    }
    void xp(long v) { entrar(mestre); fichas.concederXp(ficha, new ConcederXpRequest(v, null)); sinc(); }
    void base(Long a, int b) { fichas.atualizarAtributos(ficha, List.of(new AtualizarAtributoRequest(a, b, null, null))); sinc(); }
    void acao(TipoAcaoSessao t, Integer v) { vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(UUID.randomUUID().toString(), t, v, null, null, null, null))); sinc(); }
    List<Integer> par(String sql) { return jdbc.queryForObject(sql, (r, i) -> List.of(r.getInt(1), r.getInt(2)), ficha); }
    List<Integer> vida() { return par("select vida_atual, vida_total from ficha_vida where ficha_id=?"); }
    List<Integer> ess() { return par("select essencia_atual, total from ficha_essencia where ficha_id=?"); }

    @Test @DisplayName("Jogador ferido tira pontos antigos e repõe: não pode curar")
    void tirarAntigoERepor() {
        xp(3000); entrar(jogador); acao(TipoAcaoSessao.VIDA, -8); var antes = vida(); base(vigor, 0); var meio = vida(); base(vigor, 7);
        assertThat(vida()).isEqualTo(antes);
    }
    @Test @DisplayName("O mesmo com a regra desligada: controle, não cura")
    void controleDesligada() {
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, false)); sinc();
        xp(3000); entrar(jogador); jdbc.update("update ficha_vida set vida_atual=1 where ficha_id=?", ficha); base(vigor, 0); base(vigor, 7);
        assertThat(vida()).containsExactly(1, 9);
    }
    @Test @DisplayName("Essência gasta: tirar pontos antigos e repor não devolve")
    void essenciaIgual() {
        xp(3000); entrar(jogador); jdbc.update("update ficha_essencia set essencia_atual=0 where ficha_id=?", ficha); var antes = ess(); base(vigor, 0); base(vigor, 7);
        assertThat(ess()).isEqualTo(antes);
    }
    @Test @DisplayName("Restaurar depois de dever: distribuir termina cheio")
    void restaurarZeraDevido() {
        xp(3000); base(vigor, 11); acao(TipoAcaoSessao.VIDA, -12); base(vigor, 7); vidas.resetarEstado(ficha); sinc();
        assertThat(vida()).containsExactly(9, 9); base(vigor, 11);
        assertThat(vida()).containsExactly(13, 13);
    }
    @Test @DisplayName("Regra desligada entre gastar e desfazer; religada e reposto: sem vida nova")
    void regraNoMeio() {
        xp(3000); base(vigor, 11); acao(TipoAcaoSessao.VIDA, -5); var antes = vida();
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, false)); sinc(); base(vigor, 7);
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, true)); sinc(); base(vigor, 11);
        assertThat(vida().get(0)).isLessThanOrEqualTo(antes.get(0));
    }
    @Test @DisplayName("Ao acaso, só com os pontos do nível: volta ao mesmo ponto sem ganhar nem perder")
    void acasoDentro() { acaso(7, false); }
    /** Com dívida anterior e tirando pontos de antes da subida, pode perder 1: aceito. Ganhar, nunca. */
    @Test @DisplayName("Ao acaso, passando abaixo do que havia antes de subir: nunca ganha")
    void acasoAbaixo() { acaso(0, true); }
    void acaso(int min, boolean podePerder) {
        Random r = new Random(75); xp(3000); int atual = 7;
        for (int k = 0; k < 60; k++) {
            int d = r.nextInt(8) - 5; if (d != 0) acao(TipoAcaoSessao.VIDA, d);
            var v = vida(); var e = ess(); int de = atual; StringBuilder t = new StringBuilder("base " + de);
            for (int j = 0; j < 3; j++) { int b = min + r.nextInt(16 - min); base(vigor, b); t.append(">").append(b); var x = vida(); assertThat(x.get(0)).isBetween(0, x.get(1)); }
            base(vigor, de); t.append(">").append(de);
            if (podePerder) {
                assertThat(vida().get(0)).as(t.toString()).isLessThanOrEqualTo(v.get(0));
                assertThat(ess().get(0)).as(t.toString()).isLessThanOrEqualTo(e.get(0));
            } else {
                assertThat(vida()).as(t.toString()).isEqualTo(v);
                assertThat(ess()).as(t.toString()).isEqualTo(e);
            }
            if (r.nextInt(4) == 0) { atual = Math.max(min, 7 + r.nextInt(6)); base(vigor, atual); }
        }
    }
    @Test @DisplayName("Descer e subir de novo com pontos gastos: cheia, e o teto respeitado")
    void desceSobe() {
        xp(3000); base(vigor, 11); acao(TipoAcaoSessao.VIDA, -5);
        xps.corrigir(ficha, new CorrigirXpRequest(-3000L, "a", null, null)); sinc(); assertThat(vida()).containsExactly(8, 12);
        base(vigor, 7); assertThat(vida()).containsExactly(8, 8); base(vigor, 11); assertThat(vida()).containsExactly(8, 12);
        xps.corrigir(ficha, new CorrigirXpRequest(3000L, "b", null, null)); sinc(); assertThat(vida()).containsExactly(13, 13);
        acao(TipoAcaoSessao.VIDA, -5); base(vigor, 7); base(vigor, 11);
        assertThat(vida()).containsExactly(8, 13);
    }
    @Test @DisplayName("NPC: sobe cheio, ponto soma, tirar devolve, eventos e morto não revive")
    void npc() {
        entrar(mestre); ficha = criar(true); jdbc.update("update ficha_vida set vida_atual=2 where ficha_id=?", ficha); em.clear();
        assertThat(fichas.concederXp(ficha, new ConcederXpRequest(3000L, null)).recuperou()).isTrue(); sinc(); assertThat(vida()).containsExactly(9, 9);
        acao(TipoAcaoSessao.VIDA, -5); base(vigor, 11); assertThat(vida()).containsExactly(8, 13); base(vigor, 7); assertThat(vida()).containsExactly(4, 9);
        fichas.atualizarStatus(ficha, FichaStatus.MORTA); jdbc.update("update ficha_vida set vida_atual=0 where ficha_id=?", ficha); sinc();
        jdbc.update("update ficha_essencia set essencia_atual=0 where ficha_id=?", ficha);
        assertThat(fichas.concederXp(ficha, new ConcederXpRequest(20000L, null)).recuperou()).isFalse(); sinc(); base(vigor, 12);
        assertThat(vida().get(0)).isZero(); assertThat(ess().get(0)).isZero();
    }
    @Test @DisplayName("Mestre muda o Vigor de quem subiu faz tempo: soma no atual")
    void janelaAberta() {
        xp(3000); acao(TipoAcaoSessao.VIDA, -8); xp(10); vidas.resetarEstado(ficha); sinc(); acao(TipoAcaoSessao.VIDA, -8); base(vigor, 17);
        assertThat(vida()).containsExactly(11, 19);
    }
    @Test @DisplayName("Cura na sessão com máximo reduzido não vira ganho ao repor os pontos")
    void curaParcialNoMeio() {
        xp(3000); acao(TipoAcaoSessao.VIDA, -8); base(vigor, 0); acao(TipoAcaoSessao.VIDA, 1); base(vigor, 7);
        assertThat(vida()).containsExactly(2, 9);
    }
    @Test @DisplayName("Jogo antigo, colunas nulas: ponto não soma antes de subir; depois de subir, sim")
    void jogoAntigo() {
        jdbc.update("update regras_jogo set subir_nivel_recupera=null where jogo_id=?", jogo.getId());
        jdbc.update("update ficha_vida set vida_atual=3, ganho_nivel=null, devido_nivel=null where ficha_id=?", ficha);
        jdbc.update("update ficha_essencia set ganho_nivel=null, devido_nivel=null where ficha_id=?", ficha); em.clear();
        assertThat(regras.buscar(jogo.getId()).subirNivelRecupera()).isTrue();
        base(vigor, 8); assertThat(vida()).containsExactly(3, 9); base(vigor, 7); assertThat(vida()).containsExactly(3, 8);
        xp(3000); assertThat(vida()).containsExactly(9, 9); base(vigor, 11); assertThat(vida()).containsExactly(13, 13);
    }
}
