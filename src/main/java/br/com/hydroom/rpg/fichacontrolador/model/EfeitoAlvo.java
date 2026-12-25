package br.com.hydroom.rpg.fichacontrolador.model;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Número da ficha que a condição muda, e em quanto. */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class EfeitoAlvo {

    @Enumerated(EnumType.STRING)
    @Column(name = "alvo", nullable = false, length = 12)
    private AlvoEfeito alvo;

    /** Nulo em vida, essência e ameaça. */
    @Column(name = "alvo_config_id")
    private Long alvoConfigId;

    @Column(name = "valor", nullable = false)
    private int valor;
}
