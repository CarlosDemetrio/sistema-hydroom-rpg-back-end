package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("BE-24A: partes do jogo")
class PartesDoJogoIntegrationTest {

    @Autowired private PartesDoJogoService partes;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private RegrasSessaoService regrasSessaoService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private RegrasJogoRepository regrasRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Ficha ficha;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Partes " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false));
        sincronizar();
    }

    @Test
    @DisplayName("Jogo novo: tudo ligado e sem linha no banco")
    void jogoNovoTudoLigado() {
        for (ParteDoJogo parte : ParteDoJogo.values()) {
            assertThat(partes.ligada(jogo.getId(), parte)).as(parte.name()).isTrue();
        }
        assertThat(partes.doJogo(jogo.getId()).danoMembroAfetaVidaTotal()).isTrue();
        assertThat(regrasRepository.findByJogoId(jogo.getId())).isEmpty();
        assertThat(regrasSessaoService.doJogo(jogo.getId()))
                .isEqualTo(new RegrasSessaoService.RegrasSessao(true, true));
    }

    @Test
    @DisplayName("PUT parcial não mexe nas outras e a sessão lê daqui")
    void putParcial() {
        desligar(ParteDoJogo.DANO_MEMBRO);
        desligar(ParteDoJogo.ESSENCIA);
        regrasJogoService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.ESSENCIA, true), false));
        sincronizar();

        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.DANO_MEMBRO)).isFalse();
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ESSENCIA)).isTrue();
        assertThat(regrasSessaoService.doJogo(jogo.getId()))
                .isEqualTo(new RegrasSessaoService.RegrasSessao(false, false));
        assertThat(jdbc.queryForObject("SELECT partes_desligadas FROM regras_jogo WHERE jogo_id = ?",
                String.class, jogo.getId())).isEqualTo("DANO_MEMBRO");
    }

    @Test
    @DisplayName("Nome desconhecido gravado no banco é ignorado")
    void nomeDesconhecidoNoBanco() {
        desligar(ParteDoJogo.AMEACA);
        jdbc.update("UPDATE regras_jogo SET partes_desligadas = 'MURAL,AMEACA' WHERE jogo_id = ?", jogo.getId());
        sincronizar();

        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.AMEACA)).isFalse();
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ESSENCIA)).isTrue();
    }

    @Test
    @DisplayName("exigir recusa com a frase da parte")
    void exigirRecusa() {
        desligar(ParteDoJogo.PROSPECCAO);

        assertThatThrownBy(() -> partes.exigir(jogo.getId(), ParteDoJogo.PROSPECCAO))
                .isInstanceOf(BusinessException.class)
                .hasMessage("A prospecção está desligada neste jogo.");
    }

    @Test
    @DisplayName("Efeito conta personagens; ficha morta não conta")
    void efeito() {
        jdbc.update("UPDATE ficha_essencia SET total = 4 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_vida_membros SET dano_recebido = 2 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_prospeccao SET quantidade = 1 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_aptidoes SET base = 1 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_ameaca SET total = 3 WHERE ficha_id = ?", ficha.getId());

        for (ParteDoJogo parte : List.of(ParteDoJogo.ESSENCIA, ParteDoJogo.DANO_MEMBRO,
                ParteDoJogo.PROSPECCAO, ParteDoJogo.APTIDOES, ParteDoJogo.AMEACA)) {
            assertThat(regrasJogoService.efeito(jogo.getId(), parte).personagens()).as(parte.name()).isEqualTo(1);
        }
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.ESSENCIA).mensagem())
                .isEqualTo("1 personagem usa. A essência some da ficha e da Sessão.");
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.PESO_CARGA).personagens()).isZero();
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.DURABILIDADE).personagens()).isZero();

        jdbc.update("INSERT INTO ficha_itens (ficha_id, nome, equipado, quantidade, peso, duracao_atual, "
                + "created_at, updated_at) VALUES (?, 'Pedra', false, 1, 2.0, 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)",
                ficha.getId());
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.PESO_CARGA).personagens()).isEqualTo(1);
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.DURABILIDADE).personagens()).isEqualTo(1);

        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", ficha.getId());
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.ESSENCIA))
                .satisfies(e -> assertThat(e.personagens()).isZero())
                .satisfies(e -> assertThat(e.mensagem()).isEqualTo("Ninguém usa ainda."));
    }

    @Test
    @DisplayName("Efeito das habilidades conta o cadastro")
    void efeitoDasHabilidades() {
        jdbc.update("INSERT INTO habilidade_config (jogo_id, nome, ordem_exibicao, created_at, updated_at) "
                + "VALUES (?, 'Golpe', 1, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", jogo.getId());
        int cadastradas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM habilidade_config WHERE jogo_id = ? AND deleted_at IS NULL",
                Integer.class, jogo.getId());

        var efeito = regrasJogoService.efeito(jogo.getId(), ParteDoJogo.HABILIDADES);

        assertThat(efeito.personagens()).isEqualTo(cadastradas);
        assertThat(efeito.mensagem()).isEqualTo(cadastradas == 1
                ? "1 habilidade cadastrada. Ela some do menu."
                : cadastradas + " habilidades cadastradas. Elas somem do menu.");
    }

    private void desligar(ParteDoJogo parte) {
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(Map.of(parte, false), null));
        sincronizar();
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null, List.of()));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
