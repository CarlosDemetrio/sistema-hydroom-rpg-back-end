package br.com.hydroom.rpg.fichacontrolador.service;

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
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoImagem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarImagemRequest;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaImagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivoDeImagem;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagemAberta;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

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

    private final FichaImagemRepository fichaImagemRepository;
    private final FichaRepository fichaRepository;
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
     * @throws IllegalArgumentException se o arquivo for inválido (tipo ou tamanho)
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

        ArquivoDeImagem original = ArquivoDeImagem.de(arquivo);
        ArquivoDeImagem pequena = miniatura == null ? null : ArquivoDeImagem.de(miniatura);

        String chave = "rpg-fichas/" + ficha.getJogo().getId() + "/fichas/" + fichaId + "/" + UUID.randomUUID();
        String chaveMiniatura = pequena == null ? null : chave + "-mini";
        armazenamento.guardar(chave, original.conteudo());
        if (pequena != null) {
            armazenamento.guardar(chaveMiniatura, pequena.conteudo());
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
        eventos.ficha(ficha, Parte.IMAGENS, "mudou as imagens");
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
     * Deleta imagem: apaga os arquivos (falha é logada, não propagada) e realiza soft delete local.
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

        apagarArquivo(imagem.getChave());
        apagarArquivo(imagem.getChaveMiniatura());

        imagem.delete();
        fichaImagemRepository.save(imagem);
        log.info("Imagem {} deletada da ficha {} pelo usuário {}", imagemId, fichaId, usuarioAtualId);
        eventos.ficha(imagem.getFicha(), Parte.IMAGENS, "mudou as imagens");
    }

    /**
     * Arquivo da imagem (ou a miniatura) em fluxo, só para quem pode ver a ficha.
     */
    public ImagemAberta abrirArquivo(Long fichaId, Long imagemId, boolean miniatura, Long usuarioAtualId) {
        FichaImagem imagem = buscarImagemOuLancar(imagemId);
        verificarPertencimento(imagem, fichaId);
        verificarAcesso(imagem.getFicha(), usuarioAtualId);

        String chave = miniatura && imagem.getChaveMiniatura() != null
                ? imagem.getChaveMiniatura() : imagem.getChave();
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
        } catch (IOException e) {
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

    private void verificarAcesso(Ficha ficha, Long usuarioAtualId) {
        Long jogoId = ficha.getJogo().getId();
        boolean isMestre = jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRole(
                jogoId, usuarioAtualId, RoleJogo.MESTRE);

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
