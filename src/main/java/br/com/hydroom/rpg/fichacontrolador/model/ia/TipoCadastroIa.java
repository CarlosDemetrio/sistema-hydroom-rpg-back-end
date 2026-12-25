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
    GENERO(GeneroConfig.class, "gênero", null, null),
    INDOLE(IndoleConfig.class, "índole", null, null),
    PRESENCA(PresencaConfig.class, "presença", null, null),
    CATEGORIA_VANTAGEM(CategoriaVantagem.class, "categoria de vantagem", null, "categoriaNome"),
    VANTAGEM(VantagemConfig.class, "vantagem", "sigla", "vantagemNome");

    private final Class<? extends ConfiguracaoEntity> entidade;
    /** Como aparece nas mensagens. */
    private final String rotulo;
    /** Propriedade que guarda a sigla; nula para quem não tem. */
    private final String campoSigla;
    /** Campo com que os outros cadastros citam este na exportação; nulo se ninguém cita. */
    private final String campoReferencia;
}
