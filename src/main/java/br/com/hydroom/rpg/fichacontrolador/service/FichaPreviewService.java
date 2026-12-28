package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaPreviewRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaPreviewResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigemValorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigensFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Service para preview de cálculos da ficha sem persistir.
 *
 * <p>Aplica as mudanças informadas no request em memória, recalcula todos
 * os valores derivados e retorna o resultado sem gravar no banco.</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaPreviewService {

    private final ItensQueDao itensQueDao;
    private final FichaRepository fichaRepository;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaProspeccaoRepository fichaProspeccaoRepository;
    private final DadoProspeccaoConfigRepository dadoProspeccaoConfigRepository;
    private final ClasseBonusRepository classeBonusRepository;
    private final ClasseAptidaoBonusRepository classeAptidaoBonusRepository;
    private final RacaBonusAtributoRepository racaBonusAtributoRepository;
    private final FichaBonusRepository fichaBonusRepository;
    private final FichaVidaRepository fichaVidaRepository;
    private final FichaVidaMembroRepository fichaVidaMembroRepository;
    private final FichaEssenciaRepository fichaEssenciaRepository;
    private final FichaAmeacaRepository fichaAmeacaRepository;
    private final XpDoNivel xpDoNivel;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;

    private final FichaItemRepository fichaItemRepository;

    private final FichaCalculationService calculationService;
    private final PartesDoJogoService partesDoJogoService;
    private final EfeitosTemporariosService efeitosTemporariosService;
    private final CargaService cargaService;

    /**
     * Simula o recálculo da ficha com as mudanças informadas, sem persistir.
     *
     * @param fichaId ID da ficha base
     * @param request mudanças a aplicar em memória
     * @return valores recalculados
     */
    public FichaPreviewResponse simular(Long fichaId, FichaPreviewRequest request) {
        // 1. Carregar ficha
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        // 2. Verificar acesso de leitura
        verificarAcessoLeitura(ficha);

        Simulacao simulacao = calcularEmMemoria(ficha, carregarGravados(fichaId), request);

        // 7. Montar resposta
        return montarResposta(simulacao);
    }

    /**
     * De onde vem cada número gravado da ficha, pelo mesmo cálculo do preview. Não confere acesso:
     * quem chama já conferiu. Número cujas parcelas não fecham vem sem origens.
     *
     * @param gravados linhas da ficha que quem chama já leu; não são alteradas
     */
    OrigensFichaResponse origensDosGravados(Ficha ficha, Gravados gravados) {
        FichaVida vida = gravados.vida();
        FichaEssencia essencia = gravados.essencia();
        Simulacao simulacao = calcularEmMemoria(ficha, gravados, null);
        OrigensCalculo origens = simulacao.origens();
        PartesDoJogo partes = simulacao.partes();

        // As cópias têm o id da linha gravada: o total comparado é sempre o gravado.
        Map<Long, List<OrigemValorResponse>> deAtributos = simulacao.atributos().stream()
                .collect(Collectors.toMap(FichaAtributo::getId, origens::de));
        Map<Long, List<OrigemValorResponse>> deAptidoes = simulacao.aptidoes().stream()
                .collect(Collectors.toMap(FichaAptidao::getId, origens::de));
        Map<Long, List<OrigemValorResponse>> deBonus = simulacao.bonus().stream()
                .collect(Collectors.toMap(FichaBonus::getId, origens::de));

        return new OrigensFichaResponse(
                gravados.atributos().stream()
                        .map(a -> numero(ficha, a.getId(), a.getAtributoConfig().getId(),
                                a.getAtributoConfig().getNome(), a.getTotal(), deAtributos.get(a.getId())))
                        .toList(),
                (partes.ligada(ParteDoJogo.APTIDOES) ? gravados.aptidoes() : List.<FichaAptidao>of()).stream()
                        .map(a -> numero(ficha, a.getId(), a.getAptidaoConfig().getId(),
                                a.getAptidaoConfig().getNome(), a.getTotal(), deAptidoes.get(a.getId())))
                        .toList(),
                gravados.bonus().stream()
                        .map(b -> numero(ficha, b.getId(), b.getBonusConfig().getId(),
                                b.getBonusConfig().getNome(), b.getTotal(), deBonus.get(b.getId())))
                        .toList(),
                numero(ficha, vida.getId(), null, "Vida", vida.getVidaTotal(),
                        origens.de(simulacao.vida())),
                partes.ligada(ParteDoJogo.ESSENCIA)
                        ? numero(ficha, essencia.getId(), null, "Essência", essencia.getTotal(),
                                origens.de(simulacao.essencia()))
                        : null,
                partes.ligada(ParteDoJogo.AMEACA)
                        ? numero(ficha, gravados.ameaca().getId(), null, "Ameaça", gravados.ameaca().getTotal(),
                                origens.de(simulacao.ameaca()))
                        : null
        );
    }

    private OrigensFichaResponse.Numero numero(Ficha ficha, Long id, Long configId, String nome,
                                              Integer total, List<OrigemValorResponse> parcelas) {
        int valor = total != null ? total : 0;
        return new OrigensFichaResponse.Numero(id, configId, nome, valor,
                ConferenciaOrigens.conferir(ficha, nome, parcelas != null ? parcelas : List.of(), valor));
    }

    private record Simulacao(Ficha ficha, List<FichaAtributo> atributos, List<FichaAptidao> aptidoes,
                             List<FichaBonus> bonus, FichaVida vida, List<FichaVidaMembro> membros,
                             FichaEssencia essencia, FichaAmeaca ameaca, OrigensCalculo origens,
                             PartesDoJogo partes) {}

    /** Linhas gravadas da ficha, lidas uma vez só. */
    record Gravados(List<FichaAtributo> atributos, List<FichaAptidao> aptidoes, List<FichaBonus> bonus,
                    FichaVida vida, FichaEssencia essencia, FichaAmeaca ameaca) {}

    private Gravados carregarGravados(Long fichaId) {
        return new Gravados(
                fichaAtributoRepository.findByFichaIdWithConfig(fichaId),
                fichaAptidaoRepository.findByFichaIdWithConfig(fichaId),
                fichaBonusRepository.findByFichaIdWithConfig(fichaId),
                fichaVidaRepository.findByFichaId(fichaId).orElseThrow(
                        () -> new ResourceNotFoundException("Dados de vida não encontrados para ficha: " + fichaId)),
                fichaEssenciaRepository.findByFichaId(fichaId).orElseThrow(
                        () -> new ResourceNotFoundException("Dados de essência não encontrados para ficha: " + fichaId)),
                fichaAmeacaRepository.findByFichaId(fichaId).orElseThrow(
                        () -> new ResourceNotFoundException("Dados de ameaça não encontrados para ficha: " + fichaId)));
    }

    private Simulacao calcularEmMemoria(Ficha ficha, Gravados gravados, FichaPreviewRequest request) {
        Long fichaId = ficha.getId();

        // 3. Carregar sub-registros (JOIN FETCH para evitar N+1 ao acessar configs)
        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaIdWithConfig(fichaId);
        List<FichaVantagem> vantagens = itensQueDao.valendo(fichaId,
                fichaVantagemRepository.findByFichaIdWithEfeitos(fichaId));
        List<FichaProspeccao> prospeccoes = fichaProspeccaoRepository.findByFichaIdWithConfig(fichaId);
        Long jogoId = ficha.getJogo().getId();
        List<DadoProspeccaoConfig> dadosOrdenados = dadoProspeccaoConfigRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
        List<RacaBonusAtributo> racaBonusAtributos = ficha.getRaca() != null
                ? racaBonusAtributoRepository.findByRacaIdWithAtributo(ficha.getRaca().getId())
                : List.of();
        List<ClasseBonus> classeBonus = ficha.getClasse() != null
                ? classeBonusRepository.findByClasseIdWithBonusConfig(ficha.getClasse().getId())
                : List.of();
        List<ClasseAptidaoBonus> classeAptidaoBonus = ficha.getClasse() != null
                ? classeAptidaoBonusRepository.findByClasseIdWithAptidao(ficha.getClasse().getId())
                : List.of();
        List<FichaItem> itensEquipados = fichaItemRepository.findEquipadosWithEfeitos(fichaId);

        // 4. Criar cópias em memória para não contaminar o contexto JPA
        // FichaVantagem, RacaBonusAtributo, ClasseBonus, ClasseAptidaoBonus e DadoProspeccaoConfig
        // são lidas mas não modificadas pelo cálculo — não precisam de clone.
        Ficha fichaSimulada = clonarFicha(ficha);
        List<FichaAtributo> atributosSimulados = gravados.atributos().stream().map(this::clonarAtributo).toList();
        List<FichaAptidao> aptidoesSimuladas = gravados.aptidoes().stream().map(this::clonarAptidao).toList();
        List<FichaBonus> bonusSimulados = gravados.bonus().stream().map(this::clonarBonus).toList();
        FichaVida vidaSimulada = clonarVida(gravados.vida());
        List<FichaVidaMembro> membrosSimulados = membros.stream().map(this::clonarVidaMembro).toList();
        FichaEssencia essenciaSimulada = clonarEssencia(gravados.essencia());
        FichaAmeaca ameacaSimulada = clonarAmeaca(gravados.ameaca());
        List<FichaProspeccao> prospeccoesSimuladas = prospeccoes.stream().map(this::clonarProspeccao).toList();

        // 5. Aplicar mudanças da request em memória
        if (request != null) {
            // Atualizar bases de atributos
            Map<Long, Integer> atributoBase = request.atributoBase();
            if (atributoBase != null && !atributoBase.isEmpty()) {
                for (FichaAtributo atributo : atributosSimulados) {
                    Integer novaBase = atributoBase.get(atributo.getId());
                    if (novaBase != null) {
                        atributo.setBase(novaBase);
                    }
                }
            }

            // Atualizar bases de aptidões
            Map<Long, Integer> aptidaoBase = request.aptidaoBase();
            if (aptidaoBase != null && !aptidaoBase.isEmpty()) {
                for (FichaAptidao aptidao : aptidoesSimuladas) {
                    Integer novaBase = aptidaoBase.get(aptidao.getId());
                    if (novaBase != null) {
                        aptidao.setBase(novaBase);
                    }
                }
            }

            // Atualizar XP e nível
            if (request.xp() != null) {
                fichaSimulada.setXp(request.xp());
                // Recalcular nível com base na nova XP
                xpDoNivel.aoMudar(ficha, Objects.requireNonNullElse(ficha.getXp(), 0L), request.xp(),
                        Objects.requireNonNullElse(ficha.getNivel(), 1)).ifPresent(fichaSimulada::setNivel);
            }
        }

        // 6. Recalcular tudo em memória
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        OrigensCalculo origens = calculationService.recalcular(
                fichaSimulada, atributosSimulados, aptidoesSimuladas, bonusSimulados,
                vidaSimulada, membrosSimulados, essenciaSimulada, ameacaSimulada,
                racaBonusAtributos, classeBonus, classeAptidaoBonus, vantagens,
                dadosOrdenados, prospeccoesSimuladas, itensEquipados, partes,
                efeitosTemporariosService.daFicha(fichaId),
                calculados -> cargaService.efeitos(ficha, calculados));

        return new Simulacao(fichaSimulada, atributosSimulados, aptidoesSimuladas, bonusSimulados,
                vidaSimulada, membrosSimulados, essenciaSimulada, ameacaSimulada, origens, partes);
    }

    // ==================== CLONAGEM EM MEMÓRIA ====================

    private Ficha clonarFicha(Ficha original) {
        return Ficha.builder()
                .id(original.getId())
                .jogo(original.getJogo())
                .nome(original.getNome())
                .jogadorId(original.getJogadorId())
                .raca(original.getRaca())
                .classe(original.getClasse())
                .genero(original.getGenero())
                .indole(original.getIndole())
                .presenca(original.getPresenca())
                .nivel(original.getNivel())
                .xp(original.getXp())
                .renascimentos(original.getRenascimentos())
                .ascensoes(original.getAscensoes())
                .pontosAtributoGuardados(original.getPontosAtributoGuardados())
                .pontosAptidaoGuardados(original.getPontosAptidaoGuardados())
                .pontosVantagemGuardados(original.getPontosVantagemGuardados())
                .isNpc(original.isNpc())
                .donoFichaId(original.getDonoFichaId())
                .semLimiteDePontos(original.getSemLimiteDePontos())
                .build();
    }

    private FichaAtributo clonarAtributo(FichaAtributo original) {
        return FichaAtributo.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .atributoConfig(original.getAtributoConfig())
                .base(original.getBase())
                .nivel(original.getNivel())
                .outros(original.getOutros())
                .total(original.getTotal())
                .impeto(original.getImpeto())
                .outrosGuardados(original.getOutrosGuardados())
                .build();
    }

    private FichaBonus clonarBonus(FichaBonus original) {
        return FichaBonus.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .bonusConfig(original.getBonusConfig())
                .base(original.getBase())
                .vantagens(original.getVantagens())
                .classe(original.getClasse())
                .itens(original.getItens())
                .gloria(original.getGloria())
                .outros(original.getOutros())
                .total(original.getTotal())
                .build();
    }

    private FichaVida clonarVida(FichaVida original) {
        return FichaVida.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .vt(original.getVt())
                .outros(original.getOutros())
                .vidaTotal(original.getVidaTotal())
                .vidaAtual(original.getVidaAtual())
                .devidoNivel(original.getDevidoNivel())
                .teto(original.getTeto())
                .build();
    }

    private FichaVidaMembro clonarVidaMembro(FichaVidaMembro original) {
        return FichaVidaMembro.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .membroCorpoConfig(original.getMembroCorpoConfig())
                .vida(original.getVida())
                .danoRecebido(original.getDanoRecebido())
                .build();
    }

    private FichaEssencia clonarEssencia(FichaEssencia original) {
        return FichaEssencia.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .renascimentos(original.getRenascimentos())
                .vantagens(original.getVantagens())
                .outros(original.getOutros())
                .total(original.getTotal())
                .essenciaAtual(original.getEssenciaAtual())
                .devidoNivel(original.getDevidoNivel())
                .teto(original.getTeto())
                .build();
    }

    private FichaAmeaca clonarAmeaca(FichaAmeaca original) {
        return FichaAmeaca.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .itens(original.getItens())
                .titulos(original.getTitulos())
                .renascimentos(original.getRenascimentos())
                .outros(original.getOutros())
                .total(original.getTotal())
                .build();
    }

    private FichaAptidao clonarAptidao(FichaAptidao original) {
        return FichaAptidao.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .aptidaoConfig(original.getAptidaoConfig())
                .base(original.getBase())
                .sorte(original.getSorte())
                .classe(original.getClasse())
                .outros(original.getOutros())
                .total(original.getTotal())
                .build();
    }

    private FichaProspeccao clonarProspeccao(FichaProspeccao original) {
        return FichaProspeccao.builder()
                .id(original.getId())
                .ficha(original.getFicha())
                .dadoProspeccaoConfig(original.getDadoProspeccaoConfig())
                .quantidade(original.getQuantidade())
                .dadoDisponivel(original.getDadoDisponivel())
                .build();
    }

    // ==================== MONTAR RESPOSTA ====================

    private FichaPreviewResponse montarResposta(Simulacao simulacao) {
        Ficha ficha = simulacao.ficha();
        List<FichaAtributo> atributos = simulacao.atributos();
        List<FichaBonus> bonus = simulacao.bonus();
        FichaVida vida = simulacao.vida();
        List<FichaVidaMembro> membros = simulacao.membros();
        FichaEssencia essencia = simulacao.essencia();
        FichaAmeaca ameaca = simulacao.ameaca();
        OrigensCalculo origens = simulacao.origens();
        PartesDoJogo partes = simulacao.partes();

        List<FichaPreviewResponse.AtributoPreview> atributosPrev = atributos.stream()
                .map(a -> new FichaPreviewResponse.AtributoPreview(
                        a.getId(),
                        a.getAtributoConfig() != null ? a.getAtributoConfig().getId() : null,
                        a.getAtributoConfig() != null ? a.getAtributoConfig().getNome() : null,
                        a.getAtributoConfig() != null ? a.getAtributoConfig().getAbreviacao() : null,
                        a.getBase(),
                        a.getNivel(),
                        a.getOutros(),
                        a.getTotal(),
                        a.getImpeto(),
                        ConferenciaOrigens.conferir(ficha, "atributo " + a.getId(), origens.de(a), a.getTotal()),
                        a.getAjuste()
                ))
                .toList();

        List<FichaPreviewResponse.AptidaoPreview> aptidoesPrev = (partes.ligada(ParteDoJogo.APTIDOES) ? simulacao.aptidoes() : List.<FichaAptidao>of()).stream()
                .map(a -> new FichaPreviewResponse.AptidaoPreview(
                        a.getId(),
                        a.getAptidaoConfig() != null ? a.getAptidaoConfig().getId() : null,
                        a.getAptidaoConfig() != null ? a.getAptidaoConfig().getNome() : null,
                        a.getBase(),
                        a.getSorte(),
                        a.getClasse(),
                        a.getOutros(),
                        a.getTotal(),
                        ConferenciaOrigens.conferir(ficha, "aptidão " + a.getId(), origens.de(a), a.getTotal()),
                        a.getAjuste()
                ))
                .toList();

        List<FichaPreviewResponse.BonusPreview> bonusPrev = bonus.stream()
                .map(b -> new FichaPreviewResponse.BonusPreview(
                        b.getId(),
                        b.getBonusConfig() != null ? b.getBonusConfig().getId() : null,
                        b.getBonusConfig() != null ? b.getBonusConfig().getNome() : null,
                        b.getBonusConfig() != null ? b.getBonusConfig().getSigla() : null,
                        b.getBase(),
                        b.getVantagens(),
                        b.getClasse(),
                        b.getItens(),
                        b.getGloria(),
                        b.getOutros(),
                        b.getTotal(),
                        ConferenciaOrigens.conferir(ficha, "bônus " + b.getId(), origens.de(b), b.getTotal()),
                        b.getAjuste()
                ))
                .toList();

        List<FichaPreviewResponse.MembroPreview> membrosPrev =
                (partes.ligada(ParteDoJogo.DANO_MEMBRO) ? membros : List.<FichaVidaMembro>of()).stream()
                .map(m -> new FichaPreviewResponse.MembroPreview(
                        m.getId(),
                        m.getMembroCorpoConfig() != null ? m.getMembroCorpoConfig().getId() : null,
                        m.getMembroCorpoConfig() != null ? m.getMembroCorpoConfig().getNome() : null,
                        m.getVida()
                ))
                .toList();

        FichaPreviewResponse.VidaPreview vidaPrev = new FichaPreviewResponse.VidaPreview(
                vida.getVt(),
                vida.getOutros(),
                vida.getVidaTotal(),
                membrosPrev,
                ConferenciaOrigens.conferir(ficha, "vida", origens.de(vida), vida.getVidaTotal()),
                vida.getAjuste()
        );

        FichaPreviewResponse.EssenciaPreview essenciaPrev = !partes.ligada(ParteDoJogo.ESSENCIA)
                ? null : new FichaPreviewResponse.EssenciaPreview(
                essencia.getVantagens(),
                essencia.getOutros(),
                essencia.getTotal(),
                ConferenciaOrigens.conferir(ficha, "essência", origens.de(essencia), essencia.getTotal()),
                essencia.getAjuste()
        );

        FichaPreviewResponse.AmeacaPreview ameacaPrev = !partes.ligada(ParteDoJogo.AMEACA)
                ? null : new FichaPreviewResponse.AmeacaPreview(
                ameaca.getItens(),
                ameaca.getTitulos(),
                ameaca.getRenascimentos(),
                ameaca.getOutros(),
                ameaca.getTotal(),
                ConferenciaOrigens.conferir(ficha, "ameaça", origens.de(ameaca), ameaca.getTotal()),
                ameaca.getAjuste()
        );

        return new FichaPreviewResponse(
                ficha.getId(),
                ficha.getNivel(),
                ficha.getXp(),
                atributosPrev,
                bonusPrev,
                vidaPrev,
                essenciaPrev,
                ameacaPrev,
                aptidoesPrev
        );
    }

    // ==================== CONTROLE DE ACESSO ====================

    private void verificarAcessoLeitura(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return;
        }

        // NPCs só são visíveis para o Mestre
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só são acessíveis pelo Mestre.");
        }

        if (!usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
    }

    private Usuario getUsuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        String email = authentication.getName();
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
