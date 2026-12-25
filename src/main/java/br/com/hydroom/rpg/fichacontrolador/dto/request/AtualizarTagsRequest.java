package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/** Troca as tags de um NPC; lista vazia limpa. */
public record AtualizarTagsRequest(@NotNull(message = "Informe as tags") List<String> tags) {}
