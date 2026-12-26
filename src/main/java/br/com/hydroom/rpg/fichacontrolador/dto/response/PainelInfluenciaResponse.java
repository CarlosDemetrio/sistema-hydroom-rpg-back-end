package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.ConfigInfluencia;
import java.time.LocalDate;
import java.util.List;

/** Tudo da Influência do jogo, só para o Mestre. */
public record PainelInfluenciaResponse(ConfigInfluencia config, List<Personagem> personagens,
                                       Grupo grupo, List<Lancamento> lancamentos) {

    public record Personagem(Long fichaId, String nome, int nivel, int sobra, String faixa,
                             String significado, List<String> privilegios) {}

    /** Nulo enquanto nenhuma sessão tiver participante. */
    public record Grupo(int nivel, LocalDate data, int participantes, String estado, String efeito,
                        String xp) {}

    public record Lancamento(Long id, Long fichaId, String nome, LocalDate data,
                             List<ConfigInfluencia.Acao> acoes, int pontos, boolean participou,
                             boolean desfeito) {}
}
