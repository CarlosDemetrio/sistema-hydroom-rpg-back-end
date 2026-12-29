package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarPreferenciasRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.JogoContextoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.UsuarioResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.PreferenciasDoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service responsável por operações no perfil do usuário autenticado.
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final JogoParticipanteRepository participanteRepository;

    /**
     * Retorna o usuário autenticado atual.
     */
    public Usuario buscarAtual() {
        return getUsuarioAtual();
    }

    /**
     * Retorna o usuário autenticado com contexto completo de jogos.
     * Agrupa participações por jogo para suportar dual role (MESTRE + JOGADOR no mesmo jogo).
     */
    @Transactional(readOnly = true)
    public UsuarioResponse buscarAtualComContexto() {
        Usuario usuario = getUsuarioAtual();

        List<JogoParticipante> participacoes =
                participanteRepository.findByUsuarioIdNotDeleted(usuario.getId());

        Map<Long, List<JogoParticipante>> porJogo = participacoes.stream()
                .collect(Collectors.groupingBy(p -> p.getJogo().getId()));

        List<JogoContextoResponse> jogos = porJogo.entrySet().stream()
                .map(entry -> {
                    List<JogoParticipante> grupo = entry.getValue();
                    JogoParticipante primeiro = grupo.get(0);
                    List<JogoParticipante> valem = grupo.stream().filter(p -> !p.isMestreSemValor()).toList();
                    List<RoleJogo> roles = valem.stream()
                            .map(JogoParticipante::getRole)
                            .sorted(Comparator.comparing(RoleJogo::name))
                            .toList();
                    return new JogoContextoResponse(
                            entry.getKey(),
                            primeiro.getJogo().getNome(),
                            roles,
                            valem.stream().filter(JogoParticipante::isAprovado).findFirst()
                                    .or(() -> valem.stream().findFirst())
                                    .orElse(primeiro)
                                    .getStatus()
                    );
                })
                .toList();

        return UsuarioResponse.builder()
                .id(usuario.getId())
                .email(usuario.getEmail())
                .nome(usuario.getNome())
                .imagemUrl(usuario.urlDaFoto())
                .fotoPerfil(usuario.urlDaFoto())
                .fotoPropria(usuario.temFotoPropria())
                .provider(usuario.getProvider())
                .ativo(!UsuarioStatus.BANIDO.equals(usuario.getStatus()))
                .role(usuario.getRole())
                .dataCriacao(usuario.getCreatedAt())
                .dataUltimaAtualizacao(usuario.getUpdatedAt())
                .tipoUsuario(usuario.getTipoUsuario())
                .status(usuario.getStatus())
                .jogos(jogos)
                .preferencias(usuario.getPreferencias())
                .build();
    }

    /**
     * Atualiza o nome do usuário autenticado.
     *
     * <p>Apenas o nome é editável — email e foto são gerenciados pelo provedor OAuth2 (Google).</p>
     */
    @Transactional
    public Usuario atualizarNome(String novoNome) {
        Usuario usuario = getUsuarioAtual();
        usuario.setNome(novoNome);
        Usuario salvo = usuarioRepository.save(usuario);
        log.info("Nome do usuário {} atualizado para '{}'", usuario.getId(), novoNome);
        return salvo;
    }

    /** Grava a aparência da conta. Campo nulo mantém o gravado: um aparelho não apaga o que outro escolheu. */
    @Transactional
    public PreferenciasDoUsuario atualizarPreferencias(AtualizarPreferenciasRequest request) {
        Usuario usuario = getUsuarioAtual();
        PreferenciasDoUsuario gravado = usuario.getPreferencias() != null
                ? usuario.getPreferencias()
                : new PreferenciasDoUsuario(null, null, null);
        var dado = request.dado();
        PreferenciasDoUsuario novo = new PreferenciasDoUsuario(
                request.tema() != null ? request.tema() : gravado.tema(),
                request.aparencia() != null ? request.aparencia() : gravado.aparencia(),
                dado != null
                        ? new PreferenciasDoUsuario.DadoEscolhido(dado.modelo(), dado.corDado(), dado.corNumero())
                        : gravado.dado());
        usuario.setPreferencias(novo);
        usuarioRepository.save(usuario);
        return novo;
    }

    private Usuario getUsuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        String email = authentication.getName();
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Usuário não autenticado."));
    }
}
