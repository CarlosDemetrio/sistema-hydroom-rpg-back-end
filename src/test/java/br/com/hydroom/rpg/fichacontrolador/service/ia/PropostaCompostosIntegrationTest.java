package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarAtributoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConcederXpRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarAnotacaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.ClasseExport;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.ItemExport;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.RacaExport;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.OperacaoInvalidaException;
import br.com.hydroom.rpg.fichacontrolador.mapper.PropostaIaMapper;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoAnotacao;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.repository.RaridadeItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.FichaAnotacaoService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaItemService;
import br.com.hydroom.rpg.fichacontrolador.service.RegrasJogoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.*;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

@DisplayName("Propostas da IA: classe, raça, item, habilidade e NPC")
class PropostaCompostosIntegrationTest extends PropostaTestBase {

    @Autowired private PropostaIaMapper mapper;
    @Autowired private RegrasJogoService regras;
    @Autowired private FichaItemService itens;
    @Autowired private FichaAnotacaoService anotacoes;
    @Autowired private RaridadeItemConfigRepository raridades;

    @Test
    @DisplayName("Atributo e raça com bônus nele, na mesma proposta: aplica os dois ligados e desfaz os dois")
    void atributoERacaJuntos() {
        ConfigExportResponse antes = exportar();

        aplicar(propor(
                op(CRIAR, ATRIBUTO, "Zelo", "abreviacao", "ZEL"),
                op(CRIAR, RACA, "Vigilante", "bonusAtributos", List.of(Map.of("atributoNome", "Zelo", "bonus", 2)))));

        assertThat(raca("Vigilante").bonusAtributos())
                .extracting(b -> b.atributoNome() + " " + b.bonus()).containsExactly("Zelo 2");

        desfazer();

        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Alterar a raça sem mandar os bônus mantém os bônus; lista enviada substitui a lista")
    void racaAlterada() {
        var atributos = exportar().atributos();
        aplicar(propor(op(CRIAR, RACA, "Vigilante",
                "bonusAtributos", List.of(Map.of("atributoNome", atributos.get(0).nome(), "bonus", 2)),
                "aparencia", Map.of("alturaMin", 100, "alturaMax", 200, "coresOlhos", List.of("Verde")))));

        aplicar(propor(op(ALTERAR, RACA, "Vigilante", "descricao", "Não dorme")));

        assertThat(raca("Vigilante").bonusAtributos()).hasSize(1);
        assertThat(raca("Vigilante").aparencia().alturaMax()).isEqualTo(200);
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(ALTERAR, RACA, "Vigilante",
                "bonusAtributos", List.of(Map.of("atributoNome", atributos.get(1).nome(), "bonus", -1)),
                "aparencia", null)));

        assertThat(raca("Vigilante").bonusAtributos())
                .extracting(b -> b.atributoNome() + " " + b.bonus()).containsExactly(atributos.get(1).nome() + " -1");
        assertThat(raca("Vigilante").aparencia().alturaMax()).isNull();

        desfazer();
        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Classe com todas as listas: cria, renomeia sem mexer na raça, exclui e o desfazer traz tudo de volta")
    void classeInteira() {
        var bonus = exportar().bonus().getFirst();
        var aptidao = exportar().aptidoes().getFirst();
        aplicar(propor(
                op(CRIAR, RARIDADE, "Rara da sentinela", "cor", "#123456", "ordemExibicao", 90,
                        "podeJogadorAdicionar", true),
                op(CRIAR, TIPO_ITEM, "Lanterna", "categoria", "FERRAMENTA", "ordemExibicao", 90),
                op(CRIAR, ITEM, "Lanterna de vigia", "raridadeNome", "Rara da sentinela", "tipoNome", "Lanterna",
                        "peso", 1, "nivelMinimo", 1, "ordemExibicao", 90),
                op(CRIAR, VANTAGEM, "Olho aberto", "nivelMaximo", 1, "formulaCusto", "1"),
                op(CRIAR, CLASSE, "Sentinela",
                        "bonus", List.of(Map.of("bonusNome", bonus.nome(), "valorPorNivel", 1.5)),
                        "aptidaoBonus", List.of(Map.of("aptidaoNome", aptidao.nome(), "bonus", 3)),
                        "pontos", List.of(Map.of("nivel", 1, "pontosAtributo", 2, "pontosVantagem", 1)),
                        "vantagensPreDefinidas", List.of(Map.of("nivel", 1, "vantagemNome", "Olho aberto")),
                        "equipamentosIniciais",
                        List.of(Map.of("itemNome", "Lanterna de vigia", "obrigatorio", true, "quantidade", 2))),
                op(CRIAR, RACA, "Vigilante", "classesPermitidas", List.of("Sentinela"))));

        ClasseExport criada = classe("Sentinela");
        assertThat(criada.bonus()).hasSize(1);
        assertThat(criada.aptidaoBonus()).hasSize(1);
        assertThat(criada.pontos()).hasSize(1);
        assertThat(criada.vantagensPreDefinidas()).hasSize(1);
        assertThat(criada.equipamentosIniciais()).extracting(e -> e.quantidade()).containsExactly(2);
        assertThat(raca("Vigilante").classesPermitidas()).containsExactly("Sentinela");

        PropostaIa renomeia = propor(op(ALTERAR, CLASSE, "Sentinela", "nome", "Atalaia"));
        assertThat(service.mudancas(renomeia)).extracting(Comparacao.Mudanca::tipo).containsExactly("CLASSE");
        aplicar(renomeia);

        ConfigExportResponse antes = exportar();
        aplicar(propor(op(ALTERAR, RACA, "Vigilante", "classesPermitidas", List.of()),
                op(EXCLUIR, CLASSE, "Atalaia")));
        assertThat(exportar().classes()).extracting(ClasseExport::nome).doesNotContain("Atalaia");

        desfazer();
        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Vantagem que exige bônus: a proposta cria o requisito e desfaz")
    void vantagemExigeBonus() {
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(CRIAR, VANTAGEM, "Olho aberto", "nivelMaximo", 1, "formulaCusto", "1",
                "preRequisitos", List.of(Map.of("tipo", "BONUS", "bonusNome", "Raciocínio", "valorMinimo", 5)))));

        assertThat(exportar().vantagens()).filteredOn(v -> v.nome().equals("Olho aberto")).singleElement()
                .satisfies(v -> assertThat(v.preRequisitos())
                        .extracting(p -> p.tipo() + " " + p.bonusNome() + " " + p.valorMinimo())
                        .containsExactly("BONUS Raciocínio 5"));

        desfazer();
        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Marcar só por item numa vantagem que nunca teve a marca pode ser desfeito")
    void soDeItemDesfaz() {
        aplicar(propor(op(CRIAR, VANTAGEM, "Olho aberto", "nivelMaximo", 1, "formulaCusto", "1")));
        ConfigExportResponse antes = exportar();
        assertThat(antes.vantagens()).filteredOn(v -> v.nome().equals("Olho aberto"))
                .singleElement().satisfies(v -> assertThat(v.soDeItem()).isNotEqualTo(Boolean.TRUE));

        aplicar(propor(op(ALTERAR, VANTAGEM, "Olho aberto", "soDeItem", true)));
        desfazer();

        assertThat(exportar().vantagens()).filteredOn(v -> v.nome().equals("Olho aberto"))
                .singleElement().satisfies(v -> assertThat(v.soDeItem()).isNotEqualTo(Boolean.TRUE));
    }

    @Test
    @DisplayName("Item com efeitos e requisitos: alterar e desfazer voltam ao que era")
    void itemComListas() {
        var atributo = exportar().atributos().getFirst();
        var existente = exportar().itens().getFirst();
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(ALTERAR, ITEM, existente.nome(),
                "efeitos", List.of(Map.of("tipoEfeito", "BONUS_ATRIBUTO", "atributoNome", atributo.nome(), "valorFixo", 2)),
                "requisitos", List.of(Map.of("tipo", "NIVEL", "valorMinimo", 3)),
                "descricao", "Afiada")));

        ItemExport alterado = item(existente.nome());
        assertThat(alterado.efeitos()).extracting(e -> e.atributoNome()).containsExactly(atributo.nome());
        assertThat(alterado.requisitos()).extracting(r -> r.valorMinimo()).containsExactly(3);
        assertThat(alterado.valor()).isEqualTo(existente.valor());
        assertThat(alterado.duracaoPadrao()).isEqualTo(existente.duracaoPadrao());

        desfazer();
        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Parte desligada recusa o item e a habilidade que dependem dela, com a mensagem de sempre")
    void parteDesligada() {
        desligar(ParteDoJogo.DURABILIDADE, ParteDoJogo.HABILIDADES);
        var existente = exportar().itens().getFirst();
        ConfigExportResponse antes = exportar();

        var item = catchThrowableOfType(OperacaoInvalidaException.class,
                () -> propor(op(ALTERAR, ITEM, existente.nome(), "duracaoPadrao", 10)));
        var habilidade = catchThrowableOfType(OperacaoInvalidaException.class,
                () -> propor(op(CRIAR, HABILIDADE, "Sopro", "ordemExibicao", 1)));

        assertThat(item.getMotivo()).isEqualTo(ParteDoJogo.DURABILIDADE.getRecusa());
        assertThat(item.getCampo()).isEqualTo("duracaoPadrao");
        assertThat(habilidade.getMotivo()).isEqualTo(ParteDoJogo.HABILIDADES.getRecusa());
        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Habilidade: cria, altera sem perder o custo e desfaz")
    void habilidade() {
        aplicar(propor(op(CRIAR, HABILIDADE, "Sopro", "ordemExibicao", 1, "custoEssencia", 3)));
        ConfigExportResponse antes = exportar();

        aplicar(propor(op(ALTERAR, HABILIDADE, "Sopro", "danoEfeito", "2d6")));

        assertThat(exportar().habilidades()).filteredOn(h -> h.nome().equals("Sopro"))
                .extracting(h -> h.custoEssencia()).containsExactly(3);
        desfazer();
        assertThat(exportar()).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(antes);
    }

    @Test
    @DisplayName("Nome de personagem de jogador não é NPC: não encontrado, e a ficha fica como está")
    void fichaDeJogadorFicaFora() {
        Long ficha = ficha("Aldren");
        var antes = linhaDaFicha(ficha);

        for (OperacaoIa operacao : List.of(op(ALTERAR, NPC, "Aldren", "descricao", "x"), op(EXCLUIR, NPC, "Aldren"))) {
            var recusa = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(operacao));
            assertThat(recusa.getMotivo()).contains("Não existe NPC 'Aldren'");
        }
        assertThat(linhaDaFicha(ficha)).isEqualTo(antes);
    }

    @Test
    @DisplayName("NPC: cria com raça e classe pelo nome, altera, desfaz a alteração e desfaz a criação")
    void npc() {
        aplicar(propor(op(CRIAR, RACA, "Vigilante"), op(CRIAR, CLASSE, "Sentinela"), op(CRIAR, NPC, "Capitã Mira",
                "racaNome", "Vigilante", "classeNome", "Sentinela", "descricao", "Guarda o portão")));
        assertThat(npcs()).containsExactly("Capitã Mira|Vigilante|Sentinela|Guarda o portão|false");

        aplicar(propor(op(ALTERAR, NPC, "Capitã Mira", "nome", "Mira", "visivelGlobalmente", true,
                "descricao", null)));
        assertThat(npcs()).containsExactly("Mira|Vigilante|Sentinela||true");

        desfazer();
        assertThat(npcs()).containsExactly("Capitã Mira|Vigilante|Sentinela|Guarda o portão|false");
    }

    @Test
    @DisplayName("Nome de NPC repetido pede que o Mestre renomeie")
    void npcRepetido() {
        aplicar(propor(op(CRIAR, NPC, "Guarda")));

        var recusa = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(op(CRIAR, NPC, "guarda")));
        assertThat(recusa.getComoCorrigir()).contains("renomeie");

        fichaService.criar(new CreateFichaRequest(jogoId, "Guarda", null, null, null, null, null, null, true));
        var ambiguo = catchThrowableOfType(OperacaoInvalidaException.class, () -> propor(op(EXCLUIR, NPC, "Guarda")));
        assertThat(ambiguo.getComoCorrigir()).contains("renomeie");
    }

    @Test
    @DisplayName("Excluir NPC avisa antes que não dá para desfazer, e o desfazer recusa")
    void npcExcluidoNaoVolta() {
        aplicar(propor(op(CRIAR, NPC, "Guarda")));

        PropostaIa exclusao = propor(op(EXCLUIR, NPC, "Guarda"));

        assertThat(mapper.toResponse(exclusao, 0).avisos()).singleElement().asString()
                .contains("Guarda", "não pode ser desfeita");
        service.aplicar(exclusao.getId(), true);
        assertThat(npcs()).isEmpty();
        assertThatThrownBy(() -> service.proporDesfazer(jogoId))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Guarda");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"XP", "item", "anotação", "ponto em atributo"})
    @DisplayName("Desfazer a criação de NPC é recusado se o Mestre mexeu nele depois")
    void npcMexidoNaoDesfaz(String mudanca) {
        aplicar(propor(op(CRIAR, NPC, "Guarda"), op(CRIAR, NPC, "Vigia")));
        mexer(mudanca, "Guarda");

        assertThatThrownBy(() -> service.proporDesfazer(jogoId))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Guarda")
                .hasMessageNotContaining("Vigia");
        assertThat(npcs()).hasSize(2);
    }

    @Test
    @DisplayName("Mexer no NPC depois de propor o desfazer também impede a aplicação")
    void npcMexidoEntreProporEAplicar() {
        aplicar(propor(op(CRIAR, NPC, "Guarda")));
        PropostaIa desfazer = service.proporDesfazer(jogoId);
        mexer("XP", "Guarda");

        assertThatThrownBy(() -> aplicar(desfazer))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Guarda");
        assertThat(npcs()).hasSize(1);
    }

    @Test
    @DisplayName("NPC que ninguém mexeu, com raça e classe, é desfeito")
    void npcIntocadoDesfaz() {
        aplicar(propor(op(CRIAR, RACA, "Vigilante"), op(CRIAR, CLASSE, "Sentinela")));
        aplicar(propor(op(CRIAR, NPC, "Guarda", "racaNome", "Vigilante", "classeNome", "Sentinela",
                "descricao", "No portão", "visivelGlobalmente", true)));

        desfazer();

        assertThat(npcs()).isEmpty();
    }

    // ===== apoio =====

    private void mexer(String mudanca, String nomeDoNpc) {
        Long npc = fichaService.listarNpcs(jogoId).stream()
                .filter(f -> f.getNome().equals(nomeDoNpc)).findFirst().orElseThrow().getId();
        switch (mudanca) {
            case "XP" -> fichaService.concederXp(npc, new ConcederXpRequest(10L, null));
            case "item" -> itens.adicionarItemCustomizado(npc, new FichaItemCustomizadoRequest("Lanterna",
                    raridades.findByJogoIdOrderByOrdemExibicao(jogoId).getFirst().getId(),
                    BigDecimal.ONE, 1, null), mestre.getId());
            case "anotação" -> anotacoes.criar(npc, new CriarAnotacaoRequest("Segredo", "Dorme no posto",
                    TipoAnotacao.MESTRE, false, null, false), mestre.getId());
            default -> fichaService.atualizarAtributos(npc, List.of(new AtualizarAtributoRequest(
                    jdbc.queryForObject("SELECT MIN(atributo_config_id) FROM ficha_atributos WHERE ficha_id = ?",
                            Long.class, npc), 1, null, null)));
        }
    }

    private void desligar(ParteDoJogo... partes) {
        regras.atualizar(jogoId, new AtualizarRegrasJogoRequest(
                Arrays.stream(partes).collect(Collectors.toMap(p -> p, p -> false)), null));
    }

    private void aplicar(PropostaIa proposta) {
        service.aplicar(proposta.getId(), true);
    }

    private void desfazer() {
        aplicar(service.proporDesfazer(jogoId));
    }

    private RacaExport raca(String nome) {
        return exportar().racas().stream().filter(r -> r.nome().equals(nome)).findFirst().orElseThrow();
    }

    private ClasseExport classe(String nome) {
        return exportar().classes().stream().filter(c -> c.nome().equals(nome)).findFirst().orElseThrow();
    }

    private ItemExport item(String nome) {
        return exportar().itens().stream().filter(i -> i.nome().equals(nome)).findFirst().orElseThrow();
    }

    private Map<String, Object> linhaDaFicha(Long id) {
        return jdbc.queryForMap("SELECT * FROM fichas WHERE id = ?", id);
    }

    private List<String> npcs() {
        return jdbc.query("""
                SELECT f.nome, r.nome, c.nome, f.descricao, f.visivel_globalmente FROM fichas f
                LEFT JOIN racas r ON r.id = f.raca_id LEFT JOIN classes_personagem c ON c.id = f.classe_id
                WHERE f.jogo_id = ? AND f.is_npc = TRUE AND f.deleted_at IS NULL ORDER BY f.id""",
                (linha, n) -> String.join("|", linha.getString(1), texto(linha.getString(2)),
                        texto(linha.getString(3)), texto(linha.getString(4)), String.valueOf(linha.getBoolean(5))),
                jogoId);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor;
    }

    @Test
    @DisplayName("Item que dá algo: grava os três tipos, e mudar só a descrição não os apaga")
    void itemQueDa() {
        ItemExport existente = exportar().itens().getFirst();
        String condicao = exportar().condicoes().getFirst().nome();
        aplicar(propor(
                op(CRIAR, VANTAGEM, "Olho do anel", "nivelMaximo", 3, "formulaCusto", "1", "soDeItem", true),
                op(ALTERAR, ITEM, existente.nome(), "efeitos", List.of(
                        Map.of("tipoEfeito", "DA_VANTAGEM", "vantagemNome", "Olho do anel", "vantagemNivel", 2),
                        Map.of("tipoEfeito", "DA_CONDICAO", "condicaoNome", condicao),
                        Map.of("tipoEfeito", "DA_HABILIDADE",
                                "habilidadePropria", Map.of("nome", "Punho", "dano", "2D8", "custo", 3))))));

        var antes = item(existente.nome()).efeitos();
        assertThat(antes).hasSize(3);
        assertThat(antes).filteredOn(e -> e.habilidadePropria() != null).singleElement()
                .satisfies(e -> assertThat(e.habilidadePropria().custo()).isEqualTo(3));
        assertThat(exportar().vantagens()).filteredOn(v -> v.nome().equals("Olho do anel"))
                .singleElement().satisfies(v -> assertThat(v.soDeItem()).isTrue());

        aplicar(propor(op(ALTERAR, ITEM, existente.nome(), "descricao", "Só a descrição")));

        assertThat(item(existente.nome()).efeitos()).containsExactlyInAnyOrderElementsOf(antes);
    }
}
