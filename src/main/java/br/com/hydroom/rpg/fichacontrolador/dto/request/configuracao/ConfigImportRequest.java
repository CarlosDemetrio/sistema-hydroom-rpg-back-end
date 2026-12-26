package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Request para importação de configurações para um jogo.
 * Aceita o mesmo formato do ConfigExportResponse.
 */
public record ConfigImportRequest(
        @NotNull List<ConfigExportResponse.@NotNull @Valid AtributoExport> atributos,
        @NotNull List<ConfigExportResponse.@NotNull @Valid TipoAptidaoExport> tiposAptidao,
        @NotNull List<ConfigExportResponse.@NotNull @Valid AptidaoExport> aptidoes,
        @NotNull List<ConfigExportResponse.@NotNull @Valid BonusExport> bonus,
        @NotNull List<ConfigExportResponse.@NotNull @Valid ClasseExport> classes,
        @NotNull List<ConfigExportResponse.@NotNull @Valid DadoProspeccaoExport> dadosProspeccao,
        @NotNull List<ConfigExportResponse.@NotNull @Valid GeneroExport> generos,
        @NotNull List<ConfigExportResponse.@NotNull @Valid IndoleExport> indoles,
        @NotNull List<ConfigExportResponse.@NotNull @Valid MembroCorpoExport> membrosCorpo,
        @NotNull List<ConfigExportResponse.@NotNull @Valid NivelExport> niveis,
        @NotNull List<ConfigExportResponse.@NotNull @Valid PresencaExport> presencas,
        @NotNull List<ConfigExportResponse.@NotNull @Valid RacaExport> racas,
        @NotNull List<ConfigExportResponse.@NotNull @Valid VantagemExport> vantagens,
        List<ConfigExportResponse.@NotNull @Valid CategoriaVantagemExport> categoriasVantagem,
        List<ConfigExportResponse.@NotNull @Valid PontosVantagemExport> pontosVantagem,
        List<ConfigExportResponse.@NotNull @Valid RaridadeExport> raridades,
        List<ConfigExportResponse.@NotNull @Valid TipoItemExport> tiposItem,
        List<ConfigExportResponse.@NotNull @Valid ItemExport> itens,
        List<ConfigExportResponse.@NotNull @Valid HabilidadeExport> habilidades,
        List<ConfigExportResponse.@NotNull @Valid DificuldadeNpcExport> dificuldadesNpc,
        ConfigExportResponse.RegrasExport regras,
        List<ConfigExportResponse.@NotNull @Valid MoedaExport> moedas,
        List<ConfigExportResponse.@NotNull @Valid CondicaoExport> condicoes,
        List<ConfigExportResponse.@NotNull @Valid CompanheiroModeloExport> modelosCompanheiro,
        List<ConfigExportResponse.@NotNull @Valid KitExport> kits,
        List<ConfigExportResponse.@NotNull @Valid BadalarExport> badalares
) {
    /** Listas novas são opcionais: arquivos exportados antes delas continuam importáveis. */
    public ConfigImportRequest {
        categoriasVantagem = Objects.requireNonNullElse(categoriasVantagem, List.of());
        pontosVantagem = Objects.requireNonNullElse(pontosVantagem, List.of());
        raridades = Objects.requireNonNullElse(raridades, List.of());
        tiposItem = Objects.requireNonNullElse(tiposItem, List.of());
        itens = Objects.requireNonNullElse(itens, List.of());
        habilidades = Objects.requireNonNullElse(habilidades, List.of());
        dificuldadesNpc = Objects.requireNonNullElse(dificuldadesNpc, List.of());
        moedas = Objects.requireNonNullElse(moedas, List.of());
        condicoes = Objects.requireNonNullElse(condicoes, List.of());
        modelosCompanheiro = Objects.requireNonNullElse(modelosCompanheiro, List.of());
        kits = Objects.requireNonNullElse(kits, List.of());
        badalares = Objects.requireNonNullElse(badalares, List.of());
    }

    /** Sem Badalares: formato de antes deles. */
    public ConfigImportRequest(
            List<ConfigExportResponse.AtributoExport> atributos,
            List<ConfigExportResponse.TipoAptidaoExport> tiposAptidao,
            List<ConfigExportResponse.AptidaoExport> aptidoes,
            List<ConfigExportResponse.BonusExport> bonus,
            List<ConfigExportResponse.ClasseExport> classes,
            List<ConfigExportResponse.DadoProspeccaoExport> dadosProspeccao,
            List<ConfigExportResponse.GeneroExport> generos,
            List<ConfigExportResponse.IndoleExport> indoles,
            List<ConfigExportResponse.MembroCorpoExport> membrosCorpo,
            List<ConfigExportResponse.NivelExport> niveis,
            List<ConfigExportResponse.PresencaExport> presencas,
            List<ConfigExportResponse.RacaExport> racas,
            List<ConfigExportResponse.VantagemExport> vantagens,
            List<ConfigExportResponse.CategoriaVantagemExport> categoriasVantagem,
            List<ConfigExportResponse.PontosVantagemExport> pontosVantagem,
            List<ConfigExportResponse.RaridadeExport> raridades,
            List<ConfigExportResponse.TipoItemExport> tiposItem,
            List<ConfigExportResponse.ItemExport> itens,
            List<ConfigExportResponse.HabilidadeExport> habilidades,
            List<ConfigExportResponse.DificuldadeNpcExport> dificuldadesNpc,
            ConfigExportResponse.RegrasExport regras,
            List<ConfigExportResponse.MoedaExport> moedas,
            List<ConfigExportResponse.CondicaoExport> condicoes,
            List<ConfigExportResponse.CompanheiroModeloExport> modelosCompanheiro,
            List<ConfigExportResponse.KitExport> kits) {
        this(atributos, tiposAptidao, aptidoes, bonus, classes, dadosProspeccao, generos, indoles, membrosCorpo, niveis, presencas, racas, vantagens, categoriasVantagem, pontosVantagem, raridades, tiposItem, itens, habilidades, dificuldadesNpc, regras, moedas, condicoes, modelosCompanheiro, kits, null);
    }

    /** Sem kits: formato de antes deles. */
    public ConfigImportRequest(
            List<ConfigExportResponse.AtributoExport> atributos,
            List<ConfigExportResponse.TipoAptidaoExport> tiposAptidao,
            List<ConfigExportResponse.AptidaoExport> aptidoes,
            List<ConfigExportResponse.BonusExport> bonus,
            List<ConfigExportResponse.ClasseExport> classes,
            List<ConfigExportResponse.DadoProspeccaoExport> dadosProspeccao,
            List<ConfigExportResponse.GeneroExport> generos,
            List<ConfigExportResponse.IndoleExport> indoles,
            List<ConfigExportResponse.MembroCorpoExport> membrosCorpo,
            List<ConfigExportResponse.NivelExport> niveis,
            List<ConfigExportResponse.PresencaExport> presencas,
            List<ConfigExportResponse.RacaExport> racas,
            List<ConfigExportResponse.VantagemExport> vantagens,
            List<ConfigExportResponse.CategoriaVantagemExport> categoriasVantagem,
            List<ConfigExportResponse.PontosVantagemExport> pontosVantagem,
            List<ConfigExportResponse.RaridadeExport> raridades,
            List<ConfigExportResponse.TipoItemExport> tiposItem,
            List<ConfigExportResponse.ItemExport> itens,
            List<ConfigExportResponse.HabilidadeExport> habilidades,
            List<ConfigExportResponse.DificuldadeNpcExport> dificuldadesNpc,
            ConfigExportResponse.RegrasExport regras,
            List<ConfigExportResponse.MoedaExport> moedas,
            List<ConfigExportResponse.CondicaoExport> condicoes,
            List<ConfigExportResponse.CompanheiroModeloExport> modelosCompanheiro) {
        this(atributos, tiposAptidao, aptidoes, bonus, classes, dadosProspeccao, generos, indoles, membrosCorpo, niveis, presencas, racas,
                vantagens, categoriasVantagem, pontosVantagem, raridades, tiposItem, itens, habilidades, dificuldadesNpc, regras, moedas, condicoes, modelosCompanheiro, null);
    }

    /** Sem modelos de companheiro: formato de antes deles. */
    public ConfigImportRequest(
            List<ConfigExportResponse.AtributoExport> atributos,
            List<ConfigExportResponse.TipoAptidaoExport> tiposAptidao,
            List<ConfigExportResponse.AptidaoExport> aptidoes,
            List<ConfigExportResponse.BonusExport> bonus,
            List<ConfigExportResponse.ClasseExport> classes,
            List<ConfigExportResponse.DadoProspeccaoExport> dadosProspeccao,
            List<ConfigExportResponse.GeneroExport> generos,
            List<ConfigExportResponse.IndoleExport> indoles,
            List<ConfigExportResponse.MembroCorpoExport> membrosCorpo,
            List<ConfigExportResponse.NivelExport> niveis,
            List<ConfigExportResponse.PresencaExport> presencas,
            List<ConfigExportResponse.RacaExport> racas,
            List<ConfigExportResponse.VantagemExport> vantagens,
            List<ConfigExportResponse.CategoriaVantagemExport> categoriasVantagem,
            List<ConfigExportResponse.PontosVantagemExport> pontosVantagem,
            List<ConfigExportResponse.RaridadeExport> raridades,
            List<ConfigExportResponse.TipoItemExport> tiposItem,
            List<ConfigExportResponse.ItemExport> itens,
            List<ConfigExportResponse.HabilidadeExport> habilidades,
            List<ConfigExportResponse.DificuldadeNpcExport> dificuldadesNpc,
            ConfigExportResponse.RegrasExport regras,
            List<ConfigExportResponse.MoedaExport> moedas,
            List<ConfigExportResponse.CondicaoExport> condicoes) {
        this(atributos, tiposAptidao, aptidoes, bonus, classes, dadosProspeccao, generos, indoles,
                membrosCorpo, niveis, presencas, racas, vantagens, categoriasVantagem, pontosVantagem,
                raridades, tiposItem, itens, habilidades, dificuldadesNpc, regras, moedas, condicoes, null);
    }

    /** Sem moedas: formato de antes do dinheiro. */
    public ConfigImportRequest(
            List<ConfigExportResponse.AtributoExport> atributos,
            List<ConfigExportResponse.TipoAptidaoExport> tiposAptidao,
            List<ConfigExportResponse.AptidaoExport> aptidoes,
            List<ConfigExportResponse.BonusExport> bonus,
            List<ConfigExportResponse.ClasseExport> classes,
            List<ConfigExportResponse.DadoProspeccaoExport> dadosProspeccao,
            List<ConfigExportResponse.GeneroExport> generos,
            List<ConfigExportResponse.IndoleExport> indoles,
            List<ConfigExportResponse.MembroCorpoExport> membrosCorpo,
            List<ConfigExportResponse.NivelExport> niveis,
            List<ConfigExportResponse.PresencaExport> presencas,
            List<ConfigExportResponse.RacaExport> racas,
            List<ConfigExportResponse.VantagemExport> vantagens,
            List<ConfigExportResponse.CategoriaVantagemExport> categoriasVantagem,
            List<ConfigExportResponse.PontosVantagemExport> pontosVantagem,
            List<ConfigExportResponse.RaridadeExport> raridades,
            List<ConfigExportResponse.TipoItemExport> tiposItem,
            List<ConfigExportResponse.ItemExport> itens,
            List<ConfigExportResponse.HabilidadeExport> habilidades,
            List<ConfigExportResponse.DificuldadeNpcExport> dificuldadesNpc,
            ConfigExportResponse.RegrasExport regras) {
        this(atributos, tiposAptidao, aptidoes, bonus, classes, dadosProspeccao, generos, indoles,
                membrosCorpo, niveis, presencas, racas, vantagens, categoriasVantagem, pontosVantagem,
                raridades, tiposItem, itens, habilidades, dificuldadesNpc, regras, null, null, null);
    }

    /** Sem regras: as partes do jogo de destino ficam como estão. */
    public ConfigImportRequest(
            List<ConfigExportResponse.AtributoExport> atributos,
            List<ConfigExportResponse.TipoAptidaoExport> tiposAptidao,
            List<ConfigExportResponse.AptidaoExport> aptidoes,
            List<ConfigExportResponse.BonusExport> bonus,
            List<ConfigExportResponse.ClasseExport> classes,
            List<ConfigExportResponse.DadoProspeccaoExport> dadosProspeccao,
            List<ConfigExportResponse.GeneroExport> generos,
            List<ConfigExportResponse.IndoleExport> indoles,
            List<ConfigExportResponse.MembroCorpoExport> membrosCorpo,
            List<ConfigExportResponse.NivelExport> niveis,
            List<ConfigExportResponse.PresencaExport> presencas,
            List<ConfigExportResponse.RacaExport> racas,
            List<ConfigExportResponse.VantagemExport> vantagens,
            List<ConfigExportResponse.CategoriaVantagemExport> categoriasVantagem,
            List<ConfigExportResponse.PontosVantagemExport> pontosVantagem,
            List<ConfigExportResponse.RaridadeExport> raridades,
            List<ConfigExportResponse.TipoItemExport> tiposItem,
            List<ConfigExportResponse.ItemExport> itens,
            List<ConfigExportResponse.HabilidadeExport> habilidades,
            List<ConfigExportResponse.DificuldadeNpcExport> dificuldadesNpc) {
        this(atributos, tiposAptidao, aptidoes, bonus, classes, dadosProspeccao, generos, indoles,
                membrosCorpo, niveis, presencas, racas, vantagens, categoriasVantagem, pontosVantagem,
                raridades, tiposItem, itens, habilidades, dificuldadesNpc, null, null, null, null);
    }
}
