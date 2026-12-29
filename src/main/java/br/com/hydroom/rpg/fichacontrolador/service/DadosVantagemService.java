package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.DadoVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;
import java.util.function.Supplier;

/**
 * O dado que cada vantagem de dado dá hoje e o próximo. Nada é gravado e o acesso é conferido
 * por quem chama.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DadosVantagemService {

    static final String DADO_SEM_NOME = "Efeito especial";
    private static final int FACES_MINIMO = 2;
    private static final int FACES_MAXIMO = 100;
    private static final int TAMANHO_MAXIMO_DA_SEQUENCIA = 20;

    private final ItensQueDao itensQueDao;
    private final FichaRepository fichaRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final DadoProspeccaoConfigRepository dadoRepository;
    private final VisibilidadeDeVantagens visibilidade;

    /** Um dado por nome. */
    public List<DadoVantagemResponse> daFicha(Long fichaId) {
        return ler(fichaId).porNome().values().stream()
                .sorted(Comparator.comparing(DadoVantagemResponse::nome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** Dados de cada vantagem da ficha, pelo id dela; vantagens do mesmo dado mostram o mesmo. */
    public Map<Long, List<DadoVantagemResponse>> porVantagem(Long fichaId) {
        Dados dados = ler(fichaId);
        return dados.chavesPorVantagem().entrySet().stream().collect(Collectors.toMap(
                Map.Entry::getKey,
                e -> e.getValue().stream().map(dados.porNome()::get).toList()));
    }

    /** As chaves são pelo nome de verdade: dois dados sem nome para quem lê continuam sendo dois. */
    private record Dados(Map<String, DadoVantagemResponse> porNome, Map<Long, Set<String>> chavesPorVantagem) {}

    private Dados ler(Long fichaId) {
        Long jogoId = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId))
                .getJogo().getId();
        List<Integer> dadosDoJogo = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(DadoProspeccaoConfig::getNumeroFaces)
                .toList();

        Map<String, Candidato> vencedores = new HashMap<>();
        Map<Long, Set<String>> nomesPorVantagem = new LinkedHashMap<>();
        for (FichaVantagem fichaVantagem : itensQueDao.valendo(fichaId,
                fichaVantagemRepository.findByFichaIdWithEfeitos(fichaId))) {
            VantagemConfig config = fichaVantagem.getVantagemConfig();
            if (config == null) {
                continue;
            }
            for (VantagemEfeito efeito : config.getEfeitos()) {
                if (efeito.getDeletedAt() != null || efeito.getTipoEfeito() != TipoEfeito.DADO_UP) {
                    continue;
                }
                List<Integer> sequencia = lerFaces(efeito.getDadoFaces()).orElse(dadosDoJogo);
                if (sequencia.isEmpty()) {
                    continue;
                }
                Candidato candidato = candidato(fichaVantagem, efeito, sequencia);
                String chave = candidato.dado().nome().toLowerCase(Locale.ROOT);
                vencedores.merge(chave, candidato, DadosVantagemService::melhor);
                nomesPorVantagem.computeIfAbsent(fichaVantagem.getId(), id -> new LinkedHashSet<>()).add(chave);
            }
        }

        Supplier<VisibilidadeDeVantagens.Visao> visao = visibilidade.adiada(jogoId);
        Map<String, DadoVantagemResponse> porNome = new LinkedHashMap<>();
        vencedores.forEach((chave, vencedor) -> porNome.put(chave,
                visao.get().ve(vencedor.vantagemId()) ? vencedor.dado() : semONome(vencedor)));
        return new Dados(porNome, nomesPorVantagem);
    }

    /** Insólitus que a pessoa não conhece: o número aparece, o nome dele não. */
    private static DadoVantagemResponse semONome(Candidato candidato) {
        DadoVantagemResponse dado = candidato.dado();
        String nome = candidato.nomeProprio() ? dado.nome() : DADO_SEM_NOME;
        return new DadoVantagemResponse(nome, dado.dado(), dado.proximoDado(), dado.proximoNivel(), null);
    }

    /** Sequência "3,4,5": de 1 a 20 inteiros de 2 a 100. Vazio se não for isso. */
    public static Optional<List<Integer>> lerFaces(String texto) {
        if (texto == null || texto.isBlank()) {
            return Optional.empty();
        }
        String[] partes = texto.split(",", -1);
        if (partes.length > TAMANHO_MAXIMO_DA_SEQUENCIA) {
            return Optional.empty();
        }
        List<Integer> faces = new ArrayList<>();
        for (String parte : partes) {
            if (!parte.strip().matches("\\d{1,3}")) {
                return Optional.empty();
            }
            int valor = Integer.parseInt(parte.strip());
            if (valor < FACES_MINIMO || valor > FACES_MAXIMO) {
                return Optional.empty();
            }
            faces.add(valor);
        }
        return Optional.of(faces);
    }

    private record Candidato(DadoVantagemResponse dado, int somaDasFaces, Long vantagemId,
                             boolean nomeProprio) {}

    /** Maior soma de faces; no empate, o que ainda pode subir. */
    private static Candidato melhor(Candidato atual, Candidato outro) {
        if (outro.somaDasFaces() != atual.somaDasFaces()) {
            return outro.somaDasFaces() > atual.somaDasFaces() ? outro : atual;
        }
        return atual.dado().proximoDado() == null && outro.dado().proximoDado() != null ? outro : atual;
    }

    private Candidato candidato(FichaVantagem fichaVantagem, VantagemEfeito efeito, List<Integer> sequencia) {
        VantagemConfig config = fichaVantagem.getVantagemConfig();
        boolean reinicia = Boolean.TRUE.equals(efeito.getDadoReinicia());
        int nivel = Math.max(1, fichaVantagem.getNivelAtual() != null ? fichaVantagem.getNivelAtual() : 1);
        String atual = texto(sequencia, nivel, reinicia);

        String proximo = null;
        Integer proximoNivel = null;
        int maximo = config.getNivelMaximo() != null ? config.getNivelMaximo() : nivel;
        for (int n = nivel + 1; n <= maximo; n++) {
            String texto = texto(sequencia, n, reinicia);
            if (!texto.equals(atual)) {
                proximo = texto;
                proximoNivel = n;
                break;
            }
        }

        boolean nomeProprio = efeito.getDadoNome() != null && !efeito.getDadoNome().isBlank();
        String nome = nomeProprio ? efeito.getDadoNome() : config.getNome();
        return new Candidato(new DadoVantagemResponse(nome, atual, proximo, proximoNivel,
                proximo != null ? config.getNome() : null), soma(sequencia, nivel, reinicia),
                config.getId(), nomeProprio);
    }

    private static int soma(List<Integer> sequencia, int nivel, boolean reinicia) {
        if (!reinicia) {
            return sequencia.get(Math.min(nivel, sequencia.size()) - 1);
        }
        int voltas = (nivel - 1) / sequencia.size();
        return voltas * sequencia.getLast() + sequencia.get((nivel - 1) % sequencia.size());
    }

    private static String texto(List<Integer> sequencia, int nivel, boolean reinicia) {
        if (!reinicia) {
            return "1D" + sequencia.get(Math.min(nivel, sequencia.size()) - 1);
        }
        int voltas = (nivel - 1) / sequencia.size();
        String resto = "1D" + sequencia.get((nivel - 1) % sequencia.size());
        return voltas == 0 ? resto : voltas + "D" + sequencia.getLast() + " + " + resto;
    }
}
