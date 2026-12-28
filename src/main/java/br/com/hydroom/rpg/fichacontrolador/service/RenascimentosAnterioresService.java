package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascimentosAnterioresRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentosAnterioresResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.FichaBonus;
import br.com.hydroom.rpg.fichacontrolador.model.FichaRenascimento;
import br.com.hydroom.rpg.fichacontrolador.model.FotoDoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.model.NivelConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoNivelRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRenascimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** O Mestre cadastra quem já renasceu fora do aplicativo, com os pontos dos ciclos passados. */
@Service
@RequiredArgsConstructor
public class RenascimentosAnterioresService {

    private final RenascimentoService renascimentoService;
    private final RenascimentoRegra renascimentoRegra;
    private final PontosFichaService pontosFichaService;
    private final GloriaDoCiclo gloriaDoCiclo;
    private final FichaService fichaService;
    private final FichaResumoService fichaResumoService;
    private final FichaXpService fichaXpService;
    private final CarteiraLancamentos carteiraLancamentos;
    private final FichaRepository fichaRepository;
    private final FichaAtributoRepository atributoRepository;
    private final FichaBonusRepository bonusRepository;
    private final FichaRenascimentoRepository atoRepository;
    private final ConfiguracaoNivelRepository nivelConfigRepository;
    private final Eventos eventos;

    /**
     * Contadores, atributos e pontos de uma vez. XP, nível e vantagens não mudam, e nada enche. Com
     * {@code simular}, a transação é desfeita e ninguém é avisado.
     */
    @Transactional
    public RenascimentosAnterioresResponse informar(Long fichaId, RenascimentosAnterioresRequest request) {
        Ficha ficha = renascimentoService.trancar(fichaId, "Apenas o Mestre informa os renascimentos.");
        if (ficha.ehCompanheiro()) {
            throw new ValidationException("Um companheiro acompanha o dono e não renasce.");
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new ValidationException("Esta ficha está encerrada.");
        }
        if (renascimentoService.ultimoAto(fichaId).isPresent()) {
            throw new ConflictException(
                    "Este personagem já renasceu aqui. Desfaça antes de informar outro número.");
        }
        int renascimentos = request.renascimentos();
        int ascensoes = request.ascensoes();
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(ficha.getJogo().getId());
        RenascimentoService.conferirContadores(ficha, escada, renascimentos, ascensoes);

        // Cria o que faltar: atributo ou bônus novo no jogo
        fichaService.recalcularFicha(fichaId);
        Map<Long, FichaAtributo> atributos = atributoRepository.findByFichaIdWithConfig(fichaId).stream()
                .collect(Collectors.toMap(a -> a.getAtributoConfig().getId(), Function.identity()));
        Map<Long, FichaBonus> bonus = bonusRepository.findByFichaIdWithConfig(fichaId).stream()
                .collect(Collectors.toMap(b -> b.getBonusConfig().getId(), Function.identity()));
        FichaRenascimento anterior = atoRepository
                .findFirstByFichaIdAndInformadoIsTrueAndDesfeitoEmIsNullOrderByIdDesc(fichaId).orElse(null);
        boolean zerou = renascimentos == 0 && ascensoes == 0;
        List<FotoDoRenascimento.Outros> jaSomados = anterior == null ? List.of() : anterior.getFoto().outros();
        if (zerou) {
            tirarOutros(fichaId, jaSomados);
        }
        int basesAntes = somaDasBases(atributos);
        mudarAtributos(request, atributos, zerou);
        List<FotoDoRenascimento.Outros> nosBonus = zerou ? List.of() : mudarBonus(request, bonus, jaSomados);
        atributoRepository.saveAll(atributos.values());
        bonusRepository.saveAll(bonus.values());

        ficha.setRenascimentos(renascimentos);
        ficha.setAscensoes(ascensoes);
        int nivelDosCiclos = request.nivelDosCiclos() != null ? request.nivelDosCiclos()
                : nivelConfigRepository.findByJogoIdOrderByNivel(ficha.getJogo().getId()).stream()
                .mapToInt(NivelConfig::getNivel).max().orElse(1);
        int ciclos = renascimentos + ascensoes;
        // Com a raça e a classe de hoje. Renascimento dá os pontos de vantagem a mais; ascensão, não
        PontosFichaService.PontosFicha umCiclo = pontosFichaService.ateONivel(ficha, nivelDosCiclos);
        int aptidao = ficha.isNpc() ? 0 : ciclos * umCiclo.aptidao();
        int vantagem = ficha.isNpc() ? 0
                : ciclos * umCiclo.vantagem() + renascimentos * escada.renascerPontosVantagem();
        if (zerou || ficha.isNpc()) {
            ficha.setPontosAtributoGuardados(null);
            ficha.setPontosAptidaoGuardados(null);
            ficha.setPontosVantagemGuardados(null);
        } else {
            // Já guardados: só o que este pedido mudou, senão o ponto que o jogador pôs na base voltaria de graça.
            // Baixar a base que o jogador aumentou devolve o ponto a ele, sem tirar dos guardados
            Integer guardados = ficha.getPontosAtributoGuardados();
            int bases = somaDasBases(atributos);
            ficha.setPontosAtributoGuardados(guardados == null ? bases
                    : Math.max(guardados + bases - basesAntes, Math.min(guardados, bases)));
            ficha.setPontosAptidaoGuardados(Objects.requireNonNullElse(request.pontosAptidao(), aptidao));
            ficha.setPontosVantagemGuardados(Objects.requireNonNullElse(request.pontosVantagem(), vantagem));
        }
        fichaRepository.saveAndFlush(ficha);
        // Zerado, nada mais foi informado
        FotoDoRenascimento.Digitados digitados = zerou ? null
                : new FotoDoRenascimento.Digitados(request.pontosAptidao(), request.pontosVantagem(),
                renascimentos, ascensoes);
        FotoDoRenascimento.Digitados gravados = !Boolean.TRUE.equals(request.simular()) ? digitados
                : anterior == null ? null : anterior.getFoto().digitados();
        if (anterior != null) {
            anterior.setDesfeitoEm(LocalDateTime.now());
            anterior.setDesfeitoPorNome(carteiraLancamentos.autor());
            atoRepository.save(anterior);
        }
        if (!zerou) {
            atoRepository.save(FichaRenascimento.builder()
                    .ficha(ficha).informado(true).foto(new FotoDoRenascimento(List.of(), nosBonus, null, digitados))
                    .tipo(ascensoes > 0 ? TipoRenascimento.ASCENSAO : TipoRenascimento.RENASCIMENTO)
                    .numero(ascensoes > 0 ? ascensoes : renascimentos)
                    .nivelAntes(Objects.requireNonNullElse(ficha.getNivel(), 1))
                    .nivelDosCiclos(nivelDosCiclos)
                    .xpAntes(Objects.requireNonNullElse(ficha.getXp(), 0L))
                    .autorNome(carteiraLancamentos.autor())
                    .build());
        }
        fichaService.recalcularFicha(fichaId);
        eventos.ficha(ficha, Parte.FICHA, "informou os renascimentos");

        RenascimentosAnterioresResponse resposta = responder(ficha, escada, atributos, bonus, aptidao, vantagem,
                gravados);
        if (Boolean.TRUE.equals(request.simular())) {
            TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        }
        return resposta;
    }

    /** {@code outros} já recalculado traz raça, itens e efeitos: só a diferença é dos renascimentos. */
    private static void mudarAtributos(RenascimentosAnterioresRequest request, Map<Long, FichaAtributo> atributos,
                                       boolean zerou) {
        Map<Long, Integer> deFora = new HashMap<>();
        atributos.forEach((id, a) -> deFora.put(id, valor(a.getOutros()) - valor(a.getOutrosGuardados())));
        for (var pedido : Objects.requireNonNullElse(request.atributos(),
                List.<RenascimentosAnterioresRequest.Atributo>of())) {
            FichaAtributo atributo = atributos.get(pedido.atributoConfigId());
            if (atributo == null) {
                throw new ValidationException("Este atributo não existe nesta ficha.");
            }
            atributo.setBase(pedido.base());
            atributo.setNivel(pedido.nivel());
            // Ao zerar, a tela manda o Outros que mostrava, com os renascimentos dentro
            if (pedido.outros() != null && !zerou) {
                int minimo = deFora.get(pedido.atributoConfigId());
                if (pedido.outros() < minimo) {
                    throw new ValidationException("Outros de " + atributo.getAtributoConfig().getNome()
                            + " começa em " + minimo + ", que vem da raça, dos itens e dos efeitos.");
                }
                int guardados = pedido.outros() - minimo;
                atributo.setOutrosGuardados(guardados == 0 ? null : guardados);
            }
        }
    }

    /** Volta ao de antes do primeiro informe, inclusive no atributo e no bônus que o jogo excluiu. */
    private void tirarOutros(Long fichaId, List<FotoDoRenascimento.Outros> jaSomados) {
        atributoRepository.findByFichaId(fichaId).forEach(a -> a.setOutrosGuardados(null));
        Map<Long, Integer> somados = jaSomados.stream().collect(Collectors.toMap(
                FotoDoRenascimento.Outros::bonusConfigId, FotoDoRenascimento.Outros::valor));
        bonusRepository.findByFichaId(fichaId).forEach(b ->
                b.setOutros(valor(b.getOutros()) - somados.getOrDefault(b.getBonusConfig().getId(), 0)));
    }

    private static int somaDasBases(Map<Long, FichaAtributo> atributos) {
        return atributos.values().stream().mapToInt(a -> valor(a.getBase())).sum();
    }

    /**
     * No bônus a coluna é uma só, com o que o Mestre já tinha posto. Guarda quanto os informes somaram, para
     * zerar os contadores devolver o de antes.
     */
    private static List<FotoDoRenascimento.Outros> mudarBonus(
            RenascimentosAnterioresRequest request, Map<Long, FichaBonus> bonus,
            List<FotoDoRenascimento.Outros> antes) {
        Map<Long, Integer> somados = new HashMap<>();
        antes.forEach(o -> somados.put(o.bonusConfigId(), o.valor()));
        for (var pedido : Objects.requireNonNullElse(request.bonus(),
                List.<RenascimentosAnterioresRequest.Bonus>of())) {
            FichaBonus alvo = bonus.get(pedido.bonusConfigId());
            if (alvo == null) {
                throw new ValidationException("Este bônus não existe nesta ficha.");
            }
            somados.merge(pedido.bonusConfigId(), pedido.outros() - valor(alvo.getOutros()), Integer::sum);
            alvo.setOutros(pedido.outros());
        }
        return somados.entrySet().stream().filter(e -> e.getValue() != 0)
                .map(e -> new FotoDoRenascimento.Outros(null, e.getKey(), e.getValue())).toList();
    }

    private RenascimentosAnterioresResponse responder(Ficha ficha, RenascimentoRegra.Escada escada,
                                                      Map<Long, FichaAtributo> atributos, Map<Long, FichaBonus> bonus,
                                                      int aptidao, int vantagem,
                                                      FotoDoRenascimento.Digitados gravados) {
        int renascimentos = ficha.getRenascimentos();
        int ascensoes = ficha.getAscensoes();
        FichaResumoResponse resumo = fichaResumoService.getResumo(ficha.getId());
        List<String> avisos = new ArrayList<>(
                fichaXpService.avisosDeSaldo(ficha, Objects.requireNonNullElse(ficha.getNivel(), 1)));

        int outros = atributos.values().stream().mapToInt(a -> valor(a.getOutrosGuardados())).sum()
                + bonus.values().stream().mapToInt(b -> valor(b.getOutros())).sum();
        int outrosEsperados = renascimentos * escada.renascerPontosOutros();
        if (outros > outrosEsperados) {
            avisos.add("Outros tem " + outros + ", e o esperado é até " + outrosEsperados + ".");
        }
        // A Glória é lançada em Ajustes; aqui só se confere. Um ciclo antes do primeiro renascimento e um a
        // cada passo: o atual fica de fora
        int gloria = gloriaDoCiclo.total(ficha.getId())
                - gloriaDoCiclo.noCiclo(ficha.getId(), renascimentos, ascensoes, null);
        int gloriaEsperada = (renascimentos + ascensoes) * escada.gloriaPorCiclo();
        if (gloria > gloriaEsperada) {
            avisos.add("A Glória dos ciclos passados na ficha é " + gloria + ", e o esperado é até "
                    + gloriaEsperada + ".");
        }
        boolean npc = ficha.semSaldoDePontos();
        return new RenascimentosAnterioresResponse(renascimentos, ascensoes,
                valor(ficha.getPontosAptidaoGuardados()), valor(ficha.getPontosVantagemGuardados()),
                gravados == null ? null : gravados.aptidao(), gravados == null ? null : gravados.vantagem(),
                aptidao, vantagem,
                npc ? 0 : resumo.pontosAtributoDisponiveis(), npc ? 0 : resumo.pontosAptidaoDisponiveis(),
                npc ? 0 : resumo.pontosVantagemDisponiveis(),
                resumo.vidaTotal(), resumo.essenciaTotal(), resumo.ameacaTotal(), avisos);
    }

    private static int valor(Integer numero) {
        return numero != null ? numero : 0;
    }
}
