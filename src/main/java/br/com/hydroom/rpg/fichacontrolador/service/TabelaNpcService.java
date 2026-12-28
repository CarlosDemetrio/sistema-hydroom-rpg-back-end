package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.dto.response.PontosDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarTabelaNpcRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.TabelaNpcResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ValoresNpcResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.CelulaNpc;
import br.com.hydroom.rpg.fichacontrolador.model.ConfigConflito;
import br.com.hydroom.rpg.fichacontrolador.model.FocoNpc;
import br.com.hydroom.rpg.fichacontrolador.model.NivelConfig;
import br.com.hydroom.rpg.fichacontrolador.model.NpcDificuldadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.BonusConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.NpcDificuldadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.RegrasConflitoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;

/** Tabela nível x etapa de NPC e os valores sugeridos a partir dela. Não toca em ficha. */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class TabelaNpcService {

    private static final int MAXIMO = 9999;

    private final RegrasJogoRepository regrasJogoRepository;
    private final JogoRepository jogoRepository;
    private final ConfiguracaoNivelRepository nivelRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final BonusConfigRepository bonusRepository;
    private final NpcDificuldadeConfigRepository dificuldadeRepository;
    private final RenascimentoRegra renascimentoRegra;
    private final PartesDoJogoService partesDoJogoService;
    private final PercentualNpc percentualNpc;
    private final Eventos eventos;
    private final PontosFichaService pontosFichaService;
    private final ConfiguracaoRacaRepository racaRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final RegrasConflitoService regrasConflitoService;
    private final FormulaEvaluatorService formulaEvaluatorService;
    private final ClasseBonusRepository classeBonusRepository;

    private record Chave(int renascimentos, int ascensoes, int nivel) {
        static Chave de(CelulaNpc c) {
            return new Chave(c.renascimentos(), c.ascensoes(), c.nivel());
        }
    }

    private record Numeros(int atributos, int gloria) {
    }

    public TabelaNpcResponse tabela(Long jogoId) {
        Calculo calculo = calculo(jogoId);
        Map<Chave, CelulaNpc> mudadas = mudadas(jogoId);
        List<TabelaNpcResponse.Linha> linhas = calculo.niveis().stream()
                .map(n -> new TabelaNpcResponse.Linha(n.getNivel(), calculo.etapas().stream().map(e -> {
                    Chave chave = new Chave(e.renascimentos(), e.ascensoes(), n.getNivel());
                    Numeros padrao = calculo.padrao(chave);
                    Numeros vale = vale(padrao, mudadas.get(chave));
                    return new TabelaNpcResponse.Celula(vale.atributos(), vale.gloria(),
                            padrao.atributos(), padrao.gloria());
                }).toList()))
                .toList();
        return new TabelaNpcResponse(calculo.etapas(), linhas);
    }

    /** Confere tudo antes de gravar. Nenhuma ficha é recalculada. */
    @Transactional
    public TabelaNpcResponse salvar(Long jogoId, AtualizarTabelaNpcRequest request) {
        List<CelulaNpc> enviadas = request.celulas() == null ? List.of() : request.celulas();
        validar(enviadas);
        // Antes de qualquer leitura: a coluna é regravada inteira, e duas gravações juntas perderiam células
        jogoRepository.findByIdParaAlterar(jogoId);
        Calculo calculo = calculo(jogoId);
        for (CelulaNpc celula : enviadas) {
            if (!calculo.tem(celula)) {
                throw new ValidationException("Essa etapa ou esse nível não existe neste jogo.");
            }
        }
        Map<Chave, CelulaNpc> mudadas = Boolean.TRUE.equals(request.voltarAoPadrao())
                ? new HashMap<>() : mudadas(jogoId);
        for (CelulaNpc celula : enviadas) {
            Chave chave = Chave.de(celula);
            CelulaNpc mudada = semOPadrao(celula, calculo.padrao(chave));
            if (mudada == null) {
                mudadas.remove(chave);
            } else {
                mudadas.put(chave, mudada);
            }
        }
        gravar(jogoId, mudadas.values().stream().toList());
        return tabela(jogoId);
    }

    /** Nulo quando o Mestre não mudou nada. */
    public List<CelulaNpc> exportar(Long jogoId) {
        List<CelulaNpc> celulas = regrasJogoRepository.findByJogoId(jogoId)
                .map(RegrasJogo::getTabelaNpc).orElseGet(List::of);
        return celulas.isEmpty() ? null : List.copyOf(celulas);
    }

    /** Arquivo sem tabela não mexe na do jogo. Célula de etapa ou nível que o jogo não tem fica guardada. */
    @Transactional
    public void importar(Long jogoId, List<CelulaNpc> celulas) {
        if (celulas != null) {
            validar(celulas);
            Calculo calculo = calculo(jogoId);
            gravar(jogoId, celulas.stream()
                    .map(c -> calculo.tem(c)
                            ? semOPadrao(c, calculo.padrao(Chave.de(c)))
                            : c.atributos() == null && c.gloria() == null ? null : c)
                    .filter(Objects::nonNull)
                    .toList());
        }
    }

    public ValoresNpcResponse valores(Long jogoId, int nivel, int renascimentos, int ascensoes, Long dificuldadeId) {
        return valores(jogoId, nivel, renascimentos, ascensoes, dificuldadeId, null, null);
    }

    /** Sem dificuldade, só o placar do que um jogador teria. */
    public ValoresNpcResponse valores(Long jogoId, int nivel, int renascimentos, int ascensoes, Long dificuldadeId,
                                      Long racaId, Long classeId) {
        NpcDificuldadeConfig dificuldade = dificuldadeId == null ? null
                : dificuldadeRepository.findByIdWithValores(dificuldadeId)
                        .filter(MesmoJogo.doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("NpcDificuldadeConfig", dificuldadeId));
        Calculo calculo = calculo(jogoId);
        NivelConfig config = calculo.niveis().stream().filter(n -> n.getNivel() == nivel).findFirst()
                .orElse(null);
        if (config == null || !calculo.etapas().contains(new TabelaNpcResponse.Etapa(renascimentos, ascensoes))) {
            throw new ValidationException("Essa etapa ou esse nível não existe neste jogo.");
        }
        List<AtributoConfig> atributos = atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        PontosFichaService.PontosFicha jogador = pontosFichaService.doJogador(Ficha.builder()
                .jogo(jogoRepository.getReferenceById(jogoId))
                .nivel(nivel).renascimentos(renascimentos).ascensoes(ascensoes).isNpc(true)
                .raca(racaId == null ? null : racaRepository.findById(racaId).filter(MesmoJogo.doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("Raça não encontrada: " + racaId)))
                .classe(classeId == null ? null : classeRepository.findById(classeId).filter(MesmoJogo.doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("Classe não encontrada: " + classeId)))
                .build());
        PartesDoJogo partesDoJogo = partesDoJogoService.doJogo(jogoId);
        boolean aptidoes = partesDoJogo.ligada(ParteDoJogo.APTIDOES);
        int vidaInicial = partesDoJogo.vidaInicial();
        int ameaca = nivel + FichaCalculationService.ameacaDasEtapas(renascimentos, ascensoes,
                partesDoJogo.ameacaPorRenascimento(), partesDoJogo.ameacaPorAscensao());
        if (dificuldade == null) {
            return new ValoresNpcResponse(config.getXpNecessaria(), false, null, List.of(), List.of(),
                    pontosDaPrevia(jogador, 0, aptidoes, List.of()), vidaInicial, ameaca);
        }
        Map<Long, Integer> base = new HashMap<>();
        dificuldade.getValoresAtributo().forEach(v -> base.put(
                ReferenciaExcluida.id(v.getAtributoConfig(), AtributoConfig::getId), v.getValorBase()));
        Long vida = partesDoJogoService.doJogo(jogoId).papeis().efetivos(atributos).vida();
        int percentual = percentualNpc.efetivo(dificuldade);
        if (percentual == 0) {
            List<ValoresNpcResponse.Atributo> daDificuldade = atributos.stream()
                    .map(a -> new ValoresNpcResponse.Atributo(a.getId(),
                            base.getOrDefault(a.getId(), minimo(a))))
                    .toList();
            return new ValoresNpcResponse(config.getXpNecessaria(), false, vida, daDificuldade, List.of(),
                    pontosDaPrevia(jogador, soma(daDificuldade), aptidoes, List.of()), vidaInicial, ameaca);
        }
        Chave chave = new Chave(renascimentos, ascensoes, nivel);
        Numeros celula = vale(calculo.padrao(chave), mudadas(jogoId).get(chave));

        long[] pesos = atributos.stream()
                .mapToLong(a -> Math.max(0, base.getOrDefault(a.getId(), 0))).toArray();
        long[] partes = dividir(
                comParteFixa(celula.atributos(), renascimentos * calculo.npcAtributos(), percentual), pesos);
        List<ValoresNpcResponse.Atributo> sugeridos = IntStream.range(0, atributos.size())
                .mapToObj(i -> {
                    AtributoConfig atributo = atributos.get(i);
                    long valor = minimo(atributo) + partes[i];
                    // Nenhuma dificuldade sai mais fraca do que os valores dela
                    Integer piso = base.get(atributo.getId());
                    if (piso != null) {
                        valor = Math.max(valor, piso);
                    }
                    if (atributo.getValorMaximo() != null) {
                        valor = Math.min(valor, atributo.getValorMaximo());
                    }
                    return new ValoresNpcResponse.Atributo(atributo.getId(), Math.toIntExact(valor));
                })
                .toList();

        List<BonusConfig> bonus = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        long[] porBonus = dividirGloria(jogoId,
                comParteFixa(celula.gloria(), renascimentos * calculo.npcBonus(), percentual),
                dificuldade.getFoco(), bonus, atributos, sugeridos, nivel, classeId);
        List<ValoresNpcResponse.Gloria> gloria = IntStream.range(0, bonus.size())
                .mapToObj(i -> new ValoresNpcResponse.Gloria(bonus.get(i).getId(), Math.toIntExact(porBonus[i])))
                .toList();
        List<PontosDaFichaResponse.BonusAMais> aMais = IntStream.range(0, bonus.size())
                .filter(i -> porBonus[i] > 0)
                .mapToObj(i -> new PontosDaFichaResponse.BonusAMais(bonus.get(i).getId(), null,
                        bonus.get(i).getNome(), Math.toIntExact(porBonus[i]), PontosDaFichaResponse.Origem.DIFICULDADE))
                .toList();
        return new ValoresNpcResponse(config.getXpNecessaria(), true, vida, sugeridos, gloria,
                pontosDaPrevia(jogador, soma(sugeridos), aptidoes, aMais), vidaInicial, ameaca);
    }

    /**
     * Metade no ataque do foco (a sobra é dele) e metade na melhor defesa. Se a regra da luta cita uma sigla
     * que o jogo não tem, divide igualmente entre todos os bônus.
     */
    private long[] dividirGloria(Long jogoId, long total, FocoNpc foco, List<BonusConfig> bonus,
                                 List<AtributoConfig> atributos, List<ValoresNpcResponse.Atributo> sugeridos,
                                 int nivel, Long classeId) {
        ConfigConflito luta = regrasConflitoService.config(jogoId);
        String doAtaque = foco == FocoNpc.MAGICO && luta.ataqueMagico() != null
                ? luta.ataqueMagico() : luta.ataqueFisico();
        int ataque = posicao(bonus, doAtaque);
        int[] defesas = luta.defesas().stream().mapToInt(sigla -> posicao(bonus, sigla)).toArray();
        if (ataque < 0 || defesas.length == 0 || IntStream.of(defesas).anyMatch(i -> i < 0)) {
            return dividir(total, new long[bonus.size()]);
        }
        Map<String, Integer> variaveis = new HashMap<>();
        for (int i = 0; i < atributos.size(); i++) {
            variaveis.put(atributos.get(i).getAbreviacao(), sugeridos.get(i).valor());
        }
        variaveis.put("nivel", nivel);
        Map<Long, Double> daClasse = new HashMap<>();
        if (classeId != null) {
            classeBonusRepository.findByClasseIdWithBonusConfig(classeId).forEach(c ->
                    daClasse.put(c.getBonus().getId(), c.getValorPorNivel().doubleValue() * nivel));
        }
        int melhor = defesas[0];
        double maior = defesa(bonus.get(melhor), variaveis, daClasse);
        for (int i = 1; i < defesas.length; i++) {
            double soma = defesa(bonus.get(defesas[i]), variaveis, daClasse);
            if (soma > maior) {
                maior = soma;
                melhor = defesas[i];
            }
        }
        long[] partes = new long[bonus.size()];
        partes[ataque] += (total + 1) / 2;
        partes[melhor] += total / 2;
        return partes;
    }

    private double defesa(BonusConfig bonus, Map<String, Integer> variaveis, Map<Long, Double> daClasse) {
        double daFormula = 0;
        String formula = bonus.getFormulaBase();
        if (formula != null && !formula.isBlank()) {
            try {
                daFormula = formulaEvaluatorService.calcularDerivado(formula, variaveis);
            } catch (RuntimeException e) {
                // Fórmula que não se resolve vale 0, como na ficha
                log.warn("Fórmula do bônus {} não se resolveu: {}", bonus.getId(), e.getMessage());
            }
        }
        return daFormula + daClasse.getOrDefault(bonus.getId(), 0.0);
    }

    private static int posicao(List<BonusConfig> bonus, String sigla) {
        return IntStream.range(0, bonus.size())
                .filter(i -> sigla != null && sigla.equalsIgnoreCase(bonus.get(i).getSigla()))
                .findFirst().orElse(-1);
    }

    private static int soma(List<ValoresNpcResponse.Atributo> atributos) {
        return atributos.stream().mapToInt(ValoresNpcResponse.Atributo::valor).sum();
    }

    /** Antes de salvar o total é o do jogador, e só atributo vem preenchido. */
    private static PontosDaFichaResponse pontosDaPrevia(PontosFichaService.PontosFicha jogador, int atributos,
                                                        boolean aptidoes,
                                                        List<PontosDaFichaResponse.BonusAMais> bonusAMais) {
        return new PontosDaFichaResponse(
                PontosDaFichaResponse.Saldo.de(jogador.atributo(), atributos, jogador.atributo()),
                aptidoes ? PontosDaFichaResponse.Saldo.de(jogador.aptidao(), 0, jogador.aptidao()) : null,
                PontosDaFichaResponse.Saldo.de(jogador.vantagem(), 0, jogador.vantagem()), bonusAMais);
    }

    private static int minimo(AtributoConfig atributo) {
        return Objects.requireNonNullElse(atributo.getValorMinimo(), 0);
    }

    /** A dificuldade não multiplica a parte fixa do renascimento. */
    private static long comParteFixa(int celula, int fixo, int percentual) {
        int parte = Math.min(celula, fixo);
        return parte + escalar(celula - parte, percentual);
    }

    private static long escalar(int pontos, int percentual) {
        return ((long) pontos * percentual + 50) / 100;
    }

    /** Na proporção dos pesos (todos zero: partes iguais); a sobra vai 1 a 1 aos maiores restos, na ordem. */
    private static long[] dividir(long pontos, long[] pesos) {
        long[] partes = new long[pesos.length];
        long soma = 0;
        for (long peso : pesos) {
            soma += peso;
        }
        long[] usados = pesos;
        if (soma == 0) {
            usados = IntStream.range(0, pesos.length).mapToLong(i -> 1).toArray();
            soma = pesos.length;
        }
        long[] restos = new long[pesos.length];
        long sobra = pontos;
        for (int i = 0; i < pesos.length; i++) {
            partes[i] = pontos * usados[i] / soma;
            restos[i] = pontos * usados[i] % soma;
            sobra -= partes[i];
        }
        // Ordenação estável: no empate fica a ordem de exibição
        List<Integer> maiores = IntStream.range(0, pesos.length).boxed()
                .sorted(Comparator.comparingLong((Integer i) -> restos[i]).reversed())
                .toList();
        for (int i = 0; i < sobra && i < maiores.size(); i++) {
            partes[maiores.get(i)]++;
        }
        return partes;
    }

    /** Guarda só o que difere do padrão; nada difere, nulo. */
    private static CelulaNpc semOPadrao(CelulaNpc celula, Numeros padrao) {
        Integer atributos = Objects.equals(celula.atributos(), padrao.atributos()) ? null : celula.atributos();
        Integer gloria = Objects.equals(celula.gloria(), padrao.gloria()) ? null : celula.gloria();
        return atributos == null && gloria == null ? null : new CelulaNpc(celula.renascimentos(),
                celula.ascensoes(), celula.nivel(), atributos, gloria);
    }

    private static void validar(List<CelulaNpc> celulas) {
        Set<Chave> vistas = new HashSet<>();
        for (CelulaNpc celula : celulas) {
            if (celula == null || foraDaFaixa(celula.atributos()) || foraDaFaixa(celula.gloria())) {
                throw new ValidationException("Cada número da tabela vai de 0 a " + MAXIMO + ".");
            }
            if (!vistas.add(Chave.de(celula))) {
                throw new ValidationException("A mesma célula aparece duas vezes.");
            }
        }
    }

    private static boolean foraDaFaixa(Integer valor) {
        return valor != null && (valor < 0 || valor > MAXIMO);
    }

    private Map<Chave, CelulaNpc> mudadas(Long jogoId) {
        Map<Chave, CelulaNpc> porChave = new HashMap<>();
        regrasJogoRepository.findByJogoId(jogoId)
                .ifPresent(r -> r.getTabelaNpc().forEach(c -> porChave.put(Chave.de(c), c)));
        return porChave;
    }

    private void gravar(Long jogoId, List<CelulaNpc> celulas) {
        List<CelulaNpc> emOrdem = celulas.stream()
                .sorted(Comparator.comparingInt(CelulaNpc::renascimentos)
                        .thenComparingInt(CelulaNpc::ascensoes)
                        .thenComparingInt(CelulaNpc::nivel))
                .toList();
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId).orElse(null);
        if (emOrdem.equals(regras == null ? List.of() : regras.getTabelaNpc())) {
            return;
        }
        if (regras == null) {
            regras = RegrasJogo.builder().jogo(jogoRepository.findById(jogoId)
                    .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId))).build();
        }
        regras.setTabelaNpc(new ArrayList<>(emOrdem));
        regrasJogoRepository.saveAndFlush(regras);
        eventos.regras(jogoId);
    }

    private static Numeros vale(Numeros padrao, CelulaNpc mudada) {
        return mudada == null ? padrao : new Numeros(
                Objects.requireNonNullElse(mudada.atributos(), padrao.atributos()),
                Objects.requireNonNullElse(mudada.gloria(), padrao.gloria()));
    }

    private Calculo calculo(Long jogoId) {
        boolean renasce = partesDoJogoService.doJogo(jogoId).ligada(ParteDoJogo.RENASCIMENTO);
        List<TabelaNpcResponse.Etapa> etapas = new ArrayList<>();
        etapas.add(new TabelaNpcResponse.Etapa(0, 0));
        int total = 0;
        int porCiclo = 0;
        int paraAscender = 0;
        int npcAtributos = 0;
        int npcBonus = 0;
        if (renasce) {
            RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(jogoId);
            total = escada.renascimento().size();
            porCiclo = escada.gloriaPorCiclo();
            paraAscender = escada.gloriaParaAscender();
            npcAtributos = escada.npcAtributosPorRenascimento();
            npcBonus = escada.npcBonusPorRenascimento();
            for (int k = 1; k <= total; k++) {
                etapas.add(new TabelaNpcResponse.Etapa(k, 0));
            }
            for (int k = 1; k <= escada.ascensao().size(); k++) {
                etapas.add(new TabelaNpcResponse.Etapa(total, k));
            }
        }
        List<NivelConfig> niveis = nivelRepository.findByJogoIdOrderByNivel(jogoId).stream()
                .filter(n -> n.getNivel() >= 1).toList();
        return new Calculo(etapas, niveis, total, porCiclo, paraAscender, npcAtributos, npcBonus);
    }

    /** O que é preciso para o padrão de qualquer célula. Glória por ciclo 0: renascimento desligado. */
    private record Calculo(List<TabelaNpcResponse.Etapa> etapas, List<NivelConfig> niveis, int renascimentosDaEscada,
                           int gloriaPorCiclo, int gloriaParaAscender, int npcAtributos, int npcBonus) {

        /** A etapa e o nível existem neste jogo. */
        boolean tem(CelulaNpc celula) {
            return niveis.stream().anyMatch(n -> n.getNivel() == celula.nivel()) && etapas.contains(
                    new TabelaNpcResponse.Etapa(celula.renascimentos(), celula.ascensoes()));
        }

        Numeros padrao(Chave chave) {
            return new Numeros(atributos(chave), gloria(chave));
        }

        private int atributos(Chave chave) {
            int dosNiveis = niveis.stream().filter(n -> n.getNivel() <= chave.nivel())
                    .mapToInt(n -> Objects.requireNonNullElse(n.getPontosAtributo(), 0)).sum();
            return dosNiveis + chave.ascensoes() * pontosGuardadosPorCiclo() + chave.renascimentos() * npcAtributos;
        }

        /** O que sobra de cada ascensão. Espera a resposta da mesa. */
        private int pontosGuardadosPorCiclo() {
            return niveis.stream().filter(n -> n.getNivel() == 1)
                    .mapToInt(n -> Objects.requireNonNullElse(n.getPontosAtributo(), 0)).findFirst().orElse(0);
        }

        /** Ciclos completos mais a parte do ciclo atual. */
        private int gloria(Chave chave) {
            return chave.renascimentos() * npcBonus + gloriaDosCiclos(chave);
        }

        private int gloriaDosCiclos(Chave chave) {
            int ultimo = niveis.isEmpty() ? 1 : niveis.getLast().getNivel();
            if (chave.ascensoes() == 0) {
                return gloriaDoRenascimento() * chave.renascimentos()
                        + arredondar((long) gloriaDoRenascimento() * chave.nivel(), ultimo);
            }
            return gloriaDoRenascimento() * (renascimentosDaEscada + 1)
                    + gloriaDaAscensao() * (chave.ascensoes() - 1)
                    + arredondar((long) gloriaDaAscensao() * chave.nivel(), ultimo);
        }

        private int gloriaDoRenascimento() {
            return (gloriaPorCiclo + 1) / 2;
        }

        private int gloriaDaAscensao() {
            return Math.max(gloriaDoRenascimento(), gloriaParaAscender);
        }

        /** Inteiro mais próximo, meio para cima. */
        private static int arredondar(long parte, int todo) {
            return (int) ((2 * parte + todo) / (2L * todo));
        }
    }
}
