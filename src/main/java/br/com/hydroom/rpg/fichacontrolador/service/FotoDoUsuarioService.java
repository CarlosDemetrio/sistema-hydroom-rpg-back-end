package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ImagemDoCadastro;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivoDeImagem;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArquivosNaTransacao;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ImagemAberta;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;
import java.util.stream.Collectors;

/** Foto que a pessoa envia no lugar da do Google. Só ela troca ou tira a própria. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FotoDoUsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final AuthorizationService authorizationService;
    private final EntityManager entityManager;
    private final ArquivosNaTransacao arquivos;
    private final Eventos eventos;

    @Transactional
    public Usuario por(MultipartFile arquivo, MultipartFile miniatura) {
        Usuario usuario = atualParaMudar();
        ArquivoDeImagem original = ArquivoDeImagem.de(arquivo);
        ArquivoDeImagem pequena = miniatura == null ? null : ArquivoDeImagem.de(miniatura);

        String chave = "rpg-fichas/usuarios/" + usuario.getId() + "/" + UUID.randomUUID();
        String chaveMiniatura = pequena == null ? null : chave + "-mini";
        arquivos.guardarAteConfirmar(chave, original);
        if (pequena != null) {
            arquivos.guardarAteConfirmar(chaveMiniatura, pequena);
        }
        trocar(usuario, new ImagemDoCadastro(chave, chaveMiniatura));
        return usuario;
    }

    /** Volta à do Google. */
    @Transactional
    public void tirar() {
        Usuario usuario = atualParaMudar();
        if (usuario.temFotoPropria()) {
            trocar(usuario, null);
        }
    }

    /** A chave do arquivo. Quem não pode ver recebe o mesmo 404 de quem não existe. */
    public String localizarArquivo(Long usuarioId, boolean miniatura) {
        Usuario eu = atual();
        boolean posso = eu.getId().equals(usuarioId) || authorizationService.isAdmin()
                || participanteRepository.temJogoEmComum(eu.getId(), usuarioId);
        Usuario dono = posso ? usuarioRepository.findById(usuarioId).orElse(null) : null;
        if (dono == null || !dono.temFotoPropria()) {
            throw new ResourceNotFoundException("Imagem não encontrada: " + usuarioId);
        }
        ImagemDoCadastro foto = dono.getFoto();
        return miniatura && foto.getChaveMiniatura() != null ? foto.getChaveMiniatura() : foto.getChave();
    }

    /** Fora de transação, para não segurar conexão do banco durante a rede. */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public ImagemAberta abrirArquivo(String chave, Long usuarioId) {
        return arquivos.abrir(chave, usuarioId);
    }

    private void trocar(Usuario usuario, ImagemDoCadastro nova) {
        ImagemDoCadastro anterior = usuario.getFoto();
        usuario.setFoto(nova);
        if (anterior != null) {
            arquivos.apagarAoConfirmar(anterior.getChave(), anterior.getChaveMiniatura());
        }
        // Onde está aprovada, a mesa toda a vê; nos outros jogos, só os Mestres e ela
        participanteRepository.findByUsuarioIdNotDeleted(usuario.getId()).stream()
                .collect(Collectors.toMap(p -> p.getJogo().getId(),
                        p -> p.getStatus() == StatusParticipante.APROVADO, Boolean::logicalOr))
                .forEach((jogoId, aprovada) -> {
                    if (aprovada) {
                        eventos.aparencia(jogoId);
                    } else {
                        eventos.participantes(jogoId, usuario.getId(), null);
                    }
                });
    }

    /** Relê com a linha travada: duas trocas ao mesmo tempo não deixam arquivo para trás. */
    private Usuario atualParaMudar() {
        Usuario usuario = atual();
        entityManager.refresh(usuario, LockModeType.PESSIMISTIC_WRITE);
        if (usuario.getStatus() != UsuarioStatus.ATIVO) {
            throw new ForbiddenException("Sua conta não está liberada.");
        }
        return usuario;
    }

    private Usuario atual() {
        var autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        return usuarioRepository.findByEmail(autenticacao.getName())
                .orElseThrow(() -> new ForbiddenException("Usuário não autenticado."));
    }
}
