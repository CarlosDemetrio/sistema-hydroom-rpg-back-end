package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AnotarRenascimentosRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.RenascerRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoAtoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RenascimentoPreviaResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/** O Mestre anota em que renascimento e em que ascensão o personagem está. */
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

        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(ficha.getJogo().getId());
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
        if (!Boolean.TRUE.equals(request.passarPorCima()) && escada.gloriaParaAscender() > 0) {
            for (int etapa = Math.max(1, tinhaAscensoes); etapa < ascensoes; etapa++) {
                int gloria = gloriaDoCiclo.noCiclo(fichaId, renascimentos, etapa, null);
                if (gloria < escada.gloriaParaAscender()) {
                    throw new BusinessException("A " + etapa + "ª ascensão tem " + gloria + " de "
                            + escada.gloriaParaAscender() + " de Glória.");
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

    /** Do mais novo ao mais velho. */
    @Transactional(readOnly = true)
    public List<RenascimentoAtoResponse> listar(Long fichaId) {
        throw new BusinessException("Renascer ainda não está pronto.");
    }

    @Transactional
    public RenascimentoPreviaResponse renascer(Long fichaId, RenascerRequest request) {
        throw new BusinessException("Renascer ainda não está pronto.");
    }

    @Transactional
    public RenascimentoPreviaResponse desfazer(Long fichaId, Long atoId, boolean simular) {
        throw new BusinessException("Renascer ainda não está pronto.");
    }

    static boolean emJogo(Ficha ficha) {
        return ficha.getStatus() == FichaStatus.ATIVA || ficha.getStatus() == FichaStatus.COMPLETA;
    }

    /** A trava vem antes de qualquer outra leitura, como nos ajustes. */
    private Ficha travar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        entityManager.refresh(ficha);
        Long usuarioId = usuarioRepository
                .findByEmail(SecurityContextHolder.getContext().getAuthentication().getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não encontrado."))
                .getId();
        if (!participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException("Apenas o Mestre anota renascimentos.");
        }
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.RENASCIMENTO);
        if (ficha.ehCompanheiro()) {
            throw new BusinessException("Um companheiro acompanha o dono e não renasce.");
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new BusinessException("Esta ficha está encerrada.");
        }
        return ficha;
    }
}
