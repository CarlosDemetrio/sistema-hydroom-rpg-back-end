package br.com.hydroom.rpg.fichacontrolador.dto.defaults;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * DTO para configuração padrão de Raças.
 * Usado pelo GameDefaultConfigProvider para inicializar raças de um jogo.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RacaConfigDTO {

    private String nome;
    private String descricao;
    private Integer ordemExibicao;

    // Aparência: faixas e cores possíveis (altura em cm, peso em kg).
    private Integer alturaMin;

    private Integer alturaMax;

    private Integer idadeMin;

    private Integer idadeMax;

    private BigDecimal pesoMin;

    private BigDecimal pesoMax;

    @Builder.Default
    private List<String> coresOlhos = List.of();

    @Builder.Default
    private List<String> coresCabelo = List.of();

    @Builder.Default
    private List<String> coresPele = List.of();

    /** Pontos extras de atributo/vantagem concedidos por esta raça em marcos de nível. */
    @Builder.Default
    private List<PontosNivelConfigDTO> pontosConfig = List.of();

    /** Classes explicitamente permitidas para esta raça. */
    @Builder.Default
    private List<RacaClassePermitidaDefault> classesPermitidas = List.of();

    /** Vantagens predefinidas concedidas por esta raça. */
    @Builder.Default
    private List<RacaVantagemPreDefinidaDefault> vantagemPreDefinidaDefaults = List.of();

    /** Cria um RacaConfigDTO sem bônus de nível. */
    public static RacaConfigDTO of(String nome, String descricao, Integer ordemExibicao) {
        return RacaConfigDTO.builder()
                .nome(nome)
                .descricao(descricao)
                .ordemExibicao(ordemExibicao)
                .build();
    }

    /** Cria um RacaConfigDTO com bônus de nível definidos. */
    public static RacaConfigDTO of(String nome, String descricao, Integer ordemExibicao,
                                   List<PontosNivelConfigDTO> pontosConfig) {
        return RacaConfigDTO.builder()
                .nome(nome)
                .descricao(descricao)
                .ordemExibicao(ordemExibicao)
                .pontosConfig(pontosConfig)
                .build();
    }

    /** Cria um RacaConfigDTO completo com relacionamentos defaults definidos. */
    public static RacaConfigDTO of(String nome, String descricao, Integer ordemExibicao,
                                   List<PontosNivelConfigDTO> pontosConfig,
                                   List<RacaClassePermitidaDefault> classesPermitidas,
                                   List<RacaVantagemPreDefinidaDefault> vantagemPreDefinidaDefaults) {
        return RacaConfigDTO.builder()
                .nome(nome)
                .descricao(descricao)
                .ordemExibicao(ordemExibicao)
                .pontosConfig(pontosConfig)
                .classesPermitidas(classesPermitidas)
                .vantagemPreDefinidaDefaults(vantagemPreDefinidaDefaults)
                .build();
    }
}
