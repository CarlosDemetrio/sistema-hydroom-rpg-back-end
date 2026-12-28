package br.com.hydroom.rpg.fichacontrolador.service.mesa;

import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaOnlineRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPedidoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPresencaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Abrir, encerrar, entrar e sair da mesa online. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MesaOnlineService {

    static final int HORAS_SEM_NADA = 12;

    /** Mesa sem encerrar só vale com acontecimento depois deste instante. */
    public static LocalDateTime limiteDeValidade() {
        return agora().minusHours(HORAS_SEM_NADA);
    }
    private static final String ENCERRADA = "A mesa online está encerrada.";

    private final MesaOnlineRepository mesaRepository;
    private final MesaPresencaRepository presencaRepository;
    private final MesaPedidoRepository pedidoRepository;
    private final JogoRepository jogoRepository;
    private final FichaRepository fichaRepository;
    private final PartesDoJogoService partes;
    private final AuthorizationService autorizacao;
    private final JogoService jogoService;
    private final Eventos eventos;
    private final EntityManager entityManager;

    /** A mesa que vale agora. Não grava nada: a vencida só é fechada quando outra é aberta. */
    public Optional<MesaOnline> aberta(Long jogoId) {
        if (!partes.ligada(jogoId, ParteDoJogo.MESA_ONLINE)) {
            return Optional.empty();
        }
        return mesaRepository.findFirstByJogoIdAndEncerradaEmIsNullOrderByIdDesc(jogoId)
                .filter(MesaOnlineService::valendo);
    }

    /** Vai junto das regras do jogo: nula com a parte desligada. */
    public Boolean dicaDeAberta(Long jogoId) {
        return partes.ligada(jogoId, ParteDoJogo.MESA_ONLINE) ? aberta(jogoId).isPresent() : null;
    }

    public MesaOnline exigirAberta(Long jogoId) {
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        return aberta(jogoId).orElseThrow(() -> new ConflictException(ENCERRADA));
    }

    /** Para quem vai gravar: trava a mesa e confere de novo se ela continua aberta. */
    @Transactional
    public MesaOnline exigirAbertaComTrava(Long jogoId) {
        MesaOnline mesa = travar(exigirAberta(jogoId).getId());
        if (!valendo(mesa)) {
            throw new ConflictException(ENCERRADA);
        }
        return mesa;
    }

    @Transactional
    public void abrir(Long jogoId) {
        autorizacao.exigirPessoa();
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        travarJogo(jogoId);
        LocalDateTime agora = agora();
        var semFim = mesaRepository.findFirstByJogoIdAndEncerradaEmIsNullOrderByIdDesc(jogoId);
        if (semFim.filter(MesaOnlineService::valendo).isPresent()) {
            return;
        }
        semFim.ifPresent(vencida -> {
            vencida.setEncerradaEm(agora);
            cancelarEsperando(vencida.getId(), agora);
        });
        boolean rolagemLivre = mesaRepository.findFirstByJogoIdOrderByIdDesc(jogoId)
                .map(MesaOnline::isRolagemLivre)
                .orElse(false);
        MesaOnline mesa = mesaRepository.save(MesaOnline.builder()
                .codigo(UUID.randomUUID().toString())
                .jogoId(jogoId)
                .abertaEm(agora)
                .ultimaVisivelEm(agora)
                .rolagemLivre(rolagemLivre)
                .build());
        presencaRepository.save(MesaPresenca.builder()
                .mesaId(mesa.getId())
                .usuarioId(jogoService.getUsuarioAtualId())
                .entrouEm(agora)
                .build());
        eventos.mesa(jogoId);
    }

    @Transactional
    public void encerrar(Long jogoId) {
        autorizacao.exigirPessoa();
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        travarJogo(jogoId);
        aberta(jogoId).map(MesaOnline::getId).map(this::travar).ifPresent(mesa -> {
            mesa.setEncerradaEm(agora());
            cancelarEsperando(mesa.getId(), mesa.getEncerradaEm());
            eventos.mesa(jogoId);
        });
    }

    @Transactional
    public void rolagemLivre(Long jogoId, boolean livre) {
        autorizacao.exigirPessoa();
        MesaOnline mesa = exigirAbertaComTrava(jogoId);
        if (mesa.isRolagemLivre() != livre) {
            mesa.setRolagemLivre(livre);
            eventos.mesa(jogoId);
        }
    }

    @Transactional
    public void entrar(Long jogoId, Long fichaId) {
        autorizacao.exigirPessoa();
        // A trava segura o toque repetido, que criaria duas presenças
        MesaOnline mesa = exigirAbertaComTrava(jogoId);
        Long usuarioId = jogoService.getUsuarioAtualId();
        conferirFicha(jogoId, fichaId, usuarioId);

        var atual = presencaRepository.findByMesaIdAndUsuarioId(mesa.getId(), usuarioId);
        if (atual.isEmpty()) {
            presencaRepository.save(MesaPresenca.builder()
                    .mesaId(mesa.getId())
                    .usuarioId(usuarioId)
                    .fichaId(fichaId)
                    .entrouEm(agora())
                    .build());
        } else {
            MesaPresenca presenca = atual.get();
            if (presenca.getSaiuEm() == null && Objects.equals(presenca.getFichaId(), fichaId)) {
                return;
            }
            if (presenca.getSaiuEm() != null) {
                presenca.setSaiuEm(null);
                presenca.setEntrouEm(agora());
            }
            presenca.setFichaId(fichaId);
        }
        eventos.mesa(jogoId);
    }

    /** Sair de onde não se entrou, ou de uma mesa que já acabou, não é erro. */
    @Transactional
    public void sair(Long jogoId) {
        autorizacao.exigirPessoa();
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        Long usuarioId = jogoService.getUsuarioAtualId();
        aberta(jogoId)
                .flatMap(mesa -> presencaRepository.findByMesaIdAndUsuarioId(mesa.getId(), usuarioId))
                .filter(presenca -> presenca.getSaiuEm() == null)
                .ifPresent(presenca -> {
                    presenca.setSaiuEm(agora());
                    presenca.setQuerRolarEm(null);
                    eventos.mesa(jogoId);
                });
    }

    /** O jogador entra com um personagem dele; o Mestre, sem nenhum ou com qualquer um do jogo. */
    private void conferirFicha(Long jogoId, Long fichaId, Long usuarioId) {
        boolean mestre = autorizacao.isMestreNoJogo(jogoId);
        if (fichaId == null) {
            if (!mestre) {
                throw new BusinessException("Este personagem não está em jogo.");
            }
            return;
        }
        Ficha ficha = fichaRepository.findById(fichaId)
                .filter(f -> f.getJogo().getId().equals(jogoId))
                .filter(f -> mestre || !f.isNpc() && usuarioId.equals(f.getJogadorId()))
                .orElseThrow(() -> new ResourceNotFoundException("Personagem não encontrado."));
        if (ficha.getStatus() != FichaStatus.ATIVA) {
            throw new BusinessException("Este personagem não está em jogo.");
        }
    }

    private void cancelarEsperando(Long mesaId, LocalDateTime agora) {
        pedidoRepository.esperando(mesaId).forEach(pedido -> pedido.setCanceladoEm(agora));
    }

    private void travarJogo(Long jogoId) {
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    /** A mesa já pode estar na memória: depois da trava, relê do banco. */
    MesaOnline travar(Long mesaId) {
        MesaOnline travada = mesaRepository.findByIdParaAlterar(mesaId)
                .orElseThrow(() -> new ConflictException(ENCERRADA));
        entityManager.refresh(travada);
        return travada;
    }

    static boolean valendo(MesaOnline mesa) {
        return mesa.getEncerradaEm() == null
                && mesa.getUltimaVisivelEm().isAfter(limiteDeValidade());
    }

    /** No microssegundo do banco: a hora devolvida é igual à relida. */
    static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }
}
