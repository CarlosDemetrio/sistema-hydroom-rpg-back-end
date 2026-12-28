package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Um jogo com a configuração padrão e o Mestre logado. Sem {@code @Transactional}: a transação do teste
 * esconderia se a prévia voltou atrás. Para rodar no PostgreSQL, informar {@code PROPOSTA_DB_URL} e,
 * pelas variáveis padrão do Spring, o driver, o dialeto e o acesso.
 */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.datasource.url=${PROPOSTA_DB_URL:jdbc:h2:mem:propostas;"
        + "DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;"
        // Quem perde a corrida espera o primeiro terminar, como no PostgreSQL
        + "LOCK_TIMEOUT=30000}")
public abstract class PropostaTestBase {

    @Autowired protected PropostaService service;
    @Autowired protected ConfigExportImportService exportacao;
    @Autowired protected JogoService jogoService;
    @Autowired protected FichaService fichaService;
    @Autowired protected JogoRepository jogoRepository;
    @Autowired protected UsuarioRepository usuarioRepository;
    @Autowired protected JogoParticipanteRepository participanteRepository;
    @Autowired protected JdbcTemplate jdbc;

    protected Usuario mestre;
    protected Long jogoId;

    @BeforeEach
    void montarJogo() {
        mestre = usuario("Mestre", "MESTRE");
        entrar(mestre);
        jogoId = novoJogo();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
        jdbc.update("DELETE FROM propostas_ia");
        jdbc.update("UPDATE jogos SET deleted_at = CURRENT_TIMESTAMP WHERE deleted_at IS NULL");
    }

    protected Long novoJogo() {
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Propostas " + UUID.randomUUID()).build()).getId();
    }

    protected Usuario usuario(String nome, String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role(papel).build());
    }

    protected void entrar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))));
    }

    protected void participar(Usuario usuario, RoleJogo papel) {
        participanteRepository.save(JogoParticipante.builder().jogo(jogoRepository.findById(jogoId).orElseThrow())
                .usuario(usuario).role(papel).status(StatusParticipante.APROVADO).build());
    }

    protected Long ficha(String nome) {
        return fichaService.criar(new CreateFichaRequest(
                jogoId, nome, null, null, null, null, null, null, false)).getId();
    }

    protected ConfigExportResponse exportar() {
        return exportacao.exportar(jogoId);
    }

    protected long versao() {
        return jogoRepository.findVersaoRegras(jogoId).orElseThrow();
    }

    protected PropostaIa propor(OperacaoIa... operacoes) {
        return service.propor(jogoId, "Claude", "O que a IA disse", List.of(operacoes));
    }

    /** {@code campos} em pares: nome, valor, nome, valor. */
    protected static OperacaoIa op(AcaoIa acao, TipoCadastroIa tipo, String nome, Object... campos) {
        Map<String, Object> mapa = new HashMap<>();
        for (int i = 0; i < campos.length; i += 2) {
            mapa.put((String) campos[i], campos[i + 1]);
        }
        return new OperacaoIa(acao, tipo, nome, mapa);
    }
}
