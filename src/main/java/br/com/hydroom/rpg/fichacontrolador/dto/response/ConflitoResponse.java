package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.ConfigConflito;
import br.com.hydroom.rpg.fichacontrolador.model.ParticipanteConflito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EstadoConflito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VencedorConflito;
import tools.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.List;

public final class ConflitoResponse {

    private ConflitoResponse() {}

    /** Participantes na ordem da luta: lado A e depois B. */
    public record Previa(String nomeA, String nomeB, List<ParticipanteConflito> participantes, List<DeFora> deFora) {}

    public record DeFora(Long fichaId, String nome, String lado, String motivo) {}

    /** {@code naoMudaram} só tem itens na resposta de aplicar e de desfazer. */
    public record Detalhe(Long id, String nomeA, String nomeB, VencedorConflito vencedor, int rodadas,
                          boolean peloLimite, EstadoConflito estado, LocalDateTime criadoEm, String aplicadoPor,
                          LocalDateTime aplicadoEm, LocalDateTime desfeitoEm,
                          List<ParticipanteConflito> participantes, List<NaoMudou> naoMudaram) {}

    public record NaoMudou(String nome, String motivo) {}

    public record Item(Long id, String nomeA, String nomeB, VencedorConflito vencedor, int rodadas,
                       boolean peloLimite, EstadoConflito estado, LocalDateTime criadoEm) {}

    public record Lista(List<Item> itens, long total, int pagina) {}

    /**
     * Em cada lance, {@code lado} 0 é A e 1 é B; {@code quem} é a posição entre os participantes do lado e
     * {@code alvo} a posição no outro ({@code -1}: sem alvo).
     */
    public record Relato(List<JsonNode> lances, int total, int pagina) {}

    public record Config(ConfigConflito config, List<String> faltando) {}
}
