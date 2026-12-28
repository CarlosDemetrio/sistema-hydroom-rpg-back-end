package br.com.hydroom.rpg.fichacontrolador.service.mesa;

import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.ChamarRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPedido;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPedidoResposta;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SituacaoDaChamada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPedidoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPedidoRespostaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPresencaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** O Mestre chama; o chamado responde rolando ou dizendo que agora não. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PedidoDaMesaService {

    private final MesaPedidoRepository pedidoRepository;
    private final MesaPedidoRespostaRepository respostaRepository;
    private final MesaPresencaRepository presencaRepository;
    private final FichaRepository fichaRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final MesaOnlineService mesaOnlineService;
    private final JogadaDaMesaService jogadaService;
    private final PartesDoJogoService partes;
    private final AuthorizationService autorizacao;
    private final JogoService jogoService;
    private final Eventos eventos;
    private final EntityManager entityManager;

    @Transactional
    public void chamar(Long jogoId, ChamarRequest pedido) {
        autorizacao.exigirPessoa();
        Long autor = jogoService.getUsuarioAtualId();
        if (pedidoRepository.findByJogoIdAndAutorIdAndChave(jogoId, autor, pedido.chave()).isPresent()) {
            return;
        }
        MesaOnline mesa = mesaOnlineService.exigirAbertaComTrava(jogoId);
        if (pedidoRepository.findByJogoIdAndAutorIdAndChave(jogoId, autor, pedido.chave()).isPresent()) {
            return;
        }

        // Uma ficha ruim recusa a chamada inteira: tudo é conferido antes de gravar
        List<Ficha> fichas = pedido.fichaIds().stream().map(id -> chamavel(jogoId, id)).toList();
        boolean livre = pedido.tipo() == TipoJogada.LIVRE;
        String titulo = livre
                ? JogadaDaMesaService.livre(pedido.livre(), pedido.titulo()).titulo()
                : fichas.stream()
                        .map(f -> jogadaService.teste(jogoId, pedido.tipo(), pedido.configId(), f).titulo())
                        .toList()
                        .getFirst();

        MesaPedido chamada = pedidoRepository.save(MesaPedido.builder()
                .id(UUID.randomUUID().toString())
                .mesaId(mesa.getId())
                .jogoId(jogoId)
                .autorId(autor)
                .chave(pedido.chave())
                .tipo(pedido.tipo())
                .configId(livre ? null : pedido.configId())
                .livre(livre ? pedido.livre() : null)
                .titulo(titulo)
                .ajuste(Objects.requireNonNullElse(pedido.ajuste(), 0))
                .dificuldade(pedido.dificuldade())
                .criadoEm(MesaOnlineService.agora())
                .build());
        for (Ficha ficha : fichas) {
            respostaRepository.save(MesaPedidoResposta.builder()
                    .pedidoId(chamada.getId())
                    .fichaId(ficha.getId())
                    .situacao(SituacaoDaChamada.ESPERANDO)
                    .build());
            presencaRepository.findByMesaIdAndUsuarioId(mesa.getId(), ficha.getJogadorId())
                    .ifPresent(presenca -> presenca.setQuerRolarEm(null));
        }
        eventos.mesaPara(jogoId, fichas.stream().map(Ficha::getJogadorId).toList());
    }

    /** Repetir não é erro; a jogada já feita fica. */
    @Transactional
    public void cancelar(Long jogoId, String id) {
        autorizacao.exigirPessoa();
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        MesaPedido chamada = pedidoRepository.findByIdAndJogoId(id, jogoId)
                .orElseThrow(JogadaDaMesaService::semChamada);
        mesaOnlineService.travar(chamada.getMesaId());
        entityManager.refresh(chamada);
        if (chamada.getCanceladoEm() != null) {
            return;
        }
        chamada.setCanceladoEm(MesaOnlineService.agora());
        List<Long> ids = respostaRepository.findByPedidoIdInOrderById(List.of(id)).stream()
                .map(MesaPedidoResposta::getFichaId)
                .toList();
        eventos.mesaPara(jogoId, fichaRepository.findAllById(ids).stream().map(Ficha::getJogadorId).toList());
    }

    @Transactional
    public void agoraNao(Long jogoId, String id, Long fichaId) {
        autorizacao.exigirPessoa();
        MesaOnline mesa = mesaOnlineService.exigirAbertaComTrava(jogoId);
        Long eu = jogoService.getUsuarioAtualId();
        Ficha ficha = fichaRepository.findById(fichaId)
                .filter(f -> f.getJogo().getId().equals(jogoId) && !f.isNpc() && eu.equals(f.getJogadorId()))
                .orElseThrow(JogadaDaMesaService::semChamada);
        MesaPedido chamada = pedidoRepository.findByIdAndMesaId(id, mesa.getId())
                .orElseThrow(JogadaDaMesaService::semChamada);
        MesaPedidoResposta resposta = respostaRepository.findByPedidoIdAndFichaId(id, ficha.getId())
                .orElseThrow(JogadaDaMesaService::semChamada);
        JogadaDaMesaService.conferirAberta(chamada, resposta);
        if (resposta.getSituacao() == SituacaoDaChamada.AGORA_NAO) {
            return;
        }
        resposta.setSituacao(SituacaoDaChamada.AGORA_NAO);
        eventos.mesaSoDoMestre(jogoId);
    }

    @Transactional
    public void queroRolar(Long jogoId, boolean quer) {
        autorizacao.exigirPessoa();
        MesaOnline mesa = mesaOnlineService.exigirAbertaComTrava(jogoId);
        MesaPresenca presenca = presencaRepository
                .findByMesaIdAndUsuarioId(mesa.getId(), jogoService.getUsuarioAtualId())
                .filter(p -> p.getSaiuEm() == null)
                .orElseThrow(() -> new ConflictException("Entre na mesa primeiro."));
        if ((presenca.getQuerRolarEm() != null) == quer) {
            return;
        }
        presenca.setQuerRolarEm(quer ? MesaOnlineService.agora() : null);
        eventos.mesaSoDoMestre(jogoId);
    }

    private Ficha chamavel(Long jogoId, Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .filter(f -> f.getJogo().getId().equals(jogoId) && !f.isNpc() && f.getJogadorId() != null)
                .orElseThrow(() -> new ResourceNotFoundException("Personagem não encontrado."));
        if (ficha.getStatus() != FichaStatus.ATIVA) {
            throw new BusinessException("Este personagem não está em jogo.");
        }
        if (participanteRepository.idsBanidos(jogoId).contains(ficha.getJogadorId())) {
            throw new BusinessException("%s é de uma conta banida e não pode ser chamado.".formatted(ficha.getNome()));
        }
        return ficha;
    }
}
