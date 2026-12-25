package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaImagem;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaImagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import javax.sql.DataSource;
import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.endsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sem transação em volta do teste: aqui o commit, o rollback e o pool de conexões são de verdade. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:imagens-tx;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@DisplayName("Imagens: arquivo e banco andam juntos, sem prender conexão")
class ImagensTransacaoTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};

    @Autowired private FichaImagemService service;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private FichaImagemRepository repository;
    @Autowired private PlatformTransactionManager transacoes;
    @Autowired private DataSource dataSource;
    @Autowired private WebApplicationContext context;
    @MockitoBean private ArmazenamentoImagens armazenamento;

    private Usuario mestre;
    private Ficha ficha;

    @BeforeEach
    void cenario() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a", List.of()));
        var jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Imagens " + id).build());
        ficha = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Goblin", null, null, null, null, null,
                null, true));
        SecurityContextHolder.clearContext();
    }

    private FichaImagem enviar() {
        var arquivo = new MockMultipartFile("arquivo", "a.png", "image/png", PNG);
        return service.adicionar(ficha.getId(), arquivo, arquivo, TipoImagem.GALERIA, "t", mestre.getId());
    }

    private void numaTransacaoDesfeita(Runnable acao) {
        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            acao.run();
            estado.setRollbackOnly();
        });
    }

    private void apagou(FichaImagem imagem) {
        verify(armazenamento).apagar(imagem.getChave());
        verify(armazenamento).apagar(imagem.getChaveMiniatura());
    }

    @Test
    @DisplayName("Exclusão confirmada apaga os arquivos depois do commit")
    void apagaDepoisDoCommit() {
        FichaImagem imagem = enviar();
        verify(armazenamento, never()).apagar(anyString());

        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            service.deletar(ficha.getId(), imagem.getId(), mestre.getId());
            verify(armazenamento, never()).apagar(anyString());
        });

        apagou(imagem);
        assertThat(repository.findById(imagem.getId())).isEmpty();
    }

    @Test
    @DisplayName("Exclusão desfeita não toca no balde")
    void exclusaoDesfeitaNaoApaga() {
        FichaImagem imagem = enviar();

        numaTransacaoDesfeita(() -> service.deletar(ficha.getId(), imagem.getId(), mestre.getId()));

        verify(armazenamento, never()).apagar(anyString());
        assertThat(repository.findById(imagem.getId())).isPresent();
    }

    @Test
    @DisplayName("Falha ao apagar não desfaz a exclusão")
    void falhaAoApagarNaoDesfaz() {
        FichaImagem imagem = enviar();
        doThrow(new RuntimeException("fora do ar")).when(armazenamento).apagar(anyString());

        service.deletar(ficha.getId(), imagem.getId(), mestre.getId());

        assertThat(repository.findById(imagem.getId())).isEmpty();
    }

    @Test
    @DisplayName("Envio desfeito apaga o que já tinha subido")
    void envioDesfeitoNaoDeixaOrfao() {
        List<FichaImagem> criada = new ArrayList<>();

        numaTransacaoDesfeita(() -> criada.add(enviar()));

        apagou(criada.getFirst());
    }

    @Test
    @DisplayName("Falha na miniatura apaga o original")
    void falhaNaMiniaturaApagaOOriginal() {
        doThrow(new ExternalServiceException("falhou")).when(armazenamento).guardar(endsWith("-mini"), any());

        assertThatThrownBy(this::enviar).isInstanceOf(ExternalServiceException.class);

        verify(armazenamento).apagar(endsWith("-mini"));
        verify(armazenamento, times(2)).apagar(anyString());
    }

    @Test
    @DisplayName("Tempo esgotado no envio apaga o que o R2 possa ter gravado")
    void tempoEsgotadoNaoDeixaOrfao() {
        doThrow(new ExternalServiceException("tempo esgotado")).when(armazenamento).guardar(anyString(), any());

        assertThatThrownBy(this::enviar).isInstanceOf(ExternalServiceException.class);

        verify(armazenamento).apagar(anyString());
    }

    @Test
    @DisplayName("Abrir o arquivo não segura conexão: nem no R2, nem enquanto o aparelho baixa")
    void abrirNaoPrendeConexao() throws Exception {
        FichaImagem imagem = enviar();
        var pool = dataSource.unwrap(HikariDataSource.class).getHikariPoolMXBean();
        List<Integer> aoAbrir = new ArrayList<>();
        List<Integer> aoLer = new ArrayList<>();
        when(armazenamento.abrir(anyString())).thenAnswer(chamada -> {
            aoAbrir.add(pool.getActiveConnections());
            var fluxo = new FilterInputStream(new ByteArrayInputStream(PNG)) {
                @Override
                public int read(byte[] destino, int de, int quanto) throws IOException {
                    aoLer.add(pool.getActiveConnections());
                    return super.read(destino, de, quanto);
                }
            };
            return Optional.of(new ArmazenamentoImagens.Aberto(fluxo, PNG.length));
        });
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();

        mockMvc.perform(get("/api/v1/fichas/{f}/imagens/{i}/arquivo", ficha.getId(), imagem.getId())
                        .with(authentication(new UsernamePasswordAuthenticationToken(mestre.getEmail(), null,
                                List.of(new SimpleGrantedAuthority("ROLE_MESTRE"))))))
                .andExpect(status().isOk());

        assertThat(aoAbrir).containsOnly(0).isNotEmpty();
        assertThat(aoLer).containsOnly(0).isNotEmpty();
    }
}
