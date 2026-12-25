package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EfeitoAlvo;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AtributoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BaseConfiguracaoServiceIntegrationTest;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CondicaoConfig")
class CondicaoConfigServiceIntegrationTest extends BaseConfiguracaoServiceIntegrationTest<
        CondicaoConfig, CondicaoConfiguracaoService, CondicaoConfigRepository> {

    @Autowired private CondicaoConfiguracaoService condicaoService;
    @Autowired private CondicaoConfigRepository condicaoRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private AtributoConfiguracaoService atributoService;

    @Override
    protected CondicaoConfiguracaoService getService() {
        return condicaoService;
    }

    @Override
    protected CondicaoConfigRepository getRepository() {
        return condicaoRepository;
    }

    @Override
    protected CondicaoConfig criarConfiguracaoValida(Jogo jogo) {
        return condicao(jogo, "Condição " + getUniqueSuffix());
    }

    @Override
    protected CondicaoConfig criarConfiguracaoComNomeDuplicado(Jogo jogo, CondicaoConfig existente) {
        return condicao(jogo, existente.getNome());
    }

    @Override
    protected void atualizarCamposParaTeste(CondicaoConfig c) {
        c.setNome("Renomeada");
        c.setCor("#00FF00");
        c.setDuracaoTipo(DuracaoCondicao.ATE_DESCANSAR);
        c.setAcumula(true);
        c.setDanoPorRodada(4);
    }

    @Override
    protected void verificarCamposAtualizados(CondicaoConfig c) {
        assertThat(c.getNome()).isEqualTo("Renomeada");
        assertThat(c.getCor()).isEqualTo("#00FF00");
        assertThat(c.getDuracaoTipo()).isEqualTo(DuracaoCondicao.ATE_DESCANSAR);
        assertThat(c.getDuracaoRodadas()).isNull();
        assertThat(c.getAcumula()).isTrue();
        assertThat(c.getDanoPorRodada()).isEqualTo(4);
    }

    private static CondicaoConfig condicao(Jogo jogo, String nome) {
        return CondicaoConfig.builder().jogo(jogo).nome(nome).cor("#AA0000")
                .duracaoTipo(DuracaoCondicao.RODADAS).duracaoRodadas(3)
                .acumula(false).jogadorPodeAplicar(false).build();
    }

    @Test
    @DisplayName("Rodadas exige de 1 a 99; nos outros tipos o número é apagado")
    void duracao() {
        CondicaoConfig semRodadas = condicao(jogo, "Sem rodadas");
        semRodadas.setDuracaoRodadas(null);
        assertThatThrownBy(() -> service.criar(semRodadas)).isInstanceOf(BusinessException.class);
        CondicaoConfig demais = condicao(jogo, "Demais");
        demais.setDuracaoRodadas(100);
        assertThatThrownBy(() -> service.criar(demais)).isInstanceOf(BusinessException.class);
        CondicaoConfig ateRetirar = condicao(jogo, "Até retirar");
        ateRetirar.setDuracaoTipo(DuracaoCondicao.ATE_RETIRAR);
        assertThat(service.criar(ateRetirar).getDuracaoRodadas()).isNull();
    }

    @Test
    @DisplayName("Efeito segue as regras do ajuste: valor, alvo do jogo e alvo repetido")
    void efeitos() {
        AtributoConfig deFora = atributo(outroJogo, "Vigor", "VIG");
        AtributoConfig vigor = atributo(jogo, "Vigor", "VIG");
        for (List<EfeitoAlvo> invalidos : List.of(
                List.of(new EfeitoAlvo(AlvoEfeito.VIDA, null, 0)),
                List.of(new EfeitoAlvo(AlvoEfeito.VIDA, null, 1000)),
                List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, null, 1)),
                List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, deFora.getId(), 1)),
                List.of(new EfeitoAlvo(AlvoEfeito.VIDA, null, 1), new EfeitoAlvo(AlvoEfeito.VIDA, null, 2)))) {
            CondicaoConfig c = condicao(jogo, "Inválida " + getUniqueSuffix());
            c.setEfeitos(new ArrayList<>(invalidos));
            assertThatThrownBy(() -> service.criar(c)).as(invalidos.toString()).isInstanceOf(BusinessException.class);
        }
        CondicaoConfig valida = condicao(jogo, "Válida");
        valida.setEfeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -5),
                new EfeitoAlvo(AlvoEfeito.VIDA, 999L, 2))));
        assertThat(service.criar(valida).getEfeitos())
                .containsExactly(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -5),
                        new EfeitoAlvo(AlvoEfeito.VIDA, null, 2));
    }

    @Test
    @DisplayName("Atributo usado como efeito de condição não se exclui")
    void atributoEmUso() {
        AtributoConfig vigor = atributo(jogo, "Vigor", "VIG");
        CondicaoConfig c = condicao(jogo, "Envenenado");
        c.setEfeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -5))));
        service.criar(c);
        assertThatThrownBy(() -> atributoService.deletar(vigor.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Envenenado");
    }

    @Test
    @DisplayName("Recadastrar uma excluída vale o que foi enviado, sem os efeitos antigos")
    void recadastro() {
        CondicaoConfig c = condicao(jogo, "Caído");
        c.setEfeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.VIDA, null, -3))));
        Long id = service.criar(c).getId();
        service.deletar(id);
        CondicaoConfig nova = condicao(jogo, "Caído");
        nova.setEfeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.VIDA, null, -7))));
        CondicaoConfig salva = service.criar(nova);
        assertThat(salva.getId()).isEqualTo(id);
        assertThat(salva.getEfeitos()).containsExactly(new EfeitoAlvo(AlvoEfeito.VIDA, null, -7));
    }

    private AtributoConfig atributo(Jogo dono, String nome, String sigla) {
        return atributoRepository.save(AtributoConfig.builder().jogo(dono).nome(nome).abreviacao(sigla)
                .valorMinimo(0).valorMaximo(99).ordemExibicao(1).build());
    }
}
