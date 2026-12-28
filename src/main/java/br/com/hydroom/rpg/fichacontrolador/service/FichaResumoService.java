package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.ArrayList;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.dto.response.PontosDaFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.service.PapeisDeAtributo.Papel;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.OrigensFichaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Service responsável por gerar o resumo completo de uma ficha.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaResumoService {

    private final FichaRepository fichaRepository;
    private final FichaTituloService fichaTituloService;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaBonusRepository fichaBonusRepository;
    private final FichaVidaRepository fichaVidaRepository;
    private final FichaEssenciaRepository fichaEssenciaRepository;
    private final FichaAmeacaRepository fichaAmeacaRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaVisibilidadeRepository fichaVisibilidadeRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final PontosFichaService pontosFichaService;
    private final FichaPreviewService fichaPreviewService;
    private final PartesDoJogoService partesDoJogoService;
    private final RenascimentoRegra renascimentoRegra;
    private final GloriaDoCiclo gloriaDoCiclo;
    private final FichaValidationService fichaValidationService;
    private final ConfiguracaoNivelRepository nivelConfigRepository;
    private final XpDoNivel xpDoNivel;
    private final FichaAjusteRepository fichaAjusteRepository;

    /** Nome que a tela de NPC dá aos pontos em bônus que vêm da dificuldade. */
    private static final String GLORIA_INICIAL = "Glória inicial";

    /** Sem origens: é a resposta das gravações, que não precisam do cálculo de novo. */
    public FichaResumoResponse getResumo(Long fichaId) {
        return montar(fichaId, false);
    }

    /**
     * Resumo da leitura da ficha, com a origem de cada número. Os totais e o que os compõe saem de
     * consultas diferentes: todas precisam ver o mesmo instante, ou uma gravação no meio faz a conta
     * não fechar.
     */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public FichaResumoResponse getResumoComOrigens(Long fichaId) {
        return montar(fichaId, true);
    }

    private FichaResumoResponse montar(Long fichaId, boolean comOrigens) {
        Ficha ficha = fichaRepository.findByIdWithRelationships(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        boolean isMestre = verificarAcessoLeitura(ficha);

        // Atributos: abreviação → total (JOIN FETCH evita N+1 ao acessar atributoConfig.abreviacao)
        List<FichaAtributo> fichaAtributos = fichaAtributoRepository.findByFichaIdWithConfig(fichaId);
        Map<String, Integer> atributosTotais = new LinkedHashMap<>();
        for (FichaAtributo fa : fichaAtributos) {
            String abreviacao = fa.getAtributoConfig() != null ? fa.getAtributoConfig().getAbreviacao() : null;
            if (abreviacao != null) {
                atributosTotais.put(abreviacao, fa.getTotal() != null ? fa.getTotal() : 0);
            }
        }

        // Bônus: nome → total (JOIN FETCH evita N+1 ao acessar bonusConfig.nome)
        List<FichaBonus> fichaBonus = fichaBonusRepository.findByFichaIdWithConfig(fichaId);
        Map<String, Integer> bonusTotais = new LinkedHashMap<>();
        for (FichaBonus fb : fichaBonus) {
            String nome = fb.getBonusConfig() != null ? fb.getBonusConfig().getNome() : null;
            if (nome != null) {
                bonusTotais.put(nome, fb.getTotal() != null ? fb.getTotal() : 0);
            }
        }

        // Vida
        FichaVida vida = fichaVidaRepository.findByFichaId(fichaId).orElse(null);
        int vidaTotal = vida != null && vida.getVidaTotal() != null ? vida.getVidaTotal() : 0;
        // Com penalidade temporária o gravado pode passar do total: a leitura mostra o corte
        int vidaAtual = vida != null && vida.getVidaAtual() != null ? Math.min(vida.getVidaAtual(), vidaTotal) : 0;

        // Essência
        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(fichaId).orElse(null);
        int essenciaTotal = essencia != null && essencia.getTotal() != null ? essencia.getTotal() : 0;
        int essenciaAtual = essencia != null && essencia.getEssenciaAtual() != null
                ? Math.min(essencia.getEssenciaAtual(), essenciaTotal) : 0;

        // Ameaça
        FichaAmeaca ameaca = fichaAmeacaRepository.findByFichaId(fichaId).orElse(null);
        int ameacaTotal = ameaca != null && ameaca.getTotal() != null ? ameaca.getTotal() : 0;

        String racaNome = ficha.getRaca() != null ? ficha.getRaca().getNome() : null;
        String classeNome = ficha.getClasse() != null ? ficha.getClasse().getNome() : null;

        // Calcular pontos disponiveis
        int nivelAtual = ficha.getNivel() != null ? ficha.getNivel() : 1;

        PontosFichaService.PontosFicha totais = pontosFichaService.calcularTotais(ficha);
        // Negativo quando a ficha ficou devendo (o Mestre reduziu pontos)
        int pontosAtributoDisponiveis = totais.atributo() - PontosFichaService.atributosGastos(fichaAtributos);
        List<FichaAptidao> fichaAptidoes = fichaAptidaoRepository.findByFichaIdWithConfig(fichaId);
        int pontosAptidaoDisponiveis = totais.aptidao() - PontosFichaService.aptidoesGastas(fichaAptidoes);
        int pontosVantagemDisponiveis = totais.vantagem()
                - PontosFichaService.vantagensGastas(fichaVantagemRepository.findByFichaIdWithConfig(fichaId));

        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        if (!partes.ligada(ParteDoJogo.APTIDOES)) {
            pontosAptidaoDisponiveis = 0;
        }

        boolean deNpc = ficha.isNpc() || ficha.ehCompanheiro();
        PontosDaFichaResponse pontos = ficha.isNpc() && !isMestre ? null : pontos(ficha, totais, fichaAtributos,
                fichaAptidoes, fichaBonus, partes, deNpc && isMestre);

        // Companheiro sem limite não distribui pontos: sem isto a tela pediria para retirar o que o Mestre deu
        if (ficha.ehCompanheiro() && ficha.semSaldoDePontos()) {
            pontosAtributoDisponiveis = 0;
            pontosAptidaoDisponiveis = 0;
            pontosVantagemDisponiveis = 0;
        }

        OrigensFichaResponse origens = null;
        if (comOrigens && vida != null && essencia != null && ameaca != null) {
            origens = origensPara(ficha, isMestre, new FichaPreviewService.Gravados(
                    fichaAtributos, fichaAptidoes, fichaBonus, vida, essencia, ameaca));
        }

        // Só há o que mostrar abaixo de zero quando o total foi cortado. Em NPC, só o Mestre.
        boolean veCorte = isMestre || !ficha.isNpc();
        int vidaBruta = vidaTotal > 0 || vida == null || !veCorte ? vidaTotal
                : Math.min(0, FichaCalculationService.vidaBruta(ficha, vida,
                        partes.papeis().total(Papel.VIDA, fichaAtributos)));
        int essenciaBruta = essenciaTotal > 0 || essencia == null || !veCorte ? essenciaTotal
                : Math.min(0, FichaCalculationService.essenciaBruta(ficha, essencia,
                        partes.papeis().total(Papel.VIDA, fichaAtributos),
                        partes.papeis().total(Papel.ESSENCIA, fichaAtributos)));

        XpDoNivel.Faixa faixaDeXp = xpDoNivel.faixa(ficha);
        return new FichaResumoResponse(
                ficha.getId(),
                ficha.getNome(),
                nivelAtual,
                ficha.getXp() != null ? ficha.getXp() : 0L,
                racaNome,
                classeNome,
                atributosTotais,
                bonusTotais,
                vidaAtual,
                vidaTotal,
                vidaBruta,
                partes.ligada(ParteDoJogo.ESSENCIA) ? essenciaAtual : null,
                partes.ligada(ParteDoJogo.ESSENCIA) ? essenciaTotal : null,
                partes.ligada(ParteDoJogo.ESSENCIA) ? essenciaBruta : null,
                partes.ligada(ParteDoJogo.AMEACA) ? ameacaTotal : null,
                pontosAtributoDisponiveis,
                pontosAptidaoDisponiveis,
                pontosVantagemDisponiveis,
                origens,
                fichaTituloService.nomesExibidos(List.of(ficha)).get(ficha.getId()),
                null,
                null,
                veCorte && partes.ligada(ParteDoJogo.RENASCIMENTO) ? renascimento(ficha) : null,
                veCorte && partes.ligada(ParteDoJogo.DADO_TESTE) ? numeroSorte(ficha, partes.dadoTeste()) : null,
                veCorte && vida != null && essencia != null
                        ? RecuperacaoDoNivel.pontosSomam(ficha, vida, essencia, partes) : null,
                veCorte && partes.ligada(ParteDoJogo.RENASCIMENTO) ? gloria(ficha) : null,
                fichaValidationService.tetoDeAtributo(ficha),
                faixaDeXp.atual(),
                faixaDeXp.proximo(),
                pontos,
                deNpc ? Boolean.TRUE.equals(ficha.getSemLimiteDePontos()) : null
        );
    }

    private PontosDaFichaResponse pontos(Ficha ficha, PontosFichaService.PontosFicha totais,
                                         List<FichaAtributo> atributos, List<FichaAptidao> aptidoes,
                                         List<FichaBonus> bonus, PartesDoJogo partes, boolean compara) {
        PontosFichaService.PontosFicha jogador = compara ? pontosFichaService.doJogador(ficha) : null;
        return new PontosDaFichaResponse(
                PontosDaFichaResponse.Saldo.de(totais.atributo(), PontosFichaService.atributosGastos(atributos),
                        jogador == null ? null : jogador.atributo()),
                partes.ligada(ParteDoJogo.APTIDOES) ? PontosDaFichaResponse.Saldo.de(totais.aptidao(),
                        PontosFichaService.aptidoesGastas(aptidoes), jogador == null ? null : jogador.aptidao()) : null,
                PontosDaFichaResponse.Saldo.de(totais.vantagem(), PontosFichaService.vantagensGastas(
                        fichaVantagemRepository.findByFichaIdWithConfig(ficha.getId())),
                        jogador == null ? null : jogador.vantagem()),
                compara ? bonusAMais(ficha, atributos, bonus) : List.of());
    }

    private List<PontosDaFichaResponse.BonusAMais> bonusAMais(Ficha ficha, List<FichaAtributo> atributos,
                                                             List<FichaBonus> bonus) {
        Map<Long, Integer> daDificuldade = fichaAjusteRepository.findByFichaIdOrderById(ficha.getId()).stream()
                .filter(a -> a.getAlvo() == AlvoEfeito.BONUS && GLORIA_INICIAL.equals(a.getNome()))
                .collect(Collectors.groupingBy(FichaAjuste::getAlvoConfigId,
                        Collectors.summingInt(FichaAjuste::getValor)));
        List<PontosDaFichaResponse.BonusAMais> lista = new ArrayList<>();
        for (FichaBonus b : bonus) {
            BonusConfig config = b.getBonusConfig();
            int glorias = daDificuldade.getOrDefault(config.getId(), 0);
            if (glorias != 0) {
                lista.add(new PontosDaFichaResponse.BonusAMais(config.getId(), null, config.getNome(), glorias,
                        PontosDaFichaResponse.Origem.DIFICULDADE));
            }
            int outros = Objects.requireNonNullElse(b.getOutros(), 0);
            if (outros != 0 && jaRenasceu(ficha)) {
                lista.add(new PontosDaFichaResponse.BonusAMais(config.getId(), null, config.getNome(), outros,
                        PontosDaFichaResponse.Origem.RENASCIMENTOS));
            }
        }
        for (FichaAtributo a : atributos) {
            int outros = Objects.requireNonNullElse(a.getOutrosGuardados(), 0);
            if (outros != 0) {
                lista.add(new PontosDaFichaResponse.BonusAMais(null, a.getAtributoConfig().getId(),
                        a.getAtributoConfig().getNome(), outros, PontosDaFichaResponse.Origem.RENASCIMENTOS));
            }
        }
        return lista;
    }

    private static boolean jaRenasceu(Ficha ficha) {
        return Objects.requireNonNullElse(ficha.getRenascimentos(), 0)
                + Objects.requireNonNullElse(ficha.getAscensoes(), 0) > 0;
    }

    private FichaResumoResponse.Gloria gloria(Ficha ficha) {
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(ficha.getJogo().getId());
        int noCiclo = gloriaDoCiclo.noCiclo(ficha.getId(), Objects.requireNonNullElse(ficha.getRenascimentos(), 0),
                Objects.requireNonNullElse(ficha.getAscensoes(), 0), null);
        return new FichaResumoResponse.Gloria(noCiclo, escada.gloriaPorCiclo(), escada.gloriaParaAscender(),
                gloriaDoCiclo.total(ficha.getId()));
    }

    private FichaResumoResponse.Renascimento renascimento(Ficha ficha) {
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(ficha.getJogo().getId());
        int renascimentos = Objects.requireNonNullElse(ficha.getRenascimentos(), 0);
        int ascensoes = Objects.requireNonNullElse(ficha.getAscensoes(), 0);
        TipoRenascimento proximo = ficha.ehCompanheiro() ? null
                : RenascimentoRegra.proximo(escada, renascimentos, ascensoes);
        boolean nivelPermite = false;
        Integer abre = null;
        if (proximo != null) {
            List<Integer> abrem = nivelConfigRepository.findByJogoIdOrderByNivel(ficha.getJogo().getId()).stream()
                    .filter(n -> Boolean.TRUE.equals(n.getPermitirRenascimento())).map(NivelConfig::getNivel).toList();
            nivelPermite = abrem.contains(Objects.requireNonNullElse(ficha.getNivel(), 1));
            abre = nivelPermite || abrem.isEmpty() ? null : abrem.getFirst();
        }
        return new FichaResumoResponse.Renascimento(renascimentos, ascensoes,
                escada.renascimento().size(), escada.ascensao().size(),
                dadoDaEtapa(escada.renascimento(), renascimentos), dadoDaEtapa(escada.ascensao(), ascensoes),
                proximo, abre, nivelPermite && RenascimentoService.emJogo(ficha));
    }

    private static RenascimentoRegra.Dado dadoDaEtapa(List<RenascimentoRegra.Etapa> etapas, int n) {
        RenascimentoRegra.Etapa etapa = RenascimentoRegra.etapa(etapas, n);
        return etapa == null ? null : etapa.dado();
    }

    /** O número que o dado trocado deixou de ter fica guardado e não aparece. */
    private static Integer numeroSorte(Ficha ficha, int faces) {
        Integer numero = ficha.getNumeroSorte();
        return numero != null && numero <= faces ? numero : null;
    }

    /** Origens de NPC são só do Mestre: o jogador vê os totais, com as listas vazias. */
    private OrigensFichaResponse origensPara(Ficha ficha, boolean isMestre,
                                             FichaPreviewService.Gravados gravados) {
        OrigensFichaResponse origens = fichaPreviewService.origensDosGravados(ficha, gravados);
        return ficha.isNpc() && !isMestre ? origens.semParcelas() : origens;
    }

    /** @return se quem lê é o Mestre do jogo */
    private boolean verificarAcessoLeitura(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return true;
        }

        // Números de NPC são do Mestre; o ADMIN com liberação segue lendo
        if (ficha.isNpc()) {
            if (!authorizationService.isAdmin() || !fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(
                    ficha.getId(), usuarioAtual.getId())) {
                throw new ForbiddenException("Acesso negado: você não tem acesso às estatísticas deste NPC.");
            }
            authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
            return false;
        }

        if (!usuarioAtual.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
        return false;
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
