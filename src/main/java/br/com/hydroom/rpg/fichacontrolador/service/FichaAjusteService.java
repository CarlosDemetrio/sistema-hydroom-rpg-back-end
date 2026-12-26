package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.Objects;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaAjusteRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaAjusteResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaAjuste;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Ajustes do Mestre: cada gravação refaz a ficha. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaAjusteService {

    private static final int VALOR_MAXIMO = 999;

    private final FichaAjusteRepository ajusteRepository;
    private final FichaRepository fichaRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final BonusConfigRepository bonusRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final PartesDoJogoService partesDoJogoService;
    private final FichaService fichaService;
    private final Eventos eventos;
    private final RenascimentoRegra renascimentoRegra;
    private final GloriaDoCiclo gloriaDoCiclo;
    private final EntityManager entityManager;

    public List<FichaAjusteResponse> listar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        verificarLeitura(ficha);

        Long jogoId = ficha.getJogo().getId();
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        Map<AlvoEfeito, Map<Long, String>> nomes = nomesDosAlvos(jogoId);
        return ajusteRepository.findByFichaIdOrderById(fichaId).stream()
                .filter(a -> {
                    ParteDoJogo parte = parteDoAlvo(a.getAlvo());
                    return parte == null || partes.ligada(parte);
                })
                .map(a -> responder(a, nomes))
                .toList();
    }

    @Transactional
    public FichaAjusteResponse criar(Long fichaId, FichaAjusteRequest request) {
        Ficha ficha = travarParaGravar(fichaId);
        FichaAjuste ajuste = FichaAjuste.builder().ficha(ficha).build();
        preencher(ajuste, ficha, request);
        return gravar(ficha, ajuste);
    }

    @Transactional
    public FichaAjusteResponse atualizar(Long fichaId, Long ajusteId, FichaAjusteRequest request) {
        Ficha ficha = travarParaGravar(fichaId);
        FichaAjuste ajuste = buscar(fichaId, ajusteId);
        preencher(ajuste, ficha, request);
        return gravar(ficha, ajuste);
    }

    @Transactional
    public void retirar(Long fichaId, Long ajusteId) {
        Ficha ficha = travarParaGravar(fichaId);
        FichaAjuste ajuste = buscar(fichaId, ajusteId);
        ajuste.delete();
        ajusteRepository.saveAndFlush(ajuste);
        fichaService.recalcularFicha(fichaId);
        avisar(ficha);
    }

    private FichaAjusteResponse gravar(Ficha ficha, FichaAjuste ajuste) {
        FichaAjuste salvo = ajusteRepository.saveAndFlush(ajuste);
        fichaService.recalcularFicha(ficha.getId());
        avisar(ficha);
        return responder(salvo, nomesDosAlvos(ficha.getJogo().getId()));
    }

    /** Sem o nome do ajuste: o aviso de NPC chega a quem não pode saber o que mudou. */
    private void avisar(Ficha ficha) {
        eventos.ficha(ficha, Parte.FICHA, "mudou um ajuste");
    }

    /** A trava vem antes de qualquer outra leitura, como nas ações da sessão. */
    private Ficha travarParaGravar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        // Se a ficha já estava carregada, a trava não a atualiza: relê antes de conferir e calcular
        entityManager.refresh(ficha);
        if (!ehMestre(ficha.getJogo().getId(), usuarioAtual())) {
            throw new ForbiddenException("Apenas o Mestre pode ajustar uma ficha.");
        }
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            throw new BusinessException("Esta ficha está encerrada e não recebe ajustes.");
        }
        return ficha;
    }

    private FichaAjuste buscar(Long fichaId, Long ajusteId) {
        return ajusteRepository.findById(ajusteId)
                .filter(a -> !a.isDeleted() && a.getFicha().getId().equals(fichaId))
                .orElseThrow(() -> new ResourceNotFoundException("Ajuste não encontrado: " + ajusteId));
    }

    private void preencher(FichaAjuste ajuste, Ficha ficha, FichaAjusteRequest request) {
        Long jogoId = ficha.getJogo().getId();
        AlvoEfeito alvo = request.alvo();
        ParteDoJogo parte = parteDoAlvo(alvo);
        if (parte != null) {
            partesDoJogoService.exigir(jogoId, parte);
        }
        int valor = request.valor();
        if (valor == 0 || valor < -VALOR_MAXIMO || valor > VALOR_MAXIMO) {
            throw new BusinessException("O valor deve ser diferente de zero, entre -"
                    + VALOR_MAXIMO + " e " + VALOR_MAXIMO + ".");
        }
        Long configId = alvo.temConfig() ? request.alvoConfigId() : null;
        if (alvo.temConfig() && (configId == null || !nomesDosAlvos(jogoId).get(alvo).containsKey(configId))) {
            throw new BusinessException("Escolha um alvo que exista neste jogo.");
        }
        CategoriaAjuste categoria = request.categoria() != null ? request.categoria() : CategoriaAjuste.OUTROS;
        // Antes de mexer no ajuste: a consulta da soma gravaria a mudança pela metade
        Integer cicloRenascimentos = null;
        Integer cicloAscensoes = null;
        if (categoria == CategoriaAjuste.GLORIA) {
            boolean jaEraGloria = ajuste.getCategoria() == CategoriaAjuste.GLORIA;
            cicloRenascimentos = jaEraGloria ? ajuste.getCicloRenascimentos()
                    : Objects.requireNonNullElse(ficha.getRenascimentos(), 0);
            cicloAscensoes = jaEraGloria ? ajuste.getCicloAscensoes()
                    : Objects.requireNonNullElse(ficha.getAscensoes(), 0);
            if (cicloAscensoes != null && !Boolean.TRUE.equals(request.passarPorCima())) {
                conferirMaximo(ficha, ajuste, valor, cicloRenascimentos, cicloAscensoes, jaEraGloria);
            }
        }
        ajuste.setAlvo(alvo);
        ajuste.setAlvoConfigId(configId);
        ajuste.setValor(valor);
        ajuste.setNome(request.nome().trim());
        ajuste.setCategoria(categoria);
        ajuste.setCicloRenascimentos(cicloRenascimentos);
        ajuste.setCicloAscensoes(cicloAscensoes);
    }

    /** Só barra o que faz a soma do ciclo crescer: diminuir e retirar sempre pode. */
    private void conferirMaximo(Ficha ficha, FichaAjuste ajuste, int valor, int renascimentos, int ascensoes,
                                boolean jaEraGloria) {
        Long jogoId = ficha.getJogo().getId();
        if (!partesDoJogoService.ligada(jogoId, ParteDoJogo.RENASCIMENTO)) {
            return;
        }
        int outros = gloriaDoCiclo.noCiclo(ficha.getId(), renascimentos, ascensoes, ajuste.getId());
        int antes = outros + (jaEraGloria ? ajuste.getValor() : 0);
        int depois = outros + valor;
        int maximo = renascimentoRegra.doJogo(jogoId).gloriaPorCiclo();
        if (depois > antes && depois > maximo) {
            throw new BusinessException("Este ciclo já tem " + antes + " de " + maximo + " de Glória.");
        }
    }

    private static ParteDoJogo parteDoAlvo(AlvoEfeito alvo) {
        return switch (alvo) {
            case APTIDAO -> ParteDoJogo.APTIDOES;
            case ESSENCIA -> ParteDoJogo.ESSENCIA;
            case AMEACA -> ParteDoJogo.AMEACA;
            case ATRIBUTO, BONUS, VIDA -> null;
        };
    }

    private Map<AlvoEfeito, Map<Long, String>> nomesDosAlvos(Long jogoId) {
        Map<Long, String> atributos = new HashMap<>();
        atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)
                .forEach(c -> atributos.put(c.getId(), c.getNome()));
        Map<Long, String> aptidoes = new HashMap<>();
        aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId)
                .forEach(c -> aptidoes.put(c.getId(), c.getNome()));
        Map<Long, String> bonus = new HashMap<>();
        bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId)
                .forEach(c -> bonus.put(c.getId(), c.getNome()));
        return Map.of(AlvoEfeito.ATRIBUTO, atributos, AlvoEfeito.APTIDAO, aptidoes, AlvoEfeito.BONUS, bonus);
    }

    private static FichaAjusteResponse responder(FichaAjuste a, Map<AlvoEfeito, Map<Long, String>> nomes) {
        String alvoNome = switch (a.getAlvo()) {
            case VIDA -> "Vida";
            case ESSENCIA -> "Essência";
            case AMEACA -> "Ameaça";
            case ATRIBUTO, APTIDAO, BONUS -> nomes.get(a.getAlvo()).getOrDefault(a.getAlvoConfigId(), "(excluído)");
        };
        return new FichaAjusteResponse(a.getId(), a.getAlvo(), a.getAlvoConfigId(), alvoNome, a.getValor(),
                a.getNome(), a.getCategoria(), a.getCreatedBy(), a.getCreatedAt(),
                a.getCicloRenascimentos(), a.getCicloAscensoes());
    }

    /** Mesma regra de leitura do inventário: Mestre, ou o dono de um personagem que segue no jogo. */
    private void verificarLeitura(Ficha ficha) {
        Long usuarioId = usuarioAtual();
        Long jogoId = ficha.getJogo().getId();
        if (ehMestre(jogoId, usuarioId)) {
            return;
        }
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só são acessíveis pelo Mestre.");
        }
        if (!usuarioId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioId);
    }

    private boolean ehMestre(Long jogoId, Long usuarioId) {
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    private Long usuarioAtual() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        return usuarioRepository.findByEmail(autenticacao.getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não encontrado."))
                .getId();
    }
}
