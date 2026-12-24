package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoUsuario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByProviderId(String providerId);

    boolean existsByEmail(String email);

    long countByTipoUsuario(TipoUsuario tipoUsuario);

    @Query("""
            SELECT u FROM Usuario u
            WHERE (:search IS NULL OR LOWER(u.nome) LIKE LOWER(CONCAT('%', :search, '%'))
                                   OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%')))
              AND (:tipo IS NULL OR u.tipoUsuario = :tipo)
            """)
    Page<Usuario> findBySearchAndTipo(
            @Param("search") String search,
            @Param("tipo") TipoUsuario tipo,
            Pageable pageable
    );
}
