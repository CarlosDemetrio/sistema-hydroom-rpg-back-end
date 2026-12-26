package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.AptidaoRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.TipoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.AptidaoConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.VantagemExport;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.OperacaoInvalidaException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BonusConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Evento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.*;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@DisplayName("Propostas da IA: prévia, aplicar e desfazer")
class PropostaServiceIntegrationTest extends PropostaTestBase {

    @Autowired private AptidaoConfiguracaoService aptidoes;
    @Autowired private TipoAptidaoRepository tiposDeAptidao;

    private static final String JOGO_MUDOU = "O jogo mudou depois da prévia. Peça uma nova proposta.";

    @Autowired private BonusConfiguracaoService bonusService;
    @MockitoSpyBean private CanalEventos canal;
    @MockitoSpyBean private br.com.hydroom.rpg.fichacontrolador.service.FichaCalculationService calculo;

    // ===== PRÉVIA =====

    @Test
    @DisplayName("A prévia mostra os 2 registros e as 2 fichas, e no banco nada muda")
    void previaNaoDeixaRastro() {
        ficha("Um");
        ficha("Dois");
        var bonus = exportar().bonus().getFirst();
        ConfigExportResponse antes = exportar();
        List<Map<String, Object>> fichasAntes = numerosDasFichas();
        long versao = versao();
        Mockito.clearInvocations(canal);

        PropostaIa proposta = propor(
                op(ALTERAR, BONUS, bonus.nome(), "formulaBase", "7"),
                op(CRIAR, VANTAGEM, "Olhos de Águia", "nivelMaximo", 3, "formulaCusto", "2", "efeitos",
                        List.of(Map.of("tipoEfeito", "BONUS_DERIVADO", "bonusNome", bonus.sigla(), "valorFixo", 1))));

        assertThat(service.mudancas(proposta)).extracting(Comparacao.Mudanca::nomeDepois)
                .containsExactly(bonus.nome(), "Olhos de Águia");
        var alterado = service.mudancas(proposta).getFirst();
        assertThat(alterado.antes().path("formulaBase").asString("")).isEqualTo(texto(bonus.formulaBase()));
        assertThat(alterado.depois().path("formulaBase").asString()).isEqualTo("7");
        assertThat(service.mudancas(proposta).get(1).antes()).isNull();
        assertThat(proposta.getFichasAfetadas()).isEqualTo(2);
        assertThat(proposta.getStatus()).isEqualTo(StatusPropostaIa.PENDENTE);
        assertThat(proposta.getOrigemNome()).isEqualTo("Claude");
        assertThat(proposta.getUsuario().getId()).isEqualTo(mestre.getId());

        assertThat(exportar()).isEqualTo(antes);
        assertThat(numerosDasFichas()).isEqualTo(fichasAntes);
        assertThat(versao()).isEqualTo(versao);
        assertThat(avisos()).isEmpty();
    }

    @Test
    @DisplayName("Segunda operação inválida: número, campo e mensagem do serviço, e nada é gravado")
    void operacaoInvalida() {
        ConfigExportResponse antes = exportar();

        var recusa = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(
                op(CRIAR, GENERO, "Agênero"),
                op(CRIAR, BONUS, "Quebrado", "sigla", "QBR", "formulaBase", "XYZW + 1")));

        assertThat(recusa.getNumero()).isEqualTo(2);
        assertThat(recusa.getCampo()).isEqualTo("formulaBase");
        assertThat(recusa.getMotivo()).contains("XYZW");
        assertThat(recusa.getErrors()).containsKey("operacoes[2].formulaBase");
        assertThat(exportar()).isEqualTo(antes);
        assertThat(propostas()).isZero();
    }

    @Test
    @DisplayName("A validação do controller vale aqui, e o erro diz o campo da operação")
    void validacaoDoDto() {
        recusada(op(CRIAR, BONUS, "Sem sigla"), "sigla", "Sigla é obrigatória");
        recusada(op(CRIAR, GENERO, "x".repeat(51)), "nome", "50 caracteres");
        recusada(op(CRIAR, APTIDAO, "Sem tipo"), "tipoAptidaoNome", "obrigatório");
        recusada(op(CRIAR, VANTAGEM, "Nível torto", "nivelMaximo", "muitos", "formulaCusto", "1"),
                "nivelMaximo", "formato");
        recusada(op(CRIAR, VANTAGEM, "Efeito torto", "nivelMaximo", 1, "formulaCusto", "1", "efeitos",
                List.of(Map.of("tipoEfeito", "BONUS_VIDA"))), "efeitos[0]", "valor fixo");
    }

    @Test
    @DisplayName("Campo desconhecido é recusado com a lista dos aceitos, também dentro de um efeito")
    void campoDesconhecido() {
        var recusa = recusada(op(CRIAR, GENERO, "Agênero", "cor", "azul"), "cor", "desconhecido");
        assertThat(recusa.getComoCorrigir()).contains("nome", "descricao", "ordemExibicao").doesNotContain("jogoId");
        recusada(op(CRIAR, VANTAGEM, "V", "nivelMaximo", 1, "formulaCusto", "1", "efeitos",
                List.of(Map.of("tipoEfeito", "BONUS_VIDA", "bonusAlvoId", 1))), "efeitos[0].bonusAlvoId", "desconhecido");
    }

    @Test
    @DisplayName("Sigla repetida entre tipos diferentes é recusada, mesmo criada na própria proposta")
    void siglaRepetida() {
        var recusa = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(
                op(CRIAR, BONUS, "Primeiro", "sigla", "ZZQ"),
                op(CRIAR, VANTAGEM, "Segundo", "sigla", "ZZQ", "nivelMaximo", 1, "formulaCusto", "1")));

        assertThat(recusa.getNumero()).isEqualTo(2);
        assertThat(recusa.getCampo()).isEqualTo("sigla");
    }

    @Test
    @DisplayName("O nome de um registro de outro jogo não é encontrado")
    void nomeDeOutroJogo() {
        Long meu = jogoId;
        jogoId = novoJogo();
        aplicar(propor(op(CRIAR, GENERO, "Só do outro")));
        jogoId = meu;

        recusada(op(ALTERAR, GENERO, "Só do outro", "descricao", "x"), "nome", "Não existe");
        recusada(op(EXCLUIR, GENERO, "Só do outro"), "nome", "Não existe");
    }

    @Test
    @DisplayName("Lote vazio, grande demais ou que não muda nada é recusado")
    void loteInvalido() {
        assertThatThrownBy(this::propor).isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.propor(jogoId, "Claude", null, IntStream.range(0, 51)
                .mapToObj(i -> op(CRIAR, GENERO, "G" + i)).toList()))
                .isInstanceOf(ValidationException.class).hasMessageContaining("50")
                .hasMessageContaining("aplique cada uma antes de propor a próxima");
        var genero = exportar().generos().getFirst();
        assertThatThrownBy(() -> propor(op(ALTERAR, GENERO, genero.nome(), "ordemExibicao", genero.ordemExibicao())))
                .isInstanceOf(ValidationException.class).hasMessageContaining("Nada mudaria");
        assertThat(propostas()).isZero();
    }

    // ===== APLICAR =====

    @Test
    @DisplayName("Aplicar grava tudo, soma a versão uma vez, avisa uma vez e recalcula uma vez")
    void aplicarGravaTudo() {
        ficha("Um");
        ficha("Dois");
        long versao = versao();
        PropostaIa proposta = propor(
                op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL", "valorMinimo", 1, "valorMaximo", 20),
                op(CRIAR, BONUS, "Vigília", "sigla", "VGL", "formulaBase", "ZEL + 3"),
                op(CRIAR, TIPO_APTIDAO, "Ofício"),
                op(CRIAR, APTIDAO, "Forja", "tipoAptidaoNome", "ofício"));
        Mockito.clearInvocations(canal, calculo);

        PropostaIa aplicada = service.aplicar(proposta.getId(), false);

        assertThat(aplicada.getStatus()).isEqualTo(StatusPropostaIa.APLICADA);
        assertThat(aplicada.getAplicadaPor().getId()).isEqualTo(mestre.getId());
        assertThat(aplicada.getAplicadaEm()).isNotNull();
        assertThat(aplicada.getFichasAfetadas()).isEqualTo(2);
        assertThat(exportar().aptidoes()).anySatisfy(a -> {
            assertThat(a.nome()).isEqualTo("Forja");
            assertThat(a.tipoAptidaoNome()).isEqualTo("Ofício");
        });
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ficha_bonus fb JOIN bonus_config b ON b.id = fb.bonus_config_id "
                + "WHERE b.jogo_id = ? AND b.nome = 'Vigília' AND fb.base = 3", Long.class, jogoId)).isEqualTo(2);
        assertThat(versao()).isEqualTo(versao + 1);
        assertThat(avisos()).singleElement().satisfies(evento -> {
            assertThat(evento.tipo()).isEqualTo("regras");
            assertThat(evento.resumo()).isEqualTo("O Mestre, pela IA, mudou as regras do jogo");
        });
        assertThat(Mockito.mockingDetails(calculo).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("recalcularBonus")).count()).isEqualTo(2);

        assertThatThrownBy(() -> service.aplicar(proposta.getId(), false))
                .isInstanceOf(ConflictException.class).hasMessage("Esta proposta já foi aplicada.");
        assertThat(versao()).isEqualTo(versao + 1);
    }

    @Test
    @DisplayName("Ausente fica como está; nulo explícito limpa; campo obrigatório não se limpa")
    void ausenteENulo() {
        aplicar(propor(
                op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL", "descricao", "texto", "valorMinimo", 2, "valorMaximo", 20),
                op(CRIAR, CATEGORIA_VANTAGEM, "Raras", "cor", "#112233"),
                op(CRIAR, VANTAGEM, "Faro", "sigla", "FRO", "nivelMaximo", 2, "formulaCusto", "1", "categoriaNome", "Raras",
                        "efeitos", List.of(Map.of("tipoEfeito", "BONUS_VIDA", "valorFixo", 2)))));

        aplicar(propor(
                op(ALTERAR, ATRIBUTO, "zel", "valorMaximo", null, "descricao", null),
                op(ALTERAR, VANTAGEM, "FRO", "descricaoEfeito", "Cheira longe")));

        assertThat(exportar().atributos()).filteredOn(a -> a.nome().equals("Zelo")).singleElement().satisfies(a -> {
            assertThat(a.valorMinimo()).isEqualTo(2);
            assertThat(a.valorMaximo()).isNull();
            assertThat(a.descricao()).isNull();
        });
        assertThat(vantagem("Faro")).satisfies(v -> {
            assertThat(v.categoriaNome()).isEqualTo("Raras");
            assertThat(v.efeitos()).hasSize(1);
        });

        aplicar(propor(op(ALTERAR, VANTAGEM, "Faro", "categoriaNome", null, "sigla", null, "efeitos", null)));
        assertThat(vantagem("Faro")).satisfies(v -> {
            assertThat(v.categoriaNome()).isNull();
            assertThat(v.sigla()).isNull();
            assertThat(v.efeitos()).isEmpty();
        });
        recusada(op(ALTERAR, VANTAGEM, "Faro", "nivelMaximo", null), "nivelMaximo", "vazio");
    }

    @Test
    @DisplayName("Registro mudado entre a prévia e a aplicação: 409, nada gravado e a proposta não serve mais")
    void jogoMudou() {
        var bonus = exportar().bonus().getFirst();
        PropostaIa proposta = propor(op(CRIAR, GENERO, "Agênero"), op(ALTERAR, BONUS, bonus.nome(), "formulaBase", "7"));
        mudarDescricaoDoBonus(bonus.nome());
        ConfigExportResponse antes = exportar();
        long versao = versao();

        assertThatThrownBy(() -> service.aplicar(proposta.getId(), false))
                .isInstanceOf(ConflictException.class).hasMessage(JOGO_MUDOU);

        assertThat(exportar()).isEqualTo(antes);
        assertThat(versao()).isEqualTo(versao);
        assertThat(service.buscar(proposta.getId()).getStatus()).isEqualTo(StatusPropostaIa.FALHOU);
    }

    @Test
    @DisplayName("Resultado diferente do previsto desfaz tudo: 409")
    void resultadoDiferente() {
        PropostaIa proposta = propor(op(CRIAR, GENERO, "Agênero"));
        aplicar(propor(op(CRIAR, GENERO, "Passou na frente")));
        ConfigExportResponse antes = exportar();

        // A ordem de exibição prevista já foi ocupada
        assertThatThrownBy(() -> service.aplicar(proposta.getId(), false))
                .isInstanceOf(ConflictException.class).hasMessage(JOGO_MUDOU);
        assertThat(exportar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Exclusão só com confirmação; registro em uso, a mensagem de sempre")
    void exclusao() {
        String genero = exportar().generos().getFirst().nome();
        PropostaIa proposta = propor(op(EXCLUIR, GENERO, genero));

        assertThatThrownBy(() -> service.aplicar(proposta.getId(), false)).isInstanceOf(BusinessException.class);
        assertThat(service.buscar(proposta.getId()).getStatus()).isEqualTo(StatusPropostaIa.PENDENTE);
        service.aplicar(proposta.getId(), true);
        assertThat(exportar().generos()).extracting(ConfigExportResponse.GeneroExport::nome).doesNotContain(genero);

        aplicar(propor(op(CRIAR, TIPO_APTIDAO, "Ofício"), op(CRIAR, APTIDAO, "Forja", "tipoAptidaoNome", "Ofício")));
        Long id = jdbc.queryForObject("SELECT id FROM tipo_aptidao WHERE jogo_id = ? AND nome = 'Ofício'", Long.class, jogoId);
        String deHoje = org.assertj.core.api.Assertions.catchThrowable(() -> tipos.deletar(id)).getMessage();
        var recusa = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(op(EXCLUIR, TIPO_APTIDAO, "Ofício")));
        assertThat(recusa.getMotivo()).isEqualTo(deHoje);
    }

    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.TipoAptidaoConfiguracaoService tipos;

    @Test
    @DisplayName("Proposta vencida ou recusada não é aplicada")
    void vencidaOuRecusada() {
        PropostaIa vencida = propor(op(CRIAR, GENERO, "Agênero"));
        jdbc.update("UPDATE propostas_ia SET expira_em = ? WHERE id = ?",
                java.sql.Timestamp.valueOf(java.time.LocalDateTime.now().minusMinutes(1)), vencida.getId());
        assertThat(service.buscar(vencida.getId()).situacao()).isEqualTo(StatusPropostaIa.EXPIRADA);
        assertThatThrownBy(() -> service.aplicar(vencida.getId(), false)).hasMessageContaining("venceu");

        PropostaIa recusada = propor(op(CRIAR, GENERO, "Agênero"));
        assertThat(service.recusar(recusada.getId()).getStatus()).isEqualTo(StatusPropostaIa.RECUSADA);
        assertThatThrownBy(() -> service.aplicar(recusada.getId(), false)).hasMessageContaining("recusada");
    }

    // ===== DESFAZER =====

    @Test
    @DisplayName("Desfazer criação, alteração e exclusão volta ao antes idêntico")
    void desfazerVoltaAoAntes() {
        aplicar(propor(
                op(CRIAR, BONUS, "Vigília", "sigla", "VGL", "formulaBase", "2", "descricao", "guarda"),
                op(CRIAR, CATEGORIA_VANTAGEM, "Raras"),
                op(CRIAR, VANTAGEM, "Base", "nivelMaximo", 1, "formulaCusto", "1"),
                op(CRIAR, VANTAGEM, "Faro", "sigla", "FRO", "nivelMaximo", 2, "formulaCusto", "1", "categoriaNome", "Raras",
                        "efeitos", List.of(
                                Map.of("tipoEfeito", "BONUS_DERIVADO", "bonusNome", "VGL", "valorPorNivel", new BigDecimal("1.5")),
                                Map.of("tipoEfeito", "BONUS_VIDA", "valorFixo", 2)),
                        "preRequisitos", List.of(Map.of("tipo", "VANTAGEM", "vantagemNome", "Base", "nivelMinimo", 1)))));
        ConfigExportResponse antes = exportar();

        PropostaIa proposta = propor(
                op(CRIAR, CATEGORIA_VANTAGEM, "Novas"),
                op(CRIAR, INDOLE, "Volúvel"),
                op(ALTERAR, VANTAGEM, "Base", "categoriaNome", "Novas", "tipoVantagem", "INSOLITUS"),
                op(EXCLUIR, VANTAGEM, "Faro"),
                op(EXCLUIR, CATEGORIA_VANTAGEM, "Raras"),
                op(EXCLUIR, BONUS, "Vigília"),
                op(CRIAR, BONUS, "Herdeiro", "sigla", "VGL"));
        aplicar(proposta);
        assertThat(exportar()).isNotEqualTo(antes);

        PropostaIa desfazer = service.proporDesfazer(jogoId);
        assertThat(desfazer.getDesfazDe()).isEqualTo(proposta.getId());
        assertThat(exportar()).isNotEqualTo(antes);
        aplicar(desfazer);

        assertThat(exportar()).isEqualTo(antes);
        assertThat(service.buscar(proposta.getId()).getStatus()).isEqualTo(StatusPropostaIa.DESFEITA);
    }

    @Test
    @DisplayName("Requisito de renascimento e de ascensão: criar, aplicar e desfazer")
    void requisitoDeRenascimento() {
        ConfigExportResponse antes = exportar();

        PropostaIa proposta = propor(op(CRIAR, VANTAGEM, "Fênix", "nivelMaximo", 1, "formulaCusto", "1",
                "preRequisitos", List.of(Map.of("tipo", "RENASCIMENTO", "valorMinimo", 1),
                        Map.of("tipo", "ASCENSAO", "valorMinimo", 2))));
        aplicar(proposta);
        assertThat(vantagem("Fênix").preRequisitos())
                .extracting(p -> p.tipo().name() + " " + p.valorMinimo())
                .containsExactlyInAnyOrder("RENASCIMENTO 1", "ASCENSAO 2");

        aplicar(service.proporDesfazer(jogoId));
        assertThat(exportar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Renomear aparece como uma mudança só, sem listar quem cita o nome, e se desfaz")
    void renomear() {
        aplicar(propor(op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL"),
                op(CRIAR, VANTAGEM, "Faro", "nivelMaximo", 2, "formulaCusto", "1", "efeitos",
                        List.of(Map.of("tipoEfeito", "BONUS_ATRIBUTO", "atributoNome", "Zelo", "valorFixo", 1)))));
        ConfigExportResponse antes = exportar();

        PropostaIa soNome = propor(op(ALTERAR, ATRIBUTO, "Zelo", "nome", "Afinco"));
        assertThat(service.mudancas(soNome)).singleElement().satisfies(m -> {
            assertThat(m.nomeAntes()).isEqualTo("Zelo");
            assertThat(m.nomeDepois()).isEqualTo("Afinco");
        });

        aplicar(propor(op(ALTERAR, ATRIBUTO, "Zelo", "nome", "Afinco", "abreviacao", "AFC"),
                op(ALTERAR, VANTAGEM, "Faro", "efeitos",
                        List.of(Map.of("tipoEfeito", "BONUS_ATRIBUTO", "atributoNome", "Afinco", "valorFixo", 3))),
                op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL")));
        aplicar(service.proporDesfazer(jogoId));

        assertThat(exportar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Quem herda o nome de um excluído também volta ao antes")
    void herdarNome() {
        aplicar(propor(op(CRIAR, GENERO, "Um", "descricao", "primeiro"), op(CRIAR, GENERO, "Dois", "descricao", "segundo")));
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(EXCLUIR, GENERO, "Um"), op(ALTERAR, GENERO, "Dois", "nome", "Um")));
        aplicar(service.proporDesfazer(jogoId));

        assertThat(exportar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Registros que mudaram depois impedem de desfazer, e a mensagem diz quais")
    void desfazerDepoisDeOutraMudanca() {
        aplicar(propor(op(CRIAR, BONUS, "Vigília", "sigla", "VGL"), op(CRIAR, GENERO, "Agênero")));
        mudarDescricaoDoBonus("Vigília");

        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).isInstanceOf(ConflictException.class)
                .hasMessageContaining("Vigília").hasMessageNotContaining("Agênero");
    }

    @Test
    @DisplayName("O que nenhuma operação devolve não é desfeito pela metade")
    void desfazerIncompleto() {
        aplicar(propor(op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL")));
        Long atributo = jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND nome = 'Zelo'",
                Long.class, jogoId);
        Long dificuldade = jdbc.queryForObject("SELECT MIN(id) FROM npc_dificuldade_config WHERE jogo_id = ?",
                Long.class, jogoId);
        jdbc.update("INSERT INTO npc_dificuldade_atributo (npc_dificuldade_config_id, atributo_config_id, valor_base, "
                + "created_at, updated_at) VALUES (?, ?, 5, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)", dificuldade, atributo);

        PropostaIa proposta = propor(op(EXCLUIR, ATRIBUTO, "Zelo"));
        assertThat(service.mudancas(proposta)).extracting(Comparacao.Mudanca::tipo)
                .containsExactly("ATRIBUTO", "DIFICULDADE_NPC");
        aplicar(proposta);

        assertThatThrownBy(() -> service.proporDesfazer(jogoId))
                .isInstanceOf(ConflictException.class).hasMessageContaining("não voltariam");
    }

    @Test
    @DisplayName("Desfazer a exclusão de uma aptidão sem condição a recria como antes")
    void desfazerExclusaoDeAptidao() {
        aptidao("Malabares X");
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(EXCLUIR, APTIDAO, "Malabares X")));
        aplicar(service.proporDesfazer(jogoId));

        assertThat(exportar()).isEqualTo(antes);
    }

    @Test
    @DisplayName("Desfazer a exclusão de uma aptidão que tinha condições é recusado com o caminho")
    void desfazerExclusaoDeAptidaoComCondicoes() {
        aptidao("Malabares X", new AptidaoRequisitoRequest(0, TipoPreRequisito.NIVEL,
                null, null, null, null, null, null, 5));

        aplicar(propor(op(EXCLUIR, APTIDAO, "Malabares X")));

        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).isInstanceOf(ConflictException.class)
                .hasMessage("Esta aptidão tinha requisitos. Cadastre de novo na tela de Aptidões.");
    }

    @Test
    @DisplayName("Renomear o que uma condição de aptidão cita continua se desfazendo")
    void desfazerRenomearCitadoEmCondicao() {
        aplicar(propor(op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL")));
        Long zelo = jdbc.queryForObject("SELECT id FROM atributo_config WHERE jogo_id = ? AND nome = 'Zelo'",
                Long.class, jogoId);
        aptidao("Malabares X", new AptidaoRequisitoRequest(0, TipoPreRequisito.ATRIBUTO,
                null, null, null, null, zelo, null, 3));
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(ALTERAR, ATRIBUTO, "Zelo", "nome", "Afinco")));
        aplicar(service.proporDesfazer(jogoId));

        assertThat(exportar()).isEqualTo(antes);
    }

    private void aptidao(String nome, AptidaoRequisitoRequest... requisitos) {
        Long tipo = jdbc.queryForObject("SELECT MIN(id) FROM tipo_aptidao WHERE jogo_id = ?", Long.class, jogoId);
        aptidoes.criar(AptidaoConfig.builder().jogo(jogoRepository.findById(jogoId).orElseThrow())
                .tipoAptidao(tiposDeAptidao.findById(tipo).orElseThrow()).nome(nome).build(), List.of(requisitos));
    }

    @Test
    @DisplayName("Sem proposta aplicada não há o que desfazer")
    void nadaADesfazer() {
        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ===== ACESSO =====

    @Test
    @DisplayName("Jogador, Mestre de outro jogo e ex-Mestre não veem, não aplicam e não propõem")
    void acesso() {
        Long proposta = propor(op(CRIAR, GENERO, "Agênero")).getId();
        Usuario jogador = usuario("Jogador", "JOGADOR");
        participar(jogador, RoleJogo.JOGADOR);
        Usuario deOutro = usuario("Outro", "MESTRE");
        entrar(deOutro);
        novoJogo();

        for (Usuario fora : List.of(jogador, deOutro)) {
            semAcesso(fora, proposta);
        }
        jdbc.update("UPDATE jogo_participantes SET role = 'JOGADOR' WHERE jogo_id = ? AND usuario_id = ?",
                jogoId, mestre.getId());
        semAcesso(mestre, proposta);
        assertThat(jdbc.queryForObject("SELECT status FROM propostas_ia WHERE id = ?", String.class, proposta))
                .isEqualTo("PENDENTE");
    }

    @Test
    @DisplayName("Jogo excluído leva as propostas junto")
    void jogoExcluido() {
        Long proposta = propor(op(CRIAR, GENERO, "Agênero")).getId();
        jogoService.deletarJogo(jogoId);
        semAcesso(mestre, proposta);
    }

    private void semAcesso(Usuario usuario, Long proposta) {
        entrar(usuario);
        assertThatThrownBy(() -> service.buscar(proposta)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.aplicar(proposta, true)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.recusar(proposta)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.listar(jogoId, 0, 20)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.proporDesfazer(jogoId)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> propor(op(CRIAR, GENERO, "Invasor"))).isInstanceOf(ResourceNotFoundException.class);
    }

    // ===== APOIO =====

    private void aplicar(PropostaIa proposta) {
        service.aplicar(proposta.getId(), true);
    }

    private OperacaoInvalidaException recusada(OperacaoIa operacao, String campo, String trecho) {
        var recusa = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(operacao));
        assertThat(recusa).as("%s devia ser recusada", operacao).isNotNull();
        assertThat(recusa.getCampo()).isEqualTo(campo);
        assertThat(recusa.getMotivo()).containsIgnoringCase(trecho);
        return recusa;
    }

    private void mudarDescricaoDoBonus(String nome) {
        var atual = bonusService.listar(jogoId).stream().filter(b -> b.getNome().equals(nome)).findFirst().orElseThrow();
        atual.setDescricao("Mudou no site");
        bonusService.atualizar(atual.getId(), atual);
    }

    private VantagemExport vantagem(String nome) {
        return exportar().vantagens().stream().filter(v -> v.nome().equals(nome)).findFirst().orElseThrow();
    }

    private long propostas() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM propostas_ia", Long.class);
    }

    private List<Map<String, Object>> numerosDasFichas() {
        return jdbc.queryForList("SELECT fb.* FROM ficha_bonus fb JOIN fichas f ON f.id = fb.ficha_id "
                + "WHERE f.jogo_id = ? ORDER BY fb.id", jogoId);
    }

    /** Os avisos entregues ao canal. {@code enviar} não é público, daí a leitura pelo registro de chamadas. */
    private List<Evento> avisos() {
        return Mockito.mockingDetails(canal).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("enviar"))
                .flatMap(i -> Arrays.stream(i.getArguments()))
                .filter(Evento.class::isInstance).map(Evento.class::cast).toList();
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    @Test
    @DisplayName("Habilidade com classe, nível e evolução: criar, mudar e desfazer")
    void progressaoDeHabilidade() {
        ConfigExportResponse antes = exportar();
        aplicar(propor(op(CRIAR, HABILIDADE, "Zz Firme", "classes", List.of("Guerreiro"), "nivelMinimo", 1, "ordemExibicao", 901),
                op(CRIAR, HABILIDADE, "Zz Quebra", "classes", List.of("Guerreiro"), "nivelMinimo", 8,
                        "evoluiDe", "Zz Firme", "ordemExibicao", 902)));
        // Desfazer a criação tira a evolução antes da anterior
        aplicar(service.proporDesfazer(jogoId));
        assertThat(exportar()).isEqualTo(antes);
        aplicar(propor(op(CRIAR, HABILIDADE, "Zz Firme", "classes", List.of("Guerreiro"), "nivelMinimo", 1, "ordemExibicao", 911),
                op(CRIAR, HABILIDADE, "Zz Quebra", "classes", List.of("Guerreiro"), "nivelMinimo", 8,
                        "evoluiDe", "Zz Firme", "ordemExibicao", 912)));
        assertThat(habilidade("Zz Quebra").evoluiDe()).isEqualTo("Zz Firme");
        ConfigExportResponse criadas = exportar();

        aplicar(propor(op(ALTERAR, HABILIDADE, "Zz Quebra", "classes", null, "nivelMinimo", null, "evoluiDe", null)));
        assertThat(habilidade("Zz Quebra")).extracting("classes", "nivelMinimo", "evoluiDe")
                .containsExactly(List.of(), null, null);

        aplicar(service.proporDesfazer(jogoId));
        assertThat(exportar()).isEqualTo(criadas);
    }

    private br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.HabilidadeExport habilidade(String nome) {
        return exportar().habilidades().stream().filter(h -> h.nome().equals(nome)).findFirst().orElseThrow();
    }
}
