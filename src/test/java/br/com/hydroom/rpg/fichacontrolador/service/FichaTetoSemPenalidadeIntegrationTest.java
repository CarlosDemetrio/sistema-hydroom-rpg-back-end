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
@DisplayName("Penalidade temporária em volta do ajuste: desfazer, duplicar, rascunho e restaurar")
class FichaTetoSemPenalidadeIntegrationTest {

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

    @Test
    void danoDesfeitoComPenalidadeDevolveVida() { desfazer(TipoAcaoSessao.VIDA, AlvoEfeito.VIDA); }

    @Test
    void gastoDesfeitoComPenalidadeDevolveEssencia() { desfazer(TipoAcaoSessao.ESSENCIA, AlvoEfeito.ESSENCIA); }

    private void desfazer(TipoAcaoSessao tipo, AlvoEfeito alvo) {
        int antes = tipo == TipoAcaoSessao.VIDA ? vida(ficha) : essencia(ficha);
        Long a = ajustar(alvo, null, -5);
        String id = UUID.randomUUID().toString();
        vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(id, tipo, -1, null, null)));
        sinc();
        vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(UUID.randomUUID().toString(),
                TipoAcaoSessao.DESFAZER, null, null, id)));
        sinc();
        ajustes.retirar(ficha, a);
        sinc();
        assertThat(tipo == TipoAcaoSessao.VIDA ? vida(ficha) : essencia(ficha)).isEqualTo(antes);
    }

    @Test
    void desfazerForaDeOrdemDevolveTudo() {
        int antes = vida(ficha);
        Long a = ajustar(AlvoEfeito.VIDA, null, -5);
        String primeira = acao(TipoAcaoSessao.VIDA, -1, null);
        String segunda = acao(TipoAcaoSessao.VIDA, -1, null);
        acao(TipoAcaoSessao.DESFAZER, null, primeira);
        acao(TipoAcaoSessao.DESFAZER, null, segunda);
        ajustes.retirar(ficha, a);
        sinc();
        assertThat(vida(ficha)).isEqualTo(antes);
    }

    @Test
    void desfazerODesfazerRepeteODanoEDeVolta() {
        int antes = vida(ficha);
        ajustar(AlvoEfeito.VIDA, null, -5);
        String dano = acao(TipoAcaoSessao.VIDA, -1, null);
        int ferida = vida(ficha);
        String volta = acao(TipoAcaoSessao.DESFAZER, null, dano);
        assertThat(vida(ficha)).isEqualTo(antes);
        acao(TipoAcaoSessao.DESFAZER, null, volta);
        assertThat(vida(ficha)).isEqualTo(ferida);
    }

    String acao(TipoAcaoSessao tipo, Integer valor, String alvo) {
        String id = UUID.randomUUID().toString();
        vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(id, tipo, valor, null, alvo)));
        sinc();
        return id;
    }

    @Test
    void copiaDeFeridoNasceCheiaEContinuaCheia() {
        int total = vida(ficha), essenciaTotal = essencia(ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", total - 2, ficha);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = ? WHERE ficha_id = ?", essenciaTotal - 2, ficha);
        ajustar(AlvoEfeito.VIDA, null, -5);
        ajustar(AlvoEfeito.ESSENCIA, null, -3);
        Long copia = fichas.duplicar(ficha, "Copia", false).getId();
        sinc();
        assertThat(vida(copia)).isEqualTo(total);
        assertThat(essencia(copia)).isEqualTo(essenciaTotal);
        recalc(copia);
        assertThat(vida(copia)).isEqualTo(total);
        for (var a : ajustes.listar(copia)) {
            ajustes.retirar(copia, a.id());
            sinc();
        }
        assertThat(vida(copia)).isEqualTo(total);
        assertThat(essencia(copia)).isEqualTo(essenciaTotal);
    }

    @Test
    void rascunhoFeridoVoltaAoMesmo() {
        int total = vida(ficha);
        jdbc.update("UPDATE fichas SET status = 'RASCUNHO' WHERE id = ?", ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", total - 8, ficha);
        sinc();
        Long a = ajustar(AlvoEfeito.VIDA, null, -10);
        ajustes.retirar(ficha, a);
        sinc();
        assertThat(vida(ficha)).isEqualTo(total - 8);
    }

    @Test
    void fichaSemTetoGravadoContaODanoPeloTotal() {
        int total = vida(ficha);
        jdbc.update("UPDATE fichas SET status = 'RASCUNHO' WHERE id = ?", ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = ?, teto = NULL WHERE ficha_id = ?", total - 8, ficha);
        sinc();
        recalc(ficha);
        assertThat(vida(ficha)).isEqualTo(total - 8);
    }

    @Test
    void restaurarAbaixoDoPisoNaoCuraAMais() {
        int total = vida(ficha);
        Long a = ajustar(AlvoEfeito.VIDA, null, -100);
        vidas.resetarEstado(ficha);
        sinc();
        ajustar(AlvoEfeito.VIDA, null, 5);
        ajustes.retirar(ficha, a);
        sinc();
        assertThat(vida(ficha)).isEqualTo(total);
    }

    @Test
    void sorteioDeEfeitosNaoMexeNoGravado() {
        // O sorteio dá XP ao acaso: com a recuperação ao subir de nível o gravado mudaria, e de propósito
        assertThat(jdbc.update("UPDATE regras_jogo SET subir_nivel_recupera = FALSE "
                + "WHERE jogo_id = (SELECT jogo_id FROM fichas WHERE id = ?)", ficha)).isEqualTo(1);
        for (int semente = 0; semente < 12; semente++) {
            Random r = new Random(semente);
            int v = vida(ficha), e = essencia(ficha);
            jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total - 3 WHERE ficha_id = ?", ficha);
            jdbc.update("UPDATE ficha_essencia SET essencia_atual = total - 2 WHERE ficha_id = ?", ficha);
            sinc();
            List<Long> vivos = new ArrayList<>();
            for (int i = 0; i < 14; i++) {
                int op = r.nextInt(5);
                if (op == 0 && !vivos.isEmpty()) {
                    ajustes.retirar(ficha, vivos.remove(r.nextInt(vivos.size())));
                } else if (op == 1) {
                    fichas.atualizar(ficha, new UpdateFichaRequest(null, null, null, null, null, null,
                            (long) r.nextInt(60000), null, null));
                } else {
                    int valor = r.nextInt(41) - 25;
                    int q = r.nextInt(4);
                    vivos.add(ajustar(q == 0 ? AlvoEfeito.VIDA : q == 1 ? AlvoEfeito.ESSENCIA : AlvoEfeito.ATRIBUTO,
                            q == 2 ? vig : q == 3 ? sab : null, valor == 0 ? 1 : valor));
                }
                sinc();
                String antes = foto();
                recalc(ficha);
                recalc(ficha);
                assertThat(foto()).as("semente %s passo %s", semente, i).isEqualTo(antes);
            }
            for (Long id : vivos) { ajustes.retirar(ficha, id); sinc(); }
            jdbc.update("UPDATE fichas SET nivel = 1, xp = 0 WHERE id = ?", ficha);
            recalc(ficha);
            assertThat(vida(ficha)).as("vida semente %s", semente).isEqualTo(v - 3);
            assertThat(essencia(ficha)).as("essência semente %s", semente).isEqualTo(e - 2);
            jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", ficha);
            jdbc.update("UPDATE ficha_essencia SET essencia_atual = total WHERE ficha_id = ?", ficha);
            sinc();
        }
    }

    @Test
    @DisplayName("Gravar o número mostrado durante a penalidade não perde o que está acima dele")
    void gravarOMostradoGuardaOResto() {
        int v = vida(ficha), e = essencia(ficha);
        Long pv = ajustar(AlvoEfeito.VIDA, null, -6), pe = ajustar(AlvoEfeito.ESSENCIA, null, -4);

        gravar(v - 6, e - 4);
        assertThat(vida(ficha)).isEqualTo(v);
        assertThat(essencia(ficha)).isEqualTo(e);

        ajustes.retirar(ficha, pv);
        ajustes.retirar(ficha, pe);
        sinc();
        assertThat(mostrada()).isEqualTo(v);
        assertThat(vidas.getEstadoCombate(ficha).essenciaAtual()).isEqualTo(e);
    }

    @Test
    @DisplayName("Gravar acima do total reduzido vale até o teto; abaixo dele é o valor final")
    void gravarContraOTeto() {
        int v = vida(ficha), e = essencia(ficha);
        ajustar(AlvoEfeito.VIDA, null, -6);
        ajustar(AlvoEfeito.ESSENCIA, null, -4);

        gravar(v - 8, e - 5);
        assertThat(vida(ficha)).isEqualTo(v - 8);
        assertThat(essencia(ficha)).isEqualTo(e - 5);

        gravar(v - 2, e - 1);
        assertThat(vida(ficha)).isEqualTo(v - 2);
        assertThat(essencia(ficha)).isEqualTo(e - 1);

        gravar(v + 50, e + 50);
        assertThat(vida(ficha)).isEqualTo(v);
        assertThat(essencia(ficha)).isEqualTo(e);
    }

    @Test
    @DisplayName("Curar durante a penalidade parte do valor guardado, sem passar do teto, e se desfaz")
    void curarParteDoGuardado() {
        int v = vida(ficha), e = essencia(ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", v - 4, ficha);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = ? WHERE ficha_id = ?", e - 3, ficha);
        sinc();
        ajustar(AlvoEfeito.VIDA, null, -6);
        ajustar(AlvoEfeito.ESSENCIA, null, -4);

        String cura = acao(TipoAcaoSessao.VIDA, 3, null);
        acao(TipoAcaoSessao.ESSENCIA, 2, null);
        assertThat(vida(ficha)).isEqualTo(v - 1);
        assertThat(essencia(ficha)).isEqualTo(e - 1);
        assertThat(mostrada()).isEqualTo(v - 6);

        String sobra = acao(TipoAcaoSessao.VIDA, 50, null);
        assertThat(vida(ficha)).isEqualTo(v);
        acao(TipoAcaoSessao.DESFAZER, null, sobra);
        assertThat(vida(ficha)).isEqualTo(v - 1);
        acao(TipoAcaoSessao.DESFAZER, null, cura);
        assertThat(vida(ficha)).isEqualTo(v - 4);
    }

    @Test
    @DisplayName("Ferir durante a penalidade continua tirando do número mostrado")
    void ferirTiraDoMostrado() {
        int v = vida(ficha);
        ajustar(AlvoEfeito.VIDA, null, -6);

        acao(TipoAcaoSessao.VIDA, -2, null);

        assertThat(mostrada()).isEqualTo(v - 8);
    }

    @Test
    @DisplayName("Cura que não aparece diz quanto guardou, e desfazer devolve exatamente isso")
    void curaQueNaoApareceSeDesfaz() {
        int v = vida(ficha), e = essencia(ficha);
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", v - 4, ficha);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = ? WHERE ficha_id = ?", e - 3, ficha);
        sinc();
        ajustar(AlvoEfeito.VIDA, null, -6);
        ajustar(AlvoEfeito.ESSENCIA, null, -4);

        String idVida = UUID.randomUUID().toString(), idEssencia = UUID.randomUUID().toString();
        var cura = vidas.aplicarAcoes(ficha, List.of(
                new AcaoSessaoRequest(idVida, TipoAcaoSessao.VIDA, 2, null, null),
                new AcaoSessaoRequest(idEssencia, TipoAcaoSessao.ESSENCIA, 1, null, null))).resultados();
        sinc();
        assertThat(cura.get(0).vida()).isZero();
        assertThat(cura.get(0).vidaGuardada()).isEqualTo(2);
        assertThat(cura.get(1).essencia()).isZero();
        assertThat(cura.get(1).essenciaGuardada()).isEqualTo(1);

        var volta = vidas.aplicarAcoes(ficha, List.of(
                new AcaoSessaoRequest(UUID.randomUUID().toString(), TipoAcaoSessao.DESFAZER, null, null, idVida),
                new AcaoSessaoRequest(UUID.randomUUID().toString(), TipoAcaoSessao.DESFAZER, null, null, idEssencia)))
                .resultados();
        sinc();
        assertThat(volta.get(0).vidaGuardada()).isEqualTo(-2);
        assertThat(volta.get(1).essenciaGuardada()).isEqualTo(-1);
        assertThat(vida(ficha)).isEqualTo(v - 4);
        assertThat(essencia(ficha)).isEqualTo(e - 3);
    }

    @Test
    @DisplayName("Sem penalidade o campo do guardado não vem")
    void semPenalidadeNaoHaGuardado() {
        var dano = vidas.aplicarAcoes(ficha, List.of(new AcaoSessaoRequest(UUID.randomUUID().toString(),
                TipoAcaoSessao.VIDA, -2, null, null))).resultados().get(0);

        assertThat(dano.vidaGuardada()).isNull();
        assertThat(dano.essenciaGuardada()).isNull();
    }

    private int mostrada() { return vidas.getEstadoCombate(ficha).vidaAtual(); }

    private void gravar(Integer vida, Integer essencia) {
        vidas.atualizarVida(ficha, new AtualizarVidaRequest(vida, essencia, null));
        sinc();
    }

    String foto() {
        return jdbc.queryForList("SELECT atributo_config_id, total, ajuste FROM ficha_atributos WHERE ficha_id = ? ORDER BY id", ficha).toString()
                + jdbc.queryForList("SELECT vida_total, vida_atual, ajuste FROM ficha_vida WHERE ficha_id = ?", ficha)
                + jdbc.queryForList("SELECT total, essencia_atual, ajuste FROM ficha_essencia WHERE ficha_id = ?", ficha)
                + jdbc.queryForList("SELECT total FROM ficha_bonus WHERE ficha_id = ? ORDER BY id", ficha);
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
