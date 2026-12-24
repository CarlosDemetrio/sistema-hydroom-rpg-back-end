package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaClassePermitidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service responsável pelas validações de regras de negócio da Ficha.
 *
 * <p>Validações incluem: pontos de atributo/aptidão, limitador de atributo,
 * classe permitida por raça e pré-requisitos de vantagens.</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaValidationService {

    private final VantagemPreRequisitoRepository vantagemPreRequisitoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final RacaClassePermitidaRepository racaClassePermitidaRepository;

    /**
     * Valida se os pontos de atributo distribuídos não excedem o total acumulado da ficha.
     */
    public void validarPontosAtributo(List<FichaAtributo> atributos, PontosFichaService.PontosFicha totais) {
        if (!totais.temNivelConfigurado()) return;

        int distribuidos = PontosFichaService.atributosGastos(atributos);
        if (distribuidos > totais.atributo()) {
            throw new BusinessException(
                    "Pontos de atributo excedidos: distribuídos " + distribuidos
                            + ", disponíveis " + totais.atributo());
        }
    }

    /**
     * Valida se nenhum atributo excede o limitador do nível.
     */
    public void validarLimitadorAtributo(List<FichaAtributo> atributos, NivelConfig nivel) {
        List<String> excedidos = atributosAcimaDoLimitador(atributos, nivel);

        if (!excedidos.isEmpty()) {
            throw new BusinessException(
                    "Atributos acima do limitador (" + nivel.getLimitadorAtributo() + "): "
                            + String.join(", ", excedidos));
        }
    }

    /**
     * A regra do limitador, a mesma para todo caminho que distribui pontos:
     * base + nivel do atributo não passa do limitador do nível da ficha.
     * Quem chama decide o erro; NPC não tem teto e não deve ser validado.
     *
     * @return nomes dos atributos acima do teto; vazio sem limitador configurado
     */
    public List<String> atributosAcimaDoLimitador(List<FichaAtributo> atributos, NivelConfig nivel) {
        if (nivel == null || nivel.getLimitadorAtributo() == null) return List.of();

        return atributos.stream()
                .filter(a -> (a.getBase() != null ? a.getBase() : 0)
                        + (a.getNivel() != null ? a.getNivel() : 0) > nivel.getLimitadorAtributo())
                .map(a -> a.getAtributoConfig() != null ? a.getAtributoConfig().getNome() : "Desconhecido")
                .toList();
    }

    /**
     * Valida se os pontos de aptidão distribuídos não excedem o total acumulado da ficha.
     */
    public void validarPontosAptidao(List<FichaAptidao> aptidoes, PontosFichaService.PontosFicha totais) {
        if (!totais.temNivelConfigurado()) return;

        int distribuidos = PontosFichaService.aptidoesGastas(aptidoes);
        if (distribuidos > totais.aptidao()) {
            throw new BusinessException(
                    "Pontos de aptidão excedidos: distribuídos " + distribuidos
                            + ", disponíveis " + totais.aptidao());
        }
    }

    /**
     * Valida se a classe escolhida é permitida para a raça do personagem.
     * Se raça ou classe for null, não valida. Se não houver restrições configuradas para
     * a raça (lista vazia), todas as classes são permitidas.
     */
    public void validarClassePermitidaPorRaca(Ficha ficha) {
        if (ficha.getRaca() == null || ficha.getClasse() == null) return;

        Long racaId = ficha.getRaca().getId();
        Long classeId = ficha.getClasse().getId();

        List<?> restricoes = racaClassePermitidaRepository.findByRacaId(racaId);

        // Se não há restrições configuradas, todas as classes são permitidas
        if (restricoes.isEmpty()) return;

        boolean permitida = racaClassePermitidaRepository.existsByRacaIdAndClasseId(racaId, classeId);
        if (!permitida) {
            throw new BusinessException(
                    "Classe '" + ficha.getClasse().getNome()
                            + "' não é permitida para a raça '" + ficha.getRaca().getNome() + "'");
        }
    }

    /**
     * Valida se os pré-requisitos de todas as vantagens da ficha estão satisfeitos.
     */
    public void validarPreRequisitosVantagens(Ficha ficha, List<FichaVantagem> vantagens) {
        if (vantagens.isEmpty()) return;

        // Mapear vantagens da ficha: vantagemConfigId -> nivelAtual
        Map<Long, Integer> vantagensDaFicha = vantagens.stream()
                .filter(v -> v.getVantagemConfig() != null)
                .collect(Collectors.toMap(
                        v -> v.getVantagemConfig().getId(),
                        v -> v.getNivelAtual() != null ? v.getNivelAtual() : 1
                ));

        for (FichaVantagem fichaVantagem : vantagens) {
            if (fichaVantagem.getVantagemConfig() == null) continue;

            Long vantagemId = fichaVantagem.getVantagemConfig().getId();
            List<VantagemPreRequisito> preRequisitos = vantagemPreRequisitoRepository.findByVantagemId(vantagemId);

            for (VantagemPreRequisito preRequisito : preRequisitos) {
                if (preRequisito.getRequisito() == null) continue;

                Long requisitoId = preRequisito.getRequisito().getId();
                int nivelMinimo = preRequisito.getNivelMinimo() != null ? preRequisito.getNivelMinimo() : 1;

                Integer nivelFicha = vantagensDaFicha.get(requisitoId);
                if (nivelFicha == null || nivelFicha < nivelMinimo) {
                    String nomeVantagem = fichaVantagem.getVantagemConfig().getNome();
                    String nomeRequisito = preRequisito.getRequisito().getNome();
                    throw new BusinessException(
                            "Vantagem '" + nomeVantagem + "' requer '"
                                    + nomeRequisito + "' no nível mínimo " + nivelMinimo);
                }
            }
        }
    }

    /** Falso quando a vantagem é restrita a raças ou classes e a ficha não é uma delas. */
    public static boolean foraDoPerfil(Ficha ficha, List<VantagemPreRequisito> preRequisitos) {
        return foraDaRaca(ficha, preRequisitos) || foraDaClasse(ficha, preRequisitos);
    }

    public static boolean foraDaRaca(Ficha ficha, List<VantagemPreRequisito> preRequisitos) {
        List<Long> racas = preRequisitos.stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.RACA && p.getRaca() != null)
                .map(p -> p.getRaca().getId())
                .toList();
        return !racas.isEmpty() && (ficha.getRaca() == null || !racas.contains(ficha.getRaca().getId()));
    }

    public static boolean foraDaClasse(Ficha ficha, List<VantagemPreRequisito> preRequisitos) {
        List<Long> classes = preRequisitos.stream()
                .filter(p -> p.getTipo() == TipoPreRequisito.CLASSE && p.getClasse() != null)
                .map(p -> p.getClasse().getId())
                .toList();
        return !classes.isEmpty() && (ficha.getClasse() == null || !classes.contains(ficha.getClasse().getId()));
    }

    /**
     * Vantagem que o jogador comprou e que a raça ou a classe atual não permite mais.
     * Concedida pelo Mestre ou pré-definida da classe ou raça não conta.
     */
    public boolean irregular(Ficha ficha, FichaVantagem vantagem) {
        return vantagem.getOrigem() == OrigemVantagem.JOGADOR
                && !Boolean.TRUE.equals(vantagem.getConcedidoPeloMestre())
                && foraDoPerfil(ficha, vantagemPreRequisitoRepository.findByVantagemId(
                        vantagem.getVantagemConfig().getId()));
    }

    /** Impede concluir a ficha com vantagem fora do perfil. */
    public void validarVantagensDoPerfil(Ficha ficha) {
        List<String> nomes = fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                .filter(v -> irregular(ficha, v))
                .map(v -> v.getVantagemConfig().getNome())
                .toList();

        if (!nomes.isEmpty()) {
            String lista = String.join(", ", nomes);
            throw new ValidationException("Vantagens que a raça ou a classe da ficha não permite: " + lista,
                    Map.of("vantagens", lista));
        }
    }

    /**
     * Valida se a ficha possui todos os campos obrigatórios para ser marcada como COMPLETA.
     *
     * <p>Campos verificados: raça, classe, gênero, índole, presença.</p>
     *
     * @throws ValidationException se algum campo obrigatório estiver ausente
     */
    public void validarCompletude(Ficha ficha) {
        Map<String, String> erros = new LinkedHashMap<>();

        if (ficha.getRaca() == null) {
            erros.put("raca", "Raça é obrigatória para completar a ficha");
        }
        if (ficha.getClasse() == null) {
            erros.put("classe", "Classe é obrigatória para completar a ficha");
        }
        if (ficha.getGenero() == null) {
            erros.put("genero", "Gênero é obrigatório para completar a ficha");
        }
        if (ficha.getIndole() == null) {
            erros.put("indole", "Índole é obrigatória para completar a ficha");
        }
        if (ficha.getPresenca() == null) {
            erros.put("presenca", "Presença é obrigatória para completar a ficha");
        }

        if (!erros.isEmpty()) {
            throw new ValidationException("Ficha incompleta: campos obrigatórios ausentes", erros);
        }
    }

    /**
     * Executa todas as validações de negócio da ficha.
     * Tolerante a dados faltando (null-safe).
     * NPC não valida saldo de pontos nem limitador: os modelos de dificuldade passam do nível.
     *
     * @param nivel  configuração do nível da ficha, usada para o limitador por atributo
     * @param totais pontos acumulados da ficha
     */
    public void validarTudo(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            List<FichaVantagem> vantagens,
            NivelConfig nivel,
            PontosFichaService.PontosFicha totais) {

        if (!ficha.isNpc()) {
            validarPontosAtributo(atributos, totais);
            validarLimitadorAtributo(atributos, nivel);
            validarPontosAptidao(aptidoes, totais);
        }
        validarClassePermitidaPorRaca(ficha);
        validarPreRequisitosVantagens(ficha, vantagens);
    }
}
