package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.stream.Collectors;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaClassePermitidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemPreRequisitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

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
    private final ConfiguracaoNivelRepository nivelConfigRepository;
    private final ConfiguracaoRacaRepository racaRepository;

    /**
     * Valida se os pontos de atributo distribuídos não excedem o total acumulado da ficha.
     */
    public void validarPontosAtributo(List<FichaAtributo> atributos, PontosFichaService.PontosFicha totais) {
        validarPontosAtributo(atributos, totais, 0);
    }

    /**
     * @param dividaAnterior pontos que a ficha já devia antes da mudança; não pode aumentar
     */
    public void validarPontosAtributo(List<FichaAtributo> atributos, PontosFichaService.PontosFicha totais,
                                      int dividaAnterior) {
        if (!totais.temNivelConfigurado()) return;

        int distribuidos = PontosFichaService.atributosGastos(atributos);
        if (distribuidos - totais.atributo() > dividaAnterior) {
            throw new BusinessException(
                    "Pontos de atributo excedidos: distribuídos " + distribuidos
                            + ", disponíveis " + totais.atributo()
                            + ". Retire " + (distribuidos - totais.atributo()) + ".");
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
        return atributosAcimaDoTeto(atributos, nivel == null ? null : nivel.getLimitadorAtributo());
    }

    /**
     * O limitador do nível atual mais, para cada renascimento, o maior da tabela. Nulo sem limite:
     * NPC, companheiro e nível fora da tabela.
     */
    public Integer tetoDeAtributo(Ficha ficha) {
        if (ficha.semSaldoDePontos()) return null;
        List<NivelConfig> niveis = nivelConfigRepository.findByJogoIdOrderByNivel(ficha.getJogo().getId());
        int maior = niveis.stream().map(NivelConfig::getLimitadorAtributo).filter(Objects::nonNull)
                .mapToInt(Integer::intValue).max().orElse(0);
        long acumulado = (long) maior * Objects.requireNonNullElse(ficha.getRenascimentos(), 0);
        return niveis.stream()
                .filter(n -> Objects.equals(n.getNivel(), ficha.getNivel()) && n.getLimitadorAtributo() != null)
                .findFirst()
                .map(n -> (int) Math.min(Integer.MAX_VALUE, n.getLimitadorAtributo() + acumulado))
                .orElse(null);
    }

    public List<String> atributosAcimaDoTeto(List<FichaAtributo> atributos, Integer teto) {
        if (teto == null) return List.of();

        return atributos.stream()
                .filter(a -> (a.getBase() != null ? a.getBase() : 0)
                        + (a.getNivel() != null ? a.getNivel() : 0) > teto)
                .map(a -> a.getAtributoConfig() != null ? a.getAtributoConfig().getNome() : "Desconhecido")
                .toList();
    }

    /**
     * Valida se os pontos de aptidão distribuídos não excedem o total acumulado da ficha.
     */
    public void validarPontosAptidao(List<FichaAptidao> aptidoes, PontosFichaService.PontosFicha totais) {
        validarPontosAptidao(aptidoes, totais, 0);
    }

    public void validarPontosAptidao(List<FichaAptidao> aptidoes, PontosFichaService.PontosFicha totais,
                                     int dividaAnterior) {
        if (!totais.temNivelConfigurado()) return;

        int distribuidos = PontosFichaService.aptidoesGastas(aptidoes);
        if (distribuidos - totais.aptidao() > dividaAnterior) {
            throw new BusinessException(
                    "Pontos de aptidão excedidos: distribuídos " + distribuidos
                            + ", disponíveis " + totais.aptidao()
                            + ". Retire " + (distribuidos - totais.aptidao()) + ".");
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
     * A outra metade da regra: a classe também precisa aceitar a raça. Só na criação e na troca de raça
     * ou classe; fora de {@link #validarTudo}, para a ficha já montada continuar salvando.
     */
    public void validarRacaAceitaPelaClasse(Ficha ficha) {
        if (ficha.getRaca() == null || ficha.getClasse() == null) return;

        List<Long> racaIds = ficha.getClasse().getRacaIds();
        if (racaIds.isEmpty() || racaIds.contains(ficha.getRaca().getId())) return;

        String nomes = racaRepository.findAllById(racaIds).stream()
                .map(Raca::getNome).sorted().collect(Collectors.joining(", "));
        throw new BusinessException("Classe '" + ficha.getClasse().getNome() + "' é só para: "
                + (nomes.isEmpty() ? "nenhuma raça deste jogo" : nomes));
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
        return irregular(ficha, vantagem, vantagemPreRequisitoRepository.findByVantagemId(
                vantagem.getVantagemConfig().getId()));
    }

    /** Para quem já carregou os pré-requisitos da vantagem. */
    public static boolean irregular(Ficha ficha, FichaVantagem vantagem, List<VantagemPreRequisito> preRequisitos) {
        return vantagem.getOrigem() == OrigemVantagem.JOGADOR
                && !Boolean.TRUE.equals(vantagem.getConcedidoPeloMestre())
                && foraDoPerfil(ficha, preRequisitos);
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
     * <p>Campos verificados: raça, classe, gênero, índole, presença e, fora NPC, altura, idade,
     * olhos e cabelo dentro do que a raça permite (ou com a exceção do Mestre).</p>
     *
     * @throws ValidationException se algum campo obrigatório estiver ausente
     */
    public void validarCompletude(Ficha ficha, FichaDescricaoFisica descricao) {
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

        if (!ficha.isNpc()) {
            validarAparencia(ficha, descricao, erros);
        }

        if (!erros.isEmpty()) {
            throw new ValidationException("Ficha incompleta: campos obrigatórios ausentes", erros);
        }
    }

    private void validarAparencia(Ficha ficha, FichaDescricaoFisica descricao, Map<String, String> erros) {
        FichaDescricaoFisica d = descricao != null ? descricao : new FichaDescricaoFisica();
        if (d.getAltura() == null) {
            erros.put("aparencia.altura", "Altura é obrigatória para completar a ficha");
        }
        if (d.getIdade() == null) {
            erros.put("aparencia.idade", "Idade é obrigatória para completar a ficha");
        }
        if (d.getDescricaoOlhos() == null || d.getDescricaoOlhos().isBlank()) {
            erros.put("aparencia.olhos", "Cor dos olhos é obrigatória para completar a ficha");
        }
        if (d.getDescricaoCabelos() == null || d.getDescricaoCabelos().isBlank()) {
            erros.put("aparencia.cabelo", "Cabelo é obrigatório para completar a ficha");
        }
        if (!Boolean.TRUE.equals(d.getForaDaRacaLiberado())) {
            AvaliadorAparencia.violacoes(ficha.getRaca(), d)
                    .forEach(v -> erros.put("aparencia." + v.campo(), v.mensagem()));
        }
    }

    /**
     * Executa todas as validações de negócio da ficha.
     * Tolerante a dados faltando (null-safe).
     * Pré-requisito de vantagem não entra: confere-se na compra e ao subir de nível, para que
     * revogar um requisito não impeça a ficha de salvar.
     * NPC e companheiro não validam saldo de pontos: o Mestre dá o que quiser.
     * O limitador não entra: só barra quem sobe o atributo, na distribuição de pontos.
     *
     * @param totais pontos acumulados da ficha
     */
    public void validarTudo(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            PontosFichaService.PontosFicha totais) {
        validarTudo(ficha, atributos, aptidoes, totais, 0, 0);
    }

    public void validarTudo(
            Ficha ficha,
            List<FichaAtributo> atributos,
            List<FichaAptidao> aptidoes,
            PontosFichaService.PontosFicha totais,
            int dividaAtributo,
            int dividaAptidao) {

        if (!ficha.semSaldoDePontos()) {
            validarPontosAtributo(atributos, totais, dividaAtributo);
            validarPontosAptidao(aptidoes, totais, dividaAptidao);
        }
        validarClassePermitidaPorRaca(ficha);
    }
}
