package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.DestinosDeItemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.GastoDeItemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MovimentoDeItemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItemMovimento;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoItem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemMovimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Passar item de uma ficha para outra e gastar unidades. Todo pedido trava as fichas envolvidas
 * antes de ler qualquer quantidade: dois pedidos ao mesmo tempo não duplicam item.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PassarEGastarItemService {

    private final FichaRepository fichaRepository;
    private final FichaItemRepository fichaItemRepository;
    private final FichaItemEfeitoRepository efeitoRepository;
    private final br.com.hydroom.rpg.fichacontrolador.repository.FichaItemDadivaRepository dadivaRepository;
    private final FichaItemMovimentoRepository movimentoRepository;
    private final FichaVisibilidadeRepository visibilidadeRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final FichaService fichaService;
    private final CargaService cargaService;
    private final PartesDoJogoService partesDoJogoService;
    private final NpcEscondido npcEscondido;
    private final Eventos eventos;

    public DestinosDeItemResponse destinos(Long fichaId, Long usuarioId) {
        Ficha origem = buscarFicha(fichaId);
        boolean mestre = isMestre(origem, usuarioId);
        exigirAcesso(origem, usuarioId, mestre);
        Long jogoId = origem.getJogo().getId();
        if (!mestre && (!partesDoJogoService.doJogo(jogoId).jogadoresPassamItens()
                || encerrada(origem) || origem.getStatus() == FichaStatus.RASCUNHO)) {
            return new DestinosDeItemResponse(false, List.of());
        }
        List<DestinosDeItemResponse.Destino> destinos = fichaRepository.findByJogoId(jogoId).stream()
                .filter(f -> !f.getId().equals(fichaId) && !encerrada(f))
                .filter(f -> mestre || !f.isNpc())
                .sorted(Comparator.comparing(Ficha::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(f -> new DestinosDeItemResponse.Destino(f.getId(), f.getNome(), tipo(f)))
                .toList();
        return new DestinosDeItemResponse(true, destinos);
    }

    /** O item inteiro muda de ficha; parte dele vira uma linha nova. Chega sempre desequipado. */
    @Transactional
    public void transferir(Long fichaId, Long itemId, Long destinoId, int quantidade, Long usuarioId) {
        // Antes de qualquer leitura da linha, e na ordem dos ids: dois pedidos cruzados não se prendem
        Stream.of(fichaId, destinoId).sorted().forEach(fichaRepository::findByIdParaAlterar);
        Ficha origem = buscarFicha(fichaId);
        boolean mestre = isMestre(origem, usuarioId);
        exigirAcesso(origem, usuarioId, mestre);
        if (fichaId.equals(destinoId)) {
            throw new ValidationException("Escolha outra ficha.");
        }
        if (!mestre) {
            npcEscondido.recusar(destinoId);
        }
        Ficha destino = buscarFicha(destinoId);
        Long jogoId = origem.getJogo().getId();
        if (!destino.getJogo().getId().equals(jogoId)) {
            throw new ValidationException("As duas fichas precisam ser do mesmo jogo.");
        }
        if (!mestre) {
            if (!partesDoJogoService.doJogo(jogoId).jogadoresPassamItens()) {
                throw new ForbiddenException("Neste jogo só o Mestre passa itens.");
            }
            if (destino.isNpc()) {
                throw new ForbiddenException("Só o Mestre passa itens para um NPC.");
            }
            if (encerrada(origem)) {
                throw new BusinessException(FichaVidaService.recusaDeEncerrada(origem));
            }
            // No rascunho o assistente refaz o equipamento inicial: passar antes duplicaria
            if (origem.getStatus() == FichaStatus.RASCUNHO) {
                throw new BusinessException("Finalize a ficha antes de passar itens.");
            }
        }
        if (encerrada(destino)) {
            throw new BusinessException(FichaVidaService.recusaDeEncerrada(destino));
        }
        FichaItem item = buscarItem(fichaId, itemId);
        exigirQuantidade(item, quantidade);

        String nome = item.getNome();
        boolean estavaEquipado = item.isEquipado();
        boolean inteiro = quantidade == item.getQuantidade();
        Long chegouId;
        if (inteiro) {
            item.setFicha(destino);
            item.setEquipado(false);
            item.setOrigemKit(null);
            item.setKitEquipamentoId(null);
            chegouId = item.getId();
        } else {
            item.setQuantidade(item.getQuantidade() - quantidade);
            chegouId = copiar(item, destino, quantidade).getId();
        }

        String quem = buscarUsuario(usuarioId).getNome();
        registrar(fichaId, TipoMovimentoItem.PASSOU, itemId, nome, quantidade, destinoId, quem);
        registrar(destinoId, TipoMovimentoItem.RECEBEU, chegouId, nome, quantidade, fichaId, quem);

        if (inteiro && estavaEquipado) {
            fichaService.recalcularFicha(fichaId);
        } else {
            recalcularPeloPeso(origem);
        }
        recalcularPeloPeso(destino);
        eventos.ficha(origem, Parte.ITENS, "passou " + nome);
        eventos.ficha(destino, Parte.ITENS, "entregou " + nome);
    }

    /** Só tira unidades: não cura nem muda a ficha, a não ser que a linha equipada acabe. */
    @Transactional
    public GastoDeItemResponse gastar(Long fichaId, Long itemId, int quantidade, String chave, Long usuarioId) {
        Ficha ficha = travarParaGastar(fichaId, usuarioId);
        FichaItemMovimento repetido = chave == null ? null
                : movimentoRepository.findFirstByFichaIdAndChave(fichaId, chave).orElse(null);
        if (repetido != null) {
            int sobrou = fichaItemRepository.findById(repetido.getItemId())
                    .filter(i -> i.getDeletedAt() == null)
                    .map(FichaItem::getQuantidade)
                    .orElse(0);
            return new GastoDeItemResponse(repetido.getId(), repetido.getItemId(), repetido.getItemNome(), sobrou);
        }
        FichaItem item = buscarItem(fichaId, itemId);
        exigirQuantidade(item, quantidade);

        String nome = item.getNome();
        int restante = item.getQuantidade() - quantidade;
        boolean estavaEquipado = item.isEquipado();
        if (restante == 0) {
            item.delete();
        } else {
            item.setQuantidade(restante);
        }
        FichaItemMovimento movimento = movimentoRepository.save(FichaItemMovimento.builder()
                .fichaId(fichaId)
                .tipo(TipoMovimentoItem.GASTOU)
                .itemId(itemId)
                .itemNome(nome)
                .quantidade(quantidade)
                .quem(buscarUsuario(usuarioId).getNome())
                .zerou(restante == 0)
                .chave(chave)
                .build());

        if (restante == 0 && estavaEquipado) {
            fichaService.recalcularFicha(fichaId);
        } else {
            recalcularPeloPeso(ficha);
        }
        eventos.ficha(ficha, Parte.ITENS, "gastou " + nome);
        return new GastoDeItemResponse(movimento.getId(), itemId, nome, restante);
    }

    @Transactional
    public GastoDeItemResponse desfazerGasto(Long fichaId, Long movimentoId, Long usuarioId) {
        Ficha ficha = travarParaGastar(fichaId, usuarioId);
        FichaItemMovimento movimento = movimentoRepository.findById(movimentoId)
                .filter(m -> m.getFichaId().equals(fichaId) && m.getTipo() == TipoMovimentoItem.GASTOU)
                .orElseThrow(() -> new ResourceNotFoundException("Gasto não encontrado: " + movimentoId));
        if (movimento.isDesfeito()) {
            throw new BusinessException("Esse gasto já foi desfeito.");
        }
        Long itemId = movimento.getItemId();
        FichaItem item = fichaItemRepository.findById(itemId)
                .filter(i -> i.getDeletedAt() == null)
                .orElse(null);
        int total;
        if (item != null) {
            if (!item.getFicha().getId().equals(fichaId)) {
                throw new BusinessException("Esse item já foi passado adiante.");
            }
            total = item.getQuantidade() + movimento.getQuantidade();
            item.setQuantidade(total);
        } else {
            total = movimento.getQuantidade();
            if (!movimento.isZerou() || fichaItemRepository.restaurar(itemId, fichaId, total) == 0) {
                throw new BusinessException("Esse item já saiu da mochila.");
            }
            item = fichaItemRepository.findById(itemId)
                    .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado: " + itemId));
        }
        movimento.setDesfeito(true);

        if (movimento.isZerou() && item.isEquipado()) {
            fichaService.recalcularFicha(fichaId);
        } else {
            recalcularPeloPeso(ficha);
        }
        eventos.ficha(ficha, Parte.ITENS, "devolveu " + item.getNome());
        return new GastoDeItemResponse(movimentoId, itemId, item.getNome(), total);
    }

    public List<MovimentoDeItemResponse> movimentos(Long fichaId, Long usuarioId) {
        Ficha ficha = buscarFicha(fichaId);
        boolean mestre = isMestre(ficha, usuarioId);
        exigirAcesso(ficha, usuarioId, mestre);
        return movimentoRepository.findTop100ByFichaIdOrderByIdDesc(fichaId).stream()
                .map(m -> new MovimentoDeItemResponse(m.getId(), m.getTipo(), m.getItemId(), m.getItemNome(),
                        m.getQuantidade(), nomeDaOutra(m.getOutraFichaId(), mestre, usuarioId), m.getQuem(),
                        m.getCreatedAt(), m.isDesfeito()))
                .toList();
    }

    /** O registro não revela ao jogador um NPC que o Mestre escondeu. */
    private String nomeDaOutra(Long fichaId, boolean mestre, Long usuarioId) {
        if (fichaId == null) {
            return null;
        }
        return fichaRepository.findById(fichaId)
                .filter(f -> mestre || !f.isNpc() || f.isVisivelGlobalmente()
                        || visibilidadeRepository.existsByFichaIdAndJogadorId(fichaId, usuarioId))
                .map(Ficha::getNome)
                .orElse(null);
    }

    private Ficha travarParaGastar(Long fichaId, Long usuarioId) {
        fichaRepository.findByIdParaAlterar(fichaId);
        Ficha ficha = buscarFicha(fichaId);
        exigirAcesso(ficha, usuarioId, isMestre(ficha, usuarioId));
        if (encerrada(ficha)) {
            throw new BusinessException(FichaVidaService.recusaDeEncerrada(ficha));
        }
        // Como na aba Sessão: o rascunho não usa item
        if (ficha.getStatus() == FichaStatus.RASCUNHO) {
            throw new BusinessException("Finalize a ficha antes de gastar itens.");
        }
        return ficha;
    }

    private FichaItem copiar(FichaItem item, Ficha destino, int quantidade) {
        FichaItem copia = fichaItemRepository.save(FichaItem.builder()
                .ficha(destino)
                .itemConfig(item.getItemConfig())
                .nome(item.getNome())
                .quantidade(quantidade)
                .duracaoAtual(item.getDuracaoAtual())
                .peso(item.getPeso())
                .notas(item.getNotas())
                .raridade(item.getRaridade())
                .adicionadoPor(item.getAdicionadoPor())
                .build());
        item.getEfeitosProprios().forEach(efeito -> copia.getEfeitosProprios().add(
                efeitoRepository.save(FichaItemEfeito.builder()
                        .fichaItem(copia)
                        .alvo(efeito.getAlvo())
                        .alvoConfigId(efeito.getAlvoConfigId())
                        .valor(efeito.getValor())
                        .nome(efeito.getNome())
                        .build())));
        item.getDadivas().forEach(dadiva -> copia.getDadivas().add(dadivaRepository.save(dadiva.copiaPara(copia))));
        return copia;
    }

    private void registrar(Long fichaId, TipoMovimentoItem tipo, Long itemId, String nome, int quantidade,
                           Long outraFichaId, String quem) {
        movimentoRepository.save(FichaItemMovimento.builder()
                .fichaId(fichaId)
                .tipo(tipo)
                .itemId(itemId)
                .itemNome(nome)
                .quantidade(quantidade)
                .outraFichaId(outraFichaId)
                .quem(quem)
                .build());
    }

    private void recalcularPeloPeso(Ficha ficha) {
        if (!encerrada(ficha) && cargaService.pesa(ficha.getJogo().getId())) {
            fichaService.recalcularFicha(ficha.getId());
        }
    }

    private static void exigirQuantidade(FichaItem item, int quantidade) {
        if (quantidade < 1 || quantidade > item.getQuantidade()) {
            throw new BusinessException(item.getQuantidade() == 0
                    ? "Acabou: não há mais " + item.getNome() + "."
                    : "Escolha de 1 a " + item.getQuantidade() + ".");
        }
    }

    private static boolean encerrada(Ficha ficha) {
        return ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA;
    }

    private static DestinosDeItemResponse.Tipo tipo(Ficha ficha) {
        if (ficha.getDonoFichaId() != null) {
            return DestinosDeItemResponse.Tipo.COMPANHEIRO;
        }
        return ficha.isNpc() ? DestinosDeItemResponse.Tipo.NPC : DestinosDeItemResponse.Tipo.PERSONAGEM;
    }

    private void exigirAcesso(Ficha ficha, Long usuarioId, boolean mestre) {
        if (mestre) {
            return;
        }
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só podem ser modificados pelo Mestre.");
        }
        if (!usuarioId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você só pode modificar suas próprias fichas.");
        }
        authorizationService.exigirParticipacao(ficha.getJogo().getId(), usuarioId);
    }

    private boolean isMestre(Ficha ficha, Long usuarioId) {
        return participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    private Ficha buscarFicha(Long fichaId) {
        return fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    private FichaItem buscarItem(Long fichaId, Long itemId) {
        return fichaItemRepository.findById(itemId)
                .filter(i -> i.getDeletedAt() == null && i.getFicha().getId().equals(fichaId))
                .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado: " + itemId));
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: " + usuarioId));
    }
}
