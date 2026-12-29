package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest @Transactional @ActiveProfiles("test")
@DisplayName("BE-96: o resumo só promete o que o servidor grava")
class SubirDeNivelPromessaIntegrationTest {
    @Autowired FichaService fichas; @Autowired FichaVidaService vidas; @Autowired FichaXpService xps; @Autowired JogoService jogos; @Autowired RegrasJogoService regras;
    @Autowired UsuarioRepository usuarios; @Autowired JogoParticipanteRepository participantes; @Autowired ConfiguracaoAtributoRepository atributos;
    @Autowired FichaResumoService resumos; @Autowired FichaVisibilidadeRepository visibilidades; @Autowired FichaRepository fichaRepository;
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
        ficha = criar(false);
    }
    void xp(long v) { entrar(mestre); fichas.concederXp(ficha, new ConcederXpRequest(v, null)); sinc(); }
    void base(Long a, int b) { fichas.atualizarAtributos(ficha, List.of(new AtualizarAtributoRequest(a, b, null, null))); sinc(); }
    void acao(TipoAcaoSessao t, Integer v) { vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(UUID.randomUUID().toString(), t, v, null, null, null, null))); sinc(); }
    List<Integer> par(String sql) { return jdbc.queryForObject(sql, (r, i) -> List.of(r.getInt(1), r.getInt(2)), ficha); }
    List<Integer> vida() { return par("select vida_atual, vida_total from ficha_vida where ficha_id=?"); }
    List<Integer> ess() { return par("select essencia_atual, total from ficha_essencia where ficha_id=?"); }

    Boolean promete() { sinc(); return resumos.getResumo(ficha).pontosSomamNoAtual(); }
    void regra(boolean ligada) { entrar(mestre); regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, ligada)); sinc(); }
    /** Distribui um ponto que aumenta a vida e confere o gravado contra a promessa. */
    void conferir(boolean esperado, int novoVigor) {
        assertThat(promete()).isEqualTo(esperado);
        var antes = vida(); base(vigor, novoVigor); var depois = vida();
        int noTotal = depois.get(1) - antes.get(1); int noAtual = depois.get(0) - antes.get(0);
        assertThat(noTotal).isPositive();
        if (esperado) assertThat(noAtual).isEqualTo(noTotal); else assertThat(noAtual).isLessThan(noTotal);
    }

    @Test @DisplayName("Subiu com a regra ligada: promete, e o ponto entra inteiro")
    void ligada() { xp(3000); conferir(true, 11); }
    @Test @DisplayName("Nunca subiu: não promete")
    void semSubida() { conferir(false, 11); }
    @Test @DisplayName("Regra ligada só depois da subida: não promete")
    void ligadaDepois() { regra(false); xp(3000); regra(true); conferir(false, 11); }
    @Test @DisplayName("Desligada e religada depois de mexer nos pontos: não promete")
    void religada() { xp(3000); regra(false); base(vigor, 11); regra(true); conferir(false, 15); }
    @Test @DisplayName("Regra desligada: não promete")
    void desligada() { xp(3000); regra(false); conferir(false, 11); }
    @Test @DisplayName("Com dívida pendente: não promete")
    void devendo() { xp(3000); acao(TipoAcaoSessao.VIDA, -8); base(vigor, 0); conferir(false, 7); }
    @Test @DisplayName("Morto: não promete")
    void morto() { xp(3000); entrar(mestre); fichas.atualizarStatus(ficha, FichaStatus.MORTA); conferir(false, 11); }
    @Test @DisplayName("Rascunho: não promete")
    void rascunho() { xp(3000); jdbc.update("update fichas set status='RASCUNHO' where id=?", ficha); em.clear(); assertThat(promete()).isFalse(); }
    @Test @DisplayName("Dívida de essência não conta com a essência desligada")
    void essenciaDesligada() {
        xp(3000); jdbc.update("update ficha_essencia set devido_nivel=2 where ficha_id=?", ficha); em.clear();
        assertThat(promete()).isFalse();
        entrar(mestre); regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.ESSENCIA, false), null)); sinc();
        assertThat(promete()).isTrue();
    }
    @Test @DisplayName("NPC visto por jogador: recusa; ficha sem vida: nulo")
    void nulos() {
        entrar(mestre); ficha = criar(true); xp(3000); assertThat(promete()).isTrue();
        visibilidades.save(FichaVisibilidade.builder().ficha(fichaRepository.findById(ficha).orElseThrow()).jogadorId(jogador.getId()).build());
        entrar(jogador); assertThatThrownBy(this::promete).isInstanceOf(ForbiddenException.class);
        entrar(mestre); jdbc.update("delete from ficha_vida where ficha_id=?", ficha); em.clear(); assertThat(promete()).isNull();
    }
}
