package br.com.hydroom.rpg.fichacontrolador.exception;

import java.util.Map;

/**
 * Exceção lançada quando um recurso não é encontrado.
 */
public class ResourceNotFoundException extends RuntimeException {

    /** Quem chama passa o nome da classe; a pessoa lê o nome que conhece. */
    private static final Map<String, String> NOMES = Map.ofEntries(
            Map.entry("AptidaoConfig", "Aptidão"),
            Map.entry("AtributoConfig", "Atributo"),
            Map.entry("BonusConfig", "Bônus"),
            Map.entry("MembroCorpoConfig", "Membro do corpo"),
            Map.entry("ClasseEquipamentoInicial", "Equipamento inicial da classe"),
            Map.entry("ClassePersonagem", "Classe"),
            Map.entry("CompanheiroModeloConfig", "Modelo de companheiro"),
            Map.entry("ItemConfig", "Item"),
            Map.entry("NpcDificuldadeConfig", "Nível de dificuldade de NPC"),
            Map.entry("Raca", "Raça"),
            Map.entry("RacaEquipamentoInicial", "Equipamento inicial da raça"),
            Map.entry("ClasseAptidaoBonus", "Bônus de aptidão da classe"),
            Map.entry("ClasseBonus", "Bônus da classe"),
            Map.entry("ClassePontosConfig", "Pontos da classe"),
            Map.entry("ClasseVantagemPreDefinida", "Vantagem pré-definida da classe"),
            Map.entry("ItemEfeito", "Efeito do item"),
            Map.entry("ItemRequisito", "Requisito do item"),
            Map.entry("JogoParticipante", "Participante"),
            Map.entry("Participacao", "Participação"),
            Map.entry("RacaBonusAtributo", "Bônus de atributo da raça"),
            Map.entry("RacaClassePermitida", "Classe permitida da raça"),
            Map.entry("RacaPontosConfig", "Pontos da raça"),
            Map.entry("RacaVantagemPreDefinida", "Vantagem pré-definida da raça"),
            Map.entry("RaridadeItemConfig", "Raridade"),
            Map.entry("TipoItemConfig", "Tipo de item"),
            Map.entry("HabilidadeConfig", "Habilidade"),
            Map.entry("VantagemConfig", "Vantagem"),
            Map.entry("VantagemEfeito", "Efeito da vantagem"),
            Map.entry("VantagemPreRequisito", "Pré-requisito da vantagem"));

    public ResourceNotFoundException(String message) {
        super(message);
    }

    public ResourceNotFoundException(String resource, Long id) {
        super(String.format("%s com ID %d não encontrado", NOMES.getOrDefault(resource, resource), id));
    }

    public ResourceNotFoundException(String resource, String identifier) {
        super(String.format("%s com identificador '%s' não encontrado", resource, identifier));
    }
}
