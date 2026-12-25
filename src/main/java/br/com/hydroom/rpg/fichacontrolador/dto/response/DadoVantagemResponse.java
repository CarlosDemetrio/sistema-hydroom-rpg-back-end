package br.com.hydroom.rpg.fichacontrolador.dto.response;

/** Um dado que evolui com vantagens. {@code proximo*} é nulo quando não há mais o que subir. */
public record DadoVantagemResponse(
        String nome,
        String dado,
        String proximoDado,
        Integer proximoNivel,
        String proximaVantagem,
        /** Nome do item que dá o dado; nulo no dado de vantagem. */
        String origem
) {
    public DadoVantagemResponse(String nome, String dado, String proximoDado, Integer proximoNivel,
                                String proximaVantagem) {
        this(nome, dado, proximoDado, proximoNivel, proximaVantagem, null);
    }
}
