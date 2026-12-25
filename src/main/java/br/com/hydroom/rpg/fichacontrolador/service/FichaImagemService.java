package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.DadosInvalidosException;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaImagemMapper;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaImagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarImagemRequest;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaImagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivoDeImagem;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagemAberta;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Service para gerenciamento da galeria de imagens de fichas.
 *
 * <p>Regras de acesso:</p>
 * <ul>
 *   <li>MESTRE acessa e opera em qualquer ficha do jogo</li>
 *   <li>JOGADOR acessa apenas a própria ficha (não-NPC)</li>
 * </ul>
 *
 * <p>Regras de negócio:</p>
 * <ul>
 *   <li>Máximo 20 imagens ativas por ficha</li>
 *   <li>Somente um AVATAR por ficha — ao adicionar novo, o anterior vira GALERIA</li>
 *   <li>Arquivo e tipoImagem são imutáveis após upload</li>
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
    private final ArmazenamentoImagens armazenamento;
    private final FichaImagemMapper fichaImagemMapper;
    private final Eventos eventos;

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
        verificarAcesso(ficha, usuarioAtualId);
        return fichaImagemRepository.findByFichaIdOrderByTipoImagemAscOrdemExibicaoAsc(fichaId);
    }

    /** Avatar de cada ficha, por id de ficha, numa consulta só para a lista inteira. */
    public Map<Long, Long> avatares(Collection<Long> fichaIds) {
        if (fichaIds.isEmpty()) {
            return Map.of();
        }
        return fichaImagemRepository.findAvatares(fichaIds).stream()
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
     * @return entidade FichaImagem persistida
     * @throws BusinessException        se o limite de 20 imagens for atingido
     * @throws DadosInvalidosException se o arquivo for inválido (tipo ou tamanho)
     * @throws RuntimeException         se o arquivo não puder ser guardado (502; 503 sem configuração)
     */
    @Transactional
    public FichaImagem adicionar(Long fichaId, MultipartFile arquivo, MultipartFile miniatura,
                                  TipoImagem tipoImagem, String titulo, Long usuarioAtualId) {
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
        guardarAteConfirmar(chave, original);
        if (pequena != null) {
            guardarAteConfirmar(chaveMiniatura, pequena);
        }

        if (TipoImagem.AVATAR.equals(tipoImagem)) {
            fichaImagemRepository.findByFichaIdAndTipoImagem(fichaId, TipoImagem.AVATAR)
                    .ifPresent(avatarAnterior -> {
                        avatarAnterior.setTipoImagem(TipoImagem.GALERIA);
                        fichaImagemRepository.save(avatarAnterior);
                        log.info("Avatar anterior (id={}) convertido para GALERIA na ficha {}", avatarAnterior.getId(), fichaId);
                    });
        }

        FichaImagem imagem = FichaImagem.builder()
                .ficha(ficha)
                .chave(chave)
                .chaveMiniatura(chaveMiniatura)
                .titulo(titulo)
                .tipoImagem(tipoImagem)
                .ordemExibicao(0)
                .build();

        imagem = fichaImagemRepository.save(imagem);
        log.info("Imagem {} adicionada à ficha {} pelo usuário {} (tipo={})",
                imagem.getId(), fichaId, usuarioAtualId, tipoImagem);
        avisarImagens(ficha, tipoImagem);
        return imagem;
    }

    /**
     * Atualiza metadados da imagem (título e ordemExibicao). Campos nulos são ignorados.
     * O arquivo e o tipoImagem são imutáveis.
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
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        verificarAcesso(imagem.getFicha(), usuarioAtualId);

        fichaImagemMapper.atualizarEntidade(request, imagem);

        imagem = fichaImagemRepository.save(imagem);
        log.info("Imagem {} atualizada na ficha {} pelo usuário {}", imagemId, fichaId, usuarioAtualId);
        eventos.ficha(imagem.getFicha(), Parte.IMAGENS, "mudou as imagens");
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
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        verificarAcesso(imagem.getFicha(), usuarioAtualId);

        // Só depois do commit: se a transação voltar atrás, o registro continua e o arquivo também
        String chave = imagem.getChave();
        String chaveMiniatura = imagem.getChaveMiniatura();
        aoEncerrarATransacao(confirmada -> {
            if (confirmada) {
                apagarArquivo(chave);
                apagarArquivo(chaveMiniatura);
            }
        });

        imagem.delete();
        fichaImagemRepository.save(imagem);
        log.info("Imagem {} deletada da ficha {} pelo usuário {}", imagemId, fichaId, usuarioAtualId);
        avisarImagens(imagem.getFicha(), imagem.getTipoImagem());
    }

    /**
     * Confere o acesso e devolve a chave do arquivo (ou da miniatura). Transação curta.
     */
    public String localizarArquivo(Long fichaId, Long imagemId, boolean miniatura, Long usuarioAtualId) {
        buscarFichaOuLancar(fichaId);
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        if (!avatarDeNpcVisivel(imagem, usuarioAtualId)) {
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
        var aberto = armazenamento.abrir(chave)
                .orElseThrow(() -> new ResourceNotFoundException("Imagem não encontrada: " + imagemId));

        // Espia o começo para saber o tipo e volta, sem carregar a imagem inteira
        var fluxo = new BufferedInputStream(aberto.fluxo());
        try {
            fluxo.mark(16);
            String tipo = ArquivoDeImagem.tipoDe(fluxo.readNBytes(16));
            fluxo.reset();
            return new ImagemAberta(fluxo, aberto.tamanho(),
                    tipo != null ? tipo : "application/octet-stream");
        } catch (IOException | RuntimeException e) {
            try {
                fluxo.close();
            } catch (IOException aoFechar) {
                e.addSuppressed(aoFechar);
            }
            log.error("Falha ao ler o arquivo {}", chave, e);
            throw new ExternalServiceException(ArmazenamentoImagens.FALHA_AO_ABRIR);
        }
    }

    // ==================== PRIVADOS ====================

    /** Guarda o arquivo e o apaga se o registro não chegar a ser gravado. */
    private void guardarAteConfirmar(String chave, ArquivoDeImagem arquivo) {
        // Antes de guardar: se a resposta se perder, o R2 pode ter gravado. Apagar o que não existe não faz mal
        aoEncerrarATransacao(confirmada -> {
            if (!confirmada) {
                apagarArquivo(chave);
            }
        });
        armazenamento.guardar(chave, arquivo.conteudo());
    }

    private void aoEncerrarATransacao(Consumer<Boolean> acao) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int situacao) {
                // Resultado desconhecido não apaga: um arquivo a mais custa menos que um a menos
                if (situacao != STATUS_UNKNOWN) {
                    acao.accept(situacao == STATUS_COMMITTED);
                }
            }
        });
    }

    private void apagarArquivo(String chave) {
        if (chave == null) {
            return;
        }
        try {
            armazenamento.apagar(chave);
        } catch (Exception e) {
            log.error("Falha ao apagar o arquivo {}: {}. Soft delete local prossegue.", chave, e.getMessage());
        }
    }

    /** Só o avatar avisa quem vê o NPC: a galeria é do Mestre, e o Jogador não deve saber que mudou. */
    private void avisarImagens(Ficha ficha, TipoImagem tipo) {
        if (tipo == TipoImagem.AVATAR) {
            eventos.avatar(ficha, "mudou as imagens");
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

    /** O rosto do NPC que o Jogador enxerga na lista; o resto das imagens segue só do Mestre. */
    private boolean avatarDeNpcVisivel(FichaImagem imagem, Long usuarioId) {
        Ficha ficha = imagem.getFicha();
        return imagem.getTipoImagem() == TipoImagem.AVATAR && ficha.isNpc()
                && (ficha.isVisivelGlobalmente()
                        || fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(ficha.getId(), usuarioId))
                && authorizationService.participaDoJogo(ficha.getJogo().getId(), usuarioId);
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
