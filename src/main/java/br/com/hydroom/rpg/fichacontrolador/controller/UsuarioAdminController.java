package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarStatusUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AlterarTipoUsuarioRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.UsuarioAdminResponse;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.service.UsuarioAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/admin/usuarios")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearer-jwt")
@Tag(name = "Admin - Usuários", description = "Gestão administrativa de usuários. Acesso exclusivo para ADMIN.")
public class UsuarioAdminController {

    private final UsuarioAdminService usuarioAdminService;

    @GetMapping
    @Operation(summary = "Listar usuários (paginado)", description = "Lista todos os usuários com suporte a busca por nome/email e filtro por tipo.")
    public ResponseEntity<Page<UsuarioAdminResponse>> listar(
            @Parameter(description = "Número da página (0-based)", example = "0")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Tamanho da página", example = "20")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Busca por nome ou email (parcial, case-insensitive)")
            @RequestParam(required = false) String search,
            @Parameter(description = "Filtro por tipo de usuário")
            @RequestParam(required = false) TipoUsuario tipo,
            @Parameter(description = "Filtro por status")
            @RequestParam(required = false) UsuarioStatus status) {

        log.info("Admin listando usuários: page={}, size={}, search={}, tipo={}", page, size, search, tipo);
        return ResponseEntity.ok(usuarioAdminService.listar(page, size, search, tipo, status));
    }

    @GetMapping("/pendentes/contagem")
    @Operation(summary = "Quantas contas aguardam aprovação")
    public ResponseEntity<Map<String, Long>> contarPendentes() {
        return ResponseEntity.ok(Map.of("total", usuarioAdminService.contarPendentes()));
    }

    @PutMapping("/{id}/tipo-usuario")
    @Operation(summary = "Alterar tipo de usuário", description = "Promove ou rebaixa um usuário. Promover para ADMIN define role=MESTRE automaticamente.")
    public ResponseEntity<UsuarioAdminResponse> alterarTipoUsuario(
            @PathVariable Long id,
            @Valid @RequestBody AlterarTipoUsuarioRequest request,
            Principal principal) {

        String emailAdmin = resolverEmail(principal);
        log.info("Admin '{}' alterando tipo do usuário ID {} para {}", emailAdmin, id, request.novoTipo());
        return ResponseEntity.ok(usuarioAdminService.alterarTipoUsuario(id, request, emailAdmin));
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "Alterar status do usuário", description = "Bane ou reativa um usuário. ADMIN não pode banir a si mesmo.")
    public ResponseEntity<UsuarioAdminResponse> alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusUsuarioRequest request,
            Principal principal) {

        String emailAdmin = resolverEmail(principal);
        log.info("Admin '{}' alterando status do usuário ID {} para {}", emailAdmin, id, request.status());
        return ResponseEntity.ok(usuarioAdminService.alterarStatus(id, request, emailAdmin));
    }

    /**
     * Resolve o email do principal autenticado — compatível com OAuth2User e @WithMockUser (String principal).
     */
    private String resolverEmail(Principal principal) {
        if (principal instanceof org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken oauthToken) {
            return oauthToken.getPrincipal().getAttribute("email");
        }
        // Fallback: UsernamePasswordAuthenticationToken (testes com @WithMockUser)
        return principal.getName();
    }
}
