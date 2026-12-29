package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.DadoVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarProspeccaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVidaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse.MembroCurado;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AcoesSessaoResponse.ResultadoAcaoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaEstadoCombateResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAptidao;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.model.FichaEssencia;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaProspeccao;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVida;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVidaMembro;
import br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SubcategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAcaoSessaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaEssenciaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaHabilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaProspeccaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaMembroRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.hydroom.rpg.fichacontrolador.service.RegrasSessaoService.RegrasSessao;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Service responsável por atualizar o estado de vida, essência e prospecção de uma ficha.
 *
 * <p>Estes endpoints gerenciam o estado de combate da ficha (dano recebido, essência gasta)
 * sem recalcular os valores derivados de atributos.</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaVidaService {

    private final ItensQueDao itensQueDao;
    private final CargaService cargaService;
    private final FichaRepository fichaRepository;
    private final FichaVidaRepository fichaVidaRepository;
    private final FichaVidaMembroRepository fichaVidaMembroRepository;
    private final FichaEssenciaRepository fichaEssenciaRepository;
    private final FichaProspeccaoRepository fichaProspeccaoRepository;
    private final FichaVisibilidadeRepository fichaVisibilidadeRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final FichaAcaoSessaoRepository fichaAcaoSessaoRepository;
    private final RegrasSessaoService regrasSessaoService;
    private final PartesDoJogoService partesDoJogoService;
    private final DadosVantagemService dadosVantagemService;
    private final EntityManager entityManager;
    private final Eventos eventos;
    private final FichaItemRepository fichaItemRepository;
    private final FichaService fichaService;
    private final FichaHabilidadeRepository fichaHabilidadeRepository;
    private final CondicoesDaFicha condicoesDaFicha;
    private final FichaAptidaoRepository fichaAptidaoRepository;

    private static final int DIAS_DE_MEMORIA_DAS_ACOES = 30;
    private static final int VALOR_MAXIMO_DE_ACAO = 100_000;
    private static final int VALOR_MAXIMO_DE_ITEM = 999;
    private static final int QUANTIDADE_MAXIMA = 9999;
    /** Maior que qualquer vida: o corte no total faz o resto. */
    private static final int CURA_TOTAL = 1_000_000_000;

    private static final String ITEM_REMOVIDO = "Esse item não está mais na mochila.";
    private static final String RASCUNHO = "Este personagem ainda é rascunho.";

    /**
     * Atualiza o estado de vida atual, essência atual e danos nos membros da ficha.
     *
     * <p>Regras:</p>
     * <ul>
     *   <li>Mestre pode atualizar qualquer ficha do seu jogo.</li>
     *   <li>Jogador só pode atualizar suas próprias fichas.</li>
     *   <li>Não recalcula atributos derivados.</li>
     *   <li>Membros informados são atualizados; membros não informados mantêm estado atual.</li>
     *   <li>Vida atual presente é o valor final. Ausente, a diferença do dano dos membros sai da
     *       vida gravada (ou volta, se o dano foi desfeito), entre zero e a vida total.</li>
     *   <li>Essência atual ausente não muda.</li>
     * </ul>
     */
    @Transactional
    public Ficha atualizarVida(Long fichaId, AtualizarVidaRequest request) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoEscrita(ficha);
        exigirAbertaParaJogador(ficha, ehMestre(ficha));

        // Atualizar FichaVida
        FichaVida fichaVida = fichaVidaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de vida não encontrados para ficha: " + fichaId));

        // Atualizar FichaEssencia
        FichaEssencia fichaEssencia = fichaEssenciaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de essência não encontrados para ficha: " + fichaId));

        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());

        Retrato antes = retrato(fichaVida, fichaEssencia, List.of());

        // Parte desligada dentro de uma gravação maior: ignorada, sem erro
        if (request.essenciaAtual() != null && partes.ligada(ParteDoJogo.ESSENCIA)) {
            fichaEssencia.setEssenciaAtual(FichaCalculationService.atualAposGravar(fichaEssencia.getTotal(),
                    fichaEssencia.tetoOuTotal(), ouZero(fichaEssencia.getEssenciaAtual()), request.essenciaAtual()));
            fichaEssenciaRepository.save(fichaEssencia);
        }

        // Atualizar membros (apenas os informados)
        long diferenca = 0;
        if (partes.ligada(ParteDoJogo.DANO_MEMBRO)
                && request.membros() != null && !request.membros().isEmpty()) {
            for (AtualizarVidaRequest.MembroVidaRequest membroRequest : request.membros()) {
                FichaVidaMembro membro = fichaVidaMembroRepository
                        .findByFichaIdAndMembroCorpoConfigId(fichaId, membroRequest.membroCorpoConfigId())
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Membro do corpo não encontrado para ficha " + fichaId
                                        + " e configuração " + membroRequest.membroCorpoConfigId()));

                LimiteDaFicha.DANO_NO_MEMBRO.conferir(membroRequest.danoRecebido(), membro.getDanoRecebido());
                diferenca += (long) membroRequest.danoRecebido() - ouZero(membro.getDanoRecebido());
                membro.setDanoRecebido(membroRequest.danoRecebido());
                fichaVidaMembroRepository.save(membro);
            }
        }

        // Dano antigo gravado sem limite: a conta com a vida não pode dar a volta no inteiro
        int danoNovo = Math.clamp(diferenca, -1_000_000_000, 1_000_000_000);

        // Sem vida informada e sem dano novo, a gravada fica como está
        if (request.vidaAtual() != null || danoNovo != 0) {
            fichaVida.setVidaAtual(FichaCalculationService.vidaAtualAposGravar(fichaVida.getVidaTotal(),
                    fichaVida.tetoOuTotal(), ouZero(fichaVida.getVidaAtual()), request.vidaAtual(), danoNovo));
        }
        fichaVidaRepository.save(fichaVida);

        log.info("Vida da ficha {} atualizada: vidaAtual={}, essenciaAtual={}",
                fichaId, fichaVida.getVidaAtual(), fichaEssencia.getEssenciaAtual());

        avisarEstado(ficha, antes, retrato(fichaVida, fichaEssencia, List.of()), danoNovo, false);
        return ficha;
    }

    /**
     * Retorna o estado de combate atual da ficha: vida, essência e dano por membro.
     *
     * <p>Fonte autoritativa para a aba Sessão do frontend. Não recalcula derivados.</p>
     */
    public FichaEstadoCombateResponse getEstadoCombate(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        return montarEstado(ficha);
    }

    private FichaEstadoCombateResponse montarEstado(Ficha ficha) {
        Long fichaId = ficha.getId();

        FichaVida vida = fichaVidaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de vida não encontrados para ficha: " + fichaId));

        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de essência não encontrados para ficha: " + fichaId));

        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        boolean temEssencia = partes.ligada(ParteDoJogo.ESSENCIA);
        List<FichaVidaMembro> membros = partes.ligada(ParteDoJogo.DANO_MEMBRO)
                ? fichaVidaMembroRepository.findByFichaIdWithConfig(fichaId)
                : List.of();

        List<FichaEstadoCombateResponse.MembroEstadoResponse> membrosResponse = membros.stream()
                .map(m -> {
                    MembroCorpoConfig config = m.getMembroCorpoConfig();
                    return new FichaEstadoCombateResponse.MembroEstadoResponse(
                            config.getId(),
                            config.getNome(),
                            m.getVida() != null ? m.getVida() : 0,
                            m.getDanoRecebido() != null ? m.getDanoRecebido() : 0,
                            m.calcularVidaRestante(),
                            m.isPerdido(),
                            config.getPosicaoEfetiva()
                    );
                })
                .toList();

        Usuario usuario = getUsuarioAtual();
        boolean mestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuario.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        boolean dono = !ficha.isNpc() && usuario.getId().equals(ficha.getJogadorId());

        // Com penalidade temporária o gravado pode passar do total: a leitura mostra o corte
        return new FichaEstadoCombateResponse(
                Math.min(vida.getVidaAtual() != null ? vida.getVidaAtual() : 0,
                        vida.getVidaTotal() != null ? vida.getVidaTotal() : 0),
                vida.getVidaTotal() != null ? vida.getVidaTotal() : 0,
                temEssencia ? Integer.valueOf(Math.min(
                        essencia.getEssenciaAtual() != null ? essencia.getEssenciaAtual() : 0,
                        essencia.getTotal() != null ? essencia.getTotal() : 0))
                        : null,
                temEssencia ? Integer.valueOf(essencia.getTotal() != null ? essencia.getTotal() : 0) : null,
                membrosResponse,
                podeEscrever(ficha) && !estaEncerrada(ficha),
                vida.getRestauracoes(),
                dados(ficha, partes),
                cargaService.situacao(ficha),
                consumiveis(ficha),
                habilidades(ficha, partes),
                condicoesDaFicha.daFicha(ficha, partes, mestre, dono),
                condicoesDaFicha.aplicaveis(ficha, partes, mestre, dono),
                mestre || partes.jogadorCuraTudo(),
                partes.ligada(ParteDoJogo.APTIDOES) ? aptidoesFavoritas(fichaId) : List.of()
        );
    }

    private List<Long> aptidoesFavoritas(Long fichaId) {
        return fichaAptidaoRepository.findByFichaIdWithConfig(fichaId).stream()
                .filter(a -> Boolean.TRUE.equals(a.getFavorita()))
                .sorted(Comparator.comparing(FichaAptidao::getId))
                .map(a -> a.getAptidaoConfig().getId())
                .toList();
    }

    /** Os de vantagem e depois os dos itens equipados e inteiros. */
    private List<DadoVantagemResponse> dados(Ficha ficha, PartesDoJogo partes) {
        boolean desgasta = partes.ligada(ParteDoJogo.DURABILIDADE);
        Stream<DadoVantagemResponse> dosItens = fichaItemRepository.findEquipadosWithEfeitos(ficha.getId()).stream()
                .filter(i -> !desgasta || i.getDuracaoAtual() == null || i.getDuracaoAtual() != 0)
                .flatMap(i -> TextoEfeitoItem.dados(i).stream()
                        .map(d -> new DadoVantagemResponse(d.nome(), d.dado(), null, null, null, i.getNome())));
        return Stream.concat(dadosVantagemService.daFicha(ficha.getId()).stream(), dosItens).toList();
    }

    private List<FichaEstadoCombateResponse.ItemEstadoResponse> consumiveis(Ficha ficha) {
        if (ficha.getStatus() == FichaStatus.RASCUNHO) {
            return List.of();
        }
        return fichaItemRepository.findByFichaIdWithDetails(ficha.getId()).stream()
                .filter(FichaVidaService::consumivel)
                .map(i -> new FichaEstadoCombateResponse.ItemEstadoResponse(i.getId(), i.getNome(), i.getQuantidade()))
                .toList();
    }

    private List<FichaEstadoCombateResponse.HabilidadeEstadoResponse> habilidades(Ficha ficha, PartesDoJogo partes) {
        if (!partes.ligada(ParteDoJogo.HABILIDADES)) {
            return List.of();
        }
        return itensQueDao.habilidades(ficha.getId(),
                        fichaHabilidadeRepository.findByFichaIdComConfig(ficha.getId())).stream()
                .map(h -> new FichaEstadoCombateResponse.HabilidadeEstadoResponse(h.getId(), h.nomeVigente(),
                        h.danoVigente(), h.descricaoVigente(), h.custoVigente(), h.getPelosItens()))
                .toList();
    }

    /** O que se gasta jogando. Item sem catálogo não tem categoria, então entra. */
    static boolean consumivel(FichaItem item) {
        return item.getItemConfig() == null
                || item.getItemConfig().getTipo().getCategoria() == CategoriaItem.CONSUMIVEL
                || item.getItemConfig().getTipo().getSubcategoria() == SubcategoriaItem.MUNICAO;
    }

    /**
     * Aplica as ações da aba Sessão, na ordem recebida. Cada id vale uma única vez por ficha:
     * repetido, devolve o efeito já gravado.
     */
    @Transactional
    public AcoesSessaoResponse aplicarAcoes(Long fichaId, List<AcaoSessaoRequest> acoes) {
        // A trava vem antes de qualquer outra leitura: senão o valor lido é o de antes da espera.
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoEscrita(ficha);
        if (acoes.stream().anyMatch(a -> a.tipo() == TipoAcaoSessao.RESTAURAR)) {
            verificarAcessoMestre(ficha);
        }
        acoes.forEach(this::validarAcao);

        // Quem veio no lote fica: apagar aqui faria a repetição contar de novo.
        fichaAcaoSessaoRepository.apagarAntigas(fichaId,
                LocalDateTime.now().minusDays(DIAS_DE_MEMORIA_DAS_ACOES),
                acoes.stream().map(AcaoSessaoRequest::id).toList());

        FichaVida vida = fichaVidaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de vida não encontrados para ficha: " + fichaId));
        FichaEssencia essencia = fichaEssenciaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de essência não encontrados para ficha: " + fichaId));
        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaIdWithConfig(fichaId);
        Retrato antes = retrato(vida, essencia, membros);
        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        CombateEmCurso combate = new CombateEmCurso(ficha, vida, essencia,
                membros,
                regrasSessaoService.doJogo(ficha.getJogo().getId()),
                partes,
                partes.jogadorCuraTudo() || ehMestre(ficha));

        List<ResultadoAcaoResponse> resultados = acoes.stream()
                .map(acao -> aplicar(acao, combate))
                .toList();

        // Lote só de itens não é dano nem cura, ainda que o peso mude os totais: o aviso é o de itens
        boolean restaurando = acoes.stream().anyMatch(a -> a.tipo() == TipoAcaoSessao.RESTAURAR);
        // Desfazer um "curar tudo" devolve dano às partes sem passar por nenhum campo do resultado
        boolean desfezNoCorpo = acoes.stream().anyMatch(a -> a.tipo() == TipoAcaoSessao.DESFAZER)
                && retrato(vida, essencia, membros).danoNosMembros() != antes.danoNosMembros();
        if (restaurando || desfezNoCorpo || resultados.stream()
                .anyMatch(r -> r.vida() != 0 || r.essencia() != 0 || r.membro() != 0 || r.membros() != null)) {
            avisarEstado(ficha, antes, retrato(vida, essencia, membros), 0, restaurando);
        }
        return new AcoesSessaoResponse(montarEstado(ficha), resultados);
    }

    private ResultadoAcaoResponse aplicar(AcaoSessaoRequest acao, CombateEmCurso combate) {
        Long fichaId = combate.ficha().getId();

        FichaAcaoSessao gravada = entityManager.find(FichaAcaoSessao.class, acao.id());
        if (gravada != null) {
            if (!gravada.getFichaId().equals(fichaId)) {
                throw new BusinessException("O identificador " + acao.id() + " já foi usado em outra ficha.");
            }
            return resultado(gravada);
        }

        if (estaEncerrada(combate.ficha())) {
            return recusada(acao, recusaDeEncerrada(combate.ficha()), combate.vida());
        }

        FichaAcaoSessao efeito = FichaAcaoSessao.builder().id(acao.id()).fichaId(fichaId).build();
        switch (acao.tipo()) {
            case VIDA -> somarVida(combate.vida(), acao.valor(), efeito);
            case ESSENCIA -> {
                if (!combate.temEssencia()) {
                    return recusada(acao, ParteDoJogo.ESSENCIA.getRecusa(), combate.vida());
                }
                somarEssencia(combate.essencia(), acao.valor(), efeito);
            }
            case MEMBRO -> {
                if (!combate.regras().usaDanoPorMembro()) {
                    if (combate.regras().danoMembroAfetaVidaTotal()) {
                        somarVida(combate.vida(), acao.valor(), efeito);
                    }
                } else {
                    FichaVidaMembro membro = combate.membro(acao.membroId());
                    if (membro == null) {
                        return recusada(acao, "Esse membro do corpo não existe mais nesta ficha.", combate.vida());
                    }
                    String recusa = golpear(membro, acao.valor(), combate, efeito);
                    if (recusa != null) {
                        return recusada(acao, recusa, combate.vida());
                    }
                }
            }
            case CURAR_TUDO -> {
                if (!combate.podeCurarTudo()) {
                    return recusada(acao, "Neste jogo, só o Mestre cura tudo.", combate.vida());
                }
                curarTudo(combate, efeito);
            }
            case DESFAZER -> {
                FichaAcaoSessao alvo = entityManager.find(FichaAcaoSessao.class, acao.alvo());
                if (alvo == null || !alvo.getFichaId().equals(fichaId)) {
                    return recusada(acao, "Não dá mais para desfazer essa mudança.", combate.vida());
                }
                if (Boolean.TRUE.equals(alvo.getRestauracao())) {
                    return recusada(acao, "Restaurar não se desfaz", combate.vida());
                }
                if (Boolean.TRUE.equals(alvo.getRestaurada())) {
                    return recusada(acao, "A ficha foi restaurada depois disso", combate.vida());
                }
                if (alvo.isDesfeita()) {
                    return recusada(acao, "Essa mudança já foi desfeita.", combate.vida());
                }
                if (alvo.essenciaGravada() != 0 && !combate.temEssencia()) {
                    return recusada(acao, ParteDoJogo.ESSENCIA.getRecusa(), combate.vida());
                }
                if (alvo.getItemId() != null) {
                    String recusa = mudarItem(combate.ficha(), alvo.getItemId(),
                            alvo.getItemValor() != null ? -alvo.getItemValor() : 0, efeito);
                    if (recusa != null) {
                        return recusada(acao, recusa, combate.vida());
                    }
                }
                desfazer(alvo, efeito, combate);
                alvo.setDesfeita(true);
            }
            case ITEM -> {
                // Repor é pegar mais: só no modo livre. O desfazer de um uso não passa por aqui
                if (acao.valor() > 0 && combate.partes().modoPegarItem() != ModoPegarItem.LIVRE
                        && !ehMestre(combate.ficha())) {
                    return recusada(acao, "Neste jogo, o jogador não repõe itens.", combate.vida());
                }
                String recusa = mudarItem(combate.ficha(), acao.itemId(), acao.valor(), efeito);
                if (recusa != null) {
                    return recusada(acao, recusa, combate.vida());
                }
            }
            case HABILIDADE -> {
                String recusa = usarHabilidade(acao.habilidadeId(), combate, efeito);
                if (recusa != null) {
                    return recusada(acao, recusa, combate.vida());
                }
            }
            case RESTAURAR -> {
                marcarAcoesComoRestauradas(fichaId);
                encerrarCondicoes(combate.ficha(), combate.partes());
                encher(combate.vida(), combate.temEssencia() ? combate.essencia() : null, combate.membros());
                efeito.setRestauracao(true);
            }
        }

        efeito.setRestauracaoId(combate.vida().getRestauracoes());
        entityManager.persist(efeito);
        return resultado(efeito);
    }

    /**
     * O golpe numa parte tira no máximo o que resta nela; o excedente só chega à vida se o jogo pedir.
     *
     * @return o motivo da recusa, ou nulo se valeu
     */
    private String golpear(FichaVidaMembro membro, int valor, CombateEmCurso combate, FichaAcaoSessao efeito) {
        boolean afetaVida = combate.regras().danoMembroAfetaVidaTotal();
        boolean continua = combate.regras().danoExcedenteContinua() && afetaVida;
        int vidaDaParte = ouZero(membro.getVida());
        int danoAntes = ouZero(membro.getDanoRecebido());
        var golpe = FichaCalculationService.golpeNoMembro(vidaDaParte, danoAntes, valor, continua);
        if (valor < 0 && golpe.membro() == 0 && !continua) {
            String nome = membro.getMembroCorpoConfig().getNome();
            return nome + (vidaDaParte > 0
                    ? ": parte já perdida, o golpe não entrou. Use Corpo todo."
                    : ": não tem vida própria com esta vida máxima. Use Corpo todo.");
        }
        membro.setDanoRecebido(golpe.danoNovo());
        efeito.setMembroId(membro.getMembroCorpoConfig().getId());
        efeito.setMembroValor(golpe.membro());
        efeito.setMembroCorte(golpe.membro() - (danoAntes - golpe.danoNovo()));
        if (afetaVida) {
            somarVida(combate.vida(), golpe.naVida(), efeito);
        }
        return null;
    }

    /** Enche vida e partes. Não é o restaurar: essência, condições e o desfazer do que veio antes ficam. */
    private void curarTudo(CombateEmCurso combate, FichaAcaoSessao efeito) {
        somarVida(combate.vida(), CURA_TOTAL, efeito);
        if (!combate.regras().usaDanoPorMembro()) {
            return;
        }
        List<String> curados = new ArrayList<>();
        for (FichaVidaMembro membro : combate.membros()) {
            int dano = ouZero(membro.getDanoRecebido());
            if (dano > 0) {
                curados.add(membro.getMembroCorpoConfig().getId() + ":" + dano);
                membro.setDanoRecebido(0);
            }
        }
        if (!curados.isEmpty()) {
            efeito.setMembrosCurados(String.join(",", curados));
        }
    }

    private static List<MembroCurado> curados(String gravados) {
        if (gravados == null) {
            return null;
        }
        return Stream.of(gravados.split(","))
                .map(par -> par.split(":"))
                .map(par -> new MembroCurado(Long.valueOf(par[0]), Integer.parseInt(par[1])))
                .toList();
    }

    /**
     * Gasta o custo inteiro ou nada. O desfazer usa a essência gravada no efeito, então vale mesmo
     * que a habilidade saia da ficha ou mude de custo.
     *
     * @return o motivo da recusa, ou nulo se valeu
     */
    private String usarHabilidade(Long habilidadeId, CombateEmCurso combate, FichaAcaoSessao efeito) {
        if (!combate.partes().ligada(ParteDoJogo.HABILIDADES)) {
            return ParteDoJogo.HABILIDADES.getRecusa();
        }
        // Id negativo: não há linha, vem de um item equipado
        FichaHabilidade habilidade = (habilidadeId < 0
                ? itensQueDao.habilidadeDoItem(combate.ficha().getId(), habilidadeId)
                : fichaHabilidadeRepository.findByIdAndFichaId(habilidadeId, combate.ficha().getId()))
                .orElse(null);
        if (habilidade == null) {
            return "Essa habilidade não está mais na ficha.";
        }
        int custo = ouZero(habilidade.custoVigente());
        if (custo <= 0) {
            return habilidade.nomeVigente() + " não gasta essência.";
        }
        if (!combate.temEssencia()) {
            return ParteDoJogo.ESSENCIA.getRecusa();
        }
        FichaEssencia essencia = combate.essencia();
        int tem = mostrado(ouZero(essencia.getEssenciaAtual()), ouZero(essencia.getTotal()));
        if (tem < custo) {
            return "Falta essência: " + habilidade.nomeVigente() + " custa " + custo + " e você tem " + tem + ".";
        }
        somarEssencia(essencia, -custo, efeito);
        return null;
    }

    /**
     * Soma na quantidade do item da própria ficha e anota o efeito real.
     *
     * @return o motivo da recusa, ou nulo se valeu
     */
    private String mudarItem(Ficha ficha, Long itemId, int valor, FichaAcaoSessao efeito) {
        if (ficha.getStatus() == FichaStatus.RASCUNHO) {
            return RASCUNHO;
        }
        FichaItem item = fichaItemRepository.findById(itemId)
                .filter(i -> i.getDeletedAt() == null && i.getFicha().getId().equals(ficha.getId()))
                .orElse(null);
        if (item == null) {
            return ITEM_REMOVIDO;
        }
        int antes = item.getQuantidade();
        int real = Math.max(0, Math.min(QUANTIDADE_MAXIMA, antes + valor)) - antes;
        if (real == 0 && valor < 0) {
            return "Acabou: não há mais " + item.getNome() + ".";
        }
        efeito.setItemId(itemId);
        efeito.setItemValor(real);
        if (real != 0) {
            item.setQuantidade(antes + real);
            // O peso mudou. Recalcula já: a ação seguinte do lote enxerga os totais novos
            if (cargaService.pesa(ficha.getJogo().getId())) {
                fichaService.recalcularFicha(ficha.getId());
            }
            eventos.ficha(ficha, Parte.ITENS, (real < 0 ? "usou " : "repôs ") + item.getNome());
        }
        return null;
    }

    /** Aplica o contrário do efeito gravado, sem olhar se o desconto na vida ainda vale. */
    private void desfazer(FichaAcaoSessao alvo, FichaAcaoSessao efeito, CombateEmCurso combate) {
        if (alvo.vidaGravada() != 0) {
            reverterVida(combate.vida(), alvo.vidaGravada(), efeito);
        }
        if (alvo.essenciaGravada() != 0) {
            reverterEssencia(combate.essencia(), alvo.essenciaGravada(), efeito);
        }
        if (alvo.getMembrosCurados() != null && combate.regras().usaDanoPorMembro()) {
            for (MembroCurado curado : curados(alvo.getMembrosCurados())) {
                FichaVidaMembro parte = combate.membro(curado.membroId());
                if (parte == null) {
                    efeito.setMotivo("O membro não existe mais; só a vida voltou.");
                } else {
                    somarNoMembro(parte, -curado.valor());
                }
            }
        }
        if (alvo.getMembroId() == null || !combate.regras().usaDanoPorMembro()) {
            return;
        }
        FichaVidaMembro membro = combate.membro(alvo.getMembroId());
        if (membro == null) {
            efeito.setMotivo("O membro não existe mais; só a vida voltou.");
            return;
        }
        efeito.setMembroId(alvo.getMembroId());
        efeito.setMembroValor(somarNoMembro(membro, -alvo.membroGravado()));
    }

    /** Anota o quanto a vida mostrada mudou, entre zero e o total (total negativo vale zero). */
    private void somarVida(FichaVida vida, int valor, FichaAcaoSessao efeito) {
        int total = Math.max(0, vida.getVidaTotal());
        int gravado = vida.getVidaAtual();
        int novo = somado(total, vida.tetoOuTotal(), gravado, valor);
        vida.setVidaAtual(novo);
        efeito.setVida(mostrado(novo, total) - mostrado(gravado, total));
        efeito.setVidaCorte(efeito.getVida() - (novo - gravado));
    }

    /** O dano sai do número mostrado; a cura soma no guardado, até o total sem as penalidades. */
    private static int somado(int total, int teto, int gravado, int valor) {
        if (valor > 0) {
            return Math.max(gravado, Math.min(Math.max(total, teto), Math.max(0, gravado) + valor));
        }
        int antes = mostrado(gravado, total);
        int depois = Math.max(0, antes + valor);
        // Sem efeito real não grava: o total reduzido por penalidade sobrescreveria o atual
        return depois == antes ? gravado : depois;
    }

    private void somarEssencia(FichaEssencia essencia, int valor, FichaAcaoSessao efeito) {
        int total = Math.max(0, essencia.getTotal());
        int gravado = essencia.getEssenciaAtual();
        int novo = somado(total, essencia.tetoOuTotal(), gravado, valor);
        essencia.setEssenciaAtual(novo);
        efeito.setEssencia(mostrado(novo, total) - mostrado(gravado, total));
        efeito.setEssenciaCorte(efeito.getEssencia() - (novo - gravado));
    }

    /** Desfaz no valor gravado, sem passar do total sem as penalidades. */
    private void reverterVida(FichaVida vida, int mudou, FichaAcaoSessao efeito) {
        int total = Math.max(0, vida.getVidaTotal());
        int gravado = vida.getVidaAtual();
        int novo = Math.max(0, Math.min(Math.max(total, vida.tetoOuTotal()), gravado - mudou));
        vida.setVidaAtual(novo);
        efeito.setVida(mostrado(novo, total) - mostrado(gravado, total));
        efeito.setVidaCorte(efeito.getVida() - (novo - gravado));
    }

    private void reverterEssencia(FichaEssencia essencia, int mudou, FichaAcaoSessao efeito) {
        int total = Math.max(0, essencia.getTotal());
        int gravado = essencia.getEssenciaAtual();
        int novo = Math.max(0, Math.min(Math.max(total, essencia.tetoOuTotal()), gravado - mudou));
        essencia.setEssenciaAtual(novo);
        efeito.setEssencia(mostrado(novo, total) - mostrado(gravado, total));
        efeito.setEssenciaCorte(efeito.getEssencia() - (novo - gravado));
    }

    private static int mostrado(int gravado, int total) {
        return Math.max(0, Math.min(gravado, total));
    }

    /** Valor negativo soma dano; positivo cura só o que havia. */
    private int somarNoMembro(FichaVidaMembro membro, int valor) {
        int dano = membro.getDanoRecebido();
        int danoNovo = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (long) dano - valor));
        membro.setDanoRecebido(danoNovo);
        return dano - danoNovo;
    }

    private void validarAcao(AcaoSessaoRequest acao) {
        switch (acao.tipo()) {
            case VIDA, ESSENCIA, MEMBRO -> {
                Integer valor = acao.valor();
                if (valor == null || valor == 0 || valor < -VALOR_MAXIMO_DE_ACAO || valor > VALOR_MAXIMO_DE_ACAO) {
                    throw new BusinessException("O valor deve ser diferente de zero, entre -"
                            + VALOR_MAXIMO_DE_ACAO + " e " + VALOR_MAXIMO_DE_ACAO + ".");
                }
                if (acao.tipo() == TipoAcaoSessao.MEMBRO && acao.membroId() == null) {
                    throw new BusinessException("Informe o membro do corpo.");
                }
            }
            case DESFAZER -> {
                if (acao.alvo() == null || acao.alvo().isBlank()) {
                    throw new BusinessException("Informe a mudança a desfazer.");
                }
            }
            case ITEM -> {
                Integer valor = acao.valor();
                if (valor == null || valor == 0 || valor < -VALOR_MAXIMO_DE_ITEM || valor > VALOR_MAXIMO_DE_ITEM) {
                    throw new BusinessException("A quantidade deve ser diferente de zero, entre -"
                            + VALOR_MAXIMO_DE_ITEM + " e " + VALOR_MAXIMO_DE_ITEM + ".");
                }
                if (acao.itemId() == null) {
                    throw new BusinessException("Informe o item.");
                }
            }
            case HABILIDADE -> {
                if (acao.habilidadeId() == null) {
                    throw new BusinessException("Informe a habilidade.");
                }
            }
            case RESTAURAR, CURAR_TUDO -> { }
        }
    }

    private static ResultadoAcaoResponse resultado(FichaAcaoSessao efeito) {
        return new ResultadoAcaoResponse(efeito.getId(), efeito.getVida(), efeito.getEssencia(),
                efeito.getMembroId(), efeito.getMembroValor(), efeito.getMotivo(),
                efeito.getRestauracaoId(), efeito.getItemId(),
                efeito.getItemValor() != null ? efeito.getItemValor() : 0,
                seDiferente(efeito.vidaGravada(), efeito.getVida()),
                seDiferente(efeito.essenciaGravada(), efeito.getEssencia()),
                seDiferente(efeito.membroGravado(), efeito.getMembroValor()),
                curados(efeito.getMembrosCurados()));
    }

    private static Integer seDiferente(int gravado, int mostrado) {
        return gravado != mostrado ? gravado : null;
    }

    private static ResultadoAcaoResponse recusada(AcaoSessaoRequest acao, String motivo, FichaVida vida) {
        return new ResultadoAcaoResponse(acao.id(), 0, 0, null, 0, motivo, vida.getRestauracoes(),
                acao.itemId(), 0, null, null, null, null);
    }

    private static boolean estaEncerrada(Ficha ficha) {
        return ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA;
    }

    /** O texto de "não recebe mudanças", ou nulo se a ficha segue em jogo. */
    static String recusaDeEncerrada(Ficha ficha) {
        if (!estaEncerrada(ficha)) {
            return null;
        }
        return ficha.getStatus() == FichaStatus.MORTA
                ? "Esta ficha está morta e não recebe mudanças."
                : "Esta ficha foi abandonada e não recebe mudanças.";
    }

    /** Ficha morta ou abandonada é só leitura para o jogador; o Mestre segue podendo. */
    static void exigirAbertaParaJogador(Ficha ficha, boolean mestre) {
        String recusa = mestre ? null : recusaDeEncerrada(ficha);
        if (recusa != null) {
            throw new BusinessException(recusa);
        }
    }

    /** Depois de restaurar tudo, o que veio antes não se desfaz. */
    private void marcarAcoesComoRestauradas(Long fichaId) {
        fichaAcaoSessaoRepository.findByFichaIdAndRestauradaIsNull(fichaId)
                .forEach(anterior -> anterior.setRestaurada(true));
    }

    /** Grava o total sem as penalidades temporárias: nada falta quando elas saem. */
    /** Antes de encher: a vida enche com o total já sem as condições que o descanso encerra. */
    private void encerrarCondicoes(Ficha ficha, PartesDoJogo partes) {
        if (condicoesDaFicha.encerrarComODescanso(ficha, partes)) {
            fichaService.recalcularFicha(ficha.getId());
        }
    }

    static void encher(FichaVida vida, FichaEssencia essencia, List<FichaVidaMembro> membros) {
        vida.setRestauracoes(vida.getRestauracoes() == null ? 1 : vida.getRestauracoes() + 1);
        vida.setVidaAtual(vida.tetoOuTotal());
        vida.setDevidoNivel(vida.getDevidoNivel() == null ? null : 0);
        if (essencia != null) {
            essencia.setEssenciaAtual(essencia.tetoOuTotal());
            essencia.setDevidoNivel(essencia.getDevidoNivel() == null ? null : 0);
        }
        membros.forEach(m -> m.setDanoRecebido(0));
    }

    /** O que o lote está mudando, lido depois da trava. */
    private record CombateEmCurso(Ficha ficha, FichaVida vida, FichaEssencia essencia,
                                  List<FichaVidaMembro> membros, RegrasSessao regras,
                                  PartesDoJogo partes, boolean podeCurarTudo) {

        boolean temEssencia() {
            return partes.ligada(ParteDoJogo.ESSENCIA);
        }

        FichaVidaMembro membro(Long membroCorpoConfigId) {
            return membros.stream()
                    .filter(m -> m.getMembroCorpoConfig().getId().equals(membroCorpoConfigId))
                    .findFirst()
                    .orElse(null);
        }
    }

    /**
     * Atualiza a quantidade de um dado de prospecção específico da ficha.
     *
     * <p>Regras:</p>
     * <p>Apenas o Mestre do jogo.</p>
     */
    @Transactional
    public Ficha atualizarProspeccao(Long fichaId, AtualizarProspeccaoRequest request) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        if (!jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), getUsuarioAtual().getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException("Só o Mestre define a quantidade de prospecção.");
        }
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.PROSPECCAO);

        FichaProspeccao fichaProspeccao = fichaProspeccaoRepository
                .findByFichaIdAndDadoProspeccaoConfigId(fichaId, request.dadoProspeccaoConfigId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Prospecção não encontrada para ficha " + fichaId
                                + " e dado de prospecção " + request.dadoProspeccaoConfigId()));

        fichaProspeccao.setQuantidade(request.quantidade());
        fichaProspeccaoRepository.save(fichaProspeccao);

        log.info("Prospecção da ficha {} atualizada: dadoId={}, quantidade={}",
                fichaId, request.dadoProspeccaoConfigId(), request.quantidade());

        eventos.ficha(ficha, Parte.PROSPECCAO, "mudou os dados de prospecção");
        return ficha;
    }

    /**
     * Lista todos os dados de prospecção de uma ficha.
     */
    public List<FichaProspeccao> listarProspeccoes(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoLeitura(ficha);

        if (!partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.PROSPECCAO)) {
            return List.of();
        }
        return fichaProspeccaoRepository.findByFichaIdWithConfig(fichaId);
    }

    /**
     * Reseta o estado de combate da ficha ao estado base em uma operação atômica.
     *
     * <p>Campos resetados:</p>
     * <ul>
     *   <li>FichaVida.vidaAtual → FichaVida.vidaTotal</li>
     *   <li>FichaEssencia.essenciaAtual → FichaEssencia.total</li>
     *   <li>FichaVidaMembro.danoRecebido → 0 (todos os membros)</li>
     * </ul>
     *
     * <p>Não resetado: FichaProspeccao.quantidade, atributos, XP, nível.</p>
     */
    @Transactional
    public Ficha resetarEstado(Long fichaId) {
        // Mesma trava das ações da sessão, antes de qualquer outra leitura.
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));

        verificarAcessoMestre(ficha);

        FichaVida fichaVida = fichaVidaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de vida não encontrados para ficha: " + fichaId));
        FichaEssencia fichaEssencia = fichaEssenciaRepository.findByFichaId(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Dados de essência não encontrados para ficha: " + fichaId));
        List<FichaVidaMembro> membros = fichaVidaMembroRepository.findByFichaId(fichaId);

        marcarAcoesComoRestauradas(fichaId);
        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        encerrarCondicoes(ficha, partes);
        boolean temEssencia = partes.ligada(ParteDoJogo.ESSENCIA);
        encher(fichaVida, temEssencia ? fichaEssencia : null, membros);
        fichaVidaRepository.save(fichaVida);
        fichaEssenciaRepository.save(fichaEssencia);
        fichaVidaMembroRepository.saveAll(membros);

        log.info("Estado resetado para ficha {}: vidaAtual={}, essenciaAtual={}",
                fichaId, fichaVida.getVidaTotal(), fichaEssencia.getTotal());

        eventos.ficha(ficha, Parte.ESTADO, RESTAUROU);
        return ficha;
    }

    private static final String RESTAUROU = "restaurou vida e essência";

    /** O que aparece na tela, para dizer o que mudou de um instante para o outro. */
    private record Retrato(int vida, int essencia, int danoNosMembros, int restauracoes) {
    }

    private Retrato retrato(FichaVida vida, FichaEssencia essencia, List<FichaVidaMembro> membros) {
        // Fichas antigas podem ter qualquer um destes em branco
        // O mostrado, não o gravado: com penalidade temporária o gravado pode passar do total
        return new Retrato(mostrado(ouZero(vida.getVidaAtual()), ouZero(vida.getVidaTotal())),
                mostrado(ouZero(essencia.getEssenciaAtual()), ouZero(essencia.getTotal())),
                membros.stream().mapToInt(m -> ouZero(m.getDanoRecebido())).sum(), ouZero(vida.getRestauracoes()));
    }

    private static int ouZero(Integer valor) {
        return valor != null ? valor : 0;
    }

    /** Sem mudança (ação repetida ou recusada) não há aviso. */
    private void avisarEstado(Ficha ficha, Retrato antes, Retrato depois, int danoNovo, boolean restaurando) {
        if (antes.equals(depois) && danoNovo == 0) {
            return;
        }
        List<String> mudancas = new ArrayList<>();
        int vida = depois.vida() - antes.vida();
        int essencia = depois.essencia() - antes.essencia();
        if (vida != 0) {
            mudancas.add(vida < 0 ? "deu " + -vida + " de dano" : "curou " + vida + " de vida");
        }
        if (essencia != 0) {
            mudancas.add(essencia < 0 ? "gastou " + -essencia + " de essência"
                    : "devolveu " + essencia + " de essência");
        }
        String oQue = restaurando ? RESTAUROU
                : mudancas.isEmpty() ? "mudou o dano no corpo" : String.join(" e ", mudancas);
        eventos.ficha(ficha, Parte.ESTADO, oQue);
    }

    private void verificarAcessoMestre(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
        if (!isMestre) {
            throw new ForbiddenException("Apenas o Mestre pode resetar o estado de uma ficha.");
        }
    }

    void verificarAcessoEscrita(Ficha ficha) {
        if (podeEscrever(ficha)) {
            authorizationService.exigirParticipacao(ficha.getJogo().getId(), getUsuarioAtual().getId());
            return;
        }

        // NPCs só podem ser editados pelo Mestre
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só podem ser editados pelo Mestre.");
        }

        throw new ForbiddenException("Acesso negado: você só pode editar suas próprias fichas.");
    }

    private boolean podeEscrever(Ficha ficha) {
        return ehMestre(ficha) || (!ficha.isNpc() && getUsuarioAtual().getId().equals(ficha.getJogadorId()));
    }

    private boolean ehMestre(Ficha ficha) {
        return jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), getUsuarioAtual().getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    void verificarAcessoLeitura(Ficha ficha) {
        Usuario usuarioAtual = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();

        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtual.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return;
        }

        // Números de NPC são do Mestre; o ADMIN com liberação segue lendo
        if (ficha.isNpc()) {
            if (!authorizationService.isAdmin() || !fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(
                    ficha.getId(), usuarioAtual.getId())) {
                throw new ForbiddenException("Acesso negado: você não tem acesso às estatísticas deste NPC.");
            }
            authorizationService.exigirParticipacao(jogoId, usuarioAtual.getId());
            return;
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
