package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoEmLoteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AvancarRodadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AvancoRodadaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaCondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Condições na ficha")
class FichaCondicaoIntegrationTest {

    @Autowired private FichaCondicaoService condicoes;
    @Autowired private FichaVidaService vidaService;
    @Autowired private CondicaoConfiguracaoService configService;
    @Autowired private CondicaoConfigRepository configRepository;
    @Autowired private FichaService fichaService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;
    private AtributoConfig vigor;
    private CondicaoConfig veneno;

    @BeforeEach
    void montar() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Condições " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        vigor = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow();
        fichaId = novaFicha("Herói", jogador.getId());
        veneno = condicao("Veneno", DuracaoCondicao.RODADAS, 3, true, false, 2,
                new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -5));
        sincronizar();
    }

    @Test
    @DisplayName("Aplicar muda vigor e vida total, com o nome na origem; retirar devolve tudo")
    void aplicarERetirar() {
        List<Object> antes = retrato(fichaId);

        FichaCondicaoResponse aplicada = aplicar(fichaId, veneno);

        assertThat(totalDoVigor(fichaId)).isEqualTo((int) antes.get(0) - 5);
        assertThat(vidaTotal(fichaId)).isEqualTo((int) antes.get(1) - 5);
        assertThat(bonus(fichaId)).isNotEqualTo(antes.get(3));
        assertThat(vidaAtual(fichaId)).isEqualTo(antes.get(2));
        assertThat(origensDoVigor()).filteredOn(o -> o.origem() == TipoOrigem.CONDICAO)
                .extracting(OrigemValorResponse::nome, OrigemValorResponse::valor)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("Veneno", -5));
        assertThat(aplicada.rodadasRestantes()).isEqualTo(3);
        assertThat(aplicada.efeitos()).extracting(FichaCondicaoResponse.Efeito::alvoNome,
                        FichaCondicaoResponse.Efeito::valor)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(vigor.getNome(), -5));

        condicoes.retirar(fichaId, aplicada.id());
        sincronizar();

        assertThat(retrato(fichaId)).isEqualTo(antes);
        assertThat(condicoes.listar(fichaId)).isEmpty();
    }

    @Test
    @DisplayName("Acumulável soma até 10 e fica a maior duração; sem acumular só renova")
    void acumular() {
        int antes = totalDoVigor(fichaId);
        aplicar(fichaId, veneno);
        FichaCondicaoResponse duas = aplicar(fichaId, veneno, DuracaoCondicao.RODADAS, 2);

        assertThat(duas.acumulos()).isEqualTo(2);
        assertThat(duas.rodadasRestantes()).isEqualTo(3);
        assertThat(totalDoVigor(fichaId)).isEqualTo(antes - 10);
        assertThat(origensDoVigor()).extracting(OrigemValorResponse::nome).contains("Veneno ×2");
        for (int i = 0; i < 12; i++) {
            aplicar(fichaId, veneno);
        }
        assertThat(aplicar(fichaId, veneno, DuracaoCondicao.ATE_RETIRAR, null))
                .extracting(FichaCondicaoResponse::acumulos, FichaCondicaoResponse::duracaoTipo)
                .containsExactly(10, DuracaoCondicao.ATE_RETIRAR);

        CondicaoConfig tonto = condicao("Tonto", DuracaoCondicao.RODADAS, 4, false, false, null,
                new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -1));
        aplicar(fichaId, tonto);
        FichaCondicaoResponse renovada = aplicar(fichaId, tonto, DuracaoCondicao.RODADAS, 2);

        assertThat(renovada.acumulos()).isEqualTo(1);
        assertThat(renovada.rodadasRestantes()).isEqualTo(2);
        assertThat(condicoes.listar(fichaId)).hasSize(2);
    }

    @Test
    @DisplayName("Três rodadas tiram a condição de 3; repetir o mesmo toque não avança")
    void avancar() {
        List<Object> antes = retrato(fichaId);
        aplicar(fichaId, veneno);
        aplicar(fichaId, veneno);

        AvancoRodadaResponse primeira = avancar("acao-0001", fichaId);
        assertThat(primeira.avisos()).containsExactly("Veneno: 4 de dano");
        assertThat(primeira.sairam()).isEmpty();
        assertThat(vidaAtual(fichaId)).isEqualTo(antes.get(2));

        AvancoRodadaResponse repetida = avancar("acao-0001", fichaId);
        assertThat(repetida.avisos()).isEmpty();
        assertThat(repetida.sairam()).isEmpty();
        assertThat(condicoes.listar(fichaId).getFirst().rodadasRestantes()).isEqualTo(2);

        avancar("acao-0002", fichaId);
        AvancoRodadaResponse terceira = avancar("acao-0003", fichaId);

        assertThat(terceira.sairam()).containsExactly("Veneno");
        assertThat(terceira.avisos()).containsExactly("Veneno: 4 de dano");
        assertThat(condicoes.listar(fichaId)).isEmpty();
        assertThat(retrato(fichaId)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Jogador aplica e retira só a liberada, só na própria ficha em jogo")
    void jogador() {
        CondicaoConfig caido = condicao("Tombado", DuracaoCondicao.ATE_RETIRAR, null, false, true, null);
        Long alheia = novaFicha("Outro", mestre.getId());
        Long rascunho = novaFicha("Rascunho", jogador.getId());
        jdbc.update("UPDATE fichas SET status = 'RASCUNHO' WHERE id = ?", rascunho);
        Long morta = novaFicha("Morto", jogador.getId());
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", morta);
        Long doMestre = aplicar(fichaId, veneno).id();
        sincronizar();
        autenticar(jogador);

        FichaCondicaoResponse minha = aplicar(fichaId, caido);
        assertThat(minha.podeRemover()).isTrue();
        assertThat(condicoes.listar(fichaId)).extracting(FichaCondicaoResponse::podeRemover)
                .containsExactly(false, true);
        assertThatThrownBy(() -> aplicar(fichaId, veneno)).isInstanceOf(ForbiddenException.class)
                .hasMessage("Só o Mestre aplica esta condição.");
        assertThatThrownBy(() -> condicoes.retirar(fichaId, doMestre)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> aplicar(alheia, caido)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> condicoes.listar(alheia)).isInstanceOf(ForbiddenException.class);
        for (Long parada : List.of(rascunho, morta)) {
            assertThatThrownBy(() -> aplicar(parada, caido)).isInstanceOf(BusinessException.class)
                    .hasMessage("Só dá para aplicar condição em personagem em jogo.");
        }
        condicoes.retirar(fichaId, minha.id());
        assertThat(condicoes.listar(fichaId)).hasSize(1);
    }

    @Test
    @DisplayName("Lote com uma ficha morta: as outras recebem; o Mestre vê as ativas de todos")
    void lote() {
        Long segunda = novaFicha("Segundo", jogador.getId());
        Long morta = novaFicha("Morto", jogador.getId());
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", morta);
        sincronizar();

        var resultado = condicoes.aplicarEmLote(jogo.getId(), new AplicarCondicaoEmLoteRequest(
                List.of(morta, segunda, fichaId, 999_999L), veneno.getId(), null, null));
        sincronizar();

        assertThat(resultado).extracting(r -> r.fichaId(), r -> r.motivo() == null)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(fichaId, true),
                        org.assertj.core.groups.Tuple.tuple(segunda, true),
                        org.assertj.core.groups.Tuple.tuple(morta, false),
                        org.assertj.core.groups.Tuple.tuple(999_999L, false));
        assertThat(condicoes.ativas(jogo.getId())).extracting(a -> a.fichaId())
                .containsExactly(fichaId, segunda);
    }

    @Test
    @DisplayName("Editar o efeito recalcula quem tem; condição em uso não se exclui")
    void editarEExcluir() {
        int antes = totalDoVigor(fichaId);
        aplicar(fichaId, veneno);
        sincronizar();

        CondicaoConfig editada = configRepository.findById(veneno.getId()).orElseThrow();
        entityManager.detach(editada);
        editada.setEfeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -2))));
        configService.atualizar(veneno.getId(), editada);
        sincronizar();

        assertThat(totalDoVigor(fichaId)).isEqualTo(antes - 2);
        assertThatThrownBy(() -> configService.deletar(veneno.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Herói");
    }

    @Test
    @DisplayName("Parte desligada: nada conta, listas vazias e escrever é recusado; religar devolve")
    void parteDesligada() {
        List<Object> semNada = retrato(fichaId);
        Long aplicada = aplicar(fichaId, veneno).id();
        sincronizar();
        List<Object> comVeneno = retrato(fichaId);

        ligar(false);

        assertThat(retrato(fichaId)).isEqualTo(semNada);
        assertThat(condicoes.listar(fichaId)).isEmpty();
        assertThat(condicoes.ativas(jogo.getId())).isEmpty();
        String recusa = ParteDoJogo.CONDICOES.getRecusa();
        assertThatThrownBy(() -> aplicar(fichaId, veneno)).hasMessage(recusa);
        assertThatThrownBy(() -> condicoes.retirar(fichaId, aplicada)).hasMessage(recusa);
        assertThatThrownBy(() -> avancar("acao-0009", fichaId)).hasMessage(recusa);
        assertThatThrownBy(() -> condicoes.aplicarEmLote(jogo.getId(), new AplicarCondicaoEmLoteRequest(
                List.of(fichaId), veneno.getId(), null, null))).hasMessage(recusa);

        ligar(true);

        assertThat(retrato(fichaId)).isEqualTo(comVeneno);
        assertThat(condicoes.listar(fichaId).getFirst().rodadasRestantes()).isEqualTo(3);
    }

    @Test
    @DisplayName("Descansar tira rodadas e até descansar, mantém até retirar e enche já sem elas")
    void descansar() {
        List<Object> semNada = retrato(fichaId);
        CondicaoConfig bencao = condicao("Graça", DuracaoCondicao.ATE_DESCANSAR, null, false, false, null,
                new EfeitoAlvo(AlvoEfeito.VIDA, null, 30));
        CondicaoConfig marca = condicao("Marca", DuracaoCondicao.ATE_RETIRAR, null, false, false, null,
                new EfeitoAlvo(AlvoEfeito.VIDA, null, -2));
        for (boolean peloBotao : List.of(true, false)) {
            autenticar(mestre);
            aplicar(fichaId, veneno);
            aplicar(fichaId, bencao);
            aplicar(fichaId, marca);
            sincronizar();
            jdbc.update("UPDATE ficha_vida SET vida_atual = 1 WHERE ficha_id = ?", fichaId);

            if (peloBotao) {
                vidaService.resetarEstado(fichaId);
            } else {
                vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest("descanso-" + UUID.randomUUID()
                        .toString().substring(0, 8), TipoAcaoSessao.RESTAURAR, null, null, null, null, null)));
            }
            sincronizar();

            assertThat(condicoes.listar(fichaId)).extracting(FichaCondicaoResponse::nome).containsExactly("Marca");
            assertThat(vidaTotal(fichaId)).isEqualTo((int) semNada.get(1) - 2);
            // O mostrado: com penalidade temporária o gravado guarda o teto, como nos ajustes
            assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo((int) semNada.get(2) - 2);
            condicoes.retirar(fichaId, condicoes.listar(fichaId).getFirst().id());
            sincronizar();
        }
    }

    @Test
    @DisplayName("Com a parte desligada o descanso guarda as condições")
    void descansarDesligada() {
        aplicar(fichaId, veneno);
        ligar(false);

        vidaService.resetarEstado(fichaId);
        sincronizar();
        ligar(true);

        assertThat(condicoes.listar(fichaId)).hasSize(1);
    }

    @Test
    @DisplayName("Estado de combate traz as condições e o que cada um pode aplicar")
    void estado() {
        CondicaoConfig caido = condicao("Tombado", DuracaoCondicao.ATE_RETIRAR, null, false, true, null);
        aplicar(fichaId, veneno);
        sincronizar();

        var doMestre = vidaService.getEstadoCombate(fichaId);
        assertThat(doMestre.condicoes()).singleElement().satisfies(c -> {
            assertThat(c.nome()).isEqualTo("Veneno");
            assertThat(c.danoPorRodada()).isEqualTo(2);
            assertThat(c.podeRemover()).isTrue();
        });
        assertThat(doMestre.aplicaveis()).extracting(a -> a.nome()).contains("Veneno", "Tombado");

        autenticar(jogador);
        var doDono = vidaService.getEstadoCombate(fichaId);
        assertThat(doDono.condicoes()).singleElement().satisfies(c -> assertThat(c.podeRemover()).isFalse());
        assertThat(doDono.aplicaveis()).extracting(a -> a.condicaoId()).contains(caido.getId())
                .doesNotContain(veneno.getId());

        autenticar(mestre);
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        sincronizar();
        assertThat(vidaService.getEstadoCombate(fichaId).aplicaveis()).isEmpty();

        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", fichaId);
        ligar(false);
        var desligada = vidaService.getEstadoCombate(fichaId);
        assertThat(desligada.condicoes()).isEmpty();
        assertThat(desligada.aplicaveis()).isEmpty();
    }

    @Test
    @DisplayName("De ficha morta ou abandonada só o Mestre retira, sem recalcular")
    void retirarDeEncerrada() {
        CondicaoConfig caido = condicao("Tombado", DuracaoCondicao.ATE_RETIRAR, null, false, true, null,
                new EfeitoAlvo(AlvoEfeito.VIDA, null, -1));
        Long abandonada = novaFicha("Sumido", jogador.getId());
        for (Long ficha : List.of(fichaId, abandonada)) {
            aplicar(ficha, veneno);
            aplicar(ficha, caido);
        }
        sincronizar();
        fichaService.atualizarStatus(fichaId, FichaStatus.MORTA);
        fichaService.atualizarStatus(abandonada, FichaStatus.ABANDONADA);
        sincronizar();

        for (Long ficha : List.of(fichaId, abandonada)) {
            List<Object> congelado = retrato(ficha);
            autenticar(jogador);
            assertThat(vidaService.getEstadoCombate(ficha).condicoes())
                    .extracting(FichaCondicaoResponse::podeRemover).containsExactly(false, false);
            Long liberada = condicoes.listar(ficha).getLast().id();
            assertThatThrownBy(() -> condicoes.retirar(ficha, liberada)).isInstanceOf(BusinessException.class)
                    .hasMessage("Só dá para aplicar condição em personagem em jogo.");

            autenticar(mestre);
            assertThat(condicoes.listar(ficha)).extracting(FichaCondicaoResponse::podeRemover)
                    .containsExactly(true, true);
            assertThatThrownBy(() -> aplicar(ficha, caido)).isInstanceOf(BusinessException.class);
            condicoes.listar(ficha).forEach(c -> condicoes.retirar(ficha, c.id()));
            sincronizar();

            assertThat(condicoes.listar(ficha)).isEmpty();
            assertThat(retrato(ficha)).isEqualTo(congelado);
        }
        configService.deletar(veneno.getId());
    }

    @Test
    @DisplayName("Ação da sessão de outra ficha com id parecido não segura a rodada")
    void idDaRodada() {
        aplicar(fichaId, veneno);
        Long outra = novaFicha("Outro", jogador.getId());
        vidaService.aplicarAcoes(outra, List.of(new AcaoSessaoRequest("toque-01-" + fichaId,
                TipoAcaoSessao.VIDA, -1, null, null, null, null)));
        sincronizar();

        avancar("toque-01", fichaId);

        assertThat(condicoes.listar(fichaId).getFirst().rodadasRestantes()).isEqualTo(2);
    }

    @Test
    @DisplayName("Curar tudo não encerra condições")
    void curarTudoMantemAsCondicoes() {
        aplicar(fichaId, veneno);
        sincronizar();

        vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest("curar-tudo-" + fichaId,
                TipoAcaoSessao.CURAR_TUDO, null, null, null, null, null)));
        sincronizar();

        assertThat(condicoes.listar(fichaId)).hasSize(1);
    }

    private void ligar(boolean ligada) {
        regrasJogoService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.CONDICOES, ligada), null));
        sincronizar();
    }

    @Test
    @DisplayName("Quem vai aplicar lê descrição, duração, dano e efeitos com o nome do alvo")
    void aplicaveisDizemOQueFazem() {
        autenticar(mestre);

        var aplicavel = vidaService.getEstadoCombate(fichaId).aplicaveis().stream()
                .filter(a -> a.condicaoId().equals(veneno.getId())).findFirst().orElseThrow();

        assertThat(aplicavel.descricao()).isEqualTo(veneno.getDescricao());
        assertThat(aplicavel.duracaoTipo()).isEqualTo(DuracaoCondicao.RODADAS);
        assertThat(aplicavel.duracaoRodadas()).isEqualTo(3);
        assertThat(aplicavel.danoPorRodada()).isEqualTo(2);
        assertThat(aplicavel.efeitos()).extracting(e -> e.alvoNome(), e -> e.valor())
                .containsExactly(org.assertj.core.groups.Tuple.tuple(vigor.getNome(), -5));
    }

    private CondicaoConfig condicao(String nome, DuracaoCondicao tipo, Integer rodadas, boolean acumula,
                                    boolean jogadorPode, Integer dano, EfeitoAlvo... efeitos) {
        return configService.criar(CondicaoConfig.builder().jogo(jogo).nome(nome).cor("#AA0000")
                .duracaoTipo(tipo).duracaoRodadas(rodadas).acumula(acumula).jogadorPodeAplicar(jogadorPode)
                .danoPorRodada(dano).efeitos(new ArrayList<>(List.of(efeitos))).build());
    }

    private FichaCondicaoResponse aplicar(Long ficha, CondicaoConfig condicao) {
        return aplicar(ficha, condicao, null, null);
    }

    private FichaCondicaoResponse aplicar(Long ficha, CondicaoConfig condicao, DuracaoCondicao tipo, Integer rodadas) {
        return condicoes.aplicar(ficha, new AplicarCondicaoRequest(condicao.getId(), tipo, rodadas));
    }

    private AvancoRodadaResponse avancar(String acaoId, Long ficha) {
        var resposta = condicoes.avancarRodada(jogo.getId(), new AvancarRodadaRequest(acaoId, List.of(ficha)));
        sincronizar();
        return resposta.getFirst();
    }

    /** Vigor, vida total, vida atual e a soma dos bônus. */
    private List<Object> retrato(Long ficha) {
        return List.of(totalDoVigor(ficha), vidaTotal(ficha), vidaAtual(ficha), bonus(ficha));
    }

    private int totalDoVigor(Long ficha) {
        entityManager.flush();
        return jdbc.queryForObject("select total from ficha_atributos where ficha_id = ? and atributo_config_id = ?",
                Integer.class, ficha, vigor.getId());
    }

    private int vidaTotal(Long ficha) {
        return jdbc.queryForObject("select vida_total from ficha_vida where ficha_id = ?", Integer.class, ficha);
    }

    private int vidaAtual(Long ficha) {
        return jdbc.queryForObject("select vida_atual from ficha_vida where ficha_id = ?", Integer.class, ficha);
    }

    private long bonus(Long ficha) {
        return jdbc.queryForObject("select sum(total) from ficha_bonus where ficha_id = ?", Long.class, ficha);
    }

    private List<OrigemValorResponse> origensDoVigor() {
        sincronizar();
        return resumoService.getResumoComOrigens(fichaId).origens().atributos().stream()
                .filter(n -> n.nome().equals(vigor.getNome())).findFirst().orElseThrow().origens();
    }

    private Long novaFicha(String nome, Long jogadorId) {
        Long id = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), nome, jogadorId, null, null, null, null, null, false)).getId();
        entityManager.flush();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", id);
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", id);
        entityManager.clear();
        fichaService.recalcularFicha(id);
        entityManager.flush();
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", id);
        entityManager.clear();
        return id;
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@teste.local").provider("google").providerId(id).role(role).build());
    }

    private void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
