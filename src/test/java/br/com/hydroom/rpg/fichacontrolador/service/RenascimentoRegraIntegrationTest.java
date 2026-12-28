package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.RegrasJogoController;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.EscadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.DadoProspeccaoConfiguracaoService;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("BE-93: escada de renascimento e ascensão")
class RenascimentoRegraIntegrationTest {

    @Autowired private RenascimentoRegra regra;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private RegrasJogoController regrasJogoController;
    @Autowired private PartesDoJogoService partes;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportImportService;
    @Autowired private DadoProspeccaoConfiguracaoService dadoService;
    @Autowired private DadoProspeccaoConfigRepository dadoRepository;
    @Autowired private RegrasJogoRepository regrasRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaService fichaService;
    @Autowired private EntityManager entityManager;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private Validator validator;
    @Autowired private FichaResumoService resumoService;
    @Autowired private FichaVisibilidadeRepository visibilidadeRepository;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Ficha ficha;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Escada " + UUID.randomUUID()).build());
        participar(jogador);
        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Herói", jogador.getId(), null, null, null, null, null, false));
        sincronizar();
    }

    @Test
    @DisplayName("Jogo novo sem escada gravada: d4 a d12, 4 prospecções por renascimento")
    void escadaPadrao() {
        var escada = regra.doJogo(jogo.getId());

        assertThat(escada.renascimento()).extracting(e -> e.dado().faces()).containsExactly(4, 6, 8, 10, 12);
        assertThat(escada.renascimento()).extracting(RenascimentoRegra.Etapa::maximo).containsExactly(4, 6, 8, 10, 12);
        assertThat(escada.ascensao()).extracting(e -> e.dado().faces()).containsExactly(4, 6, 8, 10, 12);
        assertThat(escada.padrao()).isTrue();
        assertThat(RenascimentoRegra.etapa(escada.ascensao(), 0)).isNull();
        assertThat(RenascimentoRegra.etapa(escada.ascensao(), 2).dado().faces()).isEqualTo(6);
        assertThat(RenascimentoRegra.etapa(escada.ascensao(), 7).dado().faces()).isEqualTo(12);
    }

    @Test
    @DisplayName("Tirar etapas, escada vazia e voltar ao padrão")
    void gravaEVolta() {
        var duas = salvar(List.of(etapa(dado(20), 2), etapa(null, null)), null);

        assertThat(duas.renascimento()).extracting(RenascimentoRegra.Etapa::maximo).containsExactly(2, null);
        assertThat(duas.renascimento().get(0).dado().faces()).isEqualTo(20);
        assertThat(duas.renascimento().get(1).dado()).isNull();
        assertThat(duas.ascensao()).hasSize(5);
        assertThat(duas.padrao()).isFalse();

        var vazia = salvar(List.of(), List.of());
        assertThat(vazia.renascimento()).isEmpty();
        assertThat(vazia.ascensao()).isEmpty();
        assertThat(RenascimentoRegra.etapa(vazia.renascimento(), 3)).isNull();

        var padrao = regrasJogoService.salvarEscada(jogo.getId(),
                new EscadaRequest(List.of(), null, true));
        sincronizar();
        assertThat(padrao.padrao()).isTrue();
        assertThat(padrao.renascimento()).hasSize(5);
    }

    @Test
    @DisplayName("21 etapas, dado de outro jogo e −1 são recusados sem gravar")
    void recusaSemGravar() {
        Jogo outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        Long deFora = dadoRepository.findByJogoIdOrderByOrdemExibicao(outro.getId()).get(0).getId();
        List<EscadaRequest.Etapa> muitas = Collections.nCopies(21, etapa(null, 1));

        assertThatThrownBy(() -> salvar(muitas, null)).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> salvar(List.of(etapa(dado(4), 4)), List.of(etapa(deFora, 0))))
                .isInstanceOf(BusinessException.class).hasMessage("Escolha um dado deste jogo.");
        assertThatThrownBy(() -> salvar(List.of(etapa(dado(4), -1)), null))
                .isInstanceOf(BusinessException.class);
        assertThat(validator.validate(new EscadaRequest(muitas, null, null))).isNotEmpty();
        assertThat(validator.validate(new EscadaRequest(List.of(etapa(null, -1)), null, null)))
                .isNotEmpty();
        sincronizar();
        assertThat(regra.doJogo(jogo.getId()).padrao()).isTrue();
    }

    @Test
    @DisplayName("Jogo sem d8 mantém a etapa, sem dado")
    void jogoSemD8() {
        dadoService.deletar(dado(8));
        sincronizar();

        var etapas = regra.doJogo(jogo.getId()).renascimento();
        assertThat(etapas).hasSize(5);
        assertThat(etapas.get(2).dado()).isNull();
        assertThat(etapas.get(2).maximo()).isNull();
    }

    @Test
    @DisplayName("Dado de escada gravada não se apaga; o da escada padrão, sim")
    void apagarDado() {
        Long d4 = dado(4);
        salvar(null, List.of(etapa(d4, 0)));

        assertThatThrownBy(() -> dadoService.deletar(d4))
                .isInstanceOf(ConflictException.class).hasMessageContaining("escada de renascimento");

        dadoService.deletar(dado(6));
        sincronizar();
        assertThat(regra.doJogo(jogo.getId()).renascimento().get(1).dado()).isNull();
    }

    @Test
    @DisplayName("Desligar a parte não recalcula, e o efeito conta quem usa")
    void desligarAParte() {
        ficha().setRenascimentos(1);
        sincronizar();
        Object versao = versaoDaVida();

        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.RENASCIMENTO).mensagem())
                .isEqualTo("1 personagem usa. Os dados da escada somem. O que já conta na ficha fica.");
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                java.util.Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        sincronizar();

        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.RENASCIMENTO)).isFalse();
        assertThat(versaoDaVida()).isEqualTo(versao);
    }

    @Test
    @DisplayName("Jogador lê a escada e não grava")
    void jogadorSoLe() {
        autenticarComo(jogador);

        assertThat(regrasJogoController.escada(jogo.getId()).getBody().renascimento()).hasSize(5);
        assertThatThrownBy(() -> regrasJogoController.salvarEscada(jogo.getId(),
                new EscadaRequest(List.of(), null, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Duplicar o jogo religa os dados e leva as escolhas")
    void duplicarJogo() {
        salvar(List.of(etapa(dado(20), 3), etapa(null, 1)), List.of(etapa(dado(4), 0)));

        Jogo copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());
        sincronizar();

        var escada = regra.doJogo(copia.getId());
        assertThat(escada.renascimento().get(0).dado().faces()).isEqualTo(20);
        assertThat(escada.renascimento().get(0).dado().id()).isNotEqualTo(dado(20));
        assertThat(dadoRepository.findById(escada.renascimento().get(0).dado().id()).orElseThrow()
                .getJogo().getId()).isEqualTo(copia.getId());
        assertThat(escada.renascimento().get(1).dado()).isNull();
    }

    @Test
    @DisplayName("Exportar e importar leva a escada pelo nome; arquivo antigo e padrão não mudam o destino")
    void exportarImportar() {
        String padrao = objectMapper.writeValueAsString(exportImportService.exportar(jogo.getId()));
        assertThat(objectMapper.readTree(padrao).get("regras").get("renascimento").isNull()).isTrue();

        salvar(List.of(etapa(dado(20), 3)), null);
        String arquivo = objectMapper.writeValueAsString(exportImportService.exportar(jogo.getId()));

        salvar(List.of(), null);
        var antigo = (ObjectNode) objectMapper.readTree(arquivo);
        ((ObjectNode) antigo.get("regras")).remove("renascimento");
        importar(objectMapper.writeValueAsString(antigo));
        importar(padrao);
        assertThat(regra.doJogo(jogo.getId()).renascimento()).isEmpty();

        importar(arquivo);
        var escada = regra.doJogo(jogo.getId());
        assertThat(escada.renascimento()).extracting(e -> e.dado().faces()).containsExactly(20);
        assertThat(escada.renascimento().get(0).maximo()).isEqualTo(3);
        assertThat(escada.ascensao()).hasSize(5);

        importar(arquivo.replace("\"dadoNome\":\"d20\"", "\"dadoNome\":\"d999\""));
        assertThat(regra.doJogo(jogo.getId()).renascimento().get(0).dado()).isNull();
    }

    @Test
    @DisplayName("Resumo traz o dado da etapa e o da ascensão; parte desligada esconde")
    void resumo() {
        assertThat(resumoDaFicha().renascimento().dadoProspeccao()).isNull();
        assertThat(resumoDaFicha().renascimento().dadoAscensao()).isNull();
        ficha().setRenascimentos(3);
        ficha().setAscensoes(2);
        sincronizar();

        var renascimento = resumoDaFicha().renascimento();
        assertThat(renascimento.renascimentos()).isEqualTo(3);
        assertThat(renascimento.ascensoes()).isEqualTo(2);
        assertThat(renascimento.limiteRenascimentos()).isEqualTo(5);
        assertThat(renascimento.limiteAscensoes()).isEqualTo(5);
        assertThat(renascimento.dadoProspeccao().faces()).isEqualTo(8);
        assertThat(renascimento.dadoAscensao().faces()).isEqualTo(6);

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                java.util.Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        sincronizar();
        assertThat(resumoDaFicha().renascimento()).isNull();
    }

    @Test
    @DisplayName("Número da sorte: dono e Mestre; fora do dado e outro jogador são recusados")
    void numeroDaSorte() {
        autenticarComo(jogador);
        definir(8);
        assertThat(resumoDaFicha().numeroSorte()).isEqualTo(8);
        assertThatThrownBy(() -> definir(0)).isInstanceOf(BusinessException.class)
                .hasMessage("Escolha um número de 1 a 20.");
        assertThatThrownBy(() -> definir(21)).isInstanceOf(BusinessException.class);
        definir(null);
        assertThat(resumoDaFicha().numeroSorte()).isNull();

        autenticarComo(mestre);
        definir(17);
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null,
                null, null, null, null, 12));
        sincronizar();
        assertThat(resumoDaFicha().numeroSorte()).isNull();
        assertThat(ficha().getNumeroSorte()).isEqualTo(17);
        assertThatThrownBy(() -> definir(13)).hasMessage("Escolha um número de 1 a 12.");

        Usuario outro = usuario("JOGADOR");
        participar(outro);
        sincronizar();
        autenticarComo(outro);
        assertThatThrownBy(() -> definir(3)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("NPC: só o Mestre define; o jogador que o vê não recebe os dois campos")
    void npc() {
        Ficha npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Guarda", null, null, null, null, null, null, true));
        sincronizar();
        fichaService.definirNumeroSorte(npc.getId(), 4);
        visibilidadeRepository.save(FichaVisibilidade.builder()
                .ficha(fichaRepository.findById(npc.getId()).orElseThrow()).jogadorId(jogador.getId()).build());
        sincronizar();
        assertThat(resumoService.getResumo(npc.getId()).numeroSorte()).isEqualTo(4);

        autenticarComo(jogador);
        assertThat(resumoService.getResumo(npc.getId()).numeroSorte()).isNull();
        assertThat(resumoService.getResumo(npc.getId()).renascimento()).isNull();
        assertThatThrownBy(() -> fichaService.definirNumeroSorte(npc.getId(), 5))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Duplicar a ficha leva ascensões e número da sorte")
    void duplicarFicha() {
        ficha().setRenascimentos(1);
        ficha().setAscensoes(2);
        ficha().setNumeroSorte(9);
        sincronizar();

        Ficha copia = fichaService.duplicar(ficha.getId(), "Cópia", true);
        sincronizar();

        Ficha gravada = fichaRepository.findById(copia.getId()).orElseThrow();
        assertThat(gravada.getAscensoes()).isEqualTo(2);
        assertThat(gravada.getNumeroSorte()).isEqualTo(9);
    }

    private br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse resumoDaFicha() {
        return resumoService.getResumo(ficha.getId());
    }

    private void definir(Integer numero) {
        fichaService.definirNumeroSorte(ficha.getId(), numero);
        sincronizar();
    }

    @Test
    @DisplayName("1 renascimento e 2 ascensões somam 3 em vida e essência e 9 na ameaça, e as parcelas fecham")
    void somas() {
        fichaService.recalcularFicha(ficha.getId());
        sincronizar();
        var antes = resumoService.getResumoComOrigens(ficha.getId());

        ficha().setRenascimentos(1);
        ficha().setAscensoes(2);
        sincronizar();
        fichaService.recalcularFicha(ficha.getId());
        sincronizar();
        var depois = resumoService.getResumoComOrigens(ficha.getId());

        assertThat(depois.vidaTotal()).isEqualTo(antes.vidaTotal() + 3);
        assertThat(depois.essenciaTotal()).isEqualTo(antes.essenciaTotal() + 3);
        assertThat(depois.ameacaTotal()).isEqualTo(antes.ameacaTotal() + 9);
        for (var numero : List.of(depois.origens().vida(), depois.origens().essencia(), depois.origens().ameaca())) {
            assertThat(numero.origens().stream().mapToInt(o -> o.valor()).sum()).isEqualTo(numero.total());
            assertThat(numero.origens()).extracting(o -> o.nome()).containsSubsequence("Renascimentos", "Ascensões");
        }
    }

    @Test
    @DisplayName("Mudar a ameaça por etapa recalcula as fichas; voltar ao padrão limpa os quatro")
    void ameacaPorEtapa() {
        ficha().setRenascimentos(1);
        ficha().setAscensoes(1);
        sincronizar();
        fichaService.recalcularFicha(ficha.getId());
        sincronizar();
        int comOPadrao = resumoDaFicha().ameacaTotal();

        var escada = regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(null, null, null, null, null,
                null, null, null, null, null, null, 10, 4, 30, 40));
        sincronizar();
        assertThat(escada.padrao()).isFalse();
        assertThat(escada.npcAtributosPorRenascimento()).isEqualTo(30);
        assertThat(escada.npcBonusPorRenascimento()).isEqualTo(40);
        assertThat(resumoDaFicha().ameacaTotal()).isEqualTo(comOPadrao + 7);

        var volta = regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(null, null, true));
        sincronizar();
        assertThat(volta.padrao()).isTrue();
        assertThat(List.of(volta.ameacaPorRenascimento(), volta.ameacaPorAscensao(),
                volta.npcAtributosPorRenascimento(), volta.npcBonusPorRenascimento())).containsExactly(5, 2, 25, 20);
        assertThat(resumoDaFicha().ameacaTotal()).isEqualTo(comOPadrao);
    }

    @Test
    @DisplayName("Máximo 0 e 100 gravam, 101 recusa; nulo sai nulo no arquivo e acompanha as faces do dado")
    void maximoDaEtapa() {
        var limites = salvar(List.of(etapa(dado(4), 0), etapa(dado(4), 100)), null);
        assertThat(limites.renascimento()).extracting(RenascimentoRegra.Etapa::maximo).containsExactly(0, 100);
        assertThatThrownBy(() -> salvar(List.of(etapa(dado(4), 101)), null)).isInstanceOf(BusinessException.class);

        Long d4 = dado(4);
        assertThat(salvar(List.of(etapa(d4, null)), null).renascimento().get(0).maximo()).isEqualTo(4);
        var arquivo = objectMapper.readTree(objectMapper.writeValueAsString(exportImportService.exportar(jogo.getId())));
        assertThat(arquivo.get("regras").get("renascimento").get("renascimento").get(0).get("maximo").isNull()).isTrue();

        dadoRepository.findById(d4).orElseThrow().setNumeroFaces(6);
        sincronizar();
        assertThat(regra.doJogo(jogo.getId()).renascimento().get(0).maximo()).isEqualTo(6);
    }

    @Test
    @DisplayName("Voltar ao padrão leva junto a Glória e a prospecção, e padrao reflete qualquer um deles")
    void voltarAoPadraoInteiro() {
        for (EscadaRequest mudanca : List.of(
                new EscadaRequest(null, null, null, 15, null, null, null),
                new EscadaRequest(null, null, null, null, 0, null, null),
                new EscadaRequest(null, null, null, null, null, false, null),
                new EscadaRequest(null, null, null, null, null, null, false))) {
            var mudada = regrasJogoService.salvarEscada(jogo.getId(), mudanca);
            sincronizar();
            assertThat(mudada.padrao()).isFalse();

            var padrao = regrasJogoService.salvarEscada(jogo.getId(), new EscadaRequest(null, null, true));
            sincronizar();
            assertThat(padrao.padrao()).isTrue();
            assertThat(padrao.gloriaPorCiclo()).isEqualTo(10);
            assertThat(padrao.gloriaParaAscender()).isEqualTo(10);
            assertThat(padrao.ganhaCom20()).isTrue();
            assertThat(padrao.perdeNoFim()).isTrue();
        }
    }

    @Test
    @DisplayName("Arquivo com etapa nula é recusado com frase clara, sem gravar")
    void importarEtapaNula() {
        var arquivo = new br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.RenascimentoExport(
                null, Collections.singletonList(null), null, null, null, null);
        assertThatThrownBy(() -> regrasJogoService.importarEscada(jogo.getId(), arquivo))
                .isInstanceOf(BusinessException.class)
                .hasMessage("O arquivo tem uma etapa vazia na escada.");
    }

    private void importar(String arquivo) {
        exportImportService.importar(jogo.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
    }

    private RenascimentoRegra.Escada salvar(List<EscadaRequest.Etapa> renascimento,
                                            List<EscadaRequest.Etapa> ascensao) {
        var escada = regrasJogoService.salvarEscada(jogo.getId(),
                new EscadaRequest(renascimento, ascensao, null));
        sincronizar();
        return escada;
    }

    private static EscadaRequest.Etapa etapa(Long dadoId, Integer prospeccoes) {
        return new EscadaRequest.Etapa(dadoId, prospeccoes);
    }

    private Long dado(int faces) {
        return dadoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(d -> d.getNumeroFaces() == faces).findFirst().orElseThrow().getId();
    }

    private Ficha ficha() {
        return fichaRepository.findById(ficha.getId()).orElseThrow();
    }

    private Object versaoDaVida() {
        return entityManager.createQuery("select v.updatedAt from FichaVida v where v.ficha.id = :id")
                .setParameter("id", ficha.getId()).getSingleResult();
    }

    private void participar(Usuario usuario) {
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(usuario).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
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
