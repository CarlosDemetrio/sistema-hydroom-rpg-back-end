package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.ArrayList;
import br.com.hydroom.rpg.fichacontrolador.mapper.PecasDoKit;
import br.com.hydroom.rpg.fichacontrolador.repository.KitConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.KitItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FormaDePegar;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaMoedaMovimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.response.CargaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemDuracaoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.RaridadeItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RaridadeItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Service para gerenciamento do inventário de itens de uma ficha.
 *
 * <p>Regras de negócio:</p>
 * <ul>
 *   <li>Jogador pode adicionar itens cuja raridade permita (podeJogadorAdicionar=true)</li>
 *   <li>Mestre pode adicionar/forçar qualquer item e criar itens customizados</li>
 *   <li>Receber um item é sempre permitido; os requisitos só impedem equipar</li>
 *   <li>Item com duracaoAtual == 0 (quebrado) não pode ser equipado</li>
 *   <li>Durabilidade decrementada a 0 causa auto-desequipe</li>
 * </ul>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaItemService {

    private final FichaRepository fichaRepository;
    private final MoedaConfigRepository moedaRepository;
    private final FichaMoedaMovimentoRepository movimentoRepository;
    private final CarteiraLancamentos lancamentos;
    private final FichaItemRepository fichaItemRepository;
    private final ItemConfigRepository itemConfigRepository;
    private final RaridadeItemConfigRepository raridadeItemConfigRepository;
    private final FichaAtributoRepository fichaAtributoRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final FichaService fichaService;
    private final Eventos eventos;
    private final PartesDoJogoService partesDoJogoService;
    private final CargaService cargaService;
    private final AvaliadorRequisitosItem avaliadorRequisitosItem;
    private final KitConfigRepository kitConfigRepository;
    private final VisibilidadeDeItens visibilidadeDeItens;

    /** O teto das ações de sessão: a soma do kit não passa dele numa linha. */
    private static final int QUANTIDADE_MAXIMA = 9999;

    /** O escudo é do tipo armadura. */
    private static final Set<CategoriaItem> SEMPRE_A_PARTE =
            EnumSet.of(CategoriaItem.ARMA, CategoriaItem.ARMADURA, CategoriaItem.ACESSORIO);

    private static final String TIPO_FOCO = "Foco";

    /**
     * Lista o inventário completo de uma ficha, separado por equipados e em estoque.
     *
     * @param fichaId         ID da ficha
     * @param usuarioAtualId  ID do usuário solicitante
     * @return lista de itens equipados, inventário, peso total e capacidade de carga
     */
    public List<FichaItem> listarItens(Long fichaId, Long usuarioAtualId) {
        Ficha ficha = buscarFicha(fichaId);
        verificarAcessoLeitura(ficha, usuarioAtualId);
        return fichaItemRepository.findByFichaIdWithDetails(fichaId);
    }

    /** Peso, limite e penalidade atual; nulo com Peso e carga desligada. */
    public CargaResponse carga(Long fichaId) {
        return cargaService.situacao(buscarFicha(fichaId));
    }

    /** O peso mudou: só há o que recalcular se o jogo penaliza excesso e a ficha segue em jogo. */
    private void recalcularPeloPeso(Ficha ficha) {
        if (ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA) {
            return;
        }
        // A trava vem antes de ler as faixas: quem as está mudando termina primeiro
        fichaRepository.findByIdParaAlterar(ficha.getId());
        if (cargaService.pesa(ficha.getJogo().getId())) {
            fichaService.recalcularFicha(ficha.getId());
        }
    }

    /**
     * Adiciona um item de catálogo ao inventário de uma ficha.
     *
     * @param fichaId         ID da ficha
     * @param request         dados do item a adicionar
     * @param usuarioAtualId  ID do usuário solicitante
     * @return FichaItem criado
     */
    @Transactional
    public FichaItem adicionarItem(Long fichaId, FichaItemAdicionarRequest request,
                                   Long usuarioAtualId) {
        Ficha ficha = buscarFicha(fichaId);
        boolean isMestre = isMestreDoJogo(ficha.getJogo().getId(), usuarioAtualId);
        verificarAcessoEscrita(ficha, usuarioAtualId, isMestre);
        FichaVidaService.exigirAbertaParaJogador(ficha, isMestre);

        ItemConfig itemConfig = itemConfigRepository.findById(request.itemConfigId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Item do catálogo não encontrado: " + request.itemConfigId()));

        // Verificar que item pertence ao mesmo jogo da ficha
        if (!itemConfig.getJogo().getId().equals(ficha.getJogo().getId())) {
            throw new ValidationException("Item não pertence ao jogo desta ficha.");
        }

        // O item escondido responde igual ao que não existe, antes de qualquer recusa que fale dele
        if (!isMestre && (!itemConfig.getRaridade().isPodeJogadorAdicionar() || itemConfig.soOMestreEntrega())
                && visibilidadeDeItens.escondidos(ficha.getJogo().getId()).contains(itemConfig.getId())) {
            throw new ResourceNotFoundException("Item do catálogo não encontrado: " + request.itemConfigId());
        }
        // Jogador só pode adicionar itens cuja raridade permita
        if (!isMestre && !itemConfig.getRaridade().isPodeJogadorAdicionar()) {
            throw new ForbiddenException(
                    "Jogadores não podem adicionar itens de raridade '"
                    + itemConfig.getRaridade().getNome() + "' ao inventário.");
        }
        // A frase não diz por quê: o que o item dá pode ser segredo
        if (!isMestre && itemConfig.soOMestreEntrega()) {
            throw new ForbiddenException("Só o Mestre entrega este item.");
        }
        if (!isMestre) {
            exigirModo(ficha, request.forma());
        }
        if (request.forma() == FormaDePegar.COMPREI) {
            cobrar(ficha, request.compraId(), List.of(new Peca(itemConfig, request.quantidade())),
                    "Comprou " + request.quantidade() + " " + itemConfig.getNome());
        }

        Usuario usuarioAtual = buscarUsuario(usuarioAtualId);

        FichaItem fichaItem = FichaItem.builder()
                .ficha(ficha)
                .itemConfig(itemConfig)
                .nome(itemConfig.getNome())
                .quantidade(request.quantidade())
                .notas(request.notas())
                .duracaoAtual(itemConfig.getDuracaoPadrao())
                .adicionadoPor(usuarioAtual.getNome())
                .build();

        fichaItem = fichaItemRepository.save(fichaItem);
        log.info("Item '{}' adicionado ao inventário da ficha {} por {}", fichaItem.getNome(), fichaId, usuarioAtualId);
        recalcularPeloPeso(ficha);
        eventos.ficha(fichaItem.getFicha(), Parte.ITENS, "adicionou " + fichaItem.getNome());
        return fichaItem;
    }

    /**
     * Abre um kit do jogo na mochila, todas as peças ou nenhuma. A peça soma na linha igual que já existe:
     * fora de uso, sem anotação, desgaste ou efeito próprio, e que o assistente de criação não troque mais.
     * Arma, armadura, acessório, foco e ferramenta com desgaste ou efeito nunca somam: cada peça tem desgaste e
     * botão de equipar próprios.
     *
     * @return as linhas criadas ou somadas, na ordem das peças do kit
     */
    @Transactional
    public List<FichaItem> adicionarKit(Long fichaId, Long kitId, Long usuarioAtualId) {
        return adicionarKit(fichaId, kitId, null, null, usuarioAtualId);
    }

    @Transactional
    public List<FichaItem> adicionarKit(Long fichaId, Long kitId, FormaDePegar forma, String compraId,
                                        Long usuarioAtualId) {
        Ficha ficha = buscarFicha(fichaId);
        boolean isMestre = isMestreDoJogo(ficha.getJogo().getId(), usuarioAtualId);
        verificarAcessoEscrita(ficha, usuarioAtualId, isMestre);
        FichaVidaService.exigirAbertaParaJogador(ficha, isMestre);

        KitConfig kit = kitConfigRepository.findById(kitId)
                .filter(k -> k.getJogo().getId().equals(ficha.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Kit não encontrado: " + kitId));
        List<KitItem> pecas = PecasDoKit.comItem(kit);
        if (pecas.isEmpty()) {
            throw new ValidationException("O kit '" + kit.getNome() + "' não tem peças.");
        }
        if (!isMestre) {
            Set<Long> escondidos = visibilidadeDeItens.escondidos(ficha.getJogo().getId());
            if (pecas.stream().anyMatch(p -> escondidos.contains(p.getItemConfig().getId()))) {
                throw new ResourceNotFoundException("Kit não encontrado: " + kitId);
            }
            for (KitItem peca : pecas) {
                ItemConfig item = peca.getItemConfig();
                if (!item.getRaridade().isPodeJogadorAdicionar()) {
                    throw new ForbiddenException("Jogadores não podem adicionar itens de raridade '"
                            + item.getRaridade().getNome() + "' ao inventário: " + item.getNome() + ".");
                }
                if (item.soOMestreEntrega()) {
                    throw new ForbiddenException("Só o Mestre pode entregar este kit.");
                }
            }
        }

        if (!isMestre) {
            exigirModo(ficha, forma);
        }
        if (forma == FormaDePegar.COMPREI) {
            cobrar(ficha, compraId, pecas.stream().map(p -> new Peca(p.getItemConfig(), p.getQuantidade())).toList(),
                    "Comprou " + kit.getNome());
        }

        // Antes de ler as quantidades: dois pedidos ao mesmo tempo somam os dois
        fichaRepository.findByIdParaAlterar(fichaId);
        List<FichaItem> mochila = fichaItemRepository.findByFichaId(fichaId);
        String quem = buscarUsuario(usuarioAtualId).getNome();
        // No rascunho o assistente ainda apaga e refaz as linhas do equipamento inicial
        boolean assistenteTroca = ficha.getStatus() == FichaStatus.RASCUNHO
                && !Boolean.TRUE.equals(ficha.getKitFechado());

        List<FichaItem> tocados = new ArrayList<>();
        for (KitItem peca : pecas) {
            ItemConfig item = peca.getItemConfig();
            FichaItem linha = ficaAParte(item) ? null
                    : mochila.stream().filter(i -> aceitaSomar(i, peca, assistenteTroca)).findFirst().orElse(null);
            if (linha != null) {
                linha.setQuantidade(linha.getQuantidade() + peca.getQuantidade());
            } else {
                linha = fichaItemRepository.save(FichaItem.builder()
                        .ficha(ficha)
                        .itemConfig(item)
                        .nome(item.getNome())
                        .quantidade(peca.getQuantidade())
                        .duracaoAtual(item.getDuracaoPadrao())
                        .adicionadoPor(quem)
                        .build());
            }
            tocados.add(linha);
        }

        log.info("Kit '{}' aberto na ficha {} por {}", kit.getNome(), fichaId, usuarioAtualId);
        recalcularPeloPeso(ficha);
        eventos.ficha(ficha, Parte.ITENS, "adicionou " + kit.getNome());
        return tocados;
    }

    private static boolean ficaAParte(ItemConfig item) {
        CategoriaItem categoria = item.getTipo().getCategoria();
        if (SEMPRE_A_PARTE.contains(categoria)) {
            return true;
        }
        // O foco não tem categoria própria: é um tipo de ferramenta, reconhecido pelo nome
        return categoria == CategoriaItem.FERRAMENTA && (TIPO_FOCO.equalsIgnoreCase(item.getTipo().getNome())
                || item.getDuracaoPadrao() != null || !item.getEfeitos().isEmpty());
    }

    private static boolean aceitaSomar(FichaItem linha, KitItem peca, boolean assistenteTroca) {
        return linha.getItemConfig() != null
                && linha.getItemConfig().getId().equals(peca.getItemConfig().getId())
                && !linha.isEquipado()
                // Passaria do teto: a peça entra em outra linha, sem perder nada
                && linha.getQuantidade() <= QUANTIDADE_MAXIMA - peca.getQuantidade()
                && (linha.getOrigemKit() == null || !assistenteTroca)
                && (linha.getNotas() == null || linha.getNotas().isBlank())
                && Objects.equals(linha.getDuracaoAtual(), peca.getItemConfig().getDuracaoPadrao())
                && linha.getEfeitosProprios().isEmpty()
                && linha.getDadivas().isEmpty();
    }

    /**
     * Adiciona um item customizado (sem itemConfig) ao inventário.
     * Exclusivo do Mestre.
     *
     * @param fichaId         ID da ficha
     * @param request         dados do item customizado
     * @param usuarioAtualId  ID do Mestre solicitante
     * @return FichaItem criado
     */
    @Transactional
    public FichaItem adicionarItemCustomizado(Long fichaId, FichaItemCustomizadoRequest request,
                                              Long usuarioAtualId) {
        Ficha ficha = buscarFicha(fichaId);
        verificarAcessoMestre(ficha, usuarioAtualId);

        RaridadeItemConfig raridade = raridadeItemConfigRepository.findById(request.raridadeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Raridade não encontrada: " + request.raridadeId()));

        // Verificar que a raridade pertence ao mesmo jogo
        if (!raridade.getJogo().getId().equals(ficha.getJogo().getId())) {
            throw new ValidationException("Raridade não pertence ao jogo desta ficha.");
        }

        Usuario usuarioAtual = buscarUsuario(usuarioAtualId);

        FichaItem fichaItem = FichaItem.builder()
                .ficha(ficha)
                .itemConfig(null)
                .nome(request.nome())
                .raridade(raridade)
                .peso(request.peso())
                .quantidade(request.quantidade())
                .notas(request.notas())
                .adicionadoPor(usuarioAtual.getNome())
                .build();

        fichaItem = fichaItemRepository.save(fichaItem);
        log.info("Item customizado '{}' adicionado ao inventário da ficha {} pelo Mestre {}", fichaItem.getNome(), fichaId, usuarioAtualId);
        recalcularPeloPeso(ficha);
        eventos.ficha(fichaItem.getFicha(), Parte.ITENS, "adicionou " + fichaItem.getNome());
        return fichaItem;
    }

    /**
     * Equipa um item do inventário da ficha.
     *
     * @param fichaId         ID da ficha
     * @param itemId          ID do FichaItem
     * @param usuarioAtualId  ID do usuário solicitante
     * @return FichaItem atualizado
     */
    @Transactional
    public FichaItem equiparItem(Long fichaId, Long itemId, Long usuarioAtualId) {
        FichaItem fichaItem = buscarItemComFichaTravada(fichaId, itemId);
        verificarAcessoEscritaItem(fichaItem, usuarioAtualId);

        // Já equipado não é avaliado de novo: deixar de atender não tira o item
        if (fichaItem.isEquipado()) {
            return fichaItem;
        }

        // Com o desgaste desligado, item não quebra: o gravado como quebrado pode ser equipado
        if (fichaItem.getDuracaoAtual() != null && fichaItem.getDuracaoAtual() == 0
                && partesDoJogoService.ligada(fichaItem.getFicha().getJogo().getId(), ParteDoJogo.DURABILIDADE)) {
            throw new BusinessException("Item quebrado não pode ser equipado.");
        }

        // Antes de marcar: o item não se habilita com o próprio bônus
        if (fichaItem.getItemConfig() != null) {
            List<String> motivos = avaliadorRequisitosItem.motivos(fichaItem.getItemConfig(), fichaItem.getFicha());
            if (!motivos.isEmpty()) {
                throw new BusinessException("Não dá para equipar " + fichaItem.getNome() + ": "
                        + motivos.stream().map(m -> m.endsWith(".") ? m : m + ".")
                                .collect(java.util.stream.Collectors.joining(" ")));
            }
        }

        fichaItem.setEquipado(true);
        fichaItem = fichaItemRepository.save(fichaItem);

        fichaService.recalcularFicha(fichaId);

        log.info("Item '{}' equipado na ficha {}", fichaItem.getNome(), fichaId);
        eventos.ficha(fichaItem.getFicha(), Parte.ITENS, "equipou " + fichaItem.getNome());
        return fichaItem;
    }

    /**
     * Desequipa um item do inventário da ficha.
     *
     * @param fichaId         ID da ficha
     * @param itemId          ID do FichaItem
     * @param usuarioAtualId  ID do usuário solicitante
     * @return FichaItem atualizado
     */
    @Transactional
    public FichaItem desequiparItem(Long fichaId, Long itemId, Long usuarioAtualId) {
        FichaItem fichaItem = buscarItemComFichaTravada(fichaId, itemId);
        verificarAcessoEscritaItem(fichaItem, usuarioAtualId);

        fichaItem.setEquipado(false);
        fichaItem = fichaItemRepository.save(fichaItem);

        fichaService.recalcularFicha(fichaId);

        log.info("Item '{}' desequipado da ficha {}", fichaItem.getNome(), fichaId);
        eventos.ficha(fichaItem.getFicha(), Parte.ITENS, "desequipou " + fichaItem.getNome());
        return fichaItem;
    }

    /**
     * Decrementa ou restaura a durabilidade de um item. Exclusivo do Mestre.
     *
     * @param fichaId         ID da ficha
     * @param itemId          ID do FichaItem
     * @param request         dados de durabilidade
     * @param usuarioAtualId  ID do Mestre solicitante
     * @return FichaItem atualizado
     */
    @Transactional
    public FichaItem decrementarDurabilidade(Long fichaId, Long itemId,
                                              FichaItemDuracaoRequest request,
                                              Long usuarioAtualId) {
        FichaItem fichaItem = buscarItemComFichaTravada(fichaId, itemId);
        verificarAcessoMestre(fichaItem.getFicha(), usuarioAtualId);
        partesDoJogoService.exigir(fichaItem.getFicha().getJogo().getId(), ParteDoJogo.DURABILIDADE);

        boolean estaEquipadoAntes = fichaItem.isEquipado();
        boolean estavaQuebrado = fichaItem.getDuracaoAtual() != null && fichaItem.getDuracaoAtual() == 0;

        if (request.restaurar()) {
            Integer duracaoPadrao = fichaItem.getItemConfig() != null
                    ? fichaItem.getItemConfig().getDuracaoPadrao()
                    : null;
            fichaItem.setDuracaoAtual(duracaoPadrao);
            log.info("Durabilidade do item '{}' restaurada na ficha {}", fichaItem.getNome(), fichaId);
        } else {
            if (fichaItem.getDuracaoAtual() == null) {
                throw new BusinessException("O item '" + fichaItem.getNome() + "' não tem durabilidade.");
            }
            int duracaoAtual = fichaItem.getDuracaoAtual();
            int novaDuracao = Math.max(0, duracaoAtual - request.decremento());
            fichaItem.setDuracaoAtual(novaDuracao);

            if (novaDuracao == 0 && fichaItem.isEquipado()) {
                fichaItem.setEquipado(false);
                log.info("Item '{}' da ficha {} chegou a durabilidade 0 e foi desequipado automaticamente.",
                        fichaItem.getNome(), fichaId);
            }
        }

        fichaItem = fichaItemRepository.save(fichaItem);

        // Recalcula se saiu do corpo (quebrou) ou se, equipado, deixou de estar quebrado
        boolean consertado = estavaQuebrado && fichaItem.isEquipado()
                && (fichaItem.getDuracaoAtual() == null || fichaItem.getDuracaoAtual() > 0);
        if (estaEquipadoAntes && !fichaItem.isEquipado() || consertado) {
            fichaService.recalcularFicha(fichaId);
        }

        eventos.ficha(fichaItem.getFicha(), Parte.ITENS, "mudou a durabilidade de " + fichaItem.getNome());
        return fichaItem;
    }

    /**
     * Remove (soft delete) um item do inventário da ficha.
     *
     * @param fichaId         ID da ficha
     * @param itemId          ID do FichaItem
     * @param usuarioAtualId  ID do usuário solicitante
     */
    @Transactional
    public void removerItem(Long fichaId, Long itemId, Long usuarioAtualId) {
        FichaItem fichaItem = buscarItemComFichaTravada(fichaId, itemId);
        verificarAcessoEscritaItem(fichaItem, usuarioAtualId);

        boolean isMestre = isMestreDoJogo(fichaItem.getFicha().getJogo().getId(), usuarioAtualId);

        if (!isMestre) {
            // TODO [Spec 016 T5 / ClasseEquipamentoInicial]: verificar se item é obrigatório de classe inicial
            // Se ClasseEquipamentoInicial.obrigatorio == true, jogador não pode remover
        }

        boolean estaEquipado = fichaItem.isEquipado();
        fichaItem.delete();
        fichaItemRepository.save(fichaItem);

        if (estaEquipado) {
            fichaService.recalcularFicha(fichaId);
        } else {
            recalcularPeloPeso(fichaItem.getFicha());
        }

        log.info("Item '{}' removido do inventário da ficha {} por {}", fichaItem.getNome(), fichaId, usuarioAtualId);
        eventos.ficha(fichaItem.getFicha(), Parte.ITENS, "removeu " + fichaItem.getNome());
    }

    // ==================== PRIVADOS ====================

    /**
     * Trava a ficha antes de ler o item: quem mexe no item espera o kit terminar de trocar, e não
     * grava por cima de um que acabou de sair.
     */
    private FichaItem buscarItemComFichaTravada(Long fichaId, Long itemId) {
        fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        return buscarFichaItem(fichaId, itemId);
    }

    private Ficha buscarFicha(Long fichaId) {
        return fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado: " + usuarioId));
    }

    private FichaItem buscarFichaItem(Long fichaId, Long itemId) {
        FichaItem fichaItem = fichaItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado: " + itemId));
        if (!fichaItem.getFicha().getId().equals(fichaId)) {
            throw new ForbiddenException("Este item não pertence à ficha informada.");
        }
        return fichaItem;
    }

    private boolean isMestreDoJogo(Long jogoId, Long usuarioId) {
        return jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    void verificarAcessoLeitura(Ficha ficha, Long usuarioAtualId) {
        Long jogoId = ficha.getJogo().getId();
        boolean isMestre = isMestreDoJogo(jogoId, usuarioAtualId);
        if (isMestre) return;

        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só são acessíveis pelo Mestre.");
        }
        if (!usuarioAtualId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtualId);
    }

    private void verificarAcessoMestre(Ficha ficha, Long usuarioAtualId) {
        Long jogoId = ficha.getJogo().getId();
        if (!isMestreDoJogo(jogoId, usuarioAtualId)) {
            throw new ForbiddenException("Apenas o Mestre pode realizar esta operação.");
        }
    }

    void verificarAcessoEscrita(Ficha ficha, Long usuarioAtualId, boolean isMestre) {
        if (isMestre) return;
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só podem ser modificados pelo Mestre.");
        }
        if (!usuarioAtualId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você só pode modificar suas próprias fichas.");
        }
        authorizationService.exigirParticipacao(ficha.getJogo().getId(), usuarioAtualId);
    }

    private record Peca(ItemConfig item, int quantidade) {}

    /** A regra do jogo para o jogador pegar item do catálogo; o Mestre não passa por aqui. */
    private void exigirModo(Ficha ficha, FormaDePegar forma) {
        ModoPegarItem modo = partesDoJogoService.doJogo(ficha.getJogo().getId()).modoPegarItem();
        if (modo == ModoPegarItem.SO_O_MESTRE) {
            throw new BusinessException("Neste jogo, só o Mestre entrega itens.");
        }
        if (modo == ModoPegarItem.PAGANDO && forma != FormaDePegar.COMPREI) {
            throw new BusinessException("Neste jogo, o jogador compra o item.");
        }
    }

    /** Tira da moeda dos preços, sem trocar moedas. Vem antes de criar a linha, na mesma transação. */
    private void cobrar(Ficha ficha, String compraId, List<Peca> pecas, String motivo) {
        if (compraId == null || compraId.isBlank()) {
            throw new BusinessException("Falta o número da compra.");
        }
        // A trava vem antes de ler: dois pedidos juntos não gastam o mesmo saldo nem valem duas vezes
        fichaRepository.findByIdParaAlterar(ficha.getId());
        if (!movimentoRepository.findByMovimentoId(compraId).isEmpty()) {
            throw new ConflictException("Esta compra já foi registrada.");
        }
        MoedaConfig moeda = moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(ficha.getJogo().getId())
                .stream().filter(MoedaConfig::isPrecoCatalogo).findFirst()
                .orElseThrow(() -> new BusinessException("Este jogo não tem moeda para os preços."));
        long total = 0;
        for (Peca peca : pecas) {
            Integer valor = peca.item().getValor();
            if (valor == null) {
                throw new BusinessException(peca.item().getNome() + " não tem preço. Peça ao Mestre.");
            }
            total += (long) valor * peca.quantidade();
        }
        if (total == 0) {
            return;
        }
        lancamentos.travar(List.of(moeda.getId()));
        long saldo = lancamentos.saldos(ficha.getId()).getOrDefault(moeda.getId(), 0L);
        if (saldo < total) {
            throw new BusinessException("Faltam " + (total - saldo) + " de " + moeda.getNome()
                    + ": custa " + total + " e você tem " + saldo + ".");
        }
        lancamentos.lancar(ficha.getId(), moeda.getId(), -total, TipoMovimentoMoeda.GASTO, compraId,
                motivo.substring(0, Math.min(motivo.length(), 200)), lancamentos.autor());
    }

    private void verificarAcessoEscritaItem(FichaItem fichaItem, Long usuarioAtualId) {
        Ficha ficha = fichaItem.getFicha();
        Long jogoId = ficha.getJogo().getId();
        boolean isMestre = isMestreDoJogo(jogoId, usuarioAtualId);
        if (isMestre) return;
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só podem ser modificados pelo Mestre.");
        }
        if (!usuarioAtualId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você só pode modificar suas próprias fichas.");
        }
        authorizationService.exigirParticipacao(ficha.getJogo().getId(), usuarioAtualId);
        FichaVidaService.exigirAbertaParaJogador(ficha, false);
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
