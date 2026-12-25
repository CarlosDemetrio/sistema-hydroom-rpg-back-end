package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Lista de vantagens - idas ao banco")
class VantagemListaConsultasIntegrationTest extends ContratoMvcTestBase {

    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemEfeitoRepository efeitoRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;

    @Test
    @DisplayName("Listar 10 vantagens custa as mesmas idas que listar 3")
    void idasNaoCrescemComALista() throws Exception {
        entityManager.createNativeQuery("update vantagem_config set deleted_at = current_timestamp where jogo_id = ?1")
                .setParameter(1, jogo.getId()).executeUpdate();

        VantagemConfig anterior = criarVantagem(0, null);
        for (int i = 1; i < 3; i++) anterior = criarVantagem(i, anterior);
        long comTres = idasParaListar(3);

        for (int i = 3; i < 10; i++) anterior = criarVantagem(i, anterior);
        long comDez = idasParaListar(10);

        assertThat(comDez).isEqualTo(comTres);
    }

    private VantagemConfig criarVantagem(int ordem, VantagemConfig requisito) {
        VantagemConfig vantagem = vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome("Vantagem " + ordem).formulaCusto("1").nivelMaximo(1).ordemExibicao(ordem).build());
        efeitoRepository.save(VantagemEfeito.builder()
                .vantagemConfig(vantagem).tipoEfeito(TipoEfeito.BONUS_VIDA).build());
        if (requisito != null) {
            preRequisitoRepository.save(VantagemPreRequisito.builder()
                    .vantagem(vantagem).tipo(TipoPreRequisito.VANTAGEM).requisito(requisito).nivelMinimo(1).build());
        }
        return vantagem;
    }

    private long idasParaListar(int esperadas) throws Exception {
        Statistics idas = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        idas.setStatisticsEnabled(true);
        sincronizar();
        idas.clear();
        como(mestre, get("/api/v1/configuracoes/vantagens?jogoId={id}", jogo.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(esperadas)));
        return idas.getPrepareStatementCount();
    }
}
