package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaAjuste;

import java.time.LocalDateTime;

public record FichaAjusteResponse(
        Long id,
        AlvoEfeito alvo,
        Long alvoConfigId,
        String alvoNome,
        int valor,
        String nome,
        CategoriaAjuste categoria,
        String criadoPor,
        LocalDateTime criadoEm,
        /** Nulos: Glória antiga ou ajuste que não é Glória. */
        Integer cicloRenascimentos,
        Integer cicloAscensoes
) {}
