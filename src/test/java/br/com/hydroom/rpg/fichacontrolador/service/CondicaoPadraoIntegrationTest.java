package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Condições padrão")
class CondicaoPadraoIntegrationTest {

    @Autowired private CondicaoConfiguracaoService condicaoService;
    @Autowired private CondicaoConfigRepository condicaoRepository;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;

    @Test
    @DisplayName("Jogo novo tem as 8; pedir o padrão só cria as que faltam, pelo nome")
    void padrao() {
        String email = UUID.randomUUID() + "@teste.local";
        usuarioRepository.save(Usuario.builder().email(email).nome("Mestre").provider("google")
                .providerId(email).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(email, "x"));
        Jogo jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Padrão " + UUID.randomUUID()).build());
        sincronizar();

        List<CondicaoConfig> iniciais = condicoes(jogo);
        assertThat(iniciais).extracting(CondicaoConfig::getNome).containsExactly("Envenenado", "Caído",
                "Atordoado", "Cego", "Amedrontado", "Sangrando", "Abençoado", "Inspirado");
        assertThat(iniciais).extracting(c -> c.getEfeitos().size()).containsExactly(1, 2, 2, 3, 2, 0, 2, 2);
        CondicaoConfig envenenado = iniciais.getFirst();
        assertThat(envenenado.getDuracaoTipo()).isEqualTo(DuracaoCondicao.RODADAS);
        assertThat(envenenado.getDuracaoRodadas()).isEqualTo(3);
        assertThat(envenenado.getAcumula()).isTrue();
        assertThat(envenenado.getDanoPorRodada()).isEqualTo(1);
        assertThat(envenenado.getEfeitos().getFirst().getValor()).isEqualTo(-5);
        assertThat(iniciais).filteredOn(CondicaoConfig::getJogadorPodeAplicar)
                .extracting(CondicaoConfig::getNome).containsExactly("Caído", "Sangrando");

        assertThat(condicaoService.criarPadrao(jogo)).isEmpty();
        condicaoService.deletar(envenenado.getId());
        sincronizar();

        assertThat(condicaoService.criarPadrao(jogo)).extracting(CondicaoConfig::getNome)
                .containsExactly("Envenenado");
        sincronizar();
        assertThat(condicoes(jogo)).hasSize(8);
    }

    private List<CondicaoConfig> condicoes(Jogo jogo) {
        return condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
