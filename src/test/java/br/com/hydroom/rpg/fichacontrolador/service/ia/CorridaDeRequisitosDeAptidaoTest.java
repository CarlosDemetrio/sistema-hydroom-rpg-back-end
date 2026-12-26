package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.AptidaoRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.TipoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AptidaoConfiguracaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;

import static org.assertj.core.api.Assertions.assertThat;

/** Só com um PostgreSQL à mão: o mesmo {@code PROPOSTA_DB_URL} dos testes das propostas. */
@EnabledIfEnvironmentVariable(named = "PROPOSTA_DB_URL", matches = "jdbc:postgresql:.+")
@DisplayName("Dois Mestres trocando as condições da mesma aptidão")
class CorridaDeRequisitosDeAptidaoTest extends PropostaTestBase {

    @Autowired private AptidaoConfiguracaoService aptidoes;
    @Autowired private TipoAptidaoRepository tipos;

    @Test
    @DisplayName("Sem condição antes, fica a de um só: nunca as duas")
    void ficaUmaSo() throws Exception {
        Long tipo = jdbc.queryForObject("SELECT MIN(id) FROM tipo_aptidao WHERE jogo_id = ?", Long.class, jogoId);
        for (int corrida = 0; corrida < 30; corrida++) {
            var criada = aptidoes.criar(AptidaoConfig.builder().jogo(jogoRepository.findById(jogoId).orElseThrow())
                    .tipoAptidao(tipos.findById(tipo).orElseThrow()).nome("Corrida " + corrida).build(), List.of());
            Long id = criada.getId();
            // Os mesmos dados de antes: só as condições mudam, como na tela
            AptidaoConfig iguais = AptidaoConfig.builder().nome(criada.getNome()).tipoAptidao(criada.getTipoAptidao())
                    .ordemExibicao(criada.getOrdemExibicao()).jogo(criada.getJogo()).build();
            var recusas = new java.util.concurrent.ConcurrentLinkedQueue<Exception>();
            var largada = new CyclicBarrier(2);
            List<Thread> mestres = new ArrayList<>();
            for (int nivel : new int[] {5, 9}) {
                mestres.add(Thread.ofPlatform().start(() -> {
                    entrar(mestre);
                    try {
                        largada.await();
                        aptidoes.atualizar(id, iguais, List.of(new AptidaoRequisitoRequest(
                                0, TipoPreRequisito.NIVEL, null, null, null, null, null, null, nivel)));
                    } catch (Exception recusada) {
                        // Perder por conflito vale; ficarem as duas, não
                        recusas.add(recusada);
                    }
                }));
            }
            for (Thread mestreNaCorrida : mestres) {
                mestreNaCorrida.join();
            }
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM aptidao_requisitos "
                    + "WHERE aptidao_config_id = ? AND deleted_at IS NULL", Integer.class, id))
                    .as("corrida %d, recusas %s", corrida, recusas).isEqualTo(1);
        }
    }
}
