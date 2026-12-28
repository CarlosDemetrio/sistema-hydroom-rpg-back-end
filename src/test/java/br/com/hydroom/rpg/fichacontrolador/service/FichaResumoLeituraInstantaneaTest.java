package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaAjusteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigensFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

/**
 * Uma gravação inteira cai no meio da leitura da ficha. Para PostgreSQL, rodar com
 * TESTE_PG_URL, TESTE_PG_DRIVER, TESTE_PG_DIALETO, TESTE_PG_USUARIO e TESTE_PG_SENHA.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=${TESTE_PG_URL:jdbc:h2:mem:leitura;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE}",
        "spring.datasource.driver-class-name=${TESTE_PG_DRIVER:org.h2.Driver}",
        "spring.jpa.properties.hibernate.dialect=${TESTE_PG_DIALETO:org.hibernate.dialect.H2Dialect}",
        "spring.datasource.username=${TESTE_PG_USUARIO:sa}",
        "spring.datasource.password=${TESTE_PG_SENHA:}"})
@ActiveProfiles("test")
@DisplayName("Resumo da ficha — leitura durante uma gravação")
class FichaResumoLeituraInstantaneaTest {

    @Autowired private FichaResumoService resumoService;
    @Autowired private FichaAjusteService ajusteService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @MockitoSpyBean private PontosFichaService pontos;

    private Long fichaId;
    private Long bonusId;
    private Long ajusteId;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@teste.local").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        Long jogoId = jogoService.criarJogo(CriarJogoRequest.builder().nome("Leitura " + id).build()).getId();
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogoId, "Alvo", mestre.getId(), null, null, null, null, null, false)).getId();
        bonusId = defesa().configId();
        ajusteId = ajusteService.criar(fichaId, ajuste(1)).id();
    }

    @Test
    @DisplayName("O total e as parcelas saem do mesmo instante")
    void totalEParcelasDoMesmoInstante() {
        SecurityContext quem = SecurityContextHolder.getContext();
        AtomicBoolean gravar = new AtomicBoolean(true);
        // Chamado depois que o resumo já leu os totais e antes de ler o que os compõe
        Mockito.doAnswer(chamada -> {
            if (gravar.compareAndSet(true, false)) {
                CompletableFuture.runAsync(() -> {
                    SecurityContextHolder.setContext(quem);
                    ajusteService.atualizar(fichaId, ajusteId, ajuste(4));
                }).get(30, TimeUnit.SECONDS);
            }
            return chamada.callRealMethod();
        }).when(pontos).calcularTotais(any());

        OrigensFichaResponse.Numero durante = defesa();

        assertThat(gravar).isFalse();
        assertThat(durante.total()).isEqualTo(1);
        assertThat(durante.origens().stream().mapToInt(OrigemValorResponse::valor).sum()).isEqualTo(1);
        assertThat(defesa().total()).isEqualTo(4);
    }

    private OrigensFichaResponse.Numero defesa() {
        return resumoService.getResumoComOrigens(fichaId).origens().bonus().stream()
                .filter(b -> b.nome().equals("Defesa")).findFirst().orElseThrow();
    }

    private FichaAjusteRequest ajuste(int valor) {
        return new FichaAjusteRequest(AlvoEfeito.BONUS, bonusId, valor, "Teste", null);
    }
}
