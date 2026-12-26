package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import lombok.RequiredArgsConstructor;

/**
 * Registros cujo jogo o {@link AuthorizationService} sabe achar. O nome é o que aparece no 404,
 * igual ao do serviço de cada um.
 */
@RequiredArgsConstructor
public enum TipoConfiguracao {
    JOGO(Jogo.class, "Jogo"),
    APTIDAO(AptidaoConfig.class, "Aptidão"),
    ATRIBUTO(AtributoConfig.class, "Atributo"),
    BADALAR(BadalarConfig.class, "BadalarConfig"),
    BONUS(BonusConfig.class, "Bônus"),
    CATEGORIA_VANTAGEM(CategoriaVantagem.class, "Categoria de Vantagem"),
    CLASSE(ClassePersonagem.class, "Classe"),
    COMPANHEIRO_MODELO(CompanheiroModeloConfig.class, "CompanheiroModeloConfig"),
    CONDICAO(CondicaoConfig.class, "Condição"),
    DADO_PROSPECCAO(DadoProspeccaoConfig.class, "Dado de prospecção"),
    GENERO(GeneroConfig.class, "Gênero"),
    HABILIDADE(HabilidadeConfig.class, "HabilidadeConfig"),
    INDOLE(IndoleConfig.class, "Índole"),
    ITEM(ItemConfig.class, "ItemConfig"),
    KIT(KitConfig.class, "KitConfig"),
    MEMBRO_CORPO(MembroCorpoConfig.class, "Membro do corpo"),
    MOEDA(MoedaConfig.class, "Moeda"),
    NIVEL(NivelConfig.class, "Nível"),
    NPC_DIFICULDADE(NpcDificuldadeConfig.class, "NpcDificuldadeConfig"),
    PONTOS_VANTAGEM(PontosVantagemConfig.class, "Pontos de Vantagem"),
    PRESENCA(PresencaConfig.class, "Presença"),
    RACA(Raca.class, "Raça"),
    RARIDADE_ITEM(RaridadeItemConfig.class, "RaridadeItemConfig"),
    TIPO_APTIDAO(TipoAptidao.class, "Tipo de aptidão"),
    TIPO_ITEM(TipoItemConfig.class, "TipoItemConfig"),
    VANTAGEM(VantagemConfig.class, "Vantagem");

    private final Class<?> entidade;
    final String nome;

    /** Uma consulta só: o jogo do registro e quantas participações válidas o usuário tem nele. */
    String consulta(boolean soMestre) {
        String jogo = this == JOGO ? "r.id" : "r.jogo.id";
        String papel = soMestre ? "p.role = 'MESTRE' AND p.status = 'APROVADO'" : "p.status = 'APROVADO'";
        return "SELECT " + jogo + ", (SELECT COUNT(p.id) FROM JogoParticipante p WHERE p.jogo.id = " + jogo
            + " AND p.usuario.email = :email AND p.deletedAt IS NULL AND " + papel + ") FROM "
            + entidade.getSimpleName() + " r WHERE r.id = :id AND r.deletedAt IS NULL";
    }
}
