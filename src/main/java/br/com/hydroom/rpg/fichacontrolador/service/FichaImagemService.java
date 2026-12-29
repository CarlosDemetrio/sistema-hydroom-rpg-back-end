package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.DadosInvalidosException;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaImagemMapper;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaImagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarImagemRequest;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaImagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPresencaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivoDeImagem;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivosNaTransacao;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagemAberta;
import br.com.hydroom.rpg.fichacontrolador.service.mesa.MesaOnlineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Service para gerenciamento da galeria de imagens de fichas.
 *
 * <p>Regras de acesso:</p>
 * <ul>
 *   <li>MESTRE acessa e opera em qualquer ficha do jogo</li>
 *   <li>JOGADOR opera apenas na própria ficha (não-NPC)</li>
 *   <li>De um NPC que enxerga, o JOGADOR lê as imagens que não são só do Mestre</li>
 *   <li>Com a mesa online aberta, o arquivo do avatar de quem está nela abre para quem participa do jogo</li>
 * </ul>
 *
 * <p>Regras de negócio:</p>
 * <ul>
 *   <li>Máximo 20 imagens ativas por ficha</li>
 *   <li>Somente um AVATAR por ficha — ao adicionar novo, o anterior vira GALERIA</li>
 *   <li>O arquivo é imutável após o upload; o tipo só muda para promover uma imagem a retrato</li>
 *   <li>O arquivo só é entregue a quem vê a ficha</li>
 * </ul>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaImagemService {

    private static final int LIMITE_IMAGENS_POR_FICHA = 20;
    private static final int TAMANHO_DO_TITULO = 200;

    private final FichaImagemRepository fichaImagemRepository;
    private final FichaRepository fichaRepository;
    private final FichaVisibilidadeRepository fichaVisibilidadeRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final AuthorizationService authorizationService;
    private final ArquivosNaTransacao arquivos;
    private final FichaImagemMapper fichaImagemMapper;
    private final Eventos eventos;
    private final PartesDoJogoService partes;
    private final MesaPresencaRepository mesaPresencaRepository;

    /**
     * Lista todas as imagens de uma ficha, respeitando controle de acesso.
     * Ordena por tipo (AVATAR primeiro) e depois por ordemExibicao.
     *
     * @param fichaId       ID da ficha
     * @param usuarioAtualId ID do usuário solicitante
     * @return lista de imagens ordenada
     */
    public List<FichaImagem> listar(Long fichaId, Long usuarioAtualId) {
        Ficha ficha = buscarFichaOuLancar(fichaId);
        boolean comoJogador = jogadorVeNpc(ficha, usuarioAtualId);
        if (!comoJogador) {
            verificarAcesso(ficha, usuarioAtualId);
        }
        var imagens = fichaImagemRepository.findByFichaIdOrderByTipoImagemAscOrdemExibicaoAsc(fichaId);
        return comoJogador
                ? imagens.stream().filter(i -> !Boolean.TRUE.equals(i.getSoDoMestre())).toList()
                : imagens;
    }

    /** Quem pede é um jogador olhando um NPC que enxerga: recebe as imagens, sem texto nenhum. */
    public boolean jogadorVeNpc(Long fichaId, Long usuarioAtualId) {
        return jogadorVeNpc(buscarFichaOuLancar(fichaId), usuarioAtualId);
    }

    /**
     * Avatar de cada ficha, por id de ficha, numa consulta só para a lista inteira. O avatar só do
     * Mestre fica de fora das fichas em que {@code veOsDoMestre} é falso.
     */
    public Map<Long, Long> avatares(Collection<Long> fichaIds, Predicate<Long> veOsDoMestre) {
        if (fichaIds.isEmpty()) {
            return Map.of();
        }
        return fichaImagemRepository.findAvatares(fichaIds).stream()
                .filter(par -> !Boolean.TRUE.equals(par[2]) || veOsDoMestre.test((Long) par[0]))
                .collect(Collectors.toMap(par -> (Long) par[0], par -> (Long) par[1], (a, b) -> a));
    }

    /**
     * Faz upload de nova imagem e vincula à ficha.
     *
     * <p>Se tipoImagem for AVATAR e já existir um, o anterior é convertido para GALERIA.</p>
     *
     * @param fichaId        ID da ficha
     * @param arquivo        arquivo de imagem recebido via multipart
     * @param miniatura      versão pequena feita no aparelho (opcional)
     * @param tipoImagem     tipo da imagem (AVATAR ou GALERIA)
     * @param titulo         título opcional
     * @param usuarioAtualId ID do usuário solicitante
     * @param soDoMestre     esconde do jogador desde o envio; só vale em NPC
     * @return entidade FichaImagem persistida
     * @throws BusinessException        se o limite de 20 imagens for atingido
     * @throws DadosInvalidosException se o arquivo for inválido (tipo ou tamanho)
     * @throws RuntimeException         se o arquivo não puder ser guardado (502; 503 sem configuração)
     */
    @Transactional
    public FichaImagem adicionar(Long fichaId, MultipartFile arquivo, MultipartFile miniatura,
                                  TipoImagem tipoImagem, String titulo, Long usuarioAtualId) {
        return adicionar(fichaId, arquivo, miniatura, tipoImagem, titulo, null, usuarioAtualId);
    }

    @Transactional
    public FichaImagem adicionar(Long fichaId, MultipartFile arquivo, MultipartFile miniatura,
                                  TipoImagem tipoImagem, String titulo, Boolean soDoMestre,
                                  Long usuarioAtualId) {
        Ficha ficha = buscarFichaOuLancar(fichaId);
        verificarAcesso(ficha, usuarioAtualId);

        long totalAtual = fichaImagemRepository.countByFichaId(fichaId);
        if (totalAtual >= LIMITE_IMAGENS_POR_FICHA) {
            throw new BusinessException(
                    "Limite de " + LIMITE_IMAGENS_POR_FICHA + " imagens por ficha atingido");
        }

        if (titulo != null && titulo.length() > TAMANHO_DO_TITULO) {
            throw new DadosInvalidosException(
                    "Título deve ter no máximo " + TAMANHO_DO_TITULO + " caracteres");
        }
        ArquivoDeImagem original = ArquivoDeImagem.de(arquivo);
        ArquivoDeImagem pequena = miniatura == null ? null : ArquivoDeImagem.de(miniatura);

        String chave = "rpg-fichas/" + ficha.getJogo().getId() + "/fichas/" + fichaId + "/" + UUID.randomUUID();
        String chaveMiniatura = pequena == null ? null : chave + "-mini";
        arquivos.guardarAteConfirmar(chave, original);
        if (pequena != null) {
            arquivos.guardarAteConfirmar(chaveMiniatura, pequena);
        }

        if (TipoImagem.AVATAR.equals(tipoImagem)) {
            rebaixarRetrato(fichaId);
        }

        FichaImagem imagem = FichaImagem.builder()
                .ficha(ficha)
                .chave(chave)
                .chaveMiniatura(chaveMiniatura)
                .titulo(titulo)
                .tipoImagem(tipoImagem)
                .ordemExibicao(0)
                // Fora de NPC não há de quem esconder
                .soDoMestre(ficha.isNpc() ? soDoMestre : null)
                .build();

        imagem = fichaImagemRepository.save(imagem);
        log.info("Imagem {} adicionada à ficha {} pelo usuário {} (tipo={})",
                imagem.getId(), fichaId, usuarioAtualId, tipoImagem);
        avisarImagens(ficha, !Boolean.TRUE.equals(imagem.getSoDoMestre()));
        return imagem;
    }

    /**
     * Atualiza metadados da imagem (título, ordem e só do Mestre) e, se pedido, a promove a retrato.
     * Campos nulos são ignorados. O arquivo é imutável.
     *
     * @param fichaId        ID da ficha (validação de pertencimento)
     * @param imagemId       ID da imagem
     * @param request        campos a atualizar
     * @param usuarioAtualId ID do usuário solicitante
     * @return entidade atualizada
     */
    @Transactional
    public FichaImagem atualizar(Long fichaId, Long imagemId, AtualizarImagemRequest request,
                                  Long usuarioAtualId) {
        buscarFichaOuLancar(fichaId);
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        verificarAcesso(imagem.getFicha(), usuarioAtualId);

        boolean eraVisivel = !Boolean.TRUE.equals(imagem.getSoDoMestre());
        fichaImagemMapper.atualizarEntidade(request, imagem);
        // Fora de NPC não há de quem esconder
        if (!imagem.getFicha().isNpc()) {
            imagem.setSoDoMestre(null);
        }
        boolean promovida = promoverARetrato(imagem, request.tipoImagem());

        imagem = fichaImagemRepository.save(imagem);
        log.info("Imagem {} atualizada na ficha {} pelo usuário {}", imagemId, fichaId, usuarioAtualId);
        // Quem vê o NPC só é avisado do que muda para ele: a ordem, esconder ou mostrar (o título ele não vê)
        boolean visivel = !Boolean.TRUE.equals(imagem.getSoDoMestre());
        avisarImagens(imagem.getFicha(),
                eraVisivel != visivel || visivel && (request.ordemExibicao() != null || promovida));
        return imagem;
    }

    /**
     * Deleta imagem: soft delete local e, confirmado o commit, apaga os arquivos (falha é logada).
     *
     * @param fichaId        ID da ficha (validação de pertencimento)
     * @param imagemId       ID da imagem
     * @param usuarioAtualId ID do usuário solicitante
     */
    @Transactional
    public void deletar(Long fichaId, Long imagemId, Long usuarioAtualId) {
        buscarFichaOuLancar(fichaId);
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        verificarAcesso(imagem.getFicha(), usuarioAtualId);

        arquivos.apagarAoConfirmar(imagem.getChave(), imagem.getChaveMiniatura());

        imagem.delete();
        fichaImagemRepository.save(imagem);
        log.info("Imagem {} deletada da ficha {} pelo usuário {}", imagemId, fichaId, usuarioAtualId);
        avisarImagens(imagem.getFicha(), !Boolean.TRUE.equals(imagem.getSoDoMestre()));
    }

    /**
     * Confere o acesso e devolve a chave do arquivo (ou da miniatura). Transação curta.
     */
    public String localizarArquivo(Long fichaId, Long imagemId, boolean miniatura, Long usuarioAtualId) {
        buscarFichaOuLancar(fichaId);
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        if (jogadorVeNpc(imagem.getFicha(), usuarioAtualId)) {
            // Para o jogador, a imagem só do Mestre não existe
            if (Boolean.TRUE.equals(imagem.getSoDoMestre())) {
                throw new ResourceNotFoundException("Imagem não encontrada: " + imagemId);
            }
        } else if (!avatarNaMesa(imagem, usuarioAtualId)) {
            verificarAcesso(imagem.getFicha(), usuarioAtualId);
        }

        return miniatura && imagem.getChaveMiniatura() != null
                ? imagem.getChaveMiniatura() : imagem.getChave();
    }

    /**
     * Abre em fluxo a chave devolvida por {@link #localizarArquivo}. Fora de transação, para não
     * segurar conexão do banco durante a rede.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ImagemAberta abrirArquivo(String chave, Long imagemId) {
        return arquivos.abrir(chave, imagemId);
    }

    // ==================== PRIVADOS ====================

    /** Só promove: o retrato deixa de ser retrato quando outro toma o lugar. */
    private boolean promoverARetrato(FichaImagem imagem, TipoImagem pedido) {
        if (pedido == null) {
            return false;
        }
        if (pedido != TipoImagem.AVATAR) {
            throw new BusinessException("Escolha outra imagem como retrato.");
        }
        if (imagem.getTipoImagem() == TipoImagem.AVATAR) {
            return false;
        }
        if (Boolean.TRUE.equals(imagem.getSoDoMestre())) {
            throw new BusinessException("Mostre a imagem aos jogadores antes de usar como retrato.");
        }
        Long fichaId = imagem.getFicha().getId();
        fichaRepository.findByIdParaAlterar(fichaId);
        rebaixarRetrato(fichaId);
        imagem.setTipoImagem(TipoImagem.AVATAR);
        return true;
    }

    private void rebaixarRetrato(Long fichaId) {
        fichaImagemRepository.findByFichaIdAndTipoImagem(fichaId, TipoImagem.AVATAR)
                .ifPresent(anterior -> {
                    anterior.setTipoImagem(TipoImagem.GALERIA);
                    fichaImagemRepository.save(anterior);
                    log.info("Avatar anterior (id={}) convertido para GALERIA na ficha {}", anterior.getId(), fichaId);
                });
    }

    /** Imagem só do Mestre não avisa quem vê o NPC: o Jogador não deve saber que mudou. */
    private void avisarImagens(Ficha ficha, boolean jogadorVe) {
        if (jogadorVe) {
            eventos.imagens(ficha, "mudou as imagens");
        } else {
            eventos.ficha(ficha, Parte.IMAGENS, "mudou as imagens");
        }
    }

    private Ficha buscarFichaOuLancar(Long fichaId) {
        return fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    private FichaImagem buscarImagemOuLancar(Long imagemId) {
        return fichaImagemRepository.findById(imagemId)
                .orElseThrow(() -> new ResourceNotFoundException("Imagem não encontrada: " + imagemId));
    }

    private void verificarPertencimento(FichaImagem imagem, Long fichaId) {
        if (!imagem.getFicha().getId().equals(fichaId)) {
            throw new ForbiddenException("Imagem não pertence à ficha informada.");
        }
    }

    /** NPC visível a todos ou liberado a quem pede, que participa do jogo e não é o Mestre dele. */
    private boolean jogadorVeNpc(Ficha ficha, Long usuarioId) {
        Long jogoId = ficha.getJogo().getId();
        return ficha.isNpc()
                && !jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                        jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO)
                && (ficha.isVisivelGlobalmente()
                        || fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(ficha.getId(), usuarioId))
                && authorizationService.participaDoJogo(jogoId, usuarioId);
    }

    /** O avatar do personagem de um jogador que está na mesa aberta: quem participa do jogo vê. */
    private boolean avatarNaMesa(FichaImagem imagem, Long usuarioId) {
        Ficha ficha = imagem.getFicha();
        Long jogoId = ficha.getJogo().getId();
        return imagem.getTipoImagem() == TipoImagem.AVATAR
                && !ficha.isNpc()
                && !jogoParticipanteRepository.idsBanidos(jogoId).contains(ficha.getJogadorId())
                && authorizationService.participaDoJogo(jogoId, usuarioId)
                && partes.ligada(jogoId, ParteDoJogo.MESA_ONLINE)
                && mesaPresencaRepository.fichaNaMesaAberta(jogoId, ficha.getId(), MesaOnlineService.limiteDeValidade());
    }

    private void verificarAcesso(Ficha ficha, Long usuarioAtualId) {
        Long jogoId = ficha.getJogo().getId();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioAtualId, RoleJogo.MESTRE, StatusParticipante.APROVADO);

        if (isMestre) {
            return;
        }

        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: fichas de NPC só são acessíveis pelo Mestre.");
        }

        if (!usuarioAtualId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuarioAtualId);
    }
}
