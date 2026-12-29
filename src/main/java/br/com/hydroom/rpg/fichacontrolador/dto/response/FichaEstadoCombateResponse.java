package br.com.hydroom.rpg.fichacontrolador.dto.response;

import br.com.hydroom.rpg.fichacontrolador.model.enums.PosicaoNoCorpo;
import java.util.List;

/**
 * Estado de combate de uma ficha: vida, essência e dano por membro do corpo.
 *
 * <p>Fonte autoritativa para a aba Sessão do frontend — retorna os valores
 * persistidos sem recalcular atributos derivados.</p>
 */
public record FichaEstadoCombateResponse(
        int vidaAtual,
        int vidaTotal,
        /** Nulos quando a essência está desligada no jogo. */
        Integer essenciaAtual,
        Integer essenciaTotal,
        List<MembroEstadoResponse> membros,
        /** Pode escrever na ficha e ela não está morta nem abandonada. */
        boolean podeEditar,
        /** Contador de restaurações da ficha: só cresce; nulo se nunca foi restaurada. */
        Integer restauracaoId,
        /** Um por nome de dado. */
        List<DadoVantagemResponse> dados,
        /** Nulo com Peso e carga desligada. */
        CargaResponse carga,
        /** Consumíveis, munição e itens sem catálogo, inclusive os zerados; vazio em rascunho. */
        List<ItemEstadoResponse> itens,
        /** Com os valores do cadastro nas da lista; vazio com Habilidades desligadas. */
        List<HabilidadeEstadoResponse> habilidades,
        List<FichaCondicaoResponse> condicoes,
        List<CondicaoAplicavelResponse> aplicaveis,
        /** Mestre sempre; jogador, se as regras do jogo deixam. */
        boolean podeCurarTudo,
        /** Ids de aptidaoConfig, na ordem das linhas da ficha. */
        List<Long> aptidoesFavoritas
) {

    public record HabilidadeEstadoResponse(Long id, String nome, String danoEfeito, String descricao,
                                           Integer custoEssencia,
            /* Itens equipados que dão a habilidade; vazia no resto */
            List<String> pelosItens) {}

    public record ItemEstadoResponse(Long id, String nome, int quantidade) {}

    public record MembroEstadoResponse(
            Long membroCorpoConfigId,
            String nome,
            int vida,
            int danoRecebido,
            int vidaRestante,
            boolean perdido,
            /* A efetiva: a gravada ou a do nome */
            PosicaoNoCorpo posicao
    ) {}
}
