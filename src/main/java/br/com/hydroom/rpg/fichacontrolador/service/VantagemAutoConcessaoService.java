package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseVantagemPreDefinida;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.RacaVantagemPreDefinida;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoTitulo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseVantagemPreDefinidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaVantagemPreDefinidaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Serviço responsável por conceder automaticamente vantagens pré-definidas de classe e raça.
 *
 * <p>Triggered em dois momentos:</p>
 * <ul>
 *   <li>Criação da ficha (nível 1)</li>
 *   <li>Level up (para cada nível atingido, inclusive pulos de nível)</li>
 * </ul>
 *
 * <p>Regras:</p>
 * <ul>
 *   <li>RN-015-03: Não duplicar — se a FichaVantagem já existe (qualquer origem), ignorar.</li>
 *   <li>RN-015-04: custoPago = 0 para vantagens auto-concedidas.</li>
 *   <li>RN-015-05: origem = SISTEMA distingue de vantagens compradas ou concedidas pelo Mestre.</li>
 * </ul>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class VantagemAutoConcessaoService {

    private final ClasseVantagemPreDefinidaRepository classeVantagemRepo;
    private final RacaVantagemPreDefinidaRepository racaVantagemRepo;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaRepository fichaRepository;
    private final FichaTituloService fichaTituloService;

    /**
     * Concede automaticamente as vantagens pré-definidas para um nível específico.
     * Verifica tanto ClasseVantagemPreDefinida quanto RacaVantagemPreDefinida.
     * Não duplica: se a FichaVantagem já existe, ignora.
     *
     * @param ficha ficha do personagem
     * @param nivel nível a verificar (ex: 1 para criação, novo nível para level up)
     * @return lista de FichaVantagem auto-criadas (pode ser vazia)
     */
    @Transactional
    public List<FichaVantagem> concederVantagensParaNivel(Ficha ficha, int nivel) {
        List<FichaVantagem> concedidas = new ArrayList<>();

        if (ficha.getClasse() != null) {
            List<ClasseVantagemPreDefinida> classeVantagens =
                    classeVantagemRepo.findByClasseIdAndNivelWithVantagem(
                            ficha.getClasse().getId(), nivel);

            for (ClasseVantagemPreDefinida cvp : classeVantagens) {
                FichaVantagem criada = concederSeNaoExiste(ficha, cvp.getVantagemConfig());
                if (criada != null) {
                    concedidas.add(criada);
                    log.info("Auto-concedida vantagem '{}' (classe '{}', nivel {}) para ficha {}",
                            cvp.getVantagemConfig().getNome(),
                            ficha.getClasse().getNome(),
                            nivel, ficha.getId());
                }
            }
        }

        if (ficha.getRaca() != null) {
            List<RacaVantagemPreDefinida> racaVantagens =
                    racaVantagemRepo.findByRacaIdAndNivelWithVantagem(
                            ficha.getRaca().getId(), nivel);

            for (RacaVantagemPreDefinida rvp : racaVantagens) {
                FichaVantagem criada = concederSeNaoExiste(ficha, rvp.getVantagemConfig());
                if (criada != null) {
                    concedidas.add(criada);
                    log.info("Auto-concedida vantagem '{}' (raca '{}', nivel {}) para ficha {}",
                            rvp.getVantagemConfig().getNome(),
                            ficha.getRaca().getNome(),
                            nivel, ficha.getId());
                }
            }
        }

        return concedidas;
    }

    /**
     * Ajusta as pré-definidas quando a raça ou a classe muda no rascunho: saem as de origem
     * SISTEMA que a raça e a classe atuais não dão, entram as delas até o nível da ficha.
     * Compradas, concedidas pelo Mestre e revogadas não são tocadas.
     *
     * <p>A retirada apaga a linha, em vez de marcar como revogada: voltar à escolha anterior
     * concede de novo.</p>
     */
    @Transactional
    public void trocarPreDefinidas(Ficha ficha) {
        int nivelAtual = ficha.getNivel() != null ? ficha.getNivel() : 1;
        Set<Long> doPerfil = idsDoPerfil(ficha);

        // A desvantagem escolhida que o novo perfil também dá passa a ser dele: não devolve ponto
        fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                .filter(v -> v.getOrigem() == OrigemVantagem.JOGADOR
                        && !Boolean.TRUE.equals(v.getConcedidoPeloMestre())
                        && v.getVantagemConfig().getTipoVantagem() == TipoVantagem.DESVANTAGEM
                        && doPerfil.contains(v.getVantagemConfig().getId()))
                .forEach(v -> {
                    v.setOrigem(OrigemVantagem.SISTEMA);
                    v.setPontosDevolvidos(0);
                    v.setNivelAtual(1);
                });

        fichaVantagemRepository.deleteAll(fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                .filter(v -> v.getOrigem() == OrigemVantagem.SISTEMA
                        && !Boolean.TRUE.equals(v.getConcedidoPeloMestre())
                        && !doPerfil.contains(v.getVantagemConfig().getId()))
                .toList());

        concederDoPerfil(ficha);
    }

    /** Concede o que a raça e a classe atuais dão até o nível da ficha e ela ainda não tem. */
    @Transactional
    public void concederDoPerfil(Ficha ficha) {
        int nivelAtual = ficha.getNivel() != null ? ficha.getNivel() : 1;
        for (int nivel = 1; nivel <= nivelAtual; nivel++) {
            concederVantagensParaNivel(ficha, nivel);
        }
    }

    /** O que a raça e a classe atuais dão até o nível da ficha. */
    public Set<Long> idsDoPerfil(Ficha ficha) {
        int nivelAtual = ficha.getNivel() != null ? ficha.getNivel() : 1;
        Set<Long> doPerfil = new HashSet<>();
        for (int nivel = 1; nivel <= nivelAtual; nivel++) {
            if (ficha.getClasse() != null) {
                classeVantagemRepo.findByClasseIdAndNivelWithVantagem(ficha.getClasse().getId(), nivel)
                        .forEach(p -> doPerfil.add(p.getVantagemConfig().getId()));
            }
            if (ficha.getRaca() != null) {
                racaVantagemRepo.findByRacaIdAndNivelWithVantagem(ficha.getRaca().getId(), nivel)
                        .forEach(p -> doPerfil.add(p.getVantagemConfig().getId()));
            }
        }
        return doPerfil;
    }

    /**
     * Por vantagem que a raça ou a classe da ficha dão, quem dá: CLASSE ou RACA. Vale o menor nível;
     * no mesmo nível, a classe, que é a ordem da concessão. Só lê.
     */
    public Map<Long, String> quemDaNoPerfil(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha", fichaId));
        Map<Long, Integer> niveis = new HashMap<>();
        Map<Long, String> quem = new HashMap<>();
        if (ficha.getClasse() != null) {
            classeVantagemRepo.findByClassePersonagemIdOrderByNivelAscIdAsc(ficha.getClasse().getId())
                    .forEach(p -> {
                        Long id = p.getVantagemConfig().getId();
                        niveis.putIfAbsent(id, p.getNivel());
                        quem.putIfAbsent(id, "CLASSE");
                    });
        }
        if (ficha.getRaca() != null) {
            racaVantagemRepo.findByRacaIdOrderByNivelAscIdAsc(ficha.getRaca().getId())
                    .forEach(p -> {
                        Long id = p.getVantagemConfig().getId();
                        if (p.getNivel() < niveis.getOrDefault(id, Integer.MAX_VALUE)) {
                            niveis.put(id, p.getNivel());
                            quem.put(id, "RACA");
                        }
                    });
        }
        return quem;
    }

    /** RACA, CLASSE, MESTRE ou COMPRADA; nulo se veio do sistema e o perfil atual não a dá. */
    public static String concedidaPor(FichaVantagem vantagem, Map<Long, String> quemDaNoPerfil) {
        // Sem origem: só vem de um item, ninguém a concedeu
        if (vantagem.getOrigem() == null) {
            return null;
        }
        if (Boolean.TRUE.equals(vantagem.getConcedidoPeloMestre()) || vantagem.getOrigem() == OrigemVantagem.MESTRE) {
            return "MESTRE";
        }
        return vantagem.getOrigem() == OrigemVantagem.SISTEMA
                ? quemDaNoPerfil.get(vantagem.getVantagemConfig().getId())
                : "COMPRADA";
    }

    /**
     * Por vantagem que a raça ou a classe só dão acima do nível da ficha, o menor nível que a dá.
     */
    public Map<Long, Integer> niveisAcimaDoAtual(Ficha ficha) {
        int nivelAtual = ficha.getNivel() != null ? ficha.getNivel() : 1;
        Map<Long, Integer> niveis = new HashMap<>();
        if (ficha.getClasse() != null) {
            classeVantagemRepo.findAcimaDoNivel(ficha.getClasse().getId(), nivelAtual)
                    .forEach(p -> niveis.merge(p.getVantagemConfig().getId(), p.getNivel(), Math::min));
        }
        if (ficha.getRaca() != null) {
            racaVantagemRepo.findAcimaDoNivel(ficha.getRaca().getId(), nivelAtual)
                    .forEach(p -> niveis.merge(p.getVantagemConfig().getId(), p.getNivel(), Math::min));
        }
        niveis.keySet().removeAll(idsDoPerfil(ficha));
        return niveis;
    }

    /**
     * Concede a vantagem se a ficha ainda não a possui.
     * Cria FichaVantagem com custoPago=0 e origem=SISTEMA.
     *
     * @return FichaVantagem criada, ou null se já existia
     */
    private FichaVantagem concederSeNaoExiste(Ficha ficha, VantagemConfig vantagemConfig) {
        // Inclui a revogada: o que o Mestre tirou não volta sozinho, e o par é único na tabela
        if (fichaVantagemRepository.findIncluindoRevogada(
                ficha.getId(), vantagemConfig.getId()).isPresent()) {
            log.debug("Vantagem '{}' ja existe na ficha {} — ignorando auto-concessao",
                    vantagemConfig.getNome(), ficha.getId());
            return null;
        }

        FichaVantagem fichaVantagem = FichaVantagem.builder()
                .ficha(ficha)
                .vantagemConfig(vantagemConfig)
                .nivelAtual(1)
                .custoPago(0)
                .origem(OrigemVantagem.SISTEMA)
                .build();

        FichaVantagem salva = fichaVantagemRepository.save(fichaVantagem);
        // Título que a raça ou a classe dá também passa a aparecer, se for o primeiro
        if (vantagemConfig.getTipoVantagem() == TipoVantagem.TITULO) {
            fichaTituloService.aoReceber(ficha, TipoTitulo.CADASTRADO, salva.getId());
        }
        return salva;
    }
}
