package br.com.hydroom.rpg.fichacontrolador.dto.request;

import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;

import java.util.Map;

/** Só muda o que veio. */
public record AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                         ModoCustoVantagem modoCustoVantagem,
                                         Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                         Boolean subirNivelRecupera, Integer dadoTeste,
                                         EvolucaoCompanheiro evolucaoCompanheiro,
                                         /* 0 tira o limite */
                                         Integer limiteCompanheiros, Boolean entradaComAprovacao,
                                         Boolean danoExcedenteContinua,
                                         EntregaHabilidade entregaHabilidade,
                                         Boolean jogadoresPassamItens,
                                         Boolean renascidoCumpreNivelDoItem,
                                         Boolean jogadorRedistribuiPontos, ModoPegarItem modoPegarItem,
                                         Boolean jogadorSomaDinheiro, Boolean jogadorCuraTudo,
                                         Boolean jogadorVeItensDoMestre, Boolean numeroSorteTravado) {

    public static AtualizarRegrasJogoRequest renascidoCumpreNivel(boolean ligada) {
        return new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null, null, null, null, null,
                null, null, null, ligada, null, null, null, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem,
                                      Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                      Boolean subirNivelRecupera, Integer dadoTeste,
                                      EvolucaoCompanheiro evolucaoCompanheiro, Integer limiteCompanheiros,
                                      Boolean entradaComAprovacao, Boolean danoExcedenteContinua,
                                      EntregaHabilidade entregaHabilidade) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem, atributoVidaId, atributoEssenciaId,
                atributoCargaId, subirNivelRecupera, dadoTeste, evolucaoCompanheiro, limiteCompanheiros,
                entradaComAprovacao, danoExcedenteContinua, entregaHabilidade, null, null,
                null, null, null, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem,
                                      Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                      Boolean subirNivelRecupera, Integer dadoTeste,
                                      EvolucaoCompanheiro evolucaoCompanheiro, Integer limiteCompanheiros,
                                      Boolean entradaComAprovacao) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem, atributoVidaId, atributoEssenciaId,
                atributoCargaId, subirNivelRecupera, dadoTeste, evolucaoCompanheiro, limiteCompanheiros,
                entradaComAprovacao, null, null, null, null,
                null, null, null, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem,
                                      Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                      Boolean subirNivelRecupera, Integer dadoTeste,
                                      EvolucaoCompanheiro evolucaoCompanheiro, Integer limiteCompanheiros) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem, atributoVidaId, atributoEssenciaId,
                atributoCargaId, subirNivelRecupera, dadoTeste, evolucaoCompanheiro, limiteCompanheiros, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem,
                                      Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                      Boolean subirNivelRecupera, Integer dadoTeste) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem,
                atributoVidaId, atributoEssenciaId, atributoCargaId, subirNivelRecupera, dadoTeste, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem,
                                      Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId,
                                      Boolean subirNivelRecupera) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem,
                atributoVidaId, atributoEssenciaId, atributoCargaId, subirNivelRecupera, null, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem,
                                      Long atributoVidaId, Long atributoEssenciaId, Long atributoCargaId) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem,
                atributoVidaId, atributoEssenciaId, atributoCargaId, null, null, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal,
                                      ModoCustoVantagem modoCustoVantagem) {
        this(partes, danoMembroAfetaVidaTotal, modoCustoVantagem, null, null, null, null, null, null, null, null);
    }

    public AtualizarRegrasJogoRequest(Map<ParteDoJogo, Boolean> partes, Boolean danoMembroAfetaVidaTotal) {
        this(partes, danoMembroAfetaVidaTotal, null, null, null, null, null, null, null, null, null);
    }
}
