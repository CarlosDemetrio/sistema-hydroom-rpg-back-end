package br.com.hydroom.rpg.fichacontrolador.model;

/** O lutador como estava na hora: mudar ou excluir o NPC não muda o histórico. {@code lado} é "A" ou "B". */
public record ParticipanteConflito(Long fichaId, String nome, int nivel, String lado, int vidaAntes, int vidaDepois,
                                   int vidaTotal, int iniciativa, int ataque, boolean magico, int defesa,
                                   int reducaoFisica, int reducaoMagica, String arma, int magias) {

    public ParticipanteConflito comVidaDepois(int vida) {
        return new ParticipanteConflito(fichaId, nome, nivel, lado, vidaAntes, vida, vidaTotal, iniciativa, ataque,
                magico, defesa, reducaoFisica, reducaoMagica, arma, magias);
    }
}
