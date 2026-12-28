package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AnotarRenascimentosRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoAtoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoPreviaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.FichaBonus;
import br.com.hydroom.rpg.fichacontrolador.model.FichaRenascimento;
import br.com.hydroom.rpg.fichacontrolador.model.FichaXpLancamento;
import br.com.hydroom.rpg.fichacontrolador.model.FotoDoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.model.NivelConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoLancamentoXp;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRenascimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** O Mestre anota em que renascimento e em que ascensão o personagem está, ou faz renascer e ascender. */
@Service
@RequiredArgsConstructor
public class RenascimentoService {

    private final FichaRepository fichaRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final RenascimentoRegra renascimentoRegra;
    private final GloriaDoCiclo gloriaDoCiclo;
    private final FichaService fichaService;
    private final FichaResumoService fichaResumoService;
    private final Eventos eventos;
    private final EntityManager entityManager;
    private final FichaRenascimentoRepository atoRepository;
    private final FichaAtributoRepository atributoRepository;
    private final FichaBonusRepository bonusRepository;
    private final FichaVantagemRepository vantagemRepository;
    private final ConfiguracaoNivelRepository nivelConfigRepository;
    private final XpDoNivel xpDoNivel;
    private final PontosFichaService pontosFichaService;
    private final XpLancamentos xpLancamentos;
    private final CarteiraLancamentos carteiraLancamentos;
    private final FichaXpService fichaXpService;
    private final RecuperacaoDoNivel recuperacaoDoNivel;
    private final CompanheirosService companheirosService;
    private final VantagemAutoConcessaoService vantagemAutoConcessaoService;
    private final HabilidadeProgressaoService habilidadeProgressaoService;

    @Transactional
    public FichaResumoResponse anotar(Long fichaId, AnotarRenascimentosRequest request) {
        Ficha ficha = travar(fichaId);
        int renascimentos = request.renascimentos();
        int ascensoes = request.ascensoes();
        int tinhaRenascimentos = Objects.requireNonNullElse(ficha.getRenascimentos(), 0);
        int tinhaAscensoes = Objects.requireNonNullElse(ficha.getAscensoes(), 0);
        if (renascimentos == tinhaRenascimentos && ascensoes == tinhaAscensoes) {
            return fichaResumoService.getResumo(fichaId);
        }
        if (ultimoAto(fichaId).isPresent()) {
            throw new ConflictException("Este personagem já renasceu aqui. Use Renascer ou desfaça antes.");
        }
        // Aqui só se conta a etapa: os pontos guardados ficariam os do número antigo
        if (atoRepository.findFirstByFichaIdAndInformadoIsTrueAndDesfeitoEmIsNullOrderByIdDesc(fichaId).isPresent()) {
            throw new ConflictException(
                    "Este personagem tem ciclos passados informados. Acerte por Já renasceu antes.");
        }

        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(ficha.getJogo().getId());
        conferirContadores(ficha, escada, renascimentos, ascensoes);
        if (!Boolean.TRUE.equals(request.passarPorCima()) && escada.gloriaParaAscender() > 0) {
            for (int etapa = Math.max(1, tinhaAscensoes); etapa < ascensoes; etapa++) {
                int gloria = gloriaDoCiclo.noCiclo(fichaId, renascimentos, etapa, null);
                if (gloria < escada.gloriaParaAscender()) {
                    throw new BusinessException(faltaGloria(etapa, gloria, escada));
                }
            }
        }

        ficha.setRenascimentos(renascimentos);
        ficha.setAscensoes(ascensoes);
        fichaRepository.saveAndFlush(ficha);
        fichaService.recalcularFicha(fichaId);

        String feito = renascimentos < tinhaRenascimentos || ascensoes < tinhaAscensoes
                ? "corrigiu os renascimentos"
                : ascensoes > tinhaAscensoes ? "anotou a " + ascensoes + "ª ascensão"
                : "anotou o " + renascimentos + "º renascimento";
        eventos.ficha(ficha, Parte.FICHA, feito);
        return fichaResumoService.getResumo(fichaId);
    }

    /** Só confere o que muda: a escada pode ter encolhido depois. */
    static void conferirContadores(Ficha ficha, RenascimentoRegra.Escada escada, int renascimentos, int ascensoes) {
        int tinhaRenascimentos = valor(ficha.getRenascimentos());
        int tinhaAscensoes = valor(ficha.getAscensoes());
        int limite = escada.renascimento().size();
        if (renascimentos != tinhaRenascimentos && renascimentos > limite) {
            throw new BusinessException("Este jogo tem " + limite + " renascimentos.");
        }
        if (ascensoes != tinhaAscensoes && ascensoes > escada.ascensao().size()) {
            throw new BusinessException("Este jogo tem " + escada.ascensao().size() + " ascensões.");
        }
        // Só ao avançar: corrigir para menos passa mesmo que a escada tenha crescido
        if (ascensoes > 0 && renascimentos < limite
                && (ascensoes > tinhaAscensoes || renascimentos < tinhaRenascimentos)) {
            throw new BusinessException("A ascensão vem depois do " + limite + "º renascimento.");
        }
    }

    /** Do mais novo ao mais velho. Mestre do jogo ou dono da ficha; de NPC, só o Mestre. */
    @Transactional(readOnly = true)
    public List<RenascimentoAtoResponse> listar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        fichaXpService.exigirLeitura(ficha);
        Long ultimo = ultimoAto(fichaId).map(FichaRenascimento::getId).orElse(null);
        return atoRepository.findByFichaIdOrderByIdDesc(fichaId).stream()
                .map(a -> new RenascimentoAtoResponse(a.getId(), a.getTipo(), a.getNumero(), a.getNivelAntes(),
                        a.getXpAntes(), a.getMotivo(), a.getAutorNome(), a.getCreatedAt(), a.getLancamentoXpId(),
                        a.getDesfeitoEm(), a.getDesfeitoPorNome(), a.getLancamentoXpDesfeitoId(),
                        a.getId().equals(ultimo), Boolean.TRUE.equals(a.getInformado()),
                        a.getFoto().digitados() == null ? null : a.getFoto().digitados().renascimentos(),
                        a.getFoto().digitados() == null ? null : a.getFoto().digitados().ascensoes()))
                .toList();
    }

    /**
     * Volta ao nível 1 guardando a base e o que já ganhou. Com {@code simular}, a transação é desfeita e
     * ninguém é avisado.
     */
    @Transactional
    public RenascimentoPreviaResponse renascer(Long fichaId, RenascerRequest request) {
        Ficha ficha = trancar(fichaId, "Apenas o Mestre faz um personagem renascer.");
        Long jogoId = ficha.getJogo().getId();
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(jogoId);
        boolean renascimento = request.tipo() == TipoRenascimento.RENASCIMENTO;
        exigirQuePossa(ficha, escada, request);

        // Cria o que faltar (atributo ou bônus novo no jogo) e garante os números de antes em dia
        fichaService.recalcularFicha(fichaId);
        List<String> avisos = new ArrayList<>();
        exigirGloria(ficha, escada, request, avisos);
        List<FichaAtributo> atributos = atributoRepository.findByFichaIdWithConfig(fichaId);
        Map<Long, FichaAtributo> porConfig = atributos.stream()
                .collect(Collectors.toMap(a -> a.getAtributoConfig().getId(), Function.identity()));
        Map<Long, FichaBonus> bonus = bonusRepository.findByFichaIdWithConfig(fichaId).stream()
                .collect(Collectors.toMap(b -> b.getBonusConfig().getId(), Function.identity()));
        Map<Long, Integer> bases = basesPedidas(request, porConfig);
        Map<Long, Integer> ganhos = ganhosPedidos(request, escada, porConfig);
        int usados = conferirOutros(request, escada, porConfig, bonus);

        Fotografia fotografia = fotografar(ficha, atributos);
        FotoDoRenascimento.Atual atuaisAntes = recuperacaoDoNivel.atuais(ficha);
        long xpAntes = Objects.requireNonNullElse(ficha.getXp(), 0L);
        int nivelAntes = Objects.requireNonNullElse(ficha.getNivel(), 1);
        List<FotoDoRenascimento.Outros> outros = Objects.requireNonNullElse(request.outros(),
                        List.<RenascerRequest.PontoOutros>of()).stream()
                .map(o -> new FotoDoRenascimento.Outros(o.atributoConfigId(), o.bonusConfigId(), o.valor())).toList();
        FichaRenascimento ato = FichaRenascimento.builder()
                .ficha(ficha).tipo(request.tipo()).numero(request.numero())
                .nivelAntes(nivelAntes).xpAntes(xpAntes)
                .foto(new FotoDoRenascimento(atributoRepository.findByFichaId(fichaId).stream()
                        .map(a -> new FotoDoRenascimento.Atributo(a.getAtributoConfig().getId(),
                                valor(a.getBase()), valor(a.getNivel()))).toList(), outros))
                .pontosAtributoAntes(ficha.getPontosAtributoGuardados())
                .pontosAptidaoAntes(ficha.getPontosAptidaoGuardados())
                .pontosVantagemAntes(ficha.getPontosVantagemGuardados())
                .motivo(request.motivo() == null || request.motivo().isBlank() ? null : request.motivo())
                .autorNome(carteiraLancamentos.autor())
                .build();

        avisarPontosPerdidos(ficha, fotografia.retrato(), avisos);
        PontosFichaService.PontosFicha totais = pontosFichaService.calcularTotais(ficha);
        bases.forEach((id, base) -> porConfig.get(id).setBase(base));
        avisarBaseMaior(ficha, atributos, avisos);
        ganhos.forEach((id, ganho) -> porConfig.get(id).setBase(valor(porConfig.get(id).getBase()) + ganho));
        // Inclusive o de atributo excluído: se ele voltar, não traz pontos do ciclo passado
        List<FichaAtributo> todos = atributoRepository.findByFichaId(fichaId);
        todos.forEach(a -> a.setNivel(0));
        atributoRepository.saveAll(todos);
        somarOutros(outros, porConfig, bonus, 1);

        ficha.setPontosAtributoGuardados(atributos.stream().mapToInt(a -> valor(a.getBase())).sum());
        ficha.setPontosAptidaoGuardados(totais.aptidao());
        // calcularTotais soma de novo o que as desvantagens devolvem
        int vantagemGanha = renascimento ? escada.renascerPontosVantagem() : 0;
        ficha.setPontosVantagemGuardados(totais.vantagem() - vantagemRepository.somarPontosDevolvidos(fichaId)
                + vantagemGanha);
        contar(ficha, request.tipo(), 1);
        ficha.setXp(0L);
        ficha.setNivel(1);
        fichaRepository.saveAndFlush(ficha);

        ato.setLancamentoXpId(xpLancamentos.registrar(ficha, TipoLancamentoXp.RENASCIMENTO, -xpAntes, nivelAntes,
                ato.getMotivo(), null).getId());
        atoRepository.save(ato);
        fichaService.recalcularFicha(fichaId);
        boolean encheu = recuperacaoDoNivel.aoRenascer(ficha);
        ato.setFoto(new FotoDoRenascimento(ato.getFoto().atributos(), outros,
                new FotoDoRenascimento.Atuais(atuaisAntes, recuperacaoDoNivel.atuais(ficha)), null));
        atoRepository.save(ato);
        List<String> companheiros = companheirosService.acompanharDono(ficha);
        eventos.ficha(ficha, Parte.FICHA, renascimento ? "renasceu" : "ascendeu");

        if (renascimento) {
            avisarGanhosQueFaltam(request, escada, atributos.size(), usados, avisos);
            int xpAMais = xpDoNivel.aMais(ficha);
            if (xpAMais > 0) {
                avisos.add("Cada nível pede " + xpAMais + "% a mais de XP.");
            }
        }
        List<RenascimentoRegra.Etapa> etapas = renascimento ? escada.renascimento() : escada.ascensao();
        RenascimentoRegra.Etapa etapa = RenascimentoRegra.etapa(etapas, request.numero());
        RenascimentoRegra.Dado dado = etapa == null ? null : etapa.dado();
        boolean simular = Boolean.TRUE.equals(request.simular());
        RenascimentoPreviaResponse resposta = new RenascimentoPreviaResponse(request.tipo(), request.numero(),
                etapas.size(), simular ? null : ato.getId(), dado,
                renascimento && dado != null && escada.ganhaCom20() ? etapa.maximo() : 0,
                fotografia.retrato(), retrato(ficha), mudancas(fotografia, atributos), companheiros, encheu, avisos,
                renascimento ? escada.renascerDadoBase() : 0, vantagemGanha,
                renascimento ? escada.renascerPontosOutros() : 0, usados);
        if (simular) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        return resposta;
    }

    /** Só o último. Os atributos voltam à foto; o XP ganho depois continua somado. */
    @Transactional
    public RenascimentoPreviaResponse desfazer(Long fichaId, Long atoId, boolean simular) {
        Ficha ficha = trancar(fichaId, "Apenas o Mestre desfaz um renascimento.");
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new ValidationException("Esta ficha está encerrada.");
        }
        FichaRenascimento ato = atoRepository.findById(atoId)
                .filter(a -> a.getFicha().getId().equals(fichaId))
                .orElseThrow(() -> new ResourceNotFoundException("Renascimento não encontrado: " + atoId));
        boolean renascimento = ato.getTipo() == TipoRenascimento.RENASCIMENTO;
        int feitos = valor(renascimento ? ficha.getRenascimentos() : ficha.getAscensoes());
        if (feitos != ato.getNumero() || ultimoAto(fichaId).filter(u -> u.getId().equals(atoId)).isEmpty()) {
            throw new ConflictException("Só dá para desfazer o último.");
        }

        fichaService.recalcularFicha(fichaId);
        List<FichaAtributo> atributos = atributoRepository.findByFichaIdWithConfig(fichaId);
        Fotografia fotografia = fotografar(ficha, atributos);
        long xpAgora = Objects.requireNonNullElse(ficha.getXp(), 0L);
        int nivelAgora = Objects.requireNonNullElse(ficha.getNivel(), 1);
        LimiteDaFicha.XP.conferirSoma(xpAgora, ato.getXpAntes());
        FotoDoRenascimento.Atuais atuais = ato.getFoto().atuais();
        boolean voltamOsAtuais = atuais != null && atuais.depois().equals(recuperacaoDoNivel.atuais(ficha));

        Map<Long, FichaAtributo> porConfig = atributoRepository.findByFichaId(fichaId).stream()
                .collect(Collectors.toMap(a -> a.getAtributoConfig().getId(), Function.identity()));
        Map<Long, FichaBonus> bonus = bonusRepository.findByFichaId(fichaId).stream()
                .collect(Collectors.toMap(b -> b.getBonusConfig().getId(), Function.identity()));
        ato.getFoto().atributos().forEach(antes -> {
            FichaAtributo atributo = porConfig.get(antes.atributoConfigId());
            if (atributo != null) {
                atributo.setBase(antes.base());
                atributo.setNivel(antes.nivel());
            }
        });
        somarOutros(ato.getFoto().outros(), porConfig, bonus, -1);
        ficha.setPontosAtributoGuardados(ato.getPontosAtributoAntes());
        ficha.setPontosAptidaoGuardados(ato.getPontosAptidaoAntes());
        ficha.setPontosVantagemGuardados(ato.getPontosVantagemAntes());
        contar(ficha, ato.getTipo(), -1);
        long xp = xpAgora + ato.getXpAntes();
        int nivel = fichaXpService.nivelDoXp(
                ficha, xpDoNivel.semPerder(ficha, xp, ato.getNivelAntes()), ato.getNivelAntes());
        ficha.setXp(xp);
        ficha.setNivel(nivel);
        fichaRepository.saveAndFlush(ficha);
        // Só o que ele ainda não tinha alcançado antes de renascer
        for (int n = ato.getNivelAntes() + 1; n <= nivel; n++) {
            vantagemAutoConcessaoService.concederVantagensParaNivel(ficha, n);
        }
        habilidadeProgressaoService.aoAlcancar(ficha, ato.getNivelAntes(), nivel);
        FichaXpLancamento lancamento = xpLancamentos.registrar(ficha, TipoLancamentoXp.RENASCIMENTO,
                ato.getXpAntes(), nivelAgora, renascimento ? "Renascimento desfeito" : "Ascensão desfeita", null);
        ato.setLancamentoXpDesfeitoId(lancamento.getId());
        ato.setDesfeitoEm(LocalDateTime.now());
        ato.setDesfeitoPorNome(carteiraLancamentos.autor());
        atoRepository.saveAndFlush(ato);
        fichaService.recalcularFicha(fichaId);
        recuperacaoDoNivel.aoDesfazerRenascimento(ficha, voltamOsAtuais ? atuais.antes() : null);
        List<String> companheiros = companheirosService.acompanharDono(ficha);
        eventos.ficha(ficha, Parte.FICHA, renascimento ? "desfez o renascimento" : "desfez a ascensão");

        List<String> avisos = new ArrayList<>(fichaXpService.avisos(ficha, nivel));
        if (!voltamOsAtuais) {
            avisos.add("A vida ou a essência mudou depois " + (renascimento ? "do renascimento" : "da ascensão")
                    + ": as atuais não voltam ao que eram.");
        }
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(ficha.getJogo().getId());
        RenascimentoPreviaResponse resposta = new RenascimentoPreviaResponse(ato.getTipo(), ato.getNumero(),
                (renascimento ? escada.renascimento() : escada.ascensao()).size(), ato.getId(), null, 0,
                fotografia.retrato(), retrato(ficha), mudancas(fotografia, atributos), companheiros, false,
                avisos, 0, 0, 0, 0);
        if (simular) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        return resposta;
    }

    static boolean emJogo(Ficha ficha) {
        return ficha.getStatus() == FichaStatus.ATIVA || ficha.getStatus() == FichaStatus.COMPLETA;
    }

    /** Feito no aplicativo: o informado se corrige informando de novo. */
    Optional<FichaRenascimento> ultimoAto(Long fichaId) {
        return atoRepository.findFirstByFichaIdAndInformadoIsNullAndDesfeitoEmIsNullOrderByIdDesc(fichaId);
    }

    /** Tudo o que recusa, já com a ficha travada. */
    private void exigirQuePossa(Ficha ficha, RenascimentoRegra.Escada escada, RenascerRequest request) {
        if (ficha.ehCompanheiro()) {
            throw new ValidationException("Um companheiro acompanha o dono e não renasce.");
        }
        if (!emJogo(ficha)) {
            throw new ValidationException("Só um personagem em jogo pode renascer.");
        }
        int renascimentos = valor(ficha.getRenascimentos());
        int ascensoes = valor(ficha.getAscensoes());
        TipoRenascimento proximo = RenascimentoRegra.proximo(escada, renascimentos, ascensoes);
        int feitos = request.tipo() == TipoRenascimento.RENASCIMENTO ? renascimentos : ascensoes;
        if (request.numero() <= feitos || proximo != null
                && (request.tipo() != proximo || request.numero() != feitos + 1)) {
            throw new ConflictException("A ficha mudou. Confira de novo antes de confirmar.");
        }
        if (proximo == null) {
            throw new ValidationException(ficha.getNome()
                    + " já fez todos os renascimentos e ascensões deste jogo.");
        }
        List<Integer> abrem = nivelConfigRepository.findByJogoIdOrderByNivel(ficha.getJogo().getId()).stream()
                .filter(n -> Boolean.TRUE.equals(n.getPermitirRenascimento())).map(NivelConfig::getNivel).toList();
        if (abrem.isEmpty()) {
            throw new ValidationException("Nenhum nível deste jogo permite renascer.");
        }
        int nivel = Objects.requireNonNullElse(ficha.getNivel(), 1);
        if (!abrem.contains(nivel)) {
            throw new ValidationException(nivel < abrem.getFirst()
                    ? "Neste jogo se renasce a partir do nível " + abrem.getFirst() + "."
                    : "O nível " + nivel + " não permite renascer neste jogo.");
        }
    }

    /** A mesma exigência de anotar a ascensão seguinte. Na prévia, só avisa. */
    private void exigirGloria(Ficha ficha, RenascimentoRegra.Escada escada, RenascerRequest request,
                              List<String> avisos) {
        int etapa = valor(ficha.getAscensoes());
        if (request.tipo() != TipoRenascimento.ASCENSAO || etapa == 0 || escada.gloriaParaAscender() == 0) {
            return;
        }
        int gloria = gloriaDoCiclo.noCiclo(ficha.getId(), valor(ficha.getRenascimentos()), etapa, null);
        if (gloria >= escada.gloriaParaAscender()) {
            return;
        }
        String falta = faltaGloria(etapa, gloria, escada);
        if (!Boolean.TRUE.equals(request.simular()) && !Boolean.TRUE.equals(request.passarPorCima())) {
            throw new BusinessException(falta);
        }
        avisos.add(falta);
    }

    private static String faltaGloria(int etapa, int gloria, RenascimentoRegra.Escada escada) {
        return "A " + etapa + "ª ascensão tem " + gloria + " de " + escada.gloriaParaAscender() + " de Glória.";
    }

    private static Map<Long, Integer> basesPedidas(RenascerRequest request, Map<Long, FichaAtributo> porConfig) {
        Map<Long, Integer> bases = new LinkedHashMap<>();
        for (var pedida : Objects.requireNonNullElse(request.bases(), List.<RenascerRequest.BaseMantida>of())) {
            FichaAtributo atributo = daFicha(porConfig, pedida.atributoConfigId());
            int maximo = valor(atributo.getBase()) + valor(atributo.getNivel());
            if (pedida.base() > maximo) {
                throw new ValidationException("A base de " + atributo.getAtributoConfig().getNome()
                        + " vai até " + maximo + ".");
            }
            if (bases.put(pedida.atributoConfigId(), pedida.base()) != null) {
                throw repetido(atributo);
            }
        }
        return bases;
    }

    private static Map<Long, Integer> ganhosPedidos(RenascerRequest request, RenascimentoRegra.Escada escada,
                                                    Map<Long, FichaAtributo> porConfig) {
        Map<Long, Integer> ganhos = new LinkedHashMap<>();
        int dado = request.tipo() == TipoRenascimento.RENASCIMENTO ? escada.renascerDadoBase() : 0;
        for (var ganho : Objects.requireNonNullElse(request.ganhosBase(), List.<RenascerRequest.GanhoBase>of())) {
            FichaAtributo atributo = daFicha(porConfig, ganho.atributoConfigId());
            if (ganho.valor() > dado) {
                throw new ValidationException(dado == 0 ? "Aqui não se ganha base."
                        : "O ganho de " + atributo.getAtributoConfig().getNome() + " vai de 0 a " + dado + ".");
            }
            if (ganhos.put(ganho.atributoConfigId(), ganho.valor()) != null) {
                throw repetido(atributo);
            }
        }
        return ganhos;
    }

    /** @return quantos pontos o pedido distribui */
    private static int conferirOutros(RenascerRequest request, RenascimentoRegra.Escada escada,
                                      Map<Long, FichaAtributo> porConfig, Map<Long, FichaBonus> bonus) {
        int limite = request.tipo() == TipoRenascimento.RENASCIMENTO ? escada.renascerPontosOutros() : 0;
        int soma = 0;
        for (var ponto : Objects.requireNonNullElse(request.outros(), List.<RenascerRequest.PontoOutros>of())) {
            if ((ponto.atributoConfigId() == null) == (ponto.bonusConfigId() == null)) {
                throw new ValidationException("Em Outros, escolha um atributo ou um bônus.");
            }
            if (ponto.atributoConfigId() != null) {
                daFicha(porConfig, ponto.atributoConfigId());
            } else if (!bonus.containsKey(ponto.bonusConfigId())) {
                throw new ValidationException("Este bônus não existe nesta ficha.");
            }
            soma += ponto.valor();
        }
        if (soma > limite) {
            throw new ValidationException(limite == 0 ? "Aqui não se ganha ponto em Outros."
                    : "São " + limite + " pontos para Outros, e foram usados " + soma + ".");
        }
        return soma;
    }

    private static FichaAtributo daFicha(Map<Long, FichaAtributo> porConfig, Long atributoConfigId) {
        FichaAtributo atributo = porConfig.get(atributoConfigId);
        if (atributo == null) {
            throw new ValidationException("Este atributo não existe nesta ficha.");
        }
        return atributo;
    }

    private static ValidationException repetido(FichaAtributo atributo) {
        return new ValidationException(atributo.getAtributoConfig().getNome() + " veio mais de uma vez.");
    }

    /** Alvo que não existe mais é ignorado. */
    private static void somarOutros(List<FotoDoRenascimento.Outros> outros, Map<Long, FichaAtributo> atributos,
                                    Map<Long, FichaBonus> bonus, int sinal) {
        for (var ganho : outros) {
            if (ganho.atributoConfigId() != null) {
                FichaAtributo atributo = atributos.get(ganho.atributoConfigId());
                if (atributo != null) {
                    atributo.setOutrosGuardados(valor(atributo.getOutrosGuardados()) + sinal * ganho.valor());
                }
            } else {
                FichaBonus alvo = bonus.get(ganho.bonusConfigId());
                if (alvo != null) {
                    alvo.setOutros(valor(alvo.getOutros()) + sinal * ganho.valor());
                }
            }
        }
    }

    private static void contar(Ficha ficha, TipoRenascimento tipo, int quanto) {
        if (tipo == TipoRenascimento.RENASCIMENTO) {
            ficha.setRenascimentos(valor(ficha.getRenascimentos()) + quanto);
        } else {
            ficha.setAscensoes(valor(ficha.getAscensoes()) + quanto);
        }
    }

    private static void avisarPontosPerdidos(Ficha ficha, RenascimentoPreviaResponse.Retrato antes,
                                             List<String> avisos) {
        int livres = antes.pontosAtributo();
        if (livres > 0) {
            avisos.add(ficha.getNome() + " perde " + (livres == 1 ? "1 ponto de atributo que não distribuiu."
                    : livres + " pontos de atributo que não distribuiu."));
        }
    }

    /** Do segundo em diante: ponto do ciclo posto na base ficaria para sempre. */
    private static void avisarBaseMaior(Ficha ficha, List<FichaAtributo> atributos, List<String> avisos) {
        if (ficha.getPontosAtributoGuardados() == null) {
            return;
        }
        int aMais = atributos.stream().mapToInt(a -> valor(a.getBase())).sum() - ficha.getPontosAtributoGuardados();
        if (aMais > 0) {
            avisos.add("A base tem " + (aMais == 1 ? "1 ponto" : aMais + " pontos")
                    + " a mais que no último renascimento.");
        }
    }

    private static void avisarGanhosQueFaltam(RenascerRequest request, RenascimentoRegra.Escada escada,
                                              int atributos, int usados, List<String> avisos) {
        int faltam = atributos - (request.ganhosBase() == null ? 0 : request.ganhosBase().size());
        if (escada.renascerDadoBase() > 0 && faltam > 0) {
            avisos.add("Falta anotar o d" + escada.renascerDadoBase() + " de "
                    + (faltam == 1 ? "1 atributo." : faltam + " atributos."));
        }
        int livres = escada.renascerPontosOutros() - usados;
        if (livres > 0) {
            avisos.add((livres == 1 ? "Falta" : "Faltam") + " distribuir " + livres + " de "
                    + escada.renascerPontosOutros() + " pontos para Outros.");
        }
    }

    /** Os números de antes; as fichas de atributo continuam vivas e mudam depois. */
    private record Fotografia(RenascimentoPreviaResponse.Retrato retrato, Map<Long, int[]> atributos) {
    }

    private Fotografia fotografar(Ficha ficha, List<FichaAtributo> atributos) {
        return new Fotografia(retrato(ficha), atributos.stream().collect(Collectors.toMap(FichaAtributo::getId,
                a -> new int[]{valor(a.getBase()), valor(a.getNivel()), valor(a.getTotal())})));
    }

    private RenascimentoPreviaResponse.Retrato retrato(Ficha ficha) {
        FichaResumoResponse r = fichaResumoService.getResumo(ficha.getId());
        boolean npc = ficha.semSaldoDePontos();
        return new RenascimentoPreviaResponse.Retrato(r.nivel(), r.xp(), r.vidaTotal(), r.essenciaTotal(),
                r.ameacaTotal(), npc ? 0 : r.pontosAtributoDisponiveis(), npc ? 0 : r.pontosAptidaoDisponiveis(),
                npc ? 0 : r.pontosVantagemDisponiveis());
    }

    private static List<RenascimentoPreviaResponse.AtributoMudou> mudancas(Fotografia antes,
                                                                          List<FichaAtributo> atributos) {
        return atributos.stream().map(a -> {
            int[] foto = antes.atributos().get(a.getId());
            return new RenascimentoPreviaResponse.AtributoMudou(a.getAtributoConfig().getId(),
                    a.getAtributoConfig().getNome(), foto[0], foto[1], valor(a.getBase()), valor(a.getNivel()),
                    foto[2], valor(a.getTotal()));
        }).toList();
    }

    private static int valor(Integer numero) {
        return numero != null ? numero : 0;
    }

    /** A trava vem antes de qualquer outra leitura, como nos ajustes. */
    Ficha trancar(Long fichaId, String recusa) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        entityManager.refresh(ficha);
        Long usuarioId = usuarioRepository
                .findByEmail(SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não encontrado."))
                .getId();
        if (!participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException(recusa);
        }
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.RENASCIMENTO);
        return ficha;
    }

    private Ficha travar(Long fichaId) {
        Ficha ficha = trancar(fichaId, "Apenas o Mestre anota renascimentos.");
        if (ficha.ehCompanheiro()) {
            throw new BusinessException("Um companheiro acompanha o dono e não renasce.");
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new BusinessException("Esta ficha está encerrada.");
        }
        return ficha;
    }
}
