package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CorrigirXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EfeitoAlvo;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Subir de nível recupera vida e essência")
class SubirDeNivelRecuperaIntegrationTest {

    private static final long NIVEL_2 = 3000;

    @Autowired private FichaService fichaService;
    @Autowired private FichaVantagemService vantagemService;
    @Autowired private FichaXpService xpService;
    @Autowired private FichaVidaService vidaService;
    @Autowired private FichaCondicaoService condicoes;
    @Autowired private CondicaoConfiguracaoService condicaoConfigService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService arquivoService;
    @Autowired private PacoteRegrasService pacoteService;
    @Autowired private tools.jackson.databind.ObjectMapper json;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;

    private Jogo jogo;
    private AtributoConfig vigor;
    private Long fichaId;
    private Long membroId;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@teste.local").provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a"));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Subida " + id).build());
        vigor = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow();
        jdbc.update("UPDATE niveis_config SET pontos_atributo = 20, limitador_atributo = 100 WHERE jogo_id = ?",
                jogo.getId());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", mestre.getId(), null, null, null, null, null, false)).getId();
        entityManager.flush();
        jdbc.update("UPDATE ficha_atributos SET base = 7 WHERE ficha_id = ? AND atributo_config_id = ?",
                fichaId, vigor.getId());
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", fichaId);
        entityManager.clear();
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = total WHERE ficha_id = ?", fichaId);
        membroId = jdbc.queryForObject(
                "SELECT MIN(membro_corpo_config_id) FROM ficha_vida_membros WHERE ficha_id = ?", Long.class, fichaId);
        assertThat(vida()).containsExactly(23, 23);
    }

    @Test
    @DisplayName("23 de 23 sobe e distribui Vigor: termina 28 de 28, e desfazer devolve o mesmo")
    void sobeEDistribui() {
        FichaResumoResponse resumo = conceder(NIVEL_2);

        assertThat(resumo.subiuDeNivel()).isTrue();
        assertThat(resumo.recuperou()).isTrue();
        assertThat(vida()).containsExactly(24, 24);
        vigorBase(11);
        assertThat(vida()).containsExactly(28, 28);
        int essencia = essencia().get(1);
        assertThat(essencia()).containsExactly(essencia, essencia);

        vigorBase(7);
        assertThat(vida()).containsExactly(24, 24);
        vigorBase(11);
        assertThat(vida()).containsExactly(28, 28);
    }

    @Test
    @DisplayName("3 de 23 com braço ferido e essência gasta termina cheio")
    void encheTudo() {
        acao("f1", TipoAcaoSessao.MEMBRO, -5, membroId);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 3 WHERE ficha_id = ?", fichaId);
        jdbc.update("UPDATE ficha_essencia SET essencia_atual = 1 WHERE ficha_id = ?", fichaId);

        conceder(NIVEL_2);

        assertThat(vida()).containsExactly(24, 24);
        assertThat(essencia().get(0)).isEqualTo(essencia().get(1));
        assertThat(danoNosMembros()).isZero();
    }

    @Test
    @DisplayName("Dois níveis de uma vez enchem uma vez, com o máximo novo")
    void doisNiveis() {
        jdbc.update("UPDATE ficha_vida SET vida_atual = 2 WHERE ficha_id = ?", fichaId);
        long xp = jdbc.queryForObject("SELECT xp_necessaria FROM niveis_config WHERE jogo_id = ? AND nivel = 3",
                Long.class, jogo.getId());

        FichaResumoResponse resumo = conceder(xp);

        assertThat(resumo.nivel()).isEqualTo(3);
        assertThat(vida()).containsExactly(25, 25);
    }

    @Test
    @DisplayName("Dano entre subir e distribuir continua; tirar ponto não cura")
    void danoNoMeio() {
        conceder(NIVEL_2);
        acao("d1", TipoAcaoSessao.VIDA, -5, null);
        assertThat(vida()).containsExactly(19, 24);

        vigorBase(11);
        assertThat(vida()).containsExactly(23, 28);
        vigorBase(7);
        assertThat(vida()).containsExactly(19, 24);
        vigorBase(11);
        assertThat(vida()).containsExactly(23, 28);

        // Quase morto: tirar e repor o ponto não dá vida
        acao("d2", TipoAcaoSessao.VIDA, -22, null);
        vigorBase(7);
        assertThat(vida()).containsExactly(0, 24);
        vigorBase(11);
        assertThat(vida()).containsExactly(1, 28);
    }

    @Test
    @DisplayName("Condição que baixa a vida segue ativa e, ao sair, a ficha continua cheia")
    void comCondicao() {
        CondicaoConfig veneno = condicaoConfigService.criar(CondicaoConfig.builder().jogo(jogo).nome("Veneno")
                .cor("#AA0000").duracaoTipo(DuracaoCondicao.ATE_DESCANSAR).acumula(false).jogadorPodeAplicar(true)
                .efeitos(new ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor.getId(), -5)))).build());
        Long aplicada = condicoes.aplicar(fichaId, new AplicarCondicaoRequest(veneno.getId(), null, null)).id();
        sincronizar();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 1 WHERE ficha_id = ?", fichaId);

        conceder(NIVEL_2);
        assertThat(condicoes.listar(fichaId)).hasSize(1);
        assertThat(vida()).containsExactly(19, 19);
        vigorBase(11);
        assertThat(vida()).containsExactly(23, 23);

        condicoes.retirar(fichaId, aplicada);
        sincronizar();
        assertThat(vida()).containsExactly(28, 28);
    }

    @Test
    @DisplayName("Desligada nas regras do jogo, tudo como antes")
    void desligada() {
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, false));
        assertThat(regrasService.buscar(jogo.getId()).subirNivelRecupera()).isFalse();
        jdbc.update("UPDATE ficha_vida SET vida_atual = 3 WHERE ficha_id = ?", fichaId);
        sincronizar();

        FichaResumoResponse resumo = conceder(NIVEL_2);
        vigorBase(11);

        assertThat(resumo.subiuDeNivel()).isTrue();
        assertThat(resumo.recuperou()).isFalse();
        assertThat(vida()).containsExactly(3, 28);
    }

    @Test
    @DisplayName("Ficha morta não revive")
    void morta() {
        jdbc.update("UPDATE fichas SET status = 'MORTA' WHERE id = ?", fichaId);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 0 WHERE ficha_id = ?", fichaId);
        entityManager.clear();

        assertThat(conceder(NIVEL_2).recuperou()).isFalse();
        assertThat(vida().get(0)).isZero();
    }

    @Test
    @DisplayName("XP que não muda de nível não enche, e nada é somado na distribuição")
    void semSubir() {
        jdbc.update("UPDATE ficha_vida SET vida_atual = 3 WHERE ficha_id = ?", fichaId);

        FichaResumoResponse resumo = conceder(10);
        vigorBase(11);

        assertThat(resumo.subiuDeNivel()).isFalse();
        assertThat(resumo.recuperou()).isFalse();
        assertThat(vida()).containsExactly(3, 27);
    }

    @Test
    @DisplayName("Correção de XP também enche ao subir; ao descer não enche nem esvazia")
    void correcao() {
        jdbc.update("UPDATE ficha_vida SET vida_atual = 3 WHERE ficha_id = ?", fichaId);
        var subiu = xpService.corrigir(fichaId, new CorrigirXpRequest(NIVEL_2, "ajuste", null, null));
        sincronizar();
        assertThat(subiu.recuperou()).isTrue();
        assertThat(vida()).containsExactly(24, 24);

        acao("c1", TipoAcaoSessao.VIDA, -2, null);
        var desceu = xpService.corrigir(fichaId, new CorrigirXpRequest(-NIVEL_2, "ajuste", null, null));
        sincronizar();
        assertThat(desceu.recuperou()).isFalse();
        assertThat(vida()).containsExactly(22, 23);
        // A janela fechou: ponto gasto depois de descer não soma no atual
        vigorBase(11);
        assertThat(vida()).containsExactly(22, 27);
    }

    @Test
    @DisplayName("Ação sem rede enviada depois de subir vale uma vez; a já aplicada não repete")
    void semRede() {
        acao("antes-aplicada", TipoAcaoSessao.VIDA, -2, null);
        conceder(NIVEL_2);

        // A resposta se perdeu e o aparelho manda de novo: não desconta outra vez
        acao("antes-aplicada", TipoAcaoSessao.VIDA, -2, null);
        assertThat(vida()).containsExactly(24, 24);
        // Feita sem rede antes de subir e enviada depois: desconta uma vez da vida cheia
        acao("guardada", TipoAcaoSessao.VIDA, -3, null);
        acao("guardada", TipoAcaoSessao.VIDA, -3, null);
        assertThat(vida()).containsExactly(21, 24);
        // Desfazer o que veio antes de subir não cura o dano novo
        var recusa = vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest(
                "desfazer-1", TipoAcaoSessao.DESFAZER, null, null, "antes-aplicada-" + fichaId, null, null)));
        sincronizar();
        assertThat(recusa.resultados().getFirst().motivo()).isNotBlank();
        assertThat(vida()).containsExactly(21, 24);
    }

    @Test
    @DisplayName("Comprar vantagem de vida depois de subir soma no atual; retirar não cura")
    void vantagemDeVida() {
        jdbc.update("UPDATE niveis_config SET pontos_aptidao = 0 WHERE jogo_id = ?", jogo.getId());
        jdbc.update("UPDATE pontos_vantagem_config SET pontos_ganhos = 20 WHERE jogo_id = ?", jogo.getId());
        VantagemConfig couro = VantagemConfig.builder().jogo(jogo).nome("Couro " + UUID.randomUUID())
                .formulaCusto("1").nivelMaximo(3).build();
        entityManager.persist(couro);
        entityManager.persist(VantagemEfeito.builder().vantagemConfig(couro).tipoEfeito(TipoEfeito.BONUS_VIDA)
                .valorFixo(BigDecimal.valueOf(5)).build());
        sincronizar();
        conceder(NIVEL_2);
        acao("v1", TipoAcaoSessao.VIDA, -4, null);
        assertThat(vida()).containsExactly(20, 24);

        Long comprada = vantagemService.comprar(fichaId, couro.getId()).getId();
        sincronizar();
        assertThat(vida()).containsExactly(25, 29);

        vantagemService.revogarVantagem(fichaId, comprada);
        sincronizar();
        assertThat(vida()).containsExactly(20, 24);
    }

    @Test
    @DisplayName("Salvar a ficha com o mesmo XP não enche; mudar o XP e subir de nível enche")
    void edicaoDaFicha() {
        jdbc.update("UPDATE fichas SET xp = ? WHERE id = ?", NIVEL_2, fichaId);
        jdbc.update("UPDATE ficha_vida SET vida_atual = 3 WHERE ficha_id = ?", fichaId);
        entityManager.clear();

        editarXp(NIVEL_2);
        assertThat(vida().get(0)).isEqualTo(3);

        editarXp(NIVEL_2 + 1);
        assertThat(vida().get(0)).isEqualTo(3);
        jdbc.update("UPDATE fichas SET nivel = 1, xp = 0 WHERE id = ?", fichaId);
        entityManager.clear();
        editarXp(NIVEL_2);
        assertThat(vida()).containsExactly(24, 24);
    }

    @Test
    @DisplayName("A regra soma a versão e vai no pacote, na cópia e no arquivo do jogo")
    void regraViajaComOJogo() throws Exception {
        long antes = versao();
        assertThat(pacoteService.montar(pacoteService.chave(jogo.getId())).subirNivelRecupera()).isTrue();
        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, false));
        // A versão sobe depois do commit, que este teste não tem: o aviso é o de sempre das regras
        assertThat(org.springframework.transaction.support.TransactionSynchronizationManager.getSynchronizations())
                .anyMatch(s -> s.getClass().getSimpleName().equals("AvisoDeRegras"));
        assertThat(versao()).isGreaterThanOrEqualTo(antes);
        sincronizar();
        assertThat(pacoteService.montar(pacoteService.chave(jogo.getId())).subirNivelRecupera()).isFalse();

        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();
        assertThat(regrasService.buscar(copia).subirNivelRecupera()).isFalse();

        String arquivo = json.writeValueAsString(arquivoService.exportar(jogo.getId()));
        assertThat(arquivo).contains("\"subirNivelRecupera\":false");
        Long destino = jogoService.criarJogo(CriarJogoRequest.builder().nome("Destino " + UUID.randomUUID()).build())
                .getId();
        arquivoService.importar(destino, json.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        assertThat(regrasService.buscar(destino).subirNivelRecupera()).isFalse();
    }

    @Test
    @DisplayName("Curar tudo de antes da subida deixa de ser desfazível")
    void curarTudoAntesDeSubir() {
        acao("g1", TipoAcaoSessao.MEMBRO, -5, membroId);
        jdbc.update("UPDATE ficha_vida SET vida_atual = vida_total WHERE ficha_id = ?", fichaId);
        vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest("cura-" + fichaId,
                TipoAcaoSessao.CURAR_TUDO, null, null, null, null, null)));
        sincronizar();

        conceder(NIVEL_2);
        var resultado = vidaService.aplicarAcoes(fichaId, List.of(new AcaoSessaoRequest("volta-" + fichaId,
                TipoAcaoSessao.DESFAZER, null, null, "cura-" + fichaId, null, null))).resultados().getFirst();

        assertThat(resultado.motivo()).isEqualTo("A ficha foi restaurada depois disso");
        assertThat(danoNosMembros()).isZero();
    }

    private long versao() {
        return jdbc.queryForObject("SELECT versao_regras FROM jogos WHERE id = ?", Long.class, jogo.getId());
    }

    private void editarXp(long xp) {
        fichaService.atualizar(fichaId, new UpdateFichaRequest(
                null, null, null, null, null, null, xp, null, null));
        sincronizar();
    }

    private FichaResumoResponse conceder(long xp) {
        FichaResumoResponse resumo = fichaService.concederXp(fichaId, new ConcederXpRequest(xp, null));
        sincronizar();
        return resumo;
    }

    private void vigorBase(int base) {
        fichaService.atualizarAtributos(fichaId, List.of(new AtualizarAtributoRequest(vigor.getId(), base, null, null)));
        sincronizar();
    }

    private void acao(String id, TipoAcaoSessao tipo, int valor, Long membro) {
        vidaService.aplicarAcoes(fichaId,
                List.of(new AcaoSessaoRequest(id + "-" + fichaId, tipo, valor, membro,
                        null, null, null)));
        sincronizar();
    }

    /** Atual como a tela mostra, e total. */
    private List<Integer> vida() {
        return par("SELECT vida_atual, vida_total FROM ficha_vida WHERE ficha_id = ?");
    }

    private List<Integer> essencia() {
        return par("SELECT essencia_atual, total FROM ficha_essencia WHERE ficha_id = ?");
    }

    private List<Integer> par(String sql) {
        return jdbc.queryForObject(sql, (r, i) -> List.of(Math.min(r.getInt(1), r.getInt(2)), r.getInt(2)), fichaId);
    }

    private int danoNosMembros() {
        return jdbc.queryForObject("SELECT SUM(dano_recebido) FROM ficha_vida_membros WHERE ficha_id = ?",
                Integer.class, fichaId);
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
