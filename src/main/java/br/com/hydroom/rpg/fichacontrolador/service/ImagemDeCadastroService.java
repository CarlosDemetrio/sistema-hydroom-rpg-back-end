package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ComImagem;
import br.com.hydroom.rpg.fichacontrolador.model.ImagemDoCadastro;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivoDeImagem;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivosNaTransacao;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagemAberta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * Imagem opcional dos cadastros do jogo. Cópias do jogo apontam para o mesmo arquivo, então ele só
 * é apagado quando nenhum registro da tabela o usa. A permissão é conferida no controller.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ImagemDeCadastroService {

    private final EntityManager entityManager;
    private final ArquivosNaTransacao arquivos;
    private final Eventos eventos;

    /** Põe ou troca a imagem. */
    @Transactional
    public <T extends BaseEntity & ComImagem> ImagemDoCadastro por(Class<T> tipo, Long id, MultipartFile arquivo,
                                                                   MultipartFile miniatura) {
        ArquivoDeImagem original = ArquivoDeImagem.de(arquivo);
        ArquivoDeImagem pequena = miniatura == null ? null : ArquivoDeImagem.de(miniatura);
        // Só o id do jogo: carregar o registro agora faria a trava devolver o estado velho
        Long jogoId = entityManager.createQuery("select c.jogo.id from " + tipo.getSimpleName()
                        + " c where c.id = :id and c.deletedAt is null", Long.class)
                .setParameter("id", id)
                .getResultStream().findFirst()
                .orElseThrow(() -> naoEncontrado(tipo, id));

        String chave = "rpg-fichas/" + jogoId + "/cadastros/" + UUID.randomUUID();
        String chaveMiniatura = pequena == null ? null : chave + "-mini";
        arquivos.guardarAteConfirmar(chave, original);
        if (pequena != null) {
            arquivos.guardarAteConfirmar(chaveMiniatura, pequena);
        }

        T registro = travar(tipo, id);
        ImagemDoCadastro anterior = registro.getImagem();
        ImagemDoCadastro nova = new ImagemDoCadastro(chave, chaveMiniatura);
        registro.setImagem(nova);
        apagarSeSemOutroUso(tipo, id, anterior);
        eventos.regras(jogoId);
        return nova;
    }

    @Transactional
    public <T extends BaseEntity & ComImagem> void tirar(Class<T> tipo, Long id) {
        T registro = travar(tipo, id);
        if (registro.getImagem() == null) {
            return;
        }
        soltar(tipo, registro);
        eventos.regras(registro.getJogo().getId());
    }

    /** Trava a linha até o fim da transação. Tem de ser a primeira carga do registro. */
    @Transactional
    public <T extends BaseEntity & ComImagem> T travar(Class<T> tipo, Long id) {
        return entityManager.createQuery("select c from " + tipo.getSimpleName()
                        + " c where c.id = :id and c.deletedAt is null", tipo)
                .setParameter("id", id)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst()
                .orElseThrow(() -> naoEncontrado(tipo, id));
    }

    /** Trava os registros do jogo, em ordem de id, para ninguém trocar imagem durante a cópia. */
    @Transactional
    public <T extends BaseEntity & ComImagem> List<T> travarDoJogo(Class<T> tipo, Long jogoId) {
        return entityManager.createQuery("select c from " + tipo.getSimpleName()
                        + " c where c.jogo.id = :jogo and c.deletedAt is null order by c.id", tipo)
                .setParameter("jogo", jogoId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
    }

    /** Deixa o registro sem imagem; o arquivo sai se ninguém mais o usa. */
    @Transactional
    public <T extends BaseEntity & ComImagem> void soltar(Class<T> tipo, T registro) {
        ImagemDoCadastro anterior = registro.getImagem();
        registro.setImagem(null);
        apagarSeSemOutroUso(tipo, registro.getId(), anterior);
    }

    /** A chave do arquivo (ou da miniatura). Transação curta. */
    public <T extends BaseEntity & ComImagem> String localizarArquivo(Class<T> tipo, Long id, boolean miniatura) {
        ImagemDoCadastro imagem = entityManager.createQuery("select c from " + tipo.getSimpleName()
                        + " c where c.id = :id and c.deletedAt is null", tipo)
                .setParameter("id", id)
                .getResultStream().findFirst()
                .orElseThrow(() -> naoEncontrado(tipo, id))
                .getImagem();
        if (imagem == null) {
            throw new ResourceNotFoundException("Imagem não encontrada: " + id);
        }
        return miniatura && imagem.getChaveMiniatura() != null ? imagem.getChaveMiniatura() : imagem.getChave();
    }

    /** Fora de transação, para não segurar conexão do banco durante a rede. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ImagemAberta abrirArquivo(String chave, Long id) {
        return arquivos.abrir(chave, id);
    }

    private void apagarSeSemOutroUso(Class<?> tipo, Long id, ImagemDoCadastro imagem) {
        if (imagem == null) {
            return;
        }
        Long outros = entityManager.createQuery("select count(c) from " + tipo.getSimpleName()
                        + " c where c.imagem.chave = :chave and c.id <> :id", Long.class)
                .setParameter("chave", imagem.getChave())
                .setParameter("id", id)
                .getSingleResult();
        if (outros == 0) {
            arquivos.apagarAoConfirmar(imagem.getChave(), imagem.getChaveMiniatura());
        }
    }

    private static ResourceNotFoundException naoEncontrado(Class<?> tipo, Long id) {
        return new ResourceNotFoundException(tipo.getSimpleName(), id);
    }
}
