package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.*;

import java.util.List;
import java.util.Map;

/** Todas as regras de um jogo, para a tela guardar no aparelho. */
public record PacoteRegrasResponse(
        Long versao,
        String papel,
        List<AtributoResponse> atributos,
        List<TipoAptidaoResponse> tiposAptidao,
        List<AptidaoResponse> aptidoes,
        List<BonusResponse> bonus,
        List<MembroCorpoResponse> membrosCorpo,
        List<ClasseResponse> classes,
        List<ClassePontosConfigResponse> classePontos,
        List<ClasseVantagemPreDefinidaResponse> classeVantagens,
        List<RacaResponse> racas,
        List<RacaPontosConfigResponse> racaPontos,
        List<RacaVantagemPreDefinidaResponse> racaVantagens,
        List<NivelResponse> niveis,
        List<PontosVantagemResponse> pontosVantagem,
        List<CategoriaVantagemResponse> categoriasVantagem,
        List<VantagemResponse> vantagens,
        List<GeneroResponse> generos,
        List<IndoleResponse> indoles,
        List<PresencaResponse> presencas,
        List<DadoProspeccaoResponse> dadosProspeccao,
        List<HabilidadeConfigResponse> habilidades,
        ModoCustoVantagem modoCustoVantagem,
        Long atributoVidaId,
        Long atributoEssenciaId,
        Long atributoCargaId,
        boolean subirNivelRecupera,
        List<ItemConfigResumoResponse> itens,
        List<RaridadeItemConfigResponse> raridadesItem,
        List<TipoItemConfigResponse> tiposItem,
        List<MoedaConfigResponse> moedas,
        List<CondicaoResponse> condicoes,
        /** Nulo para o Jogador. */
        List<NpcDificuldadeConfigResponse> npcDificuldades,
        List<ClasseEquipamentoInicialResponse> classeEquipamentos,
        List<RacaEquipamentoInicialResponse> racaEquipamentos,
        Map<Long, List<DinheiroInicialResponse>> classeDinheiro,
        Map<Long, List<DinheiroInicialResponse>> racaDinheiro,
        RegrasJogoResponse regras,
        List<FaixaCargaResponse> faixasCarga,
        br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro evolucaoCompanheiro,
        Integer limiteCompanheiros,
        List<BadalarResponse> badalares
) {}
