package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.BuscaAnotacoesResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.BuscaAnotacoesResponse.Achado;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoFichaBusca;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAnotacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Busca do Mestre nas anotações e descrições do jogo. A comparação sem acento é feita aqui,
 * porque o banco não tem {@code unaccent}. O texto procurado não vai para o log.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BuscaAnotacoesService {

    private static final int LIMITE = 50;
    private static final int TAMANHO_TRECHO = 160;
    private static final Pattern LINK = Pattern.compile("!?\\[([^\\]]*)]\\([^)]*\\)");
    private static final Pattern INICIO_DE_LINHA =
            Pattern.compile("(?m)^\\s*(#{1,6}|>|[-*+]|\\d+\\.)\\s+");
    private static final Pattern MARCAS = Pattern.compile("[*`~|]+|_{2,}|(?<!\\w)_|_(?!\\w)");

    private final FichaAnotacaoRepository repository;

    public BuscaAnotacoesResponse buscar(Long jogoId, String texto, TipoFichaBusca tipo) {
        String procurado = texto == null ? "" : texto.strip();
        if (procurado.length() < 2 || procurado.length() > 100) {
            throw new ValidationException("A busca precisa ter de 2 a 100 letras.");
        }
        List<String> palavras = Arrays.stream(comparavel(procurado).split("\\s+")).distinct().toList();

        List<Achado> achados = new ArrayList<>();
        for (var a : repository.anotacoesDoJogo(jogoId)) {
            avaliar(achados, palavras, tipo, a, a.titulo(), a.texto());
        }
        for (var d : repository.descricoesDoJogo(jogoId)) {
            avaliar(achados, palavras, tipo, d, "Descrição", d.texto());
        }
        achados.sort(Comparator.comparing(Achado::atualizadaEm, Comparator.reverseOrder()));
        return new BuscaAnotacoesResponse(achados.size(), achados.stream().limit(LIMITE).toList());
    }

    private void avaliar(List<Achado> achados, List<String> palavras, TipoFichaBusca filtro,
                         FichaAnotacaoRepository.TextoDaFicha linha, String titulo, String texto) {
        TipoFichaBusca tipo = linha.donoFichaId() != null ? TipoFichaBusca.COMPANHEIRO
                : linha.npc() ? TipoFichaBusca.NPC : TipoFichaBusca.PERSONAGEM;
        if (filtro != TipoFichaBusca.TODOS && filtro != tipo) return;

        // O título "Descrição" é nosso, não conta como achado
        String onde = comparavel(linha.fichaNome() + "\n"
                + (linha.anotacaoId() == null ? "" : titulo + "\n") + texto);
        if (!palavras.stream().allMatch(onde::contains)) return;

        achados.add(new Achado(linha.fichaId(), linha.fichaNome(), tipo, linha.anotacaoId(), titulo,
                trecho(texto, palavras), linha.pasta(), linha.atualizadaEm()));
    }

    /** Até 160 letras em volta do primeiro achado; sem achado no texto, o começo dele. */
    static String trecho(String markdown, List<String> palavras) {
        String limpo = LINK.matcher(markdown).replaceAll("$1");
        limpo = INICIO_DE_LINHA.matcher(limpo).replaceAll("");
        limpo = MARCAS.matcher(limpo).replaceAll("").replaceAll("\\s+", " ").strip();
        limpo = Normalizer.normalize(limpo, Normalizer.Form.NFC);
        if (limpo.length() <= TAMANHO_TRECHO) return limpo;

        String onde = comparavel(limpo);
        int achado = palavras.stream().mapToInt(onde::indexOf).filter(i -> i >= 0).min().orElse(0);
        int inicio = Math.clamp(achado - TAMANHO_TRECHO / 3, 0, limpo.length() - TAMANHO_TRECHO);
        int fim = inicio + TAMANHO_TRECHO;
        // Não parte um emoji ao meio
        if (Character.isLowSurrogate(limpo.charAt(inicio))) inicio++;
        if (Character.isHighSurrogate(limpo.charAt(fim - 1))) fim--;
        return limpo.substring(inicio, fim).strip();
    }

    /** Sem acento e em minúsculas, letra por letra: as posições continuam as do texto. */
    private static String comparavel(String texto) {
        char[] letras = Normalizer.normalize(texto, Normalizer.Form.NFC).toCharArray();
        for (int i = 0; i < letras.length; i++) {
            char c = letras[i];
            if (c > 127) {
                c = Normalizer.normalize(String.valueOf(c), Normalizer.Form.NFD).charAt(0);
            }
            letras[i] = Character.toLowerCase(c);
        }
        return new String(letras);
    }
}
