package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Dano dado pela mesa. O efeito na ficha e o desfazer ficam na {@link FichaAcaoSessao} de mesmo id:
 * aqui não há cópia desse estado.
 */
@Entity
@Table(name = "mesa_danos", indexes = @Index(name = "idx_mesa_dano_jogada", columnList = "jogada_id"))
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MesaDano {

    @Id
    @Column(name = "acao_id", length = 40)
    private String acaoId;

    @Column(name = "mesa_id", nullable = false)
    private Long mesaId;

    @Column(name = "jogo_id", nullable = false)
    private Long jogoId;

    @Column(name = "jogada_id", length = 36)
    private String jogadaId;

    @Column(name = "ficha_id", nullable = false)
    private Long fichaId;

    @Column(name = "nome_da_ficha", nullable = false)
    private String nomeDaFicha;

    @Column(name = "valor", nullable = false)
    private int valor;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm;
}
