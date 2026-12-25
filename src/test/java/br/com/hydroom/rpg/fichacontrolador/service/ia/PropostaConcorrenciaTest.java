package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ExcessoDePreviasException;
import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.*;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.reset;

@DisplayName("Propostas da IA com pedidos ao mesmo tempo")
class PropostaConcorrenciaTest extends PropostaTestBase {

    @Autowired private PlatformTransactionManager transacoes;
    @Autowired private JogoRepository jogos;
    @MockitoSpyBean private br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService recalculo;

    @Test
    @DisplayName("Oito aplicar da mesma proposta: um só vale, e a versão soma uma vez")
    void aplicarAoMesmoTempo() throws Exception {
        ficha("Um");
        Long id = propor(op(CRIAR, BONUS, "Vigília", "sigla", "VGL", "formulaBase", "3")).getId();
        long versao = versao();

        List<Throwable> recusas = aoMesmoTempo(8, () -> service.aplicar(id, false));

        assertThat(recusas).hasSize(7).allSatisfy(r -> assertThat(r).isInstanceOf(ConflictException.class)
                .hasMessage("Esta proposta já foi aplicada."));
        assertThat(versao()).isEqualTo(versao + 1);
        assertThat(exportar().bonus()).filteredOn(b -> b.nome().equals("Vigília")).hasSize(1);
    }

    @Test
    @DisplayName("Aplicar e recusar juntos: só uma decisão fica")
    void aplicarERecusar() throws Exception {
        Long id = propor(op(CRIAR, GENERO, "Agênero")).getId();
        long versao = versao();
        var vez = new java.util.concurrent.atomic.AtomicInteger();

        List<Throwable> recusas = aoMesmoTempo(2, () -> {
            if (vez.getAndIncrement() == 0) {
                service.aplicar(id, false);
            } else {
                service.recusar(id);
            }
        });

        assertThat(recusas).hasSize(1);
        boolean aplicada = service.buscar(id).getStatus() == StatusPropostaIa.APLICADA;
        assertThat(versao()).isEqualTo(aplicada ? versao + 1 : versao);
        assertThat(exportar().generos().stream().anyMatch(g -> g.nome().equals("Agênero"))).isEqualTo(aplicada);
    }

    @Test
    @DisplayName("Aplicar espera a trava do jogo")
    void esperaATravaDoJogo() throws Exception {
        Long id = propor(op(CRIAR, GENERO, "Agênero")).getId();
        try (ExecutorService fila = Executors.newSingleThreadExecutor()) {
            Future<?> aplicando = new TransactionTemplate(transacoes).execute(situacao -> {
                jogos.findByIdParaAlterar(jogoId).orElseThrow();
                Future<?> disparado = fila.submit(() -> {
                    entrar(mestre);
                    service.aplicar(id, false);
                });
                assertThatThrownBy(() -> disparado.get(1, TimeUnit.SECONDS)).isInstanceOf(TimeoutException.class);
                return disparado;
            });
            aplicando.get(30, TimeUnit.SECONDS);
        }
        assertThat(service.buscar(id).getStatus()).isEqualTo(StatusPropostaIa.APLICADA);
    }

    @Test
    @DisplayName("Uma prévia por jogo e duas no servidor; a seguinte é recusada na hora e a vaga volta")
    void limiteDePrevias() throws Exception {
        Long primeiro = jogoId;
        Long segundo = novoJogo();
        Long terceiro = novoJogo();
        CountDownLatch dentro = new CountDownLatch(2);
        CountDownLatch liberar = new CountDownLatch(1);
        doAnswer(chamada -> {
            dentro.countDown();
            liberar.await(30, TimeUnit.SECONDS);
            return chamada.callRealMethod();
        }).when(recalculo).umaVezSo(any());

        try (ExecutorService fila = Executors.newFixedThreadPool(2)) {
            List<Future<?>> previas = new ArrayList<>();
            try {
                for (Long jogo : List.of(primeiro, segundo)) {
                    previas.add(fila.submit(() -> {
                        entrar(mestre);
                        proporNo(jogo);
                    }));
                }
                assertThat(dentro.await(30, TimeUnit.SECONDS)).isTrue();
                assertThatThrownBy(() -> proporNo(primeiro)).isInstanceOf(ExcessoDePreviasException.class)
                        .hasMessageContaining("deste jogo");
                assertThatThrownBy(() -> proporNo(terceiro)).isInstanceOf(ExcessoDePreviasException.class)
                        .hasMessageContaining("alguns segundos");
            } finally {
                liberar.countDown();
            }
            for (Future<?> previa : previas) {
                previa.get(30, TimeUnit.SECONDS);
            }
        }
        reset(recalculo);
        proporNo(terceiro);
        proporNo(primeiro);
    }

    /** Medida, não regra: o limite do pacote é 5 s. */
    @Test
    @EnabledIfEnvironmentVariable(named = "PROPOSTA_DB_URL", matches = ".*postgresql.*")
    @DisplayName("Prévia de 50 operações num jogo com 20 fichas")
    void medida() {
        for (int i = 0; i < 20; i++) {
            ficha("Ficha " + i);
        }
        List<OperacaoIa> operacoes = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            operacoes.add(op(CRIAR, BONUS, "Bônus " + i, "sigla", "Q" + i + "Z", "formulaBase", "nivel + " + i));
        }
        exportar().bonus().stream().limit(5).forEach(b -> operacoes.add(op(ALTERAR, BONUS, b.nome(), "descricao", "nova")));
        var vantagens = exportar().vantagens();
        for (int i = 0; i < 15; i++) {
            operacoes.add(op(ALTERAR, VANTAGEM, vantagens.get(i).nome(), "efeitos", List.of(
                    Map.of("tipoEfeito", "BONUS_DERIVADO", "bonusNome", "Q" + i % 10 + "Z", "valorFixo", 1))));
        }
        for (int i = 0; operacoes.size() < 50; i++) {
            operacoes.add(op(CRIAR, VANTAGEM, "Vantagem " + i, "nivelMaximo", 3, "formulaCusto", "nivel * 2", "efeitos",
                    List.of(Map.of("tipoEfeito", "BONUS_VIDA", "valorFixo", 2),
                            Map.of("tipoEfeito", "BONUS_DERIVADO", "bonusNome", "Q1Z", "valorPorNivel", 1)),
                    "preRequisitos", List.of(Map.of("tipo", "NIVEL", "valorMinimo", 2))));
        }

        for (int volta = 1; volta <= 3; volta++) {
            long inicio = System.nanoTime();
            var proposta = service.propor(jogoId, "Claude", null, operacoes);
            System.out.printf("MEDIDA previa %d: %d operacoes, %d fichas, %d ms%n", volta, operacoes.size(),
                    proposta.getFichasAfetadas(), (System.nanoTime() - inicio) / 1_000_000);
            if (volta == 3) {
                inicio = System.nanoTime();
                service.aplicar(proposta.getId(), true);
                System.out.printf("MEDIDA aplicar: %d ms%n", (System.nanoTime() - inicio) / 1_000_000);
            }
        }
    }

    private void proporNo(Long jogo) {
        service.propor(jogo, "Claude", null, List.of(op(CRIAR, GENERO, "Agênero")));
    }

    private List<Throwable> aoMesmoTempo(int quantos, Runnable pedido) throws Exception {
        CountDownLatch largada = new CountDownLatch(1);
        List<Throwable> recusas = new ArrayList<>();
        try (ExecutorService fila = Executors.newFixedThreadPool(quantos)) {
            List<Future<?>> pedidos = new ArrayList<>();
            for (int i = 0; i < quantos; i++) {
                pedidos.add(fila.submit(() -> {
                    entrar(mestre);
                    largada.await();
                    pedido.run();
                    return null;
                }));
            }
            largada.countDown();
            for (Future<?> feito : pedidos) {
                try {
                    feito.get(60, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    recusas.add(e.getCause());
                }
            }
        }
        return recusas;
    }
}
