package br.com.hydroom.rpg.fichacontrolador.model.ia;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Cadastros que uma proposta alcança. Cada um tem o seu {@code ExecutorDeCadastro}. */
@Getter
@RequiredArgsConstructor
public enum TipoCadastroIa {
    ATRIBUTO(AtributoConfig.class, "atributo", "abreviacao", "atributoNome"),
    TIPO_APTIDAO(TipoAptidao.class, "tipo de aptidão", null, "tipoAptidaoNome"),
    APTIDAO(AptidaoConfig.class, "aptidão", null, "aptidaoNome"),
    BONUS(BonusConfig.class, "bônus", "sigla", "bonusNome"),
    GENERO(GeneroConfig.class, "gênero", null, "generoNome"),
    INDOLE(IndoleConfig.class, "índole", null, "indoleNome"),
    PRESENCA(PresencaConfig.class, "presença", null, "presencaNome"),
    CATEGORIA_VANTAGEM(CategoriaVantagem.class, "categoria de vantagem", null, "categoriaNome"),
    VANTAGEM(VantagemConfig.class, "vantagem", "sigla", "vantagemNome"),
    CLASSE(ClassePersonagem.class, "classe", null, "classeNome"),
    RACA(Raca.class, "raça", null, "racaNome"),
    RARIDADE(RaridadeItemConfig.class, "raridade", null, "raridadeNome"),
    TIPO_ITEM(TipoItemConfig.class, "tipo de item", null, "tipoNome"),
    ITEM(ItemConfig.class, "item", null, "itemNome"),
    HABILIDADE(HabilidadeConfig.class, "habilidade", null, null),
    /** Ficha de NPC: não é configuração, e quem a procura é o executor dela. */
    NPC(Ficha.class, "NPC", null, null);

    private final Class<?> entidade;
    /** Como aparece nas mensagens. */
    private final String rotulo;
    /** Propriedade que guarda a sigla; nula para quem não tem. */
    private final String campoSigla;
    /** Campo com que os outros cadastros citam este na exportação; nulo se ninguém cita. */
    private final String campoReferencia;
}
