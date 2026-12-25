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
        @NotNull @Valid List<ConfigExportResponse.AtributoExport> atributos,
        @NotNull @Valid List<ConfigExportResponse.TipoAptidaoExport> tiposAptidao,
        @NotNull @Valid List<ConfigExportResponse.AptidaoExport> aptidoes,
        @NotNull @Valid List<ConfigExportResponse.BonusExport> bonus,
        @NotNull @Valid List<ConfigExportResponse.ClasseExport> classes,
        @NotNull @Valid List<ConfigExportResponse.DadoProspeccaoExport> dadosProspeccao,
        @NotNull @Valid List<ConfigExportResponse.GeneroExport> generos,
        @NotNull @Valid List<ConfigExportResponse.IndoleExport> indoles,
        @NotNull @Valid List<ConfigExportResponse.MembroCorpoExport> membrosCorpo,
        @NotNull @Valid List<ConfigExportResponse.NivelExport> niveis,
        @NotNull @Valid List<ConfigExportResponse.PresencaExport> presencas,
        @NotNull @Valid List<ConfigExportResponse.RacaExport> racas,
        @NotNull @Valid List<ConfigExportResponse.VantagemExport> vantagens,
        List<ConfigExportResponse.CategoriaVantagemExport> categoriasVantagem,
        List<ConfigExportResponse.PontosVantagemExport> pontosVantagem,
        List<ConfigExportResponse.RaridadeExport> raridades,
        List<ConfigExportResponse.TipoItemExport> tiposItem,
        List<ConfigExportResponse.ItemExport> itens,
        List<ConfigExportResponse.HabilidadeExport> habilidades,
        List<ConfigExportResponse.DificuldadeNpcExport> dificuldadesNpc,
        ConfigExportResponse.RegrasExport regras,
        List<ConfigExportResponse.MoedaExport> moedas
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
                raridades, tiposItem, itens, habilidades, dificuldadesNpc, regras, null);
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
                raridades, tiposItem, itens, habilidades, dificuldadesNpc, null, null);
    }
}
