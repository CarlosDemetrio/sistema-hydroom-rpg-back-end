package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarStatusUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarTipoUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.UsuarioAdminResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioAdminService {

    private final UsuarioRepository usuarioRepository;
    private final Eventos eventos;

    public Page<UsuarioAdminResponse> listar(int page, int size, String search, TipoUsuario tipo,
                                             UsuarioStatus status) {
        // Fila de aprovação: quem pediu primeiro aparece primeiro
        var ordem = status == UsuarioStatus.PENDENTE ? Sort.by("createdAt", "id") : Sort.by("nome");
        var pageable = PageRequest.of(page, size, ordem.ascending());
        // Padrão montado aqui: parâmetro nulo dentro de LOWER() falha no PostgreSQL
        String padrao = (search == null || search.isBlank()) ? "%" : "%" + search.toLowerCase() + "%";
        return usuarioRepository.findBySearchAndTipo(padrao, tipo, status, pageable)
                .map(this::toResponse);
    }

    public long contarPendentes() {
        return usuarioRepository.countByStatus(UsuarioStatus.PENDENTE);
    }

    @Transactional
    public UsuarioAdminResponse alterarTipoUsuario(Long id, AlterarTipoUsuarioRequest req, String emailAdmin) {
        Usuario usuario = buscarPorId(id);

        if (req.novoTipo() == TipoUsuario.ADMIN) {
            usuario.setTipoUsuario(TipoUsuario.ADMIN);
            usuario.setRole("MESTRE");
        } else {
            // Rebaixando para USUARIO — verificar se não é o último ADMIN
            if (usuario.getTipoUsuario() == TipoUsuario.ADMIN && usuario.getStatus() == UsuarioStatus.ATIVO) {
                long totalAdmins = usuarioRepository.countByTipoUsuarioAndStatus(TipoUsuario.ADMIN, UsuarioStatus.ATIVO);
                if (totalAdmins <= 1) {
                    throw new ConflictException("Não é possível rebaixar o único administrador do sistema");
                }
            }
            if (usuario.getTipoUsuario() == TipoUsuario.ADMIN && usuario.getEmail().equalsIgnoreCase(emailAdmin)) {
                throw new ConflictException("Administrador não pode remover o próprio acesso");
            }
            usuario.setTipoUsuario(TipoUsuario.USUARIO);
            String novaRole = req.novaRole() != null ? req.novaRole() : "JOGADOR";
            usuario.setRole(novaRole);
        }

        Usuario salvo = usuarioRepository.save(usuario);
        Long idDoAdmin = usuarioRepository.findByEmail(emailAdmin).map(Usuario::getId).orElse(null);
        log.info("Admin ID {} alterou tipo do usuário ID {} para {}", idDoAdmin, id, req.novoTipo());
        return toResponse(salvo);
    }

    @Transactional
    public UsuarioAdminResponse alterarStatus(Long id, AlterarStatusUsuarioRequest req, String emailAdmin) {
        Usuario adminAtual = usuarioRepository.findByEmail(emailAdmin)
                .orElseThrow(() -> new ResourceNotFoundException("Administrador não encontrado"));

        if (adminAtual.getId().equals(id)) {
            throw new ConflictException("Administrador não pode alterar o próprio status");
        }

        if (req.status() == UsuarioStatus.PENDENTE) {
            throw new ConflictException("Usuário não pode voltar para pendente");
        }

        Usuario usuario = buscarPorId(id);
        if (req.novaRole() != null) {
            if (usuario.getStatus() != UsuarioStatus.PENDENTE || req.status() != UsuarioStatus.ATIVO) {
                throw new ConflictException("O papel só é escolhido ao aprovar a conta");
            }
            usuario.setRole(req.novaRole());
        }
        usuario.setStatus(req.status());

        Usuario salvo = usuarioRepository.save(usuario);
        if (req.status() == UsuarioStatus.BANIDO) {
            eventos.contaBloqueada(salvo.getEmail());
        }
        log.info("Admin ID {} alterou status do usuário ID {} para {}", adminAtual.getId(), id, req.status());
        return toResponse(salvo);
    }

    private Usuario buscarPorId(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário", id));
    }

    private UsuarioAdminResponse toResponse(Usuario u) {
        return new UsuarioAdminResponse(
                u.getId(),
                u.getNome(),
                u.getEmail(),
                u.getImagemUrl(),
                u.getTipoUsuario(),
                u.getRole(),
                u.getStatus(),
                u.getCreatedAt()
        );
    }
}
