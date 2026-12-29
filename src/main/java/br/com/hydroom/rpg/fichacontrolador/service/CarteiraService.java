package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.MovimentoCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.TrocaCarteiraRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CarteiraResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ExtratoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaMoedaMovimento;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaMoedaMovimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.util.*;
import java.util.stream.Collectors;

/** Carteira da ficha: nunca fica negativa e cada pedido vale uma vez só. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CarteiraService {

    private final FichaRepository fichaRepository;
    private final MoedaConfigRepository moedaRepository;
    private final FichaMoedaMovimentoRepository movimentoRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final FichaItemService fichaItemService;
    private final CarteiraLancamentos lancamentos;
    private final Eventos eventos;
    private final PartesDoJogoService partes;

    public CarteiraResponse obter(Long fichaId, Long usuarioId) {
        return responder(paraLeitura(fichaId, usuarioId), usuarioId);
    }

    public Page<ExtratoResponse> extrato(Long fichaId, int page, int size, Long usuarioId) {
        Ficha ficha = paraLeitura(fichaId, usuarioId);
        Map<Long, String> nomes = moedas(ficha).values().stream()
                .collect(Collectors.toMap(MoedaConfig::getId, MoedaConfig::getNome));
        return movimentoRepository
                .findByFichaIdOrderByCriadoEmDescIdDesc(fichaId,
                        pagina(page, Math.clamp(size, 1, 100)))
                .map(m -> new ExtratoResponse(m.getMovimentoId(), m.getTipo(),
                        nomes.getOrDefault(m.getMoedaId(), "(excluída)"), m.getDelta(), m.getSaldoDepois(),
                        m.getMotivo(), m.getAutor(), m.getCriadoEm()));
    }

    @Transactional
    public CarteiraResponse movimentar(Long fichaId, MovimentoCarteiraRequest pedido, Long usuarioId) {
        Ficha ficha = paraEscrita(fichaId, usuarioId);
        if (jaAplicado(pedido.id(), fichaId)) {
            return responder(ficha, usuarioId);
        }
        exigirAberta(ficha);
        if (pedido.itens().stream().anyMatch(item -> item.valor() > 0) && !podeSomar(ficha, usuarioId)) {
            throw new BusinessException("Neste jogo, só o Mestre põe dinheiro.");
        }

        lancamentos.travar(pedido.itens().stream().map(MovimentoCarteiraRequest.Item::moedaId).toList());
        Map<Long, MoedaConfig> moedas = moedas(ficha);
        Map<Long, Long> saldos = lancamentos.saldos(fichaId);
        Set<Long> citadas = new HashSet<>();
        for (MovimentoCarteiraRequest.Item item : pedido.itens()) {
            MoedaConfig moeda = exigirMoeda(moedas, item.moedaId());
            if (!citadas.add(moeda.getId())) {
                throw new BusinessException("Cada moeda entra uma vez só no movimento.");
            }
            long valor = item.valor();
            if (valor == 0 || valor > MoedaConfigService.MAXIMO || valor < -MoedaConfigService.MAXIMO) {
                throw new BusinessException("Informe um valor entre 1 e " + MoedaConfigService.MAXIMO + ".");
            }
            conferirSaldo(moeda, saldos.getOrDefault(moeda.getId(), 0L), valor);
        }

        // Tudo conferido antes: ou entram todas as moedas, ou nenhuma
        String motivo = pedido.motivo() == null || pedido.motivo().isBlank() ? null : pedido.motivo().strip();
        String autor = lancamentos.autor();
        for (MovimentoCarteiraRequest.Item item : pedido.itens()) {
            lancamentos.lancar(fichaId, item.moedaId(), item.valor(),
                    item.valor() > 0 ? TipoMovimentoMoeda.GANHO : TipoMovimentoMoeda.GASTO,
                    pedido.id(), motivo, autor);
        }
        eventos.ficha(ficha, Parte.ITENS, "mexeu no dinheiro");
        return responder(ficha, usuarioId);
    }

    @Transactional
    public CarteiraResponse trocar(Long fichaId, TrocaCarteiraRequest pedido, Long usuarioId) {
        Ficha ficha = paraEscrita(fichaId, usuarioId);
        if (jaAplicado(pedido.id(), fichaId)) {
            return responder(ficha, usuarioId);
        }
        exigirAberta(ficha);

        lancamentos.travar(List.of(pedido.deMoedaId(), pedido.paraMoedaId()));
        Map<Long, MoedaConfig> moedas = moedas(ficha);
        MoedaConfig de = exigirMoeda(moedas, pedido.deMoedaId());
        MoedaConfig para = exigirMoeda(moedas, pedido.paraMoedaId());
        if (de.getId().equals(para.getId())) {
            throw new BusinessException("Escolha duas moedas diferentes.");
        }
        if (de.getValorBase() == null || para.getValorBase() == null) {
            throw new BusinessException("Moeda sem valor fixo não tem troca.");
        }
        long sai = pedido.quantidade();
        Map<Long, Long> saldos = lancamentos.saldos(fichaId);
        conferirSaldo(de, saldos.getOrDefault(de.getId(), 0L), -sai);

        BigInteger valorDe = BigInteger.valueOf(de.getValorBase());
        BigInteger valorPara = BigInteger.valueOf(para.getValorBase());
        BigInteger[] entra = BigInteger.valueOf(sai).multiply(valorDe).divideAndRemainder(valorPara);
        if (entra[1].signum() != 0) {
            throw new BusinessException("Informe um múltiplo de "
                    + valorPara.divide(valorPara.gcd(valorDe)) + " " + de.getNome());
        }
        if (entra[0].compareTo(BigInteger.valueOf(MoedaConfigService.MAXIMO)) > 0) {
            throw new BusinessException("Valor grande demais");
        }
        long entrando = entra[0].longValueExact();
        conferirSaldo(para, saldos.getOrDefault(para.getId(), 0L), entrando);

        String autor = lancamentos.autor();
        lancamentos.lancar(fichaId, de.getId(), -sai, TipoMovimentoMoeda.TROCA, pedido.id(), null, autor);
        lancamentos.lancar(fichaId, para.getId(), entrando, TipoMovimentoMoeda.TROCA, pedido.id(), null, autor);
        eventos.ficha(ficha, Parte.ITENS, "trocou moedas");
        return responder(ficha, usuarioId);
    }

    /** O começo da página tem de caber num int; além disso o banco não recebe o pedido. */
    private static PageRequest pagina(int page, int size) {
        return PageRequest.of(Math.clamp(page, 0, Integer.MAX_VALUE / size), size);
    }

    private Ficha paraLeitura(Long fichaId, Long usuarioId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        fichaItemService.verificarAcessoLeitura(ficha, usuarioId);
        return ficha;
    }

    private Ficha paraEscrita(Long fichaId, Long usuarioId) {
        // Antes de qualquer leitura: dois pedidos juntos não gastam o mesmo saldo nem valem duas vezes
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        fichaItemService.verificarAcessoEscrita(ficha, usuarioId, mestre(ficha, usuarioId));
        return ficha;
    }

    private boolean mestre(Ficha ficha, Long usuarioId) {
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    /** O Mestre sempre põe dinheiro; o jogador, se a regra do jogo deixa. */
    private boolean podeSomar(Ficha ficha, Long usuarioId) {
        return mestre(ficha, usuarioId) || partes.doJogo(ficha.getJogo().getId()).jogadorSomaDinheiro();
    }

    private boolean jaAplicado(String movimentoId, Long fichaId) {
        List<FichaMoedaMovimento> gravados = movimentoRepository.findByMovimentoId(movimentoId);
        if (gravados.stream().anyMatch(m -> !m.getFichaId().equals(fichaId))) {
            throw new BusinessException("O identificador " + movimentoId + " já foi usado em outra ficha.");
        }
        return !gravados.isEmpty();
    }

    private static boolean encerrada(Ficha ficha) {
        return ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA;
    }

    private static void exigirAberta(Ficha ficha) {
        if (encerrada(ficha)) {
            throw new BusinessException(ficha.getStatus() == FichaStatus.MORTA
                    ? "Esta ficha está morta e não recebe mudanças."
                    : "Esta ficha foi abandonada e não recebe mudanças.");
        }
    }

    private static MoedaConfig exigirMoeda(Map<Long, MoedaConfig> moedas, Long id) {
        MoedaConfig moeda = moedas.get(id);
        if (moeda == null) {
            throw new ResourceNotFoundException("Moeda", id);
        }
        return moeda;
    }

    private static void conferirSaldo(MoedaConfig moeda, long saldo, long delta) {
        if (saldo + delta < 0) {
            throw new BusinessException("Você tem " + saldo + " de " + moeda.getNome()
                    + " e precisa de " + -delta + ".");
        }
        if (saldo + delta > MoedaConfigService.MAXIMO) {
            throw new BusinessException("Valor grande demais");
        }
    }

    private Map<Long, MoedaConfig> moedas(Ficha ficha) {
        return moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(ficha.getJogo().getId()).stream()
                .collect(Collectors.toMap(MoedaConfig::getId, m -> m, (a, b) -> a, LinkedHashMap::new));
    }

    private CarteiraResponse responder(Ficha ficha, Long usuarioId) {
        Map<Long, Long> saldos = lancamentos.saldos(ficha.getId());
        return new CarteiraResponse(moedas(ficha).values().stream()
                .map(m -> new CarteiraResponse.Moeda(m.getId(), m.getNome(), m.getCor(), m.getRelacao(),
                        m.getValorBase(), m.isPrecoCatalogo(), saldos.getOrDefault(m.getId(), 0L)))
                .toList(), !encerrada(ficha), podeSomar(ficha, usuarioId));
    }
}
