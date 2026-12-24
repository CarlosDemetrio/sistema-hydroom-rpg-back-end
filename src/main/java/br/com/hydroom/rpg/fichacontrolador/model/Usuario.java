package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Entidade que representa um usuário autenticado via OAuth2.
 * Estende AuditableEntity para ter campos de auditoria automáticos.
 */
@Entity
@Table(name = "usuarios")
@Data
@EqualsAndHashCode(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Usuario extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = ValidationMessages.Usuario.EMAIL_OBRIGATORIO)
    @Email(message = ValidationMessages.Usuario.EMAIL_INVALIDO)
    @Size(max = ValidationMessages.Limites.USUARIO_EMAIL_MAX, message = ValidationMessages.Usuario.EMAIL_TAMANHO)
    @Column(nullable = false, unique = true, length = ValidationMessages.Limites.USUARIO_EMAIL_MAX)
    private String email;

    @NotBlank(message = ValidationMessages.Usuario.NOME_OBRIGATORIO)
    @Size(min = ValidationMessages.Limites.USUARIO_NOME_MIN,
          max = ValidationMessages.Limites.USUARIO_NOME_MAX,
          message = ValidationMessages.Usuario.NOME_TAMANHO)
    @Column(nullable = false, length = ValidationMessages.Limites.USUARIO_NOME_MAX)
    private String nome;

    @Size(max = ValidationMessages.Limites.USUARIO_IMAGEM_URL_MAX,
          message = ValidationMessages.Usuario.IMAGEM_URL_TAMANHO)
    @Column(length = ValidationMessages.Limites.USUARIO_IMAGEM_URL_MAX)
    private String imagemUrl;

    @NotBlank(message = ValidationMessages.Usuario.PROVIDER_OBRIGATORIO)
    @Size(max = ValidationMessages.Limites.USUARIO_PROVIDER_MAX,
          message = ValidationMessages.Usuario.PROVIDER_TAMANHO)
    @Column(nullable = false, length = ValidationMessages.Limites.USUARIO_PROVIDER_MAX)
    private String provider; // GOOGLE, FACEBOOK, etc

    @NotBlank(message = ValidationMessages.Usuario.PROVIDER_ID_OBRIGATORIO)
    @Size(max = ValidationMessages.Limites.USUARIO_PROVIDER_ID_MAX,
          message = ValidationMessages.Usuario.PROVIDER_ID_TAMANHO)
    @Column(nullable = false, unique = true, length = ValidationMessages.Limites.USUARIO_PROVIDER_ID_MAX)
    private String providerId;

    @Builder.Default
    @Column(nullable = false, length = 20)
    private String role = "JOGADOR"; // JOGADOR (padrão) ou MESTRE (apenas via banco)

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_usuario", nullable = true, length = 20)
    private TipoUsuario tipoUsuario;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UsuarioStatus status = UsuarioStatus.ATIVO;

    /** O que o Google disse no último login; nulo = não informado. */
    @Column(name = "email_verificado")
    private Boolean emailVerificado;

    /** Administrador da configuração: entra liberado. */
    public void tornarAdminAtivo() {
        tipoUsuario = TipoUsuario.ADMIN;
        role = "MESTRE";
        status = UsuarioStatus.ATIVO;
    }

    /** Role que vira authority ROLE_*: ADMIN sobrepõe o campo legado role. */
    public String resolverRoleGlobal() {
        if (TipoUsuario.ADMIN.equals(tipoUsuario)) {
            return "ADMIN";
        }
        return role != null && !role.isBlank() ? role : "JOGADOR";
    }
}
