package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaAparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testes de integração para RacaConfiguracaoService.
 *
 * @author Ficha Controlador Team
 * @since 1.0
 */
@DisplayName("RacaConfiguracaoService - Testes de Integração")
class RacaConfiguracaoServiceIntegrationTest extends
    BaseConfiguracaoServiceIntegrationTest<Raca, RacaConfiguracaoService, ConfiguracaoRacaRepository> {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RacaConfiguracaoService racaService;

    @Autowired
    private ConfiguracaoRacaRepository racaRepository;

    @Override
    protected RacaConfiguracaoService getService() {
        return racaService;
    }

    @Override
    protected ConfiguracaoRacaRepository getRepository() {
        return racaRepository;
    }

    @Override
    protected Raca criarConfiguracaoValida(Jogo jogo) {
        return Raca.builder()
            .jogo(jogo)
            .nome("Humano " + getUniqueSuffix())
            .descricao("Raça humana versátil")
            .ordemExibicao(1)
            .build();
    }

    @Override
    protected Raca criarConfiguracaoComNomeDuplicado(Jogo jogo, Raca configuracaoExistente) {
        return Raca.builder()
            .jogo(jogo)
            .nome(configuracaoExistente.getNome())
            .descricao("Descrição diferente")
            .ordemExibicao(2)
            .build();
    }

    @Override
    protected void atualizarCamposParaTeste(Raca configuracao) {
        configuracao.setNome("Humano Atualizado");
        configuracao.setDescricao("Nova descrição");
        configuracao.setOrdemExibicao(10);
    }

    @Override
    protected void verificarCamposAtualizados(Raca configuracao) {
        assertThat(configuracao.getNome()).isEqualTo("Humano Atualizado");
        assertThat(configuracao.getDescricao()).isEqualTo("Nova descrição");
        assertThat(configuracao.getOrdemExibicao()).isEqualTo(10);
    }

    @Test
    @DisplayName("aparência: grava aparando as cores, substitui o estado todo e nulo limpa")
    void aparenciaGravaELimpa() {
        Long id = racaService.criar(criarConfiguracaoValida(jogo)).getId();

        racaService.atualizarAparencia(id, new RacaAparenciaRequest(100, 140, 18, 150,
                new BigDecimal("25.50"), new BigDecimal("50"),
                List.of(" Âmbar ", "ambar", "", "verdes"), List.of("preto"), null));
        entityManager.flush();
        entityManager.clear();

        Raca gravada = racaService.buscarPorId(id);
        assertThat(gravada.getAlturaMin()).isEqualTo(100);
        assertThat(gravada.getAlturaMax()).isEqualTo(140);
        assertThat(gravada.getIdadeMin()).isEqualTo(18);
        assertThat(gravada.getIdadeMax()).isEqualTo(150);
        assertThat(gravada.getPesoMin()).isEqualByComparingTo("25.50");
        assertThat(gravada.getPesoMax()).isEqualByComparingTo("50");
        assertThat(gravada.getCoresOlhos()).containsExactly("Âmbar", "verdes");
        assertThat(gravada.getCoresCabelo()).containsExactly("preto");
        assertThat(gravada.getCoresPele()).isEmpty();

        racaService.atualizarAparencia(id,
                new RacaAparenciaRequest(null, 140, null, null, null, null, null, null, null));
        entityManager.flush();
        entityManager.clear();

        Raca limpa = racaService.buscarPorId(id);
        assertThat(limpa.getAlturaMin()).isNull();
        assertThat(limpa.getAlturaMax()).isEqualTo(140);
        assertThat(limpa.getPesoMin()).isNull();
        assertThat(limpa.getCoresOlhos()).isEmpty();
    }

    @Test
    @DisplayName("aparência: mínimo acima do máximo, fora dos limites ou cor demais é recusado por campo")
    void aparenciaInvalida() {
        Long id = racaService.criar(criarConfiguracaoValida(jogo)).getId();

        CampoForaDaRegraException erro = assertThrows(CampoForaDaRegraException.class,
                () -> racaService.atualizarAparencia(id, new RacaAparenciaRequest(150, 140, -1, 100001,
                        new BigDecimal("0"), new BigDecimal("1000"),
                        List.of("x".repeat(101)),
                        IntStream.range(0, 31).mapToObj(n -> "cor " + n).toList(), null)));

        assertThat(erro.getErrors()).containsOnlyKeys(
                "alturaMin", "idadeMin", "idadeMax", "pesoMin", "pesoMax", "coresOlhos", "coresCabelo");
    }
}
