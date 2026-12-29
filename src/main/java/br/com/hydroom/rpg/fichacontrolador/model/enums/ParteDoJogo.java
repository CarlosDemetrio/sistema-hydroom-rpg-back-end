package br.com.hydroom.rpg.fichacontrolador.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** Partes que o Mestre liga e desliga. Chave nova nasce ligada e não muda o schema. */
@Getter
@RequiredArgsConstructor
public enum ParteDoJogo {
    PESO_CARGA("Peso e carga estão desligados neste jogo."),
    DURABILIDADE("O desgaste dos itens está desligado neste jogo."),
    DANO_MEMBRO("O dano por membro está desligado neste jogo."),
    ESSENCIA("A essência está desligada neste jogo."),
    AMEACA("A ameaça está desligada neste jogo."),
    PROSPECCAO("A prospecção está desligada neste jogo."),
    APTIDOES("As aptidões estão desligadas neste jogo."),
    HABILIDADES("As habilidades estão desligadas neste jogo."),
    CONDICOES("As condições estão desligadas neste jogo."),
    DADO_TESTE("O dado nos testes está desligado neste jogo."),
    ROLAR_DADOS("Rolar dados no aplicativo está desligado neste jogo."),
    RENASCIMENTO("Renascimento e ascensão estão desligados neste jogo."),
    COMPANHEIROS("Os companheiros estão desligados neste jogo."),
    /** Ao contrário das outras, sem escolha gravada está desligada. */
    INFLUENCIA("A influência está desligada neste jogo."),
    BADALARES("Os Badalares estão desligados neste jogo."),
    CONFLITO("Os conflitos estão desligados neste jogo."),
    /** Sem escolha gravada está desligada. */
    MESA_ONLINE("A mesa online está desligada neste jogo."),
    ITENS_QUE_DAO("Itens que dão vantagem, condição ou habilidade estão desligados neste jogo.");

    private final String recusa;

    /** Parte que desliga o número mudado pelo efeito; nulo se ele sempre existe. */
    public static ParteDoJogo doAlvo(AlvoEfeito alvo) {
        return switch (alvo) {
            case APTIDAO -> APTIDOES;
            case ESSENCIA -> ESSENCIA;
            case AMEACA -> AMEACA;
            case ATRIBUTO, BONUS, VIDA -> null;
        };
    }
}
