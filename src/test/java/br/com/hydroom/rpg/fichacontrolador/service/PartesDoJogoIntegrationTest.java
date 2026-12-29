package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.FichaItemController;
import br.com.hydroom.rpg.fichacontrolador.controller.RegrasJogoController;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RegrasJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaEstadoCombateResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.PresencaConfig;
import br.com.hydroom.rpg.fichacontrolador.model.IndoleConfig;
import br.com.hydroom.rpg.fichacontrolador.model.GeneroConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAptidao;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import tools.jackson.databind.ObjectMapper;
import org.springframework.security.access.AccessDeniedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    @Autowired private KitInicialFichaService kitService;
    @Autowired private EntityManager entityManager;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private FichaVidaService fichaVidaService;
    @Autowired private FichaResumoService fichaResumoService;
    @Autowired private FichaPreviewService fichaPreviewService;
    @Autowired private ProspeccaoService prospeccaoService;
    @Autowired private FichaVantagemService fichaVantagemService;
    @Autowired private FichaItemController fichaItemController;

    @Autowired private RegrasJogoController regrasJogoController;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportImportService;
    @Autowired private ObjectMapper objectMapper;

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
    @DisplayName("Jogo novo: tudo ligado, a linha das regras só traz as faixas de peso")
    void jogoNovoTudoLigado() {
        for (ParteDoJogo parte : ParteDoJogo.values()) {
            // Os Badalares são ferramenta opcional: nascem desligados
            assertThat(partes.ligada(jogo.getId(), parte)).as(parte.name()).isEqualTo(parte != ParteDoJogo.BADALARES && parte != ParteDoJogo.MESA_ONLINE);
        }
        assertThat(partes.doJogo(jogo.getId()).danoMembroAfetaVidaTotal()).isTrue();
        assertThat(regrasRepository.findByJogoId(jogo.getId()))
                .hasValueSatisfying(regras -> assertThat(regras.getPartesDesligadas()).isEmpty());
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

    @Test
    @DisplayName("Essência: some das leituras, não se mexe nas gravações e volta igual")
    void essencia() {
        povoar();
        AcaoSessaoRequest antiga = acao(TipoAcaoSessao.ESSENCIA, -1, null);
        fichaVidaService.aplicarAcoes(ficha.getId(), List.of(antiga));
        sincronizar();
        Foto foto = fotografar();
        int gravada = essenciaGravada();

        desligar(ParteDoJogo.ESSENCIA);

        var estado = estado();
        assertThat(estado.essenciaAtual()).isNull();
        assertThat(estado.essenciaTotal()).isNull();
        var resumo = resumo();
        assertThat(resumo.essenciaAtual()).isNull();
        assertThat(resumo.essenciaTotal()).isNull();
        assertThat(resumo.origens().essencia()).isNull();
        assertThat(preview().essencia()).isNull();

        String frase = "A essência está desligada neste jogo.";
        AcaoSessaoRequest gasto = acao(TipoAcaoSessao.ESSENCIA, -2, null);
        AcaoSessaoRequest dano = acao(TipoAcaoSessao.VIDA, -1, null);
        var desfazer = new AcaoSessaoRequest(UUID.randomUUID().toString(), TipoAcaoSessao.DESFAZER,
                null, null, antiga.id());
        var resposta = fichaVidaService.aplicarAcoes(ficha.getId(), List.of(gasto, desfazer, dano));
        sincronizar();
        assertThat(resposta.resultados()).extracting(r -> r.motivo()).containsExactly(frase, frase, null);
        assertThat(resposta.resultados().get(2).vida()).isEqualTo(-1);
        assertThat(essenciaGravada()).isEqualTo(gravada);

        fichaVidaService.atualizarVida(ficha.getId(), new AtualizarVidaRequest(null, 0, null));
        sincronizar();
        assertThat(essenciaGravada()).isEqualTo(gravada);
        fichaVidaService.aplicarAcoes(ficha.getId(), List.of(acao(TipoAcaoSessao.RESTAURAR, null, null)));
        sincronizar();
        assertThat(essenciaGravada()).isEqualTo(gravada);
        fichaVidaService.resetarEstado(ficha.getId());
        sincronizar();
        assertThat(essenciaGravada()).isEqualTo(gravada);

        ligar(ParteDoJogo.ESSENCIA);
        assertThat(estado().essenciaAtual()).isEqualTo(foto.estado().essenciaAtual());
        assertThat(resumo().essenciaTotal()).isEqualTo(foto.resumo().essenciaTotal());
        assertThat(preview().essencia()).isEqualTo(foto.preview().essencia());
    }

    @Test
    @DisplayName("Ameaça: sem número e sem origens; religar traz igual")
    void ameaca() {
        povoar();
        Foto foto = fotografar();

        desligar(ParteDoJogo.AMEACA);
        assertThat(resumo().ameacaTotal()).isNull();
        assertThat(preview().ameaca()).isNull();

        ligar(ParteDoJogo.AMEACA);
        assertThat(fotografar()).isEqualTo(foto);
    }

    @Test
    @DisplayName("Dano por membro: sem membros, o dano gravado fica")
    void danoPorMembro() {
        povoar();
        Foto foto = fotografar();
        Long membro = foto.estado().membros().get(0).membroCorpoConfigId();

        desligar(ParteDoJogo.DANO_MEMBRO);
        assertThat(estado().membros()).isEmpty();
        assertThat(preview().vida().membros()).isEmpty();
        fichaVidaService.atualizarVida(ficha.getId(), new AtualizarVidaRequest(
                null, null, List.of(new AtualizarVidaRequest.MembroVidaRequest(membro, 7))));
        sincronizar();

        ligar(ParteDoJogo.DANO_MEMBRO);
        assertThat(fotografar()).isEqualTo(foto);
    }

    @Test
    @DisplayName("Prospecção: listas vazias, escrita 422, dados guardados")
    void prospeccao() {
        povoar();
        Long dado = jdbc.queryForObject("SELECT MIN(dado_prospeccao_config_id) FROM ficha_prospeccao "
                + "WHERE ficha_id = ?", Long.class, ficha.getId());
        Long uso = prospeccaoService.usar(ficha.getId(), new UsarProspeccaoRequest(dado)).usoId();
        sincronizar();
        var quantidades = quantidadesDeProspeccao();

        desligar(ParteDoJogo.PROSPECCAO);
        assertThat(fichaVidaService.listarProspeccoes(ficha.getId())).isEmpty();
        assertThat(prospeccaoService.listarUsos(ficha.getId())).isEmpty();
        assertThat(prospeccaoService.listarPendentesJogo(jogo.getId())).isEmpty();
        String frase = "A prospecção está desligada neste jogo.";
        assertThatThrownBy(() -> fichaVidaService.atualizarProspeccao(ficha.getId(),
                new AtualizarProspeccaoRequest(dado, 9))).hasMessage(frase);
        assertThatThrownBy(() -> prospeccaoService.conceder(ficha.getId(),
                new ConcederProspeccaoRequest(dado, 1))).hasMessage(frase);
        assertThatThrownBy(() -> prospeccaoService.usar(ficha.getId(), new UsarProspeccaoRequest(dado)))
                .hasMessage(frase);
        assertThatThrownBy(() -> prospeccaoService.confirmar(ficha.getId(), uso)).hasMessage(frase);
        assertThatThrownBy(() -> prospeccaoService.reverter(ficha.getId(), uso)).hasMessage(frase);

        ligar(ParteDoJogo.PROSPECCAO);
        assertThat(quantidadesDeProspeccao()).isEqualTo(quantidades);
        assertThat(prospeccaoService.listarPendentesJogo(jogo.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Aptidões: somem, não travam a ficha e voltam com as mesmas bases")
    void aptidoes() {
        povoar();
        jdbc.update("UPDATE ficha_atributos SET base = 0 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_aptidoes SET base = 500 WHERE ficha_id = ?", ficha.getId());
        sincronizar();
        fichaService.recalcularFicha(ficha.getId());
        sincronizar();
        Foto foto = fotografar();
        Long aptidao = jdbc.queryForObject("SELECT MIN(aptidao_config_id) FROM ficha_aptidoes WHERE ficha_id = ?",
                Long.class, ficha.getId());
        var semMexer = new UpdateFichaRequest("Herói", null, null, null, null, null, null, null, null);
        desligar(ParteDoJogo.APTIDOES);
        assertThat(fichaService.listarAptidoes(ficha.getId())).isEmpty();
        assertThat(preview().aptidoes()).isEmpty();
        assertThat(resumo().pontosAptidaoDisponiveis()).isZero();
        assertThat(resumo().origens().aptidoes()).isEmpty();
        assertThatThrownBy(() -> fichaService.atualizarAptidoes(ficha.getId(),
                List.of(new AtualizarAptidaoRequest(aptidao, 1, null, null))))
                .hasMessage("As aptidões estão desligadas neste jogo.");
        fichaService.atualizar(ficha.getId(), semMexer);
        sincronizar();

        ligar(ParteDoJogo.APTIDOES);
        assertThat(resumo().pontosAptidaoDisponiveis()).isEqualTo(foto.resumo().pontosAptidaoDisponiveis());
        assertThat(fichaService.listarAptidoes(ficha.getId())).extracting(FichaAptidao::getBase)
                .containsOnly(500);
    }

    @Test
    @DisplayName("Aptidões desligadas: concluir não cobra os pontos de aptidão")
    void concluirSemConferirAptidao() {
        Ficha gravada = entityManager.find(Ficha.class, ficha.getId());
        gravada.setRaca(primeiro(Raca.class));
        gravada.setClasse(primeiro(ClassePersonagem.class));
        gravada.setGenero(primeiro(GeneroConfig.class));
        gravada.setIndole(primeiro(IndoleConfig.class));
        gravada.setPresenca(primeiro(PresencaConfig.class));
        sincronizar();
        jdbc.update("DELETE FROM raca_classes_permitidas");
        jdbc.update("UPDATE ficha_descricao_fisica SET altura = 170, idade = 25, descricao_olhos = 'castanhos', "
                + "descricao_cabelos = 'preto', fora_da_raca_liberado = TRUE WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_aptidoes SET base = 500 WHERE ficha_id = ?", ficha.getId());
        sincronizar();
        KitDeTeste.escolher(kitService, ficha.getId(), mestre.getId());
        sincronizar();
        assertThatThrownBy(() -> fichaService.completar(ficha.getId()))
                .hasMessageEndingWith("de aptidão.");
        sincronizar();

        desligar(ParteDoJogo.APTIDOES);

        assertThat(fichaService.completar(ficha.getId()).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    @Test
    @DisplayName("Dado dos testes: sem regras gravadas é d20 ligado; trocar grava sem recalcular")
    void dadoDosTestes() {
        jdbc.update("DELETE FROM regras_jogo WHERE jogo_id = ?", jogo.getId());
        sincronizar();
        assertThat(partes.doJogo(jogo.getId()).dadoTeste()).isEqualTo(20);
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.DADO_TESTE)).isTrue();
        marcarAmeaca();

        assertThat(trocarDado(12).dadoTeste()).isEqualTo(12);

        assertThat(regrasJogoService.buscar(jogo.getId()).dadoTeste()).isEqualTo(12);
        assertThat(ameacaGravada()).isEqualTo(999);
    }

    @Test
    @DisplayName("Dado fora de d4 a d20 é recusado sem gravar nada")
    void dadoRecusado() {
        for (int faces : List.of(7, 0, 100)) {
            assertThatThrownBy(() -> regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                    Map.of(ParteDoJogo.ESSENCIA, false), null, null, null, null, null, null, faces)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessage("Escolha um dado de d4 a d20.");
            sincronizar();
        }
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ESSENCIA)).isTrue();
        assertThat(partes.doJogo(jogo.getId()).dadoTeste()).isEqualTo(20);
    }

    @Test
    @DisplayName("Desligar o dado não recalcula; junto com outra parte recalcula")
    void desligarODado() {
        marcarAmeaca();
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.DADO_TESTE).personagens()).isZero();

        desligar(ParteDoJogo.DADO_TESTE);
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.DADO_TESTE)).isFalse();
        ligar(ParteDoJogo.DADO_TESTE);
        assertThat(ameacaGravada()).isEqualTo(999);

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.DADO_TESTE, false, ParteDoJogo.ESSENCIA, false), null));
        sincronizar();
        assertThat(ameacaGravada()).isNotEqualTo(999);
    }

    @Test
    @DisplayName("Jogador não troca o dado")
    void jogadorNaoTrocaODado() {
        autenticarComo(jogador);

        assertThatThrownBy(() -> regrasJogoController.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                null, null, null, null, null, null, null, 4)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Duplicar leva o dado")
    void duplicarLevaODado() {
        trocarDado(8);

        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();

        assertThat(partes.doJogo(copia).dadoTeste()).isEqualTo(8);
    }

    @Test
    @DisplayName("Exportar e importar leva o dado; arquivo antigo não muda o dado")
    void exportarEImportarODado() throws Exception {
        trocarDado(6);
        String arquivo = objectMapper.writeValueAsString(exportImportService.exportar(jogo.getId()));
        String antigo = arquivo.replace(",\"dadoTeste\":6", "");
        assertThat(antigo).isNotEqualTo(arquivo);
        trocarDado(10);

        exportImportService.importar(jogo.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        sincronizar();
        assertThat(partes.doJogo(jogo.getId()).dadoTeste()).isEqualTo(10);

        exportImportService.importar(jogo.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        assertThat(partes.doJogo(jogo.getId()).dadoTeste()).isEqualTo(6);
    }

    @Test
    @DisplayName("Rolar dados: sem regras gravadas é ligada; desligar grava sem recalcular")
    void rolarDados() {
        jdbc.update("DELETE FROM regras_jogo WHERE jogo_id = ?", jogo.getId());
        sincronizar();
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ROLAR_DADOS)).isTrue();
        marcarAmeaca();

        desligar(ParteDoJogo.ROLAR_DADOS);
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ROLAR_DADOS)).isFalse();
        ligar(ParteDoJogo.ROLAR_DADOS);
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.ROLAR_DADOS, false, ParteDoJogo.DADO_TESTE, false), null));
        sincronizar();

        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ROLAR_DADOS)).isFalse();
        assertThat(ameacaGravada()).isEqualTo(999);
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.ROLAR_DADOS).personagens()).isZero();
    }

    @Test
    @DisplayName("Rolar dados junto com outra parte recalcula")
    void rolarDadosComOutraParte() {
        marcarAmeaca();

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.ROLAR_DADOS, false, ParteDoJogo.ESSENCIA, false), null));
        sincronizar();

        assertThat(ameacaGravada()).isNotEqualTo(999);
    }

    @Test
    @DisplayName("Jogador não desliga rolar dados")
    void jogadorNaoDesligaRolarDados() {
        autenticarComo(jogador);

        assertThatThrownBy(() -> regrasJogoController.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.ROLAR_DADOS, false), null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Rolar dados desligado vai na cópia e no arquivo; arquivo antigo deixa ligada")
    void rolarDadosNaCopiaENoArquivo() throws Exception {
        desligar(ParteDoJogo.ROLAR_DADOS);
        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();
        assertThat(partes.ligada(copia, ParteDoJogo.ROLAR_DADOS)).isFalse();

        String arquivo = objectMapper.writeValueAsString(exportImportService.exportar(jogo.getId()));
        String antigo = arquivo.replace("\"ROLAR_DADOS\"", "");
        assertThat(antigo).isNotEqualTo(arquivo);
        ligar(ParteDoJogo.ROLAR_DADOS);

        exportImportService.importar(jogo.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ROLAR_DADOS)).isFalse();

        exportImportService.importar(jogo.getId(), objectMapper.readValue(antigo, ConfigImportRequest.class));
        sincronizar();
        assertThat(partes.ligada(jogo.getId(), ParteDoJogo.ROLAR_DADOS)).isTrue();
    }

    @Test
    @DisplayName("Regras do jogador: sem linha de regras, tudo como sempre foi")
    void regrasDoJogadorSemLinha() {
        jdbc.update("DELETE FROM regras_jogo WHERE jogo_id = ?", jogo.getId());
        sincronizar();

        var regras = regrasJogoService.buscar(jogo.getId());

        assertThat(regras.jogadorRedistribuiPontos()).isTrue();
        assertThat(regras.modoPegarItem()).isEqualTo(ModoPegarItem.LIVRE);
        assertThat(regras.jogadorSomaDinheiro()).isTrue();
        assertThat(regras.jogadorCuraTudo()).isTrue();
        assertThat(regras.jogadorVeItensDoMestre()).isTrue();
        assertThat(regras.numeroSorteTravado()).isFalse();
    }

    @Test
    @DisplayName("Regras do jogador: jogo novo não redistribui pontos nem vê os itens do Mestre")
    void regrasDoJogadorNoJogoNovo() {
        var regras = regrasJogoService.buscar(jogo.getId());

        assertThat(regras.jogadorRedistribuiPontos()).isFalse();
        assertThat(regras.modoPegarItem()).isEqualTo(ModoPegarItem.LIVRE);
        assertThat(regras.jogadorSomaDinheiro()).isTrue();
        assertThat(regras.jogadorCuraTudo()).isTrue();
        assertThat(regras.jogadorVeItensDoMestre()).isFalse();
        assertThat(regras.numeroSorteTravado()).isFalse();
    }

    @Test
    @DisplayName("Regras do jogador: cada escolha grava sozinha e não recalcula ficha")
    void regrasDoJogadorGravamSemRecalcular() {
        marcarAmeaca();

        assertThat(gravarRegrasDoJogador(true, null, null, null, null, null).jogadorRedistribuiPontos()).isTrue();
        assertThat(gravarRegrasDoJogador(null, ModoPegarItem.PAGANDO, null, null, null, null).modoPegarItem())
                .isEqualTo(ModoPegarItem.PAGANDO);
        assertThat(gravarRegrasDoJogador(null, null, false, null, null, null).jogadorSomaDinheiro()).isFalse();
        assertThat(gravarRegrasDoJogador(null, null, null, false, null, null).jogadorCuraTudo()).isFalse();
        assertThat(gravarRegrasDoJogador(null, null, null, null, true, null).jogadorVeItensDoMestre()).isTrue();
        assertThat(gravarRegrasDoJogador(null, null, null, null, null, true).numeroSorteTravado()).isTrue();

        var relido = regrasJogoService.buscar(jogo.getId());
        assertThat(relido.jogadorRedistribuiPontos()).isTrue();
        assertThat(relido.modoPegarItem()).isEqualTo(ModoPegarItem.PAGANDO);
        assertThat(relido.jogadorSomaDinheiro()).isFalse();
        assertThat(relido.jogadorCuraTudo()).isFalse();
        assertThat(relido.jogadorVeItensDoMestre()).isTrue();
        assertThat(relido.numeroSorteTravado()).isTrue();
        assertThat(ameacaGravada()).isEqualTo(999);
    }

    private RegrasJogoResponse gravarRegrasDoJogador(Boolean redistribui, ModoPegarItem modo, Boolean soma,
                                                     Boolean cura, Boolean veItens, Boolean sorte) {
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null,
                redistribui, modo, soma, cura, veItens, sorte));
        sincronizar();
        return regrasJogoService.buscar(jogo.getId());
    }

    private RegrasJogoResponse trocarDado(int faces) {
        var resposta = regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                null, null, null, null, null, null, null, faces));
        sincronizar();
        return resposta;
    }

    /** Valor que o recálculo apagaria. */
    private void marcarAmeaca() {
        jdbc.update("UPDATE ficha_ameaca SET total = 999 WHERE ficha_id = ?", ficha.getId());
        sincronizar();
    }

    private int ameacaGravada() {
        return jdbc.queryForObject("SELECT total FROM ficha_ameaca WHERE ficha_id = ?",
                Integer.class, ficha.getId());
    }

    private <T> T primeiro(Class<T> tipo) {
        return entityManager.createQuery("from " + tipo.getSimpleName() + " c where c.jogo.id = :jogo order by c.id", tipo)
                .setParameter("jogo", jogo.getId()).setMaxResults(1).getSingleResult();
    }

    @Test
    @DisplayName("Aptidões desligadas: pré-requisito de aptidão conta como atendido")
    void preRequisitoDeAptidao() {
        VantagemConfig vantagem = VantagemConfig.builder().jogo(jogo).nome("Só para peritos")
                .formulaCusto("0").nivelMaximo(1).ordemExibicao(999).build();
        entityManager.persist(vantagem);
        Long aptidao = jdbc.queryForObject("SELECT MIN(aptidao_config_id) FROM ficha_aptidoes WHERE ficha_id = ?",
                Long.class, ficha.getId());
        entityManager.persist(VantagemPreRequisito.builder().vantagem(vantagem).tipo(TipoPreRequisito.APTIDAO)
                .aptidao(entityManager.getReference(
                        br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig.class, aptidao))
                .valorMinimo(50).build());
        sincronizar();
        assertThatThrownBy(() -> fichaVantagemService.comprar(ficha.getId(), vantagem.getId()))
                .isInstanceOf(ValidationException.class);
        sincronizar();

        desligar(ParteDoJogo.APTIDOES);

        assertThat(fichaVantagemService.comprar(ficha.getId(), vantagem.getId())).isNotNull();
    }

    @Test
    @DisplayName("Peso e carga: inventário sem peso nem sobrecarga")
    void pesoECarga() {
        povoar();
        inserirItem(null, "Bigorna", 900, null);
        var antes = fichaItemController.listarInventario(ficha.getId()).getBody();
        assertThat(antes.pesoTotal()).isEqualByComparingTo(BigDecimal.valueOf(900));

        desligar(ParteDoJogo.PESO_CARGA);
        var sem = fichaItemController.listarInventario(ficha.getId()).getBody();
        assertThat(sem.pesoTotal()).isNull();
        assertThat(sem.capacidadeCarga()).isNull();
        assertThat(sem.sobrecarregado()).isFalse();
        assertThat(sem.inventario()).allSatisfy(item -> {
            assertThat(item.peso()).isNull();
            assertThat(item.pesoEfetivo()).isNull();
        });

        ligar(ParteDoJogo.PESO_CARGA);
        assertThat(fichaItemController.listarInventario(ficha.getId()).getBody()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Desgaste desligado: item com durabilidade 0 equipado soma o bônus; religar tira")
    void durabilidade() {
        Long config = jdbc.queryForObject("SELECT MIN(id) FROM item_configs WHERE jogo_id = ?",
                Long.class, jogo.getId());
        Long bonus = jdbc.queryForObject("SELECT MIN(bonus_config_id) FROM ficha_bonus WHERE ficha_id = ?",
                Long.class, ficha.getId());
        jdbc.update("DELETE FROM item_efeitos WHERE item_config_id = ?", config);
        jdbc.update("INSERT INTO item_efeitos (item_config_id, tipo_efeito, bonus_alvo_id, valor_fixo) "
                + "VALUES (?, 'BONUS_DERIVADO', ?, 7)", config, bonus);
        Long item = inserirItem(config, "Anel gasto", 1, 0);
        jdbc.update("UPDATE ficha_itens SET equipado = true WHERE id = ?", item);
        sincronizar();
        fichaService.recalcularFicha(ficha.getId());
        sincronizar();
        assertThat(bonusDeItens(bonus)).isZero();

        desligar(ParteDoJogo.DURABILIDADE);
        assertThat(bonusDeItens(bonus)).isEqualTo(7);
        assertThat(preview().bonus()).anySatisfy(b -> assertThat(b.itens()).isEqualTo(7));
        assertThat(fichaItemController.listarInventario(ficha.getId()).getBody().equipados())
                .allSatisfy(i -> {
                    assertThat(i.duracaoAtual()).isNull();
                    assertThat(i.duracaoPadrao()).isNull();
                });
        assertThatThrownBy(() -> fichaItemController.ajustarDurabilidade(ficha.getId(), item,
                new FichaItemDuracaoRequest(1, false)))
                .hasMessage("O desgaste dos itens está desligado neste jogo.");
        fichaItemController.desequiparItem(ficha.getId(), item);
        fichaItemController.equiparItem(ficha.getId(), item);
        sincronizar();

        ligar(ParteDoJogo.DURABILIDADE);
        assertThat(bonusDeItens(bonus)).isZero();
        assertThat(jdbc.queryForObject("SELECT duracao_atual FROM ficha_itens WHERE id = ?",
                Integer.class, item)).isZero();
    }

    private record Foto(FichaEstadoCombateResponse estado, FichaResumoResponse resumo,
                        FichaPreviewResponse preview) {}

    private Foto fotografar() {
        return new Foto(estado(), resumo(), preview());
    }

    private FichaEstadoCombateResponse estado() {
        sincronizar();
        return fichaVidaService.getEstadoCombate(ficha.getId());
    }

    private FichaResumoResponse resumo() {
        sincronizar();
        return fichaResumoService.getResumoComOrigens(ficha.getId());
    }

    private FichaPreviewResponse preview() {
        sincronizar();
        return fichaPreviewService.simular(ficha.getId(), new FichaPreviewRequest(null, null, null));
    }

    /** Ficha com número em todas as partes. */
    private void povoar() {
        jdbc.update("UPDATE ficha_atributos SET base = 5 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_aptidoes SET base = 1 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_ameaca SET outros = 2 WHERE ficha_id = ?", ficha.getId());
        sincronizar();
        fichaService.recalcularFicha(ficha.getId());
        sincronizar();
        jdbc.update("UPDATE ficha_vida_membros SET dano_recebido = 1 WHERE ficha_id = ?", ficha.getId());
        jdbc.update("UPDATE ficha_prospeccao SET quantidade = 2 WHERE ficha_id = ?", ficha.getId());
        sincronizar();
    }

    private AcaoSessaoRequest acao(TipoAcaoSessao tipo, Integer valor, Long membro) {
        return new AcaoSessaoRequest(UUID.randomUUID().toString(), tipo, valor, membro, null);
    }

    private int essenciaGravada() {
        return jdbc.queryForObject("SELECT essencia_atual FROM ficha_essencia WHERE ficha_id = ?",
                Integer.class, ficha.getId());
    }

    private List<Integer> quantidadesDeProspeccao() {
        return jdbc.queryForList("SELECT quantidade FROM ficha_prospeccao WHERE ficha_id = ? ORDER BY id",
                Integer.class, ficha.getId());
    }

    private int bonusDeItens(Long bonusConfigId) {
        sincronizar();
        return jdbc.queryForObject("SELECT itens FROM ficha_bonus WHERE ficha_id = ? AND bonus_config_id = ?",
                Integer.class, ficha.getId(), bonusConfigId);
    }

    private Long inserirItem(Long config, String nome, int peso, Integer duracao) {
        jdbc.update("INSERT INTO ficha_itens (ficha_id, item_config_id, nome, equipado, quantidade, peso, "
                + "duracao_atual, adicionado_por, created_at, updated_at) VALUES (?, ?, ?, false, 1, ?, ?, "
                + "'teste', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", ficha.getId(), config, nome, peso, duracao);
        sincronizar();
        return jdbc.queryForObject("SELECT MAX(id) FROM ficha_itens WHERE ficha_id = ?", Long.class, ficha.getId());
    }

    private void ligar(ParteDoJogo parte) {
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(Map.of(parte, true), null));
        sincronizar();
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
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
