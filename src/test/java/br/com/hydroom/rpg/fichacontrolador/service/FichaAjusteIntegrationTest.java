package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaAjusteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaPreviewRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAjusteResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaEstadoCombateResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigensFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Ajuste do Mestre na ficha")
class FichaAjusteIntegrationTest {

    @Autowired private FichaAjusteService ajusteService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaResumoService resumoService;
    @Autowired private FichaPreviewService previewService;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private ConfiguracaoAptidaoRepository aptidaoRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @MockitoSpyBean private Eventos eventos;

    private Usuario mestre;
    private Jogo jogo;
    private Long fichaId;
    private AtributoConfig vigor;
    private AptidaoConfig aptidao;
    private BonusConfig bonusDeVigor;

    @BeforeEach
    void montar() {
        mestre = usuario("MESTRE");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Ajustes " + UUID.randomUUID()).build());
        fichaId = novaFicha("Herói", null);
        vigor = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow();
        aptidao = aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        bonusDeVigor = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(b -> b.getFormulaBase() != null && b.getFormulaBase().contains("VIG"))
                .findFirst().orElseThrow();
        sincronizar();
        jdbc.update("UPDATE ficha_atributos SET base = 10 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_bonus SET outros = 1 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_vida SET outros = 3 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", fichaId);
        recalcular();
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = total WHERE ficha_id = ?", fichaId);
        sincronizar();
    }

    @Test
    @DisplayName("Ajuste no atributo muda vida e bônus, resiste ao recálculo e não mexe em outros")
    void ajusteNoVigor() {
        int atributo = totalDoVigor();
        int vida = vidaTotal();
        int bonus = totalDoBonus();
        List<Map<String, Object>> outros = outros();

        ajustar(AlvoEfeito.ATRIBUTO, vigor.getId(), 6, "Bênção", CategoriaAjuste.OUTROS);

        assertThat(totalDoVigor()).isEqualTo(atributo + 6);
        assertThat(vidaTotal()).isEqualTo(vida + 6);
        assertThat(totalDoBonus()).isNotEqualTo(bonus);
        int bonusAjustado = totalDoBonus();
        for (int i = 0; i < 3; i++) {
            recalcular();
        }
        assertThat(totalDoVigor()).isEqualTo(atributo + 6);
        assertThat(vidaTotal()).isEqualTo(vida + 6);
        assertThat(totalDoBonus()).isEqualTo(bonusAjustado);
        assertThat(outros()).isEqualTo(outros);
    }

    @Test
    @DisplayName("Os seis alvos entram nas origens com nome e categoria, e preview e leitura batem")
    void seisAlvosNasOrigens() {
        ajustar(AlvoEfeito.ATRIBUTO, vigor.getId(), 2, "Força do templo", CategoriaAjuste.GLORIA);
        ajustar(AlvoEfeito.APTIDAO, aptidao.getId(), 3, "Aula", CategoriaAjuste.OUTROS);
        ajustar(AlvoEfeito.BONUS, bonusDeVigor.getId(), -1, "Ressaca", CategoriaAjuste.OUTROS);
        ajustar(AlvoEfeito.VIDA, null, 4, "Banquete", CategoriaAjuste.OUTROS);
        ajustar(AlvoEfeito.ESSENCIA, null, 5, "Meditação", CategoriaAjuste.OUTROS);
        ajustar(AlvoEfeito.AMEACA, null, 6, "Fama", CategoriaAjuste.GLORIA);

        OrigensFichaResponse origens = origens();

        List<OrigensFichaResponse.Numero> todos = new ArrayList<>(origens.atributos());
        todos.addAll(origens.aptidoes());
        todos.addAll(origens.bonus());
        todos.add(origens.vida());
        todos.add(origens.essencia());
        todos.add(origens.ameaca());
        assertThat(todos).allSatisfy(n ->
                assertThat(n.origens().stream().mapToInt(OrigemValorResponse::valor).sum())
                        .as(n.nome()).isEqualTo(n.total()));
        assertThat(todos.stream().flatMap(n -> n.origens().stream())
                .filter(o -> o.origem() == TipoOrigem.GLORIA || o.origem() == TipoOrigem.AJUSTE))
                .extracting(OrigemValorResponse::origem, OrigemValorResponse::nome, OrigemValorResponse::valor)
                .containsExactlyInAnyOrder(
                        tuple(TipoOrigem.GLORIA, "Força do templo", 2),
                        tuple(TipoOrigem.AJUSTE, "Aula", 3),
                        tuple(TipoOrigem.AJUSTE, "Ressaca", -1),
                        tuple(TipoOrigem.AJUSTE, "Banquete", 4),
                        tuple(TipoOrigem.AJUSTE, "Meditação", 5),
                        tuple(TipoOrigem.GLORIA, "Fama", 6));

        FichaPreviewResponse preview = previewService.simular(fichaId, new FichaPreviewRequest(null, null, null));
        assertThat(preview.vida().ajuste()).isEqualTo(4);
        assertThat(preview.vida().vidaTotal()).isEqualTo(origens.vida().total());
        assertThat(preview.essencia().ajuste()).isEqualTo(5);
        assertThat(preview.essencia().total()).isEqualTo(origens.essencia().total());
        assertThat(preview.ameaca().ajuste()).isEqualTo(6);
        assertThat(preview.ameaca().total()).isEqualTo(origens.ameaca().total());
        assertThat(preview.ameaca().origens()).isEqualTo(origens.ameaca().origens());
        assertThat(preview.atributos()).filteredOn(a -> a.atributoConfigId().equals(vigor.getId()))
                .singleElement().satisfies(a -> assertThat(a.ajuste()).isEqualTo(2));
        assertThat(preview.aptidoes()).filteredOn(a -> a.aptidaoConfigId().equals(aptidao.getId()))
                .singleElement().satisfies(a -> assertThat(a.ajuste()).isEqualTo(3));
        assertThat(preview.bonus()).filteredOn(b -> b.bonusConfigId().equals(bonusDeVigor.getId()))
                .singleElement().satisfies(b -> assertThat(b.ajuste()).isEqualTo(-1));

        var resumo = resumoService.getResumo(fichaId);
        assertThat(resumo.vidaTotal()).isEqualTo(origens.vida().total());
        assertThat(resumo.essenciaTotal()).isEqualTo(origens.essencia().total());
        assertThat(resumo.ameacaTotal()).isEqualTo(origens.ameaca().total());

        assertThat(ajusteService.listar(fichaId)).extracting(FichaAjusteResponse::alvoNome)
                .containsExactlyInAnyOrder(vigor.getNome(), aptidao.getNome(), bonusDeVigor.getNome(),
                        "Vida", "Essência", "Ameaça");
    }

    @Test
    @DisplayName("Editar troca o efeito e retirar devolve os números exatos")
    void editarERetirar() {
        int atributo = totalDoVigor();
        int vida = vidaTotal();
        FichaAjusteResponse ajuste = ajustar(AlvoEfeito.ATRIBUTO, vigor.getId(), 2, "Bênção", null);
        assertThat(ajuste.categoria()).isEqualTo(CategoriaAjuste.OUTROS);

        ajusteService.atualizar(fichaId, ajuste.id(),
                new FichaAjusteRequest(AlvoEfeito.VIDA, vigor.getId(), 7, "Outra", null));
        sincronizar();
        assertThat(totalDoVigor()).isEqualTo(atributo);
        assertThat(vidaTotal()).isEqualTo(vida + 7);

        ajusteService.retirar(fichaId, ajuste.id());
        sincronizar();
        assertThat(vidaTotal()).isEqualTo(vida);
        assertThat(ajusteService.listar(fichaId)).isEmpty();
    }

    @Test
    @DisplayName("Penalidade de vida ou de Vigor corta a leitura e, retirada, a vida volta cheia")
    void penalidadeNaoTiraVidaAtual() {
        int cheia = vidaTotal();
        for (AlvoEfeito alvo : List.of(AlvoEfeito.VIDA, AlvoEfeito.ATRIBUTO)) {
            FichaAjusteResponse ajuste = ajustar(alvo, alvo == AlvoEfeito.ATRIBUTO ? vigor.getId() : null,
                    -5, "Veneno", null);

            assertThat(vidaTotal()).isEqualTo(cheia - 5);
            FichaEstadoCombateResponse estado = vidaService.getEstadoCombate(fichaId);
            assertThat(estado.vidaAtual()).isEqualTo(cheia - 5);
            assertThat(estado.vidaTotal()).isEqualTo(cheia - 5);
            assertThat(estado.essenciaAtual()).isEqualTo(estado.essenciaTotal());
            assertThat(resumoService.getResumo(fichaId).vidaAtual()).isEqualTo(cheia - 5);
            assertThat(vidaAtualGravada()).isEqualTo(cheia);

            ajusteService.retirar(fichaId, ajuste.id());
            sincronizar();
            assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(cheia);
        }
    }

    @Test
    @DisplayName("Vida ganha por ajuste some junto com ele")
    void bonusTemporarioCortaOAtual() {
        int cheia = vidaTotal();
        FichaAjusteResponse ajuste = ajustar(AlvoEfeito.VIDA, null, 5, "Banquete", null);
        vidaService.atualizarVida(fichaId, new AtualizarVidaRequest(cheia + 5, null, null));
        sincronizar();

        ajusteService.retirar(fichaId, ajuste.id());
        sincronizar();

        assertThat(vidaAtualGravada()).isEqualTo(cheia);
    }

    @Test
    @DisplayName("Vida, essência e ameaça param em zero; atributo fica negativo")
    void pisoZero() {
        ajustar(AlvoEfeito.VIDA, null, -999, "Maldição", null);
        ajustar(AlvoEfeito.ESSENCIA, null, -999, "Dreno", null);
        ajustar(AlvoEfeito.AMEACA, null, -999, "Desonra", null);
        ajustar(AlvoEfeito.ATRIBUTO, vigor.getId(), -20, "Doença", null);

        OrigensFichaResponse origens = origens();

        for (OrigensFichaResponse.Numero numero : List.of(origens.vida(), origens.essencia(), origens.ameaca())) {
            assertThat(numero.total()).as(numero.nome()).isZero();
            assertThat(numero.origens()).extracting(OrigemValorResponse::nome).contains("Mínimo zero");
            assertThat(numero.origens().stream().mapToInt(OrigemValorResponse::valor).sum()).isZero();
        }
        assertThat(totalDoVigor()).isNegative();
        assertThat(jdbc.queryForList("SELECT vida FROM ficha_vida_membros WHERE ficha_id = ?", Integer.class, fichaId))
                .allMatch(vida -> vida >= 0);
        assertThat(vidaAtualGravada()).isNotNegative();
    }

    @Test
    @DisplayName("Ação sem efeito não grava por cima da vida atual; dano soma ao valor mostrado")
    void acaoSemEfeitoNaoGrava() {
        int cheia = vidaTotal();
        ajustar(AlvoEfeito.VIDA, null, -5, "Veneno", null);

        var resposta = vidaService.aplicarAcoes(fichaId, List.of(acao(1)));
        sincronizar();

        assertThat(resposta.resultados().getFirst().vida()).isZero();
        assertThat(vidaAtualGravada()).isEqualTo(cheia);

        vidaService.aplicarAcoes(fichaId, List.of(acao(-2)));
        sincronizar();
        assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(cheia - 7);
        assertThat(ajusteService.listar(fichaId)).hasSize(1);
    }

    @Test
    @DisplayName("PUT de vida com penalidade tira o dano do valor mostrado")
    void danoNosMembrosComPenalidade() {
        int cheia = vidaTotal();
        ajustar(AlvoEfeito.VIDA, null, -5, "Veneno", null);
        Long membroId = jdbc.queryForList(
                "SELECT membro_corpo_config_id FROM ficha_vida_membros WHERE ficha_id = ?", Long.class, fichaId)
                .getFirst();

        vidaService.atualizarVida(fichaId, new AtualizarVidaRequest(null, null,
                List.of(new AtualizarVidaRequest.MembroVidaRequest(membroId, 2))));
        sincronizar();

        assertThat(vidaAtualGravada()).isEqualTo(cheia - 7);
    }

    @Test
    @DisplayName("Jogador lê o ajuste da própria ficha, mas não cria nem lê o de outra")
    void acessoDoJogador() {
        ajustar(AlvoEfeito.VIDA, null, 1, "Sorte", null);
        Usuario jogador = usuario("JOGADOR");
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogoRepository.findById(jogo.getId()).orElseThrow()).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        jdbc.update("UPDATE fichas SET jogador_id = ? WHERE id = ?", jogador.getId(), fichaId);
        Long alheia = novaFicha("Outra", null);
        sincronizar();
        autenticar(jogador);

        assertThat(ajusteService.listar(fichaId)).hasSize(1);
        assertThatThrownBy(() -> ajusteService.listar(alheia)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> ajustar(AlvoEfeito.VIDA, null, 1, "Eu", null))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Ficha encerrada, valor zero e alvo de outro jogo são recusados")
    void recusas() {
        Jogo outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        Long deOutroJogo = atributoRepository.findByJogoIdOrderByOrdemExibicao(outro.getId()).getFirst().getId();

        assertThatThrownBy(() -> ajustar(AlvoEfeito.ATRIBUTO, deOutroJogo, 1, "X", null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ajustar(AlvoEfeito.ATRIBUTO, null, 1, "X", null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ajustar(AlvoEfeito.VIDA, null, 0, "X", null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ajustar(AlvoEfeito.VIDA, null, 1000, "X", null))
                .isInstanceOf(BusinessException.class);

        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        sincronizar();
        assertThatThrownBy(() -> ajustar(AlvoEfeito.VIDA, null, 1, "X", null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta ficha está encerrada e não recebe ajustes.");
    }

    @Test
    @DisplayName("Parte desligada recusa o ajuste novo e esconde o antigo")
    void parteDesligada() {
        ajustar(AlvoEfeito.AMEACA, null, 1, "Fama", null);
        regrasJogoService.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.AMEACA, false), null));
        sincronizar();

        assertThat(ajusteService.listar(fichaId)).isEmpty();
        assertThatThrownBy(() -> ajustar(AlvoEfeito.AMEACA, null, 1, "Fama", null))
                .isInstanceOf(BusinessException.class)
                .hasMessage(ParteDoJogo.AMEACA.getRecusa());
        assertThat(origens().ameaca()).isNull();
    }

    @Test
    @DisplayName("Duplicar a ficha leva os ajustes")
    void duplicarLevaAjuste() {
        ajustar(AlvoEfeito.ATRIBUTO, vigor.getId(), 2, "Bênção", CategoriaAjuste.GLORIA);
        int vida = vidaTotal();

        Long copia = fichaService.duplicar(fichaId, "Cópia", false).getId();
        sincronizar();

        assertThat(ajusteService.listar(copia))
                .extracting(FichaAjusteResponse::nome, FichaAjusteResponse::valor, FichaAjusteResponse::categoria)
                .containsExactly(tuple("Bênção", 2, CategoriaAjuste.GLORIA));
        assertThat(jdbc.queryForObject("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", Integer.class, copia))
                .isEqualTo(vida);
    }

    @Test
    @DisplayName("Criar, editar e retirar avisam a mesa sem o nome do ajuste")
    void avisaAMesa() {
        FichaAjusteResponse ajuste = ajustar(AlvoEfeito.VIDA, null, 1, "Segredo", null);
        ajusteService.atualizar(fichaId, ajuste.id(),
                new FichaAjusteRequest(AlvoEfeito.VIDA, null, 2, "Segredo", null));
        ajusteService.retirar(fichaId, ajuste.id());

        verify(eventos, times(3)).ficha(any(), org.mockito.ArgumentMatchers.eq(Parte.FICHA),
                org.mockito.ArgumentMatchers.eq("mudou um ajuste"));
    }

    @Test
    @DisplayName("Duplicar com penalidade ativa leva o valor gravado, e retirar devolve")
    void duplicarComPenalidade() {
        int vida = vidaTotal();
        int essencia = essenciaTotal();
        ajustar(AlvoEfeito.VIDA, null, -5, "Veneno", null);
        ajustar(AlvoEfeito.ESSENCIA, null, -3, "Dreno", null);

        Long copia = fichaService.duplicar(fichaId, "Cópia", false).getId();
        sincronizar();

        assertThat(gravada("vida_atual", "ficha_vida", copia)).isEqualTo(vida);
        assertThat(gravada("essencia_atual", "ficha_essencia", copia)).isEqualTo(essencia);
        assertThat(vidaService.getEstadoCombate(copia).vidaAtual()).isEqualTo(vida - 5);

        // Uma gravação ainda em rascunho não pode baixar o gravado para o total reduzido
        fichaService.recalcularFicha(copia);
        sincronizar();
        jdbc.update("UPDATE fichas SET status = 'COMPLETA' WHERE id = ?", copia);
        for (FichaAjusteResponse ajuste : ajusteService.listar(copia)) {
            ajusteService.retirar(copia, ajuste.id());
            sincronizar();
        }
        assertThat(vidaService.getEstadoCombate(copia).vidaAtual()).isEqualTo(vida);
        assertThat(vidaService.getEstadoCombate(copia).essenciaAtual()).isEqualTo(essencia);
    }

    @Test
    @DisplayName("Duplicar ferido com penalidade leva o gravado, não o mostrado")
    void duplicarFeridoComPenalidade() {
        int vida = vidaTotal();
        jdbc.update("UPDATE ficha_vida SET vida_atual = ? WHERE ficha_id = ?", vida - 2, fichaId);
        ajustar(AlvoEfeito.VIDA, null, -5, "Veneno", null);

        Long copia = fichaService.duplicar(fichaId, "Cópia", false).getId();
        sincronizar();

        assertThat(gravada("vida_atual", "ficha_vida", copia)).isEqualTo(vida - 2);
    }

    @Test
    @DisplayName("Restaurar tudo com penalidade grava o total sem ela e a tela mostra o reduzido")
    void restaurarComPenalidade() {
        int vida = vidaTotal();
        int essencia = essenciaTotal();
        for (boolean porAcao : List.of(false, true)) {
            FichaAjusteResponse veneno = ajustar(AlvoEfeito.VIDA, null, -3, "Veneno", null);
            FichaAjusteResponse doenca = ajustar(AlvoEfeito.ATRIBUTO, vigor.getId(), -4, "Doença", null);
            vidaService.aplicarAcoes(fichaId, List.of(acao(-2)));
            sincronizar();

            if (porAcao) {
                vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest(
                        UUID.randomUUID().toString(), TipoAcaoSessao.RESTAURAR, null, null, null)));
            } else {
                vidaService.resetarEstado(fichaId);
            }
            sincronizar();

            assertThat(vidaAtualGravada()).isEqualTo(vida);
            assertThat(gravada("essencia_atual", "ficha_essencia", fichaId)).isEqualTo(essencia);
            assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(vida - 7);

            ajusteService.retirar(fichaId, veneno.id());
            ajusteService.retirar(fichaId, doenca.id());
            sincronizar();
            assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(vida);
            assertThat(vidaService.getEstadoCombate(fichaId).essenciaAtual()).isEqualTo(essencia);
        }
    }

    @Test
    @DisplayName("Restaurar com bônus e penalidade juntos: nada falta quando a penalidade sai")
    void restaurarComBonusEPenalidade() {
        int vida = vidaTotal();
        ajustar(AlvoEfeito.VIDA, null, 5, "Banquete", null);
        FichaAjusteResponse veneno = ajustar(AlvoEfeito.VIDA, null, -3, "Veneno", null);
        vidaService.resetarEstado(fichaId);
        sincronizar();

        recalcular();
        ajusteService.retirar(fichaId, veneno.id());
        sincronizar();

        assertThat(vidaService.getEstadoCombate(fichaId).vidaAtual()).isEqualTo(vida + 5);
    }

    @Test
    @DisplayName("A Glória gravada no bônus aparece como Glória nas origens")
    void gloriaDoBonus() {
        jdbc.update("UPDATE ficha_bonus SET gloria = 2 WHERE ficha_id = ?", fichaId);
        recalcular();

        assertThat(origens().bonus()).allSatisfy(numero -> assertThat(numero.origens())
                .extracting(OrigemValorResponse::origem, OrigemValorResponse::nome, OrigemValorResponse::valor)
                .contains(tuple(TipoOrigem.GLORIA, "Glória", 2)));
    }

    private int essenciaTotal() {
        return gravada("total", "ficha_essencia", fichaId);
    }

    private int gravada(String coluna, String tabela, Long ficha) {
        return jdbc.queryForObject("SELECT " + coluna + " FROM " + tabela + " WHERE ficha_id = ?",
                Integer.class, ficha);
    }

    private FichaAjusteResponse ajustar(AlvoEfeito alvo, Long configId, int valor, String nome,
                                        CategoriaAjuste categoria) {
        FichaAjusteResponse resposta = ajusteService.criar(fichaId,
                new FichaAjusteRequest(alvo, configId, valor, nome, categoria));
        sincronizar();
        return resposta;
    }

    private static AcaoSessaoRequest acao(int valor) {
        return new AcaoSessaoRequest(UUID.randomUUID().toString(), TipoAcaoSessao.VIDA, valor, null, null);
    }

    private Long novaFicha(String nome, Long jogadorId) {
        return fichaService.criar(new CreateFichaRequest(
                jogo.getId(), nome, jogadorId, null, null, null, null, null, false)).getId();
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }

    private OrigensFichaResponse origens() {
        sincronizar();
        return resumoService.getResumoComOrigens(fichaId).origens();
    }

    private void recalcular() {
        fichaService.recalcularFicha(fichaId);
        sincronizar();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    private int numero(String sql, Object... args) {
        return jdbc.queryForObject(sql, Integer.class, args);
    }

    private int vidaTotal() {
        return numero("SELECT vida_total FROM ficha_vida WHERE ficha_id = ?", fichaId);
    }

    private int vidaAtualGravada() {
        return numero("SELECT vida_atual FROM ficha_vida WHERE ficha_id = ?", fichaId);
    }

    private int totalDoVigor() {
        return numero("SELECT total FROM ficha_atributos WHERE ficha_id = ? AND atributo_config_id = ?",
                fichaId, vigor.getId());
    }

    private int totalDoBonus() {
        return numero("SELECT total FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?",
                fichaId, bonusDeVigor.getId());
    }

    private List<Map<String, Object>> outros() {
        return jdbc.queryForList("SELECT 'a' AS t, id, outros FROM ficha_atributos WHERE ficha_id = ? "
                + "UNION ALL SELECT 'b', id, outros FROM ficha_bonus WHERE ficha_id = ? "
                + "UNION ALL SELECT 'v', id, outros FROM ficha_vida WHERE ficha_id = ? ORDER BY t, id",
                fichaId, fichaId, fichaId);
    }
}
