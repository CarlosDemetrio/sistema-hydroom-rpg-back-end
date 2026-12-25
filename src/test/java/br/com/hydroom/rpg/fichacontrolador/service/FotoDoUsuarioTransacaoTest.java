package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.ImagemDoCadastro;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Sem transação em volta do teste: o commit e o rollback são de verdade. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:foto-tx;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@DisplayName("Foto do usuário: entrada pelo Google, troca e arquivo")
class FotoDoUsuarioTransacaoTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};

    @Autowired private FotoDoUsuarioService service;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private PlatformTransactionManager transacoes;
    @MockitoBean private ArmazenamentoImagens armazenamento;

    private Long id;

    @BeforeEach
    void cenario() {
        String unico = UUID.randomUUID().toString();
        Usuario pessoa = usuarios.save(Usuario.builder().nome("Pessoa").email(unico + "@test.com")
                .provider("google").providerId(unico).imagemUrl("https://google/antiga").build());
        id = pessoa.getId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(pessoa.getEmail(), "n/a", List.of()));
    }

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    private ImagemDoCadastro enviar() {
        var arquivo = new MockMultipartFile("arquivo", "a.png", "image/png", PNG);
        return service.por(arquivo, arquivo).getFoto();
    }

    private Usuario salvo() {
        return usuarios.findById(id).orElseThrow();
    }

    /** O que a entrada pelo Google faz: carrega a conta, troca a foto do Google e grava. */
    private void entradaPeloGoogle(Runnable noMeio) {
        var nova = new TransactionTemplate(transacoes);
        nova.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            Usuario conta = salvo();
            conta.setImagemUrl("https://google/nova");
            nova.executeWithoutResult(e -> noMeio.run());
            usuarios.save(conta);
        });
    }

    @Test
    @DisplayName("Entrada em andamento não desfaz a foto enviada no meio")
    void entradaNaoApagaAPropria() {
        enviar();
        ImagemDoCadastro[] nova = new ImagemDoCadastro[1];

        entradaPeloGoogle(() -> nova[0] = enviar());

        assertThat(salvo().getFoto()).isEqualTo(nova[0]);
        assertThat(salvo().getImagemUrl()).isEqualTo("https://google/nova");
    }

    @Test
    @DisplayName("Entrada em andamento não devolve a foto tirada no meio")
    void entradaNaoDevolveATirada() {
        enviar();

        entradaPeloGoogle(service::tirar);

        assertThat(salvo().temFotoPropria()).isFalse();
    }

    @Test
    @DisplayName("O arquivo antigo só sai depois do commit; desfeito, sai o novo")
    void arquivoAntigo() {
        ImagemDoCadastro antiga = enviar();
        ImagemDoCadastro[] desfeita = new ImagemDoCadastro[1];

        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            desfeita[0] = enviar();
            verify(armazenamento, never()).apagar(anyString());
            estado.setRollbackOnly();
        });
        verify(armazenamento).apagar(desfeita[0].getChave());
        verify(armazenamento, never()).apagar(antiga.getChave());
        assertThat(salvo().getFoto()).isEqualTo(antiga);

        service.tirar();
        verify(armazenamento).apagar(antiga.getChave());
        verify(armazenamento).apagar(antiga.getChaveMiniatura());
    }
}
