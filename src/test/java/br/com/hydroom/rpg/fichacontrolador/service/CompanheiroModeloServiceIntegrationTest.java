package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.CompanheiroModeloConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.repository.CompanheiroModeloConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BaseConfiguracaoServiceIntegrationTest;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CompanheiroModeloConfiguracaoService;
import org.junit.jupiter.api.DisplayName;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("CompanheiroModeloConfiguracaoService")
class CompanheiroModeloServiceIntegrationTest extends BaseConfiguracaoServiceIntegrationTest<
        CompanheiroModeloConfig, CompanheiroModeloConfiguracaoService, CompanheiroModeloConfigRepository> {

    @Autowired private CompanheiroModeloConfiguracaoService modeloService;
    @Autowired private CompanheiroModeloConfigRepository modeloRepository;

    @Override
    protected CompanheiroModeloConfiguracaoService getService() {
        return modeloService;
    }

    @Override
    protected CompanheiroModeloConfigRepository getRepository() {
        return modeloRepository;
    }

    @Override
    protected CompanheiroModeloConfig criarConfiguracaoValida(Jogo jogo) {
        return CompanheiroModeloConfig.builder().jogo(jogo).nome("Lobo " + getUniqueSuffix()).build();
    }

    @Override
    protected CompanheiroModeloConfig criarConfiguracaoComNomeDuplicado(Jogo jogo, CompanheiroModeloConfig existente) {
        return CompanheiroModeloConfig.builder().jogo(jogo).nome(existente.getNome()).build();
    }

    @Override
    protected void atualizarCamposParaTeste(CompanheiroModeloConfig modelo) {
        modelo.setNome("Águia");
        modelo.setDescricao("Voa");
    }

    @Override
    protected void verificarCamposAtualizados(CompanheiroModeloConfig modelo) {
        assertThat(modelo.getNome()).isEqualTo("Águia");
        assertThat(modelo.getDescricao()).isEqualTo("Voa");
    }
}
