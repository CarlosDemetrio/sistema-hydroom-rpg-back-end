package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByProviderId(String providerId);

    boolean existsByEmail(String email);

    List<Usuario> findAllByEmailIgnoreCase(String email);

    long countByTipoUsuarioAndStatus(TipoUsuario tipoUsuario, UsuarioStatus status);

    long countByStatus(UsuarioStatus status);

    @Query("""
            SELECT u FROM Usuario u
            WHERE (LOWER(u.nome) LIKE :padrao OR LOWER(u.email) LIKE :padrao)
              AND (:tipo IS NULL OR u.tipoUsuario = :tipo)
              AND (:status IS NULL OR u.status = :status)
            """)
    Page<Usuario> findBySearchAndTipo(
            @Param("padrao") String padrao,
            @Param("tipo") TipoUsuario tipo,
            @Param("status") UsuarioStatus status,
            Pageable pageable
    );

    /** Segura a conta até o fim da transação: o limite de conexões de IA é contado um pedido por vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM Usuario u WHERE u.id = :id")
    Optional<Usuario> travar(@Param("id") Long id);
}
