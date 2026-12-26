package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.PosicaoNoCorpo;
import br.com.hydroom.rpg.fichacontrolador.repository.MembroCorpoConfigRepository;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Testes de integração para MembroCorpoConfiguracaoService.
 *
 * @author Ficha Controlador Team
 * @since 1.0
 */
@DisplayName("MembroCorpoConfiguracaoService - Testes de Integração")
class
MembroCorpoConfiguracaoServiceIntegrationTest extends
    BaseConfiguracaoServiceIntegrationTest<MembroCorpoConfig, MembroCorpoConfiguracaoService, MembroCorpoConfigRepository> {

    @Autowired
    private MembroCorpoConfiguracaoService membroCorpoService;

    @Autowired
    private MembroCorpoConfigRepository membroCorpoRepository;

    @Override
    protected MembroCorpoConfiguracaoService getService() {
        return membroCorpoService;
    }

    @Override
    protected MembroCorpoConfigRepository getRepository() {
        return membroCorpoRepository;
    }

    @Override
    protected MembroCorpoConfig criarConfiguracaoValida(Jogo jogo) {
        return MembroCorpoConfig.builder()
            .jogo(jogo)
            .nome("Cabeça " + getUniqueSuffix())
            .porcentagemVida(new BigDecimal("0.25"))
            .ordemExibicao(1)
            .build();
    }

    @Override
    protected MembroCorpoConfig criarConfiguracaoComNomeDuplicado(Jogo jogo, MembroCorpoConfig configuracaoExistente) {
        return null; // MembroCorpoConfig não valida nome duplicado
    }

    @Override
    protected void atualizarCamposParaTeste(MembroCorpoConfig configuracao) {
        configuracao.setNome("Cabeça Atualizada");
        configuracao.setPorcentagemVida(new BigDecimal("0.30"));
        configuracao.setOrdemExibicao(10);
    }

    @Override
    protected void verificarCamposAtualizados(MembroCorpoConfig configuracao) {
        assertThat(configuracao.getNome()).isEqualTo("Cabeça Atualizada");
        assertThat(configuracao.getPorcentagemVida()).isEqualByComparingTo(new BigDecimal("0.30"));
        assertThat(configuracao.getOrdemExibicao()).isEqualTo(10);
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.CsvSource({
            "Cabeça, CABECA", "Tronco, TRONCO", "Braço Direito, BRACO_DIREITO", "Braço Esquerdo, BRACO_ESQUERDO",
            "Perna Direita, PERNA_DIREITA", "Perna Esquerda, PERNA_ESQUERDA", "Sangue, FORA",
            "Peito, TRONCO", "Pé Direito, PE_DIREITO", "Mão Esquerda, MAO_ESQUERDA", "Braço, FORA",
            "Asa Direita, FORA", "Cauda, FORA"
    })
    @DisplayName("A posição sai do nome por palavras inteiras")
    void posicaoPeloNome(String nome, PosicaoNoCorpo esperada) {
        assertThat(PosicaoNoCorpo.peloNome(nome)).isEqualTo(esperada);
    }

    @org.junit.jupiter.api.Test
    @DisplayName("Posição gravada vale; nula vem do nome, e nada é gravado na leitura")
    void posicaoEfetiva() {
        MembroCorpoConfig membro = criarConfiguracaoValida(jogo);
        membro.setNome("Braço Direito");
        MembroCorpoConfig salvo = membroCorpoService.criar(membro);

        assertThat(salvo.getPosicaoEfetiva()).isEqualTo(PosicaoNoCorpo.BRACO_DIREITO);
        assertThat(salvo.getPosicao()).isNull();

        MembroCorpoConfig mudanca = criarConfiguracaoValida(jogo);
        mudanca.setNome("Braço Direito");
        mudanca.setPosicao(PosicaoNoCorpo.FORA);
        membroCorpoService.atualizar(salvo.getId(), mudanca);

        assertThat(membroCorpoService.buscarPorId(salvo.getId()).getPosicaoEfetiva()).isEqualTo(PosicaoNoCorpo.FORA);
    }
}
