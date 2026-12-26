package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest;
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
import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.EXCLUIR;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.NPC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;

class PropostaNpcCompanheiroIntegrationTest extends PropostaTestBase {

    @MockitoSpyBean ConfigExportImportService exportador;

    @Test
    @DisplayName("Excluir NPC que tem companheiro é recusado, dizendo qual iria junto")
    void excluirDonoRecusado() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        darCompanheiro("Caçador", "Águia");

        assertThatThrownBy(() -> propor(op(EXCLUIR, NPC, "Caçador")))
                .hasMessageContaining("companheiro").hasMessageContaining("Águia");

        assertThat(vivas("Caçador", "Águia")).isEqualTo(2);
    }

    @Test
    @DisplayName("Companheiro que surge depois da prévia também segura a exclusão")
    void companheiroDepoisDaPrevia() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        PropostaIa exclusao = propor(op(EXCLUIR, NPC, "Caçador"));
        darCompanheiro("Caçador", "Águia");

        assertThatThrownBy(() -> aplicar(exclusao)).isInstanceOf(RuntimeException.class);

        assertThat(vivas("Caçador", "Águia")).isEqualTo(2);
    }

    @Test
    @DisplayName("Proposta não altera nem exclui companheiro, de NPC ou de personagem")
    void companheiroNaoSeAlteraNemExclui() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        darCompanheiro("Caçador", "Águia");
        Long heroi = ficha("Herói");
        jdbc.update("update fichas set status='ATIVA' where id=?", heroi);
        fichaService.criarCompanheiro(heroi, pedido("Lobo"));

        for (String nome : new String[]{"Águia", "Lobo"}) {
            assertThatThrownBy(() -> propor(op(ALTERAR, NPC, nome, "descricao", "x")))
                    .hasMessageContaining("é companheiro");
            assertThatThrownBy(() -> propor(op(EXCLUIR, NPC, nome))).hasMessageContaining("é companheiro");
        }
        assertThat(vivas("Águia", "Lobo")).isEqualTo(2);
    }

    @Test
    @DisplayName("Alterar o dono continua valendo, não toca no companheiro e soma a versão, ao aplicar e desfazer")
    void alterarDonoSegueValendo() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        darCompanheiro("Caçador", "Águia");
        Map<String, Object> antes = linha("Águia");

        long v0 = versao();
        aplicar(propor(op(ALTERAR, NPC, "Caçador", "descricao", "Velho")));
        long v1 = versao();
        aplicar(service.proporDesfazer(jogoId));

        assertThat(v1).isGreaterThan(v0);
        assertThat(versao()).isGreaterThan(v1);
        assertThat(linha("Águia")).isEqualTo(antes);
    }

    @Test
    @DisplayName("Desfazer a criação é recusado se o NPC ganhou companheiro")
    void ganhouCompanheiro() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        darCompanheiro("Caçador", "Águia");

        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).hasMessageContaining("Caçador");

        assertThat(vivas("Caçador", "Águia")).isEqualTo(2);
    }

    @Test
    @DisplayName("Companheiro que surge entre a proposta de desfazer e o aplicar segura o desfazer")
    void ganhouCompanheiroDepoisDeProporDesfazer() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        PropostaIa desfaz = service.proporDesfazer(jogoId);
        darCompanheiro("Caçador", "Águia");

        assertThatThrownBy(() -> aplicar(desfaz))
                .hasMessageContaining("NPC mudaram depois da proposta").hasMessageContaining("Caçador");

        assertThat(vivas("Caçador", "Águia")).isEqualTo(2);
    }

    @Test
    @DisplayName("Desfazer a criação é recusado se o NPC virou companheiro")
    void virouCompanheiro() {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        aplicar(propor(op(CRIAR, NPC, "Cão")));
        PropostaIa desfaz = service.proporDesfazer(jogoId);
        // Sem carimbar a data: o que conta é ele ter dono agora
        jdbc.update("update fichas set dono_ficha_id=? where id=?", id("Caçador"), id("Cão"));

        assertThatThrownBy(() -> aplicar(desfaz))
                .hasMessageContaining("NPC mudaram depois da proposta").hasMessageContaining("Cão");
        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).hasMessageContaining("Cão");

        assertThat(vivas("Caçador", "Cão")).isEqualTo(2);
    }

    @Test
    @DisplayName("Companheiro pedido enquanto o desfazer é aplicado não fica órfão nem some calado")
    void companheiroEnquantoDesfaz() throws Exception {
        aplicar(propor(op(CRIAR, NPC, "Caçador")));
        Long dono = id("Caçador");
        jdbc.update("update fichas set status='ATIVA' where id=?", dono);
        PropostaIa desfaz = service.proporDesfazer(jogoId);
        Usuario quem = mestre;
        AtomicReference<CompletableFuture<Boolean>> pedido = new AtomicReference<>();
        doAnswer(chamada -> {
            if (pedido.get() == null) {
                pedido.set(CompletableFuture.supplyAsync(() -> criarComo(quem, dono)));
                try {
                    pedido.get().get(3, TimeUnit.SECONDS);
                } catch (TimeoutException esperouATrava) {
                    // segue
                }
            }
            return chamada.callRealMethod();
        }).when(exportador).exportarSemConferirAcesso(jogoId);

        aplicar(desfaz);

        assertThat(pedido.get().get(30, TimeUnit.SECONDS)).isFalse();
        assertThat(vivas("Caçador", "Águia")).isZero();
    }

    private boolean criarComo(Usuario quem, Long dono) {
        entrar(quem);
        try {
            fichaService.criarCompanheiro(dono, pedido("Águia"));
            return true;
        } catch (RuntimeException recusado) {
            return false;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private static CriarCompanheiroRequest pedido(String nome) {
        return new CriarCompanheiroRequest(nome, "Animal", null, null);
    }

    private void darCompanheiro(String dono, String nome) {
        jdbc.update("update fichas set status='ATIVA' where id=?", id(dono));
        fichaService.criarCompanheiro(id(dono), pedido(nome));
    }

    private void aplicar(PropostaIa proposta) {
        service.aplicar(proposta.getId(), true);
    }

    private Long id(String nome) {
        return (Long) linha(nome).get("id");
    }

    private Map<String, Object> linha(String nome) {
        return jdbc.queryForMap("select * from fichas where jogo_id=? and nome=? and deleted_at is null", jogoId, nome);
    }

    private int vivas(String um, String outro) {
        return jdbc.queryForObject("select count(*) from fichas where jogo_id=? and nome in (?,?) and deleted_at is null",
                Integer.class, jogoId, um, outro);
    }
}
