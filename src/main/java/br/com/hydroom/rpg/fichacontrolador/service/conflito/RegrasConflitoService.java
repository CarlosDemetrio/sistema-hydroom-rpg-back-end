package br.com.hydroom.rpg.fichacontrolador.service.conflito;

import br.com.hydroom.rpg.fichacontrolador.dto.response.ConflitoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.ConfigConflito;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RegrasConflitoService {

    private final RegrasJogoRepository regrasJogoRepository;
    private final JogoRepository jogoRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final EntityManager entityManager;

    /** Os ids do que cada sigla aponta no jogo; nulo é "não usar". */
    record Alvos(Long iniciativa, Long ataqueFisico, Long ataqueMagico, List<Long> defesas,
                 Alvo reducaoFisica, Alvo reducaoMagica) {}

    record Alvo(boolean atributo, Long id) {}

    private record Resolvido(Alvos alvos, Map<String, String> faltando) {}

    /** Nula enquanto o Mestre não mexer. */
    public ConfigConflito configGravada(Long jogoId) {
        return regrasJogoRepository.findByJogoId(jogoId).map(RegrasJogo::getConflito).orElse(null);
    }

    public ConfigConflito config(Long jogoId) {
        return Objects.requireNonNullElse(configGravada(jogoId), ConfigConflito.PADRAO);
    }

    public ConflitoResponse.Config ler(Long jogoId) {
        ConfigConflito config = config(jogoId);
        return new ConflitoResponse.Config(config, List.copyOf(resolver(jogoId, config).faltando().keySet()));
    }

    @Transactional
    public ConflitoResponse.Config salvar(Long jogoId, ConfigConflito pedido) {
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONFLITO);
        ConfigConflito nova = conferir(pedido);
        Resolvido resolvido = resolver(jogoId, nova);
        if (!resolvido.faltando().isEmpty()) {
            throw new ValidationException("Esta sigla não vale neste jogo: "
                    + String.join(", ", resolvido.faltando().values()) + ".");
        }
        gravar(jogoId, nova);
        return ler(jogoId);
    }

    /** Importação: grava mesmo com sigla que o jogo não tem; a tela pede outra. */
    @Transactional
    public void importar(Long jogoId, ConfigConflito pedido) {
        gravar(jogoId, conferir(pedido));
    }

    /** Sigla apagada recusa a luta: nunca vira zero. */
    Alvos alvos(Long jogoId, ConfigConflito config) {
        Resolvido resolvido = resolver(jogoId, config);
        if (!resolvido.faltando().isEmpty()) {
            throw new ValidationException("Escolha de novo nas Regras do jogo: "
                    + String.join(", ", resolvido.faltando().values()) + ".");
        }
        return resolvido.alvos();
    }

    private void gravar(Long jogoId, ConfigConflito config) {
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId).orElseGet(() -> RegrasJogo.builder()
                .jogo(jogoRepository.getReferenceById(jogoId)).build());
        regras.setConflito(config);
        regrasJogoRepository.saveAndFlush(regras);
    }

    private static ConfigConflito conferir(ConfigConflito c) {
        String iniciativa = sigla(c.iniciativa());
        String ataqueFisico = sigla(c.ataqueFisico());
        List<String> defesas = c.defesas() == null ? List.of()
                : c.defesas().stream().map(RegrasConflitoService::sigla).filter(Objects::nonNull).distinct().toList();
        exigir(iniciativa != null, "Escolha a iniciativa.");
        exigir(ataqueFisico != null, "Escolha o ataque físico.");
        exigir(!defesas.isEmpty() && defesas.size() <= 5, "Escolha de 1 a 5 defesas.");
        exigir(c.rodadas() >= 10 && c.rodadas() <= 100, "O limite de rodadas vai de 10 a 100.");
        exigir(c.preparoMagia() >= 1 && c.preparoMagia() <= 5, "O preparo da magia vai de 1 a 5 rodadas.");
        exigir(c.dadoMagia() == 0 || c.dadoMagia() >= 4 && c.dadoMagia() <= 20,
                "O dado da magia vai de D4 a D20, ou não se usa.");
        exigir(c.limiteDiferenca() >= 0 && c.limiteDiferenca() <= 100,
                "O limite da diferença vai de 0 a 100; 0 desliga.");
        return new ConfigConflito(iniciativa, ataqueFisico, sigla(c.ataqueMagico()), defesas,
                sigla(c.reducaoFisica()), sigla(c.reducaoMagica()), c.superSucesso(), c.erroFatal(), c.rodadas(),
                c.preparoMagia(), c.dadoMagia(), c.limiteDiferenca());
    }

    private static void exigir(boolean valido, String recusa) {
        if (!valido) {
            throw new ValidationException(recusa);
        }
    }

    private static String sigla(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private Resolvido resolver(Long jogoId, ConfigConflito config) {
        Map<String, Long> bonus = siglas("select b.sigla, b.id from BonusConfig b where b.jogo.id = :jogo", jogoId);
        Map<String, Long> atributos =
                siglas("select a.abreviacao, a.id from AtributoConfig a where a.jogo.id = :jogo", jogoId);
        Map<String, String> faltando = new LinkedHashMap<>();

        Long iniciativa = bonus.get(chave(config.iniciativa()));
        if (iniciativa == null) {
            faltando.put("iniciativa", "Iniciativa");
        }
        Long fisico = bonus.get(chave(config.ataqueFisico()));
        if (fisico == null) {
            faltando.put("ataqueFisico", "Ataque físico");
        }
        Long magico = null;
        if (config.ataqueMagico() != null) {
            magico = bonus.get(chave(config.ataqueMagico()));
            if (magico == null) {
                faltando.put("ataqueMagico", "Ataque mágico");
            }
        }
        List<Long> defesas = config.defesas().stream().map(s -> bonus.get(chave(s))).toList();
        if (defesas.contains(null)) {
            faltando.put("defesas", "Defesa");
        }
        Alvo reducaoFisica = reducao(config.reducaoFisica(), atributos, bonus);
        if (config.reducaoFisica() != null && reducaoFisica == null) {
            faltando.put("reducaoFisica", "Redução física");
        }
        Alvo reducaoMagica = reducao(config.reducaoMagica(), atributos, bonus);
        if (config.reducaoMagica() != null && reducaoMagica == null) {
            faltando.put("reducaoMagica", "Redução mágica");
        }
        return new Resolvido(faltando.isEmpty()
                ? new Alvos(iniciativa, fisico, magico, defesas, reducaoFisica, reducaoMagica) : null, faltando);
    }

    private static Alvo reducao(String sigla, Map<String, Long> atributos, Map<String, Long> bonus) {
        if (sigla == null) {
            return null;
        }
        Long atributo = atributos.get(chave(sigla));
        if (atributo != null) {
            return new Alvo(true, atributo);
        }
        Long id = bonus.get(chave(sigla));
        return id == null ? null : new Alvo(false, id);
    }

    private Map<String, Long> siglas(String consulta, Long jogoId) {
        Map<String, Long> mapa = new HashMap<>();
        entityManager.createQuery(consulta, Object[].class).setParameter("jogo", jogoId).getResultList()
                .forEach(linha -> mapa.put(chave((String) linha[0]), (Long) linha[1]));
        return mapa;
    }

    private static String chave(String sigla) {
        return sigla == null ? "" : sigla.toUpperCase(Locale.ROOT);
    }
}
