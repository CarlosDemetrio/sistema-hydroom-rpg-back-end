package br.com.hydroom.rpg.fichacontrolador.model.ia;

import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

/** O interruptor geral das conexões de IA. Uma linha só; sem ela, desligado. */
@Entity
@Table(name = "configuracao_ia")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracaoIa extends BaseEntity {

    public static final Long UNICA = 1L;

    @Id
    @Builder.Default
    private Long id = UNICA;

    @Column(nullable = false)
    @Builder.Default
    private boolean ligada = false;
}
