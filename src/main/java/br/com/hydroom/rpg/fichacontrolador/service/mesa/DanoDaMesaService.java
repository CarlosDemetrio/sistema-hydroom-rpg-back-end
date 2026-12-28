package br.com.hydroom.rpg.fichacontrolador.service.mesa;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.DanoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.DanoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.MesaDano;
import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAcaoSessaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaDanoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaJogadaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaVidaService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * O Mestre tira vida a partir da mesa e desfaz. A conta, as recusas e o desfazer são os da sessão
 * ({@link FichaVidaService#aplicarAcoes}).
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class DanoDaMesaService {

    private final MesaDanoRepository danoRepository;
    private final MesaJogadaRepository jogadaRepository;
    private final FichaRepository fichaRepository;
    private final FichaAcaoSessaoRepository acaoRepository;
    private final FichaVidaService fichaVidaService;
    private final MesaOnlineService mesaOnlineService;
    private final AuthorizationService autorizacao;
    private final Eventos eventos;

    @Transactional
    public DanoResponse aplicar(Long jogoId, DanoRequest pedido) {
        autorizacao.exigirPessoa();
        MesaOnline mesa = mesaOnlineService.exigirAbertaComTrava(jogoId);
        // Sem carregar a ficha: a primeira leitura dela tem de ser a que a trava, dentro de aplicarAcoes
        if (!fichaRepository.existsByIdAndJogoId(pedido.fichaId(), jogoId)) {
            throw new ResourceNotFoundException("Personagem não encontrado.");
        }
        if (pedido.jogadaId() != null && jogadaRepository.findByIdAndJogoId(pedido.jogadaId(), jogoId).isEmpty()) {
            throw new ResourceNotFoundException("Jogada não encontrada.");
        }

        String motivo = aplicarNaFicha(pedido.fichaId(), new AcaoSessaoRequest(pedido.acaoId(),
                pedido.membroId() == null ? TipoAcaoSessao.VIDA : TipoAcaoSessao.MEMBRO,
                -pedido.valor(), pedido.membroId(), null));

        var gravado = danoRepository.findByAcaoIdAndJogoId(pedido.acaoId(), jogoId);
        if (gravado.isPresent()) {
            return responder(gravado.get(), motivo);
        }
        MesaDano dano = MesaDano.builder()
                .acaoId(pedido.acaoId())
                .mesaId(mesa.getId())
                .jogoId(jogoId)
                .jogadaId(pedido.jogadaId())
                .fichaId(pedido.fichaId())
                .nomeDaFicha(fichaRepository.getReferenceById(pedido.fichaId()).getNome())
                .valor(pedido.valor())
                .criadoEm(MesaOnlineService.agora())
                .build();
        // Recusada, a ação não fica gravada: não há dano para listar nem desfazer. A chave é a da ação: com a
        // antiga já apagada, ela pode voltar em outra ficha, e a linha que existia não é sobrescrita
        if (acaoDaFicha(dano) != null && !danoRepository.existsById(pedido.acaoId())) {
            danoRepository.save(dano);
            eventos.mesaSoDoMestre(jogoId);
        }
        return responder(dano, motivo);
    }

    /** Vale também com a mesa encerrada. */
    @Transactional
    public DanoResponse desfazer(Long jogoId, String id, String acaoId) {
        autorizacao.exigirPessoa();
        MesaDano dano = danoRepository.findByAcaoIdAndJogoId(id, jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Dano não encontrado."));
        boolean repetido = acaoRepository.existsById(acaoId);
        String motivo = aplicarNaFicha(dano.getFichaId(),
                new AcaoSessaoRequest(acaoId, TipoAcaoSessao.DESFAZER, null, null, id));
        if (!repetido && acaoRepository.existsById(acaoId)) {
            eventos.mesaSoDoMestre(jogoId);
        }
        return responder(dano, motivo);
    }

    private String aplicarNaFicha(Long fichaId, AcaoSessaoRequest acao) {
        return fichaVidaService.aplicarAcoes(fichaId, List.of(acao)).resultados().getFirst().motivo();
    }

    private DanoResponse responder(MesaDano dano, String motivo) {
        return DanoResponse.de(dano, acaoDaFicha(dano), motivo);
    }

    /** Nula quando não há ação gravada com a chave para a ficha do dano. */
    private FichaAcaoSessao acaoDaFicha(MesaDano dano) {
        return acaoRepository.findById(dano.getAcaoId())
                .filter(acao -> acao.getFichaId().equals(dano.getFichaId()))
                .orElse(null);
    }
}
