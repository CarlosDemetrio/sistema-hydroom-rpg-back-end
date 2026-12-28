package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AnotarRenascimentosRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.EscadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaAjusteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAjusteResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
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
@DisplayName("BE-94: anotar a etapa e a Glória do ciclo")
class RenascimentoServiceIntegrationTest {

    @Autowired private RenascimentoService service;
    @Autowired private ProspeccaoService prospeccaoService;
    @Autowired private FichaAjusteService ajusteService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Etapa " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false)).getId();
        sincronizar();
    }

    @Test
    @DisplayName("1ª ascensão com 4 de Glória não passa à 2ª; com 10 passa")
    void ascensaoExigeGloria() {
        anotar(5, 0);
        anotar(5, 1);
        gloria(4);

        assertThatThrownBy(() -> anotar(5, 2)).isInstanceOf(BusinessException.class)
                .hasMessage("A 1ª ascensão tem 4 de 10 de Glória.");

        gloria(6);
        assertThat(anotar(5, 2).renascimento().ascensoes()).isEqualTo(2);
    }

    @Test
    @DisplayName("Passar por cima dispensa a Glória; pular etapa confere cada uma; 0 não exige")
    void passarPorCima() {
        anotar(5, 0);
        anotar(5, 1);
        gloria(10);
        assertThatThrownBy(() -> anotar(5, 3)).hasMessage("A 2ª ascensão tem 0 de 10 de Glória.");
        assertThat(anotar(5, 3, true).renascimento().ascensoes()).isEqualTo(3);
        assertThat(anotar(5, 1).renascimento().ascensoes()).isEqualTo(1);

        regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(null, null, null, null, 0));
        sincronizar();
        assertThat(anotar(5, 4).renascimento().ascensoes()).isEqualTo(4);
    }

    @Test
    @DisplayName("Limites, ordem, escada encurtada, somas do renascimento e pontos intactos")
    void limitesEOrdem() {
        var antes = resumoService.getResumo(fichaId);
        assertThatThrownBy(() -> anotar(6, 0)).hasMessage("Este jogo tem 5 renascimentos.");
        assertThatThrownBy(() -> anotar(5, 6)).hasMessage("Este jogo tem 5 ascensões.");
        assertThatThrownBy(() -> anotar(4, 1)).hasMessage("A ascensão vem depois do 5º renascimento.");

        var um = anotar(1, 0);
        assertThat(um.vidaTotal()).isEqualTo(antes.vidaTotal() + 1);
        assertThat(um.essenciaTotal()).isEqualTo(antes.essenciaTotal() + 1);
        assertThat(um.ameacaTotal()).isEqualTo(antes.ameacaTotal() + 5);
        assertThat(um.nivel()).isEqualTo(antes.nivel());
        assertThat(um.xp()).isEqualTo(antes.xp());
        assertThat(um.atributosTotais()).isEqualTo(antes.atributosTotais());
        assertThat(um.pontosAtributoDisponiveis()).isEqualTo(antes.pontosAtributoDisponiveis());
        assertThat(um.pontosAptidaoDisponiveis()).isEqualTo(antes.pontosAptidaoDisponiveis());
        assertThat(um.pontosVantagemDisponiveis()).isEqualTo(antes.pontosVantagemDisponiveis());
        assertThat(anotar(1, 0)).isEqualTo(um);

        anotar(5, 0);
        regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(List.of(), null, null));
        sincronizar();
        assertThat(anotar(5, 1).renascimento().ascensoes()).isEqualTo(1);
        assertThat(anotar(0, 0).vidaTotal()).isEqualTo(antes.vidaTotal());
    }

    @Test
    @DisplayName("Jogador, ficha morta e parte desligada são recusados")
    void recusas() {
        autenticarComo(jogador);
        assertThatThrownBy(() -> anotar(1, 0)).isInstanceOf(ForbiddenException.class);

        autenticarComo(mestre);
        fichaRepository.findById(fichaId).orElseThrow().setStatus(FichaStatus.MORTA);
        sincronizar();
        assertThatThrownBy(() -> anotar(1, 0)).hasMessage("Esta ficha está encerrada.");

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        sincronizar();
        assertThatThrownBy(() -> anotar(1, 0)).hasMessage(ParteDoJogo.RENASCIMENTO.getRecusa());
        assertThat(resumoService.getResumo(fichaId).gloria()).isNull();
    }

    @Test
    @DisplayName("Máximo do ciclo: 8 + 3 recusa, com aviso passa; renascer zera o ciclo e mantém o total")
    void maximoDoCiclo() {
        FichaAjusteResponse oito = gloria(8);
        assertThatThrownBy(() -> gloria(3)).hasMessage("Este ciclo já tem 8 de 10 de Glória.");
        ajusteService.criar(fichaId, pedido(3, CategoriaAjuste.GLORIA, true));
        sincronizar();
        assertThat(resumo().gloria()).isEqualTo(new FichaResumoResponse.Gloria(11, 10, 10, 11));

        anotar(1, 0);
        assertThat(resumo().gloria()).isEqualTo(new FichaResumoResponse.Gloria(0, 10, 10, 11));
        gloria(10);

        var editada = ajusteService.atualizar(fichaId, oito.id(), pedido(7, CategoriaAjuste.GLORIA, null));
        sincronizar();
        assertThat(editada.cicloRenascimentos()).isZero();
        assertThat(resumo().gloria().noCiclo()).isEqualTo(10);
        assertThat(resumo().gloria().total()).isEqualTo(20);

        var outros = ajusteService.atualizar(fichaId, oito.id(), pedido(50, CategoriaAjuste.OUTROS, null));
        assertThat(outros.cicloRenascimentos()).isNull();
        assertThatThrownBy(() -> ajusteService.atualizar(fichaId, oito.id(), pedido(1, CategoriaAjuste.GLORIA, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Glória antiga fica fora do ciclo e dentro do total")
    void gloriaAntiga() {
        var antiga = gloria(9);
        entityManager.createQuery("update FichaAjuste a set a.cicloRenascimentos = null, a.cicloAscensoes = null "
                + "where a.id = :id").setParameter("id", antiga.id()).executeUpdate();
        sincronizar();

        assertThat(resumo().gloria().noCiclo()).isZero();
        assertThat(resumo().gloria().total()).isEqualTo(9);
        assertThat(gloria(10).cicloRenascimentos()).isZero();
    }

    @Test
    @DisplayName("Glória negativa, OUTROS sem limite e parte desligada sem limite")
    void semLimite() {
        gloria(10);
        gloria(-3);
        assertThat(resumo().gloria().noCiclo()).isEqualTo(7);
        ajusteService.criar(fichaId, pedido(500, CategoriaAjuste.OUTROS, null));
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        sincronizar();
        assertThat(gloria(20).valor()).isEqualTo(20);
    }

    @Test
    @DisplayName("Companheiro não renasce")
    void companheiro() {
        Long dono = fichaId;
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Águia", jogador.getId(), null, null, null, null, null, false)).getId();
        fichaRepository.findById(fichaId).orElseThrow().setDonoFichaId(dono);
        sincronizar();

        assertThatThrownBy(() -> anotar(1, 0)).hasMessage("Um companheiro acompanha o dono e não renasce.");
        var renascer = br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest.class;
        assertThatThrownBy(() -> fichaService.atualizar(fichaId, so(renascer, "renascimentos", 1)))
                .hasMessage("Um companheiro acompanha o dono e não renasce.");
        assertThatThrownBy(() -> prospeccaoService.ganharComVinte(fichaId,
                new br.com.hydroom.rpg.fichacontrolador.dto.request.GanharComVinteRequest("companheiro")))
                .hasMessage("Um companheiro acompanha o dono e não renasce.");
    }

    /** Pedido com um campo só; os demais ficam nulos, como "não mudar". */
    private <T extends Record> T so(Class<T> tipo, String campo, Object valor) {
        var partes = tipo.getRecordComponents();
        var tipos = java.util.Arrays.stream(partes).map(p -> p.getType()).toArray(Class<?>[]::new);
        var valores = java.util.Arrays.stream(partes)
                .map(p -> p.getName().equals(campo) ? valor : null).toArray();
        try {
            return tipo.getDeclaredConstructor(tipos).newInstance(valores);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private FichaResumoResponse resumo() {
        return resumoService.getResumo(fichaId);
    }

    private FichaResumoResponse anotar(int renascimentos, int ascensoes) {
        return anotar(renascimentos, ascensoes, null);
    }

    private FichaResumoResponse anotar(int renascimentos, int ascensoes, Boolean passar) {
        var resposta = service.anotar(fichaId, new AnotarRenascimentosRequest(renascimentos, ascensoes, passar));
        sincronizar();
        return resposta;
    }

    private FichaAjusteResponse gloria(int valor) {
        var resposta = ajusteService.criar(fichaId, pedido(valor, CategoriaAjuste.GLORIA, null));
        sincronizar();
        return resposta;
    }

    private static FichaAjusteRequest pedido(int valor, CategoriaAjuste categoria, Boolean passar) {
        return new FichaAjusteRequest(AlvoEfeito.VIDA, null, valor, "Feito", categoria, passar);
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
