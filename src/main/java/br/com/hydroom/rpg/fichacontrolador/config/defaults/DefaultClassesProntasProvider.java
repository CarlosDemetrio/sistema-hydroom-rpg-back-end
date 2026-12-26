package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseAptidaoBonusDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseBonusDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ClasseVantagemPreDefinidaDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.PontosNivelConfigDTO;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

/**
 * As classes prontas, de {@code defaults/classes-prontas.json}. Lidas na subida: arquivo ausente ou
 * inválido derruba, para um jogo nunca nascer sem elas.
 */
@Component
public class DefaultClassesProntasProvider {

    public record Arquivo(List<Classe> classes) {}

    public record Classe(String nome, List<String> racas, boolean insolita, String descricao, Integer ordemExibicao, Pontos pontos,
                         List<Bonus> bonus, List<Aptidao> aptidoes, List<Vantagem> vantagens, Kit kit) {}

    public record Pontos(List<Integer> niveis, int pontosAtributo, int pontosVantagem) {}

    /** A ordem é a posição na lista. */
    public record Bonus(String bonus, BigDecimal valorPorNivel) {}

    public record Aptidao(String aptidao, Integer bonus) {}

    public record Vantagem(String nome, String sigla, Integer nivel) {}

    public record Kit(List<Linha> fixos, List<List<Linha>> grupos) {}

    public record Linha(String item, int quantidade) {}

    private static final String CAMINHO = "defaults/classes-prontas.json";
    private static final String CAMINHO_DOS_KITS_ANTIGOS = "defaults/kits-da-primeira-versao.json";

    private final List<Classe> classes = carregar();

    public List<Classe> get() {
        return classes;
    }

    /** No formato das outras classes padrão. Objetos novos a cada chamada. */
    public List<ClasseConfigDTO> comoClasses() {
        return classes.stream().map(c -> ClasseConfigDTO.of(c.nome(), c.descricao(), c.ordemExibicao(),
                c.pontos().niveis().stream()
                        .map(n -> new PontosNivelConfigDTO(n, c.pontos().pontosAtributo(), c.pontos().pontosVantagem()))
                        .toList(),
                IntStream.range(0, c.bonus().size())
                        .mapToObj(i -> new ClasseBonusDefault(
                                c.bonus().get(i).bonus(), c.bonus().get(i).valorPorNivel(), i + 1))
                        .toList(),
                IntStream.range(0, c.aptidoes().size())
                        .mapToObj(i -> new ClasseAptidaoBonusDefault(
                                c.aptidoes().get(i).aptidao(), c.aptidoes().get(i).bonus(), i + 1))
                        .toList(),
                c.vantagens().stream()
                        .map(v -> new ClasseVantagemPreDefinidaDefault(v.nome(), v.sigla(), v.nivel()))
                        .toList()))
                .toList();
    }

    public List<DefaultKitsProvider.ItemDeKit> kits() {
        List<DefaultKitsProvider.ItemDeKit> kits = new ArrayList<>();
        for (Classe classe : classes) {
            classe.kit().fixos().forEach(l -> kits.add(
                    new DefaultKitsProvider.ItemDeKit(classe.nome(), l.item(), null, l.quantidade())));
            for (int i = 0; i < classe.kit().grupos().size(); i++) {
                int grupo = i + 1;
                classe.kit().grupos().get(i).forEach(l -> kits.add(
                        new DefaultKitsProvider.ItemDeKit(classe.nome(), l.item(), grupo, l.quantidade())));
            }
        }
        return kits;
    }

    /** Os kits das 12 classes do clã como saíram na primeira versão, para saber se o jogo os mudou. */
    public List<DefaultKitsProvider.ItemDeKit> kitsDaPrimeiraVersao() {
        try (InputStream entrada = new ClassPathResource(CAMINHO_DOS_KITS_ANTIGOS).getInputStream()) {
            return List.of(JsonMapper.builder().build().readValue(entrada, DefaultKitsProvider.ItemDeKit[].class));
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler " + CAMINHO_DOS_KITS_ANTIGOS, e);
        }
    }

    private static List<Classe> carregar() {
        try (InputStream entrada = new ClassPathResource(CAMINHO).getInputStream()) {
            Arquivo arquivo = JsonMapper.builder()
                    .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .build()
                    .readValue(entrada, Arquivo.class);
            if (arquivo.classes() == null || arquivo.classes().isEmpty()) {
                throw new IllegalStateException(CAMINHO + " sem classes");
            }
            return List.copyOf(arquivo.classes());
        } catch (IOException e) {
            throw new IllegalStateException("Não foi possível ler " + CAMINHO, e);
        }
    }
}
