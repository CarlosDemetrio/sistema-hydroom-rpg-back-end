package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Todos os cadastros do jogo num momento, tirados da exportação, por tipo e nome. */
final class RetratoDoJogo {

    /** Tipo do registro único com as regras gerais do jogo. */
    static final String REGRAS = "REGRAS";

    static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).build();

    /** Lista da exportação → tipo. Os que uma proposta alcança usam o nome do {@code TipoCadastroIa}. */
    private static final Map<String, String> LISTAS = listas();

    record Chave(String tipo, String nome) {
    }

    private final Map<Chave, JsonNode> registros = new LinkedHashMap<>();

    private RetratoDoJogo() {
    }

    private static Map<String, String> listas() {
        Map<String, String> listas = new LinkedHashMap<>();
        listas.put("atributos", "ATRIBUTO");
        listas.put("tiposAptidao", "TIPO_APTIDAO");
        listas.put("aptidoes", "APTIDAO");
        listas.put("bonus", "BONUS");
        listas.put("generos", "GENERO");
        listas.put("indoles", "INDOLE");
        listas.put("presencas", "PRESENCA");
        listas.put("categoriasVantagem", "CATEGORIA_VANTAGEM");
        listas.put("vantagens", "VANTAGEM");
        listas.put("classes", "CLASSE");
        listas.put("racas", "RACA");
        listas.put("raridades", "RARIDADE");
        listas.put("tiposItem", "TIPO_ITEM");
        listas.put("itens", "ITEM");
        listas.put("habilidades", "HABILIDADE");
        listas.put("dificuldadesNpc", "DIFICULDADE_NPC");
        listas.put("condicoes", "CONDICAO");
        listas.put("moedas", "MOEDA");
        listas.put("membrosCorpo", "MEMBRO_CORPO");
        listas.put("dadosProspeccao", "DADO_PROSPECCAO");
        return listas;
    }

    static List<String> tipos() {
        return Stream.concat(LISTAS.values().stream(), Stream.of(REGRAS)).toList();
    }

    static RetratoDoJogo de(ConfigExportResponse exportacao) {
        JsonNode raiz = JSON.readTree(JSON.writeValueAsString(exportacao));
        RetratoDoJogo retrato = new RetratoDoJogo();
        LISTAS.forEach((lista, tipo) -> raiz.path(lista).forEach(dados -> {
            normalizar(tipo, (ObjectNode) dados);
            retrato.registros.put(new Chave(tipo, dados.path("nome").asString()), dados);
        }));
        if (raiz.path("regras").isObject()) {
            retrato.registros.put(new Chave(REGRAS, "Regras do jogo"), raiz.path("regras"));
        }
        return retrato;
    }

    /** Os NPCs, que a exportação não leva. */
    RetratoDoJogo comNpcs(Map<String, Map<String, Object>> npcs) {
        npcs.forEach((nome, campos) -> {
            ObjectNode dados = JSON.valueToTree(campos);
            normalizar(TipoCadastroIa.NPC.name(), dados);
            registros.put(new Chave(TipoCadastroIa.NPC.name(), nome), dados);
        });
        return this;
    }

    Map<Chave, JsonNode> registros() {
        return registros;
    }

    /** Nulo se não existe. */
    JsonNode dados(String tipo, String nome) {
        return registros.get(new Chave(tipo, nome));
    }

    /** O que quer dizer a mesma coisa fica escrito igual: vazio e nulo, e a linha antiga da vantagem. */
    private static void normalizar(String tipo, ObjectNode dados) {
        for (String campo : List.copyOf(dados.propertyNames())) {
            JsonNode valor = dados.get(campo);
            if (valor.isString() && valor.asString().isBlank()) {
                dados.putNull(campo);
            }
        }
        // Sem condição, a aptidão fica como antes delas: a operação de desfazer não as leva
        if (tipo.equals("APTIDAO") && dados.path("requisitos").isEmpty()) {
            dados.remove("requisitos");
        }
        if (tipo.equals("VANTAGEM")) {
            if (dados.path("permiteEscolhaJogador").isNull()) {
                dados.put("permiteEscolhaJogador", false);
            }
            if (dados.path("pontosDevolvidos").isNull()) {
                dados.put("pontosDevolvidos", 0);
            }
            if (dados.path("soDeItem").isNull()) {
                dados.put("soDeItem", false);
            }
        }
    }

    static boolean iguais(JsonNode um, JsonNode outro) {
        return canonico(um).equals(canonico(outro));
    }

    /** Texto para comparar: a exportação não garante a ordem dos efeitos nem dos pré-requisitos. */
    static String canonico(JsonNode no) {
        if (no == null || no.isNull()) {
            return "null";
        }
        if (no instanceof ArrayNode lista) {
            List<String> itens = new ArrayList<>();
            lista.forEach(item -> itens.add(canonico(item)));
            return itens.stream().sorted().collect(Collectors.joining(",", "[", "]"));
        }
        if (no instanceof ObjectNode objeto) {
            return objeto.propertyNames().stream().sorted()
                    .map(campo -> campo + ":" + canonico(objeto.get(campo)))
                    .collect(Collectors.joining(",", "{", "}"));
        }
        return no.isBigDecimal() ? no.decimalValue().stripTrailingZeros().toPlainString() : no.toString();
    }
}
