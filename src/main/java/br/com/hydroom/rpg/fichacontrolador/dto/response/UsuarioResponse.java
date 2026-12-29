package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.PreferenciasDoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO de resposta com dados do usuário autenticado.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioResponse {

    private Long id;
    private String email;
    private String nome;
    private String imagemUrl;
    private String fotoPerfil; // Alias para imagemUrl (compatibilidade frontend)
    private Boolean fotoPropria;
    private String provider;
    private Boolean ativo;
    private String role; // MESTRE ou JOGADOR
    private LocalDateTime dataCriacao;
    private LocalDateTime dataUltimaAtualizacao;

    // Jogo ativo do mestre (null se jogador ou se não houver jogo ativo)
    private JogoResumoResponse jogoAtivo;

    private TipoUsuario tipoUsuario;
    private UsuarioStatus status;
    private List<JogoContextoResponse> jogos;

    // Só no /usuarios/me; nulo se a pessoa nunca escolheu
    private PreferenciasDoUsuario preferencias;
}
