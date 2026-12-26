package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.ALTERAR;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.CRIAR;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.NPC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;

class PropostaNpcCorridaIntegrationTest extends PropostaTestBase {

    @MockitoSpyBean ConfigExportImportService exportador;

    @Test
    @DisplayName("XP dado enquanto o desfazer é aplicado não some junto com o NPC")
    void xpDadoEnquantoDesfaz() throws Exception {
        aplicar(propor(op(CRIAR, NPC, "Guarda")));
        Long id = npc("Guarda");
        PropostaIa desfaz = service.proporDesfazer(jogoId);
        Usuario quem = mestre;
        AtomicReference<CompletableFuture<Boolean>> xp = new AtomicReference<>();
        // Depois da conferência do NPC e antes da exclusão
        doAnswer(chamada -> {
            if (xp.get() == null) {
                xp.set(CompletableFuture.supplyAsync(() -> darXp(quem, id)));
                try {
                    xp.get().get(3, TimeUnit.SECONDS);
                } catch (TimeoutException esperouATrava) {
                    // segue: o XP só anda quando o desfazer terminar
                }
            }
            return chamada.callRealMethod();
        }).when(exportador).exportarSemConferirAcesso(jogoId);

        aplicar(desfaz);

        boolean xpGravado = xp.get().get(30, TimeUnit.SECONDS);
        Map<String, Object> linha = jdbc.queryForMap("select xp, deleted_at from fichas where id=?", id);
        assertThat(linha.get("deleted_at")).isNotNull();
        assertThat(xpGravado).as("o Mestre não pode receber OK num NPC que saiu").isFalse();
        assertThat(((Number) linha.get("xp")).longValue()).isZero();
    }

    @Test
    @DisplayName("Nome de NPC é gravado e procurado sem os espaços das pontas")
    void nomeSemEspacos() {
        aplicar(propor(op(CRIAR, NPC, "Guarda")));
        aplicar(propor(op(ALTERAR, NPC, "Guarda", "nome", " Vigia ")));
        npc("Vigia");
        aplicar(propor(op(ALTERAR, NPC, " vigia ", "descricao", "x")));
        assertThat(jdbc.queryForObject("select descricao from fichas where id=?", String.class, npc("Vigia")))
                .isEqualTo("x");
    }

    private boolean darXp(Usuario quem, Long fichaId) {
        entrar(quem);
        try {
            fichaService.concederXp(fichaId, new ConcederXpRequest(500L, null));
            return true;
        } catch (RuntimeException recusado) {
            return false;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void aplicar(PropostaIa proposta) {
        service.aplicar(proposta.getId(), true);
    }

    private Long npc(String nome) {
        return jdbc.queryForObject("select id from fichas where jogo_id=? and nome=? and deleted_at is null",
                Long.class, jogoId, nome);
    }
}
