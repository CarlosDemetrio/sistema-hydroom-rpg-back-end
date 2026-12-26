package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.ConfigInfluencia;
import br.com.hydroom.rpg.fichacontrolador.model.InfluenciaLancamento;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** As contas e os textos da Influência. */
public final class InfluenciaRegra {

    public static final int MINIMO = 1;
    public static final int MAXIMO = 10;

    private InfluenciaRegra() {
    }

    public record Saldo(int nivel, int sobra) {}

    public record Faixa(String nome, String efeito) {}

    public record FaixaGrupo(String nome, String efeito, String xp) {}

    /** Os lançamentos de um personagem, já na ordem em que contam. */
    public static Saldo saldo(List<InfluenciaLancamento> lancamentos, int inicialDoJogo) {
        // Do primeiro que foi gravado, mesmo desfeito: data e desfazer não trocam o ponto de partida
        int nivel = lancamentos.stream()
                .min(Comparator.comparing(InfluenciaLancamento::getId))
                .map(InfluenciaLancamento::getNivelInicial)
                .orElse(inicialDoJogo);
        int sobra = 0;
        for (InfluenciaLancamento l : lancamentos) {
            if (l.isDesfeito()) {
                continue;
            }
            sobra += l.getPontos();
            nivel = Math.clamp(nivel + sobra / l.getPontosPorNivel(), MINIMO, MAXIMO);
            sobra %= l.getPontosPorNivel();
        }
        return new Saldo(nivel, sobra);
    }

    /** Soma com o ganho e a perda limitados em separado. */
    public static int pontos(List<ConfigInfluencia.Acao> acoes, ConfigInfluencia config) {
        int ganho = acoes.stream().mapToInt(a -> Math.max(a.pontos(), 0)).sum();
        int perda = acoes.stream().mapToInt(a -> Math.max(-a.pontos(), 0)).sum();
        return Math.min(ganho, config.maximoGanho()) - Math.min(perda, config.maximoPerda());
    }

    /** O pedido por cima do atual: campo nulo mantém. */
    public static ConfigInfluencia juntar(ConfigInfluencia atual, ConfigInfluencia pedido) {
        ConfigInfluencia c = new ConfigInfluencia(
                pedido.acoes() == null ? atual.acoes() : limpar(pedido.acoes()),
                Objects.requireNonNullElse(pedido.maximoGanho(), atual.maximoGanho()),
                Objects.requireNonNullElse(pedido.maximoPerda(), atual.maximoPerda()),
                Objects.requireNonNullElse(pedido.pontosPorNivel(), atual.pontosPorNivel()),
                Objects.requireNonNullElse(pedido.nivelInicial(), atual.nivelInicial()),
                pedido.jogadorVe() == null ? Boolean.TRUE.equals(atual.jogadorVe()) : pedido.jogadorVe());
        entre(c.maximoGanho(), 0, 100, "O máximo de ganho por sessão vai de 0 a 100.");
        entre(c.maximoPerda(), 0, 100, "O máximo de perda por sessão vai de 0 a 100.");
        entre(c.pontosPorNivel(), 1, 100, "Os pontos por nível vão de 1 a 100.");
        entre(c.nivelInicial(), MINIMO, MAXIMO, "O nível inicial vai de 1 a 10.");
        return c;
    }

    private static List<ConfigInfluencia.Acao> limpar(List<ConfigInfluencia.Acao> acoes) {
        if (acoes.size() > 40) {
            throw new BusinessException("São no máximo 40 ações.");
        }
        var nomes = new HashSet<String>();
        var limpas = new ArrayList<ConfigInfluencia.Acao>();
        for (ConfigInfluencia.Acao acao : acoes) {
            String nome = acao == null || acao.nome() == null ? "" : acao.nome().strip();
            if (nome.isEmpty() || nome.length() > 100) {
                throw new BusinessException("Cada ação precisa de um nome de até 100 letras.");
            }
            if (!nomes.add(nome.toLowerCase(Locale.ROOT))) {
                throw new BusinessException("Há duas ações chamadas “" + nome + "”.");
            }
            if (acao.pontos() == 0) {
                throw new BusinessException("Diga quantos pontos “" + nome + "” dá ou tira.");
            }
            entre(acao.pontos(), -10, 10, "Os pontos de uma ação vão de -10 a 10.");
            limpas.add(new ConfigInfluencia.Acao(nome, acao.pontos()));
        }
        return limpas;
    }

    private static void entre(int valor, int de, int ate, String mensagem) {
        if (valor < de || valor > ate) {
            throw new BusinessException(mensagem);
        }
    }

    public static Faixa faixa(int nivel) {
        if (nivel >= 8) {
            return new Faixa("Alta", "O mundo colabora, muitas vezes sem pedir teste, "
                    + "e o que der errado vem fraco.");
        }
        if (nivel >= 4) {
            return new Faixa("Neutra", "Joga o teste e a sorte decide.");
        }
        return new Faixa("Baixa", "O mundo tenta tirar o personagem de cena, "
                + "e quem aparece é o pior possível.");
    }

    public static List<String> privilegios(int nivel) {
        var lista = new ArrayList<String>();
        if (nivel >= 7) {
            lista.add("Dividir XP durante a sessão e trocar pontos de prospecção e pontos guardados.");
        }
        if (nivel >= 9) {
            lista.add("Gastar fora da sessão o XP que passa do nível atual, para ir a lugares, "
                    + "conversar e se preparar.");
        }
        if (nivel >= 10) {
            lista.add("Pedir emprestados até 3 pontos de XP ou de vantagem. A dívida tem de ser paga.");
        }
        return lista;
    }

    public static FaixaGrupo faixaDoGrupo(int nivel) {
        if (nivel >= 8) {
            return new FaixaGrupo("O mundo acredita em vocês", "Ajuda espontânea, informações, rotas seguras "
                    + "e descontos de 10% a 25%.", "Sugestão: +10% de XP ao fim da sessão.");
        }
        if (nivel >= 5) {
            return new FaixaGrupo("O mundo observa", "Reações neutras e acesso comum a serviços; "
                    + "as consequências chegam aos poucos.", "Sugestão: +5% de XP ao fim da sessão.");
        }
        return new FaixaGrupo("Mundo padrão", "Pode haver desconfiança e hostilidade, guardas agem antes "
                + "de perguntar e os preços podem subir 20%.", "Sugestão: XP normal.");
    }
}
