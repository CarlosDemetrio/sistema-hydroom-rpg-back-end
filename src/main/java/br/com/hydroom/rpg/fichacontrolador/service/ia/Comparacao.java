package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ExecutorDeCadastro.Efeito;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ExecutorDeCadastro.Identidade;
import br.com.hydroom.rpg.fichacontrolador.service.ia.RetratoDoJogo.Chave;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Acompanha os nomes durante as operações e compara o antes com o depois. Sem isso, renomear um atributo
 * pareceria excluir um e criar outro, e ainda mudaria cada raça, item e vantagem que o cita pelo nome.
 */
final class Comparacao {

    /** Um registro que mudou; dados nulos no lado em que ele não existe. */
    record Mudanca(String tipo, String nomeAntes, JsonNode antes, String nomeDepois, JsonNode depois) {

        String assinatura() {
            return tipo + "|" + nomeAntes + "|" + RetratoDoJogo.canonico(antes)
                    + "|" + nomeDepois + "|" + RetratoDoJogo.canonico(depois);
        }
    }

    private record Troca(TipoCadastroIa tipo, String nomeDe, String nomePara, String siglaDe, String siglaPara) {
    }

    private final RetratoDoJogo antes;
    /** Nome de agora dos registros que já existiam; valor nulo depois de excluído. Só os que as operações tocaram. */
    private final Map<Chave, String> nomeAtual = new HashMap<>();
    private final List<Troca> trocas = new ArrayList<>();

    Comparacao(RetratoDoJogo antes) {
        this.antes = antes;
    }

    void anotar(TipoCadastroIa tipo, Efeito efeito) {
        Identidade de = efeito.antes();
        Identidade para = efeito.depois();
        if (de == null) {
            // O cadastro restaura o excluído de mesmo nome: para quem confere, é o mesmo registro
            Chave mesma = new Chave(tipo.name(), para.nome());
            if (nomeAtual.containsKey(mesma) && nomeAtual.get(mesma) == null) {
                nomeAtual.put(mesma, para.nome());
            }
            return;
        }
        Chave origem = origemDe(tipo.name(), de.nome());
        if (origem != null) {
            nomeAtual.put(origem, para == null ? null : para.nome());
        }
        if (para != null && !para.equals(de)) {
            trocas.add(new Troca(tipo, de.nome(), para.nome(), de.sigla(), para.sigla()));
        }
    }

    /** O registro do começo que hoje se chama assim; nulo se nasceu nesta proposta. */
    private Chave origemDe(String tipo, String nome) {
        for (var tocado : nomeAtual.entrySet()) {
            if (tocado.getKey().tipo().equals(tipo) && nome.equals(tocado.getValue())) {
                return tocado.getKey();
            }
        }
        Chave mesma = new Chave(tipo, nome);
        return antes.registros().containsKey(mesma) && !nomeAtual.containsKey(mesma) ? mesma : null;
    }

    List<Mudanca> mudancas(RetratoDoJogo depois) {
        List<Mudanca> mudancas = new ArrayList<>();
        Set<Chave> conhecidos = new HashSet<>();
        antes.registros().forEach((chave, dados) -> {
            String nome = nomeAtual.containsKey(chave) ? nomeAtual.get(chave) : chave.nome();
            JsonNode agora = nome == null ? null : depois.dados(chave.tipo(), nome);
            if (agora == null) {
                mudancas.add(new Mudanca(chave.tipo(), chave.nome(), dados, chave.nome(), null));
                return;
            }
            conhecidos.add(new Chave(chave.tipo(), nome));
            if (!RetratoDoJogo.iguais(comNomesDeAgora(dados), agora)) {
                mudancas.add(new Mudanca(chave.tipo(), chave.nome(), dados, nome, agora));
            }
        });
        depois.registros().forEach((chave, dados) -> {
            if (!conhecidos.contains(chave)) {
                mudancas.add(new Mudanca(chave.tipo(), chave.nome(), null, chave.nome(), dados));
            }
        });
        return mudancas;
    }

    /** Os dados de antes citando os outros cadastros pelo nome que têm agora. */
    private JsonNode comNomesDeAgora(JsonNode dados) {
        if (trocas.isEmpty()) {
            return dados;
        }
        JsonNode copia = dados.deepCopy();
        trocas.forEach(troca -> trocar(copia, troca));
        return copia;
    }

    private static void trocar(JsonNode no, Troca troca) {
        if (no instanceof ObjectNode objeto) {
            for (String campo : List.copyOf(objeto.propertyNames())) {
                JsonNode valor = objeto.get(campo);
                // As referências que vêm como lista de nomes soltos
                if ((troca.tipo() == TipoCadastroIa.CLASSE && campo.equals("classesPermitidas")
                        || troca.tipo() == TipoCadastroIa.RACA && campo.equals("racas"))
                        && valor instanceof ArrayNode nomes) {
                    for (int i = 0; i < nomes.size(); i++) {
                        if (nomes.get(i).asString("").equals(troca.nomeDe())) {
                            nomes.set(i, nomes.stringNode(troca.nomePara()));
                        }
                    }
                }
                if (!valor.isString()) {
                    continue;
                }
                boolean cita = campo.equals(troca.tipo().getCampoReferencia())
                        || campo.equals("alvoNome") && troca.tipo().name().equals(objeto.path("alvo").asString(""));
                if (cita && valor.asString().equals(troca.nomeDe())) {
                    objeto.put(campo, troca.nomePara());
                } else if (troca.tipo() == TipoCadastroIa.ATRIBUTO && Set.of("atributoVida", "atributoEssencia",
                        "atributoCarga").contains(campo) && Objects.equals(valor.asString(), troca.siglaDe())) {
                    objeto.put(campo, troca.siglaPara());
                }
            }
        }
        no.forEach(filho -> trocar(filho, troca));
    }
}
