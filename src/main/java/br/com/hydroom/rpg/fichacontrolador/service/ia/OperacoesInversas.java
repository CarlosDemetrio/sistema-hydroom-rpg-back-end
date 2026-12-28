package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.TipoAptidao;
import br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.Comparacao.Mudanca;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

/** Monta as operações que devolvem o que uma proposta aplicada mudou. */
final class OperacoesInversas {

    private record Inversa(OperacaoIa operacao, int primeira, int ultima, int vez) {
    }

    private OperacoesInversas() {
    }

    /**
     * As ordens que valem tentar. A do fim para o começo resolve quase tudo; quando o mesmo registro foi
     * mexido mais de uma vez, ou um nome citado mudou, uma das outras pode ser a que respeita as referências.
     */
    static List<List<OperacaoIa>> ordens(List<Mudanca> mudancas, List<OperacaoIa> originais) {
        List<Inversa> inversas = new ArrayList<>();
        for (Mudanca mudanca : mudancas) {
            // Os outros tipos mudam por consequência; a prévia confere se eles também voltaram
            Arrays.stream(TipoCadastroIa.values()).filter(t -> t.name().equals(mudanca.tipo())).findFirst()
                    .ifPresent(tipo -> inversas.add(inverter(tipo, mudanca, mudancas, originais)));
        }
        ToIntFunction<Inversa> doFim = i -> -i.ultima();
        ToIntFunction<Inversa> doPrimeiroToque = i -> -i.primeira();
        return new ArrayList<>(new LinkedHashSet<>(List.of(
                ordenar(inversas, Comparator.comparingInt(doFim)),
                ordenar(inversas, Comparator.comparingInt(Inversa::vez).thenComparingInt(doFim)),
                ordenar(inversas, Comparator.comparingInt(doPrimeiroToque)))));
    }

    private static List<OperacaoIa> ordenar(List<Inversa> inversas, Comparator<Inversa> ordem) {
        return inversas.stream().sorted(ordem).map(Inversa::operacao).toList();
    }

    private static Inversa inverter(TipoCadastroIa tipo, Mudanca mudanca, List<Mudanca> todas,
                                    List<OperacaoIa> originais) {
        int primeira = -1;
        int ultima = -1;
        for (int i = 0; i < originais.size(); i++) {
            if (originais.get(i).tipo() == tipo && cita(originais.get(i), tipo, mudanca)) {
                primeira = primeira < 0 ? i : primeira;
                ultima = i;
            }
        }
        return new Inversa(operacao(tipo, mudanca), primeira, ultima, vez(mudanca, todas));
    }

    /** Primeiro sai quem ocupa o nome antigo de outro, depois voltam os nomes, por fim o que os cita. */
    private static int vez(Mudanca mudanca, List<Mudanca> todas) {
        if (mudanca.antes() == null && todas.stream().anyMatch(m -> m.antes() != null
                && m.tipo().equals(mudanca.tipo()) && m.nomeAntes().equalsIgnoreCase(mudanca.nomeDepois()))) {
            return 0;
        }
        boolean renomeia = mudanca.antes() != null && mudanca.depois() != null
                && !mudanca.nomeAntes().equals(mudanca.nomeDepois());
        return renomeia ? 1 : 2;
    }

    private static OperacaoIa operacao(TipoCadastroIa tipo, Mudanca mudanca) {
        if (mudanca.antes() == null) {
            return new OperacaoIa(AcaoIa.EXCLUIR, tipo, mudanca.nomeDepois(), Map.of());
        }
        Map<String, Object> campos = new LinkedHashMap<>();
        for (String campo : mudanca.antes().propertyNames()) {
            JsonNode valor = mudanca.antes().get(campo);
            if (mudanca.depois() != null
                    ? !RetratoDoJogo.iguais(valor, mudanca.depois().get(campo))
                    : !valor.isNull() && !campo.equals("nome")) {
                campos.put(campo, RetratoDoJogo.JSON.convertValue(valor, Object.class));
            }
        }
        return mudanca.depois() == null
                ? new OperacaoIa(AcaoIa.CRIAR, tipo, mudanca.nomeAntes(), campos)
                : new OperacaoIa(AcaoIa.ALTERAR, tipo, mudanca.nomeDepois(), campos);
    }

    private static boolean cita(OperacaoIa operacao, TipoCadastroIa tipo, Mudanca mudanca) {
        Object nomeNovo = operacao.campos() == null ? null : operacao.campos().get("nome");
        List<String> nomes = new ArrayList<>(List.of(mudanca.nomeAntes(), mudanca.nomeDepois()));
        for (JsonNode dados : Arrays.asList(mudanca.antes(), mudanca.depois())) {
            if (dados != null && tipo.getCampoSigla() != null && dados.path(tipo.getCampoSigla()).isString()) {
                nomes.add(dados.path(tipo.getCampoSigla()).asString());
            }
        }
        BiPredicate<String, String> mesmo = tipo == TipoCadastroIa.TIPO_APTIDAO
                ? TipoAptidao::mesmoNome : String::equalsIgnoreCase;
        return nomes.stream().anyMatch(n -> mesmo.test(n, operacao.nome().trim())
                || nomeNovo != null && mesmo.test(n, nomeNovo.toString().trim()));
    }
}
