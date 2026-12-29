package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * O único que decide que item do catálogo está escondido de quem pede. Só há o que esconder com a
 * regra "jogador vê os itens que só o Mestre dá" desligada: aí o jogador não vê o item de raridade
 * fechada nem o que só o Mestre entrega, a não ser que seja equipamento inicial de classe ou raça
 * do jogo, ou que uma ficha dele no jogo (companheiro incluído) o tenha. Mestre e ADMIN veem tudo.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VisibilidadeDeItens {

    private final ItemConfigRepository itemRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final AuthorizationService authorizationService;

    /** Os ids escondidos de quem pede. */
    public Set<Long> escondidos(Long jogoId) {
        if (partesDoJogoService.doJogo(jogoId).jogadorVeItensDoMestre()
                || authorizationService.isMestreNoJogo(jogoId)) {
            return Set.of();
        }
        Set<Long> escondidos = escondiveis(jogoId);
        escondidos.removeAll(queTem(jogoId, escondidos));
        return escondidos;
    }

    /**
     * Os que seriam escondidos e o jogador conhece por ter, em ordem crescente; vazio com a regra em
     * sim. Quem chama já sabe que não é o Mestre.
     */
    public List<Long> conhecidos(Long jogoId) {
        if (partesDoJogoService.doJogo(jogoId).jogadorVeItensDoMestre()) {
            return List.of();
        }
        return queTem(jogoId, escondiveis(jogoId)).stream().sorted().toList();
    }

    /** Para o jogador que conhece {@code conhecidos}, num jogo com a regra desligada. */
    public Set<Long> escondidosDoJogador(Long jogoId, Collection<Long> conhecidos) {
        Set<Long> escondidos = escondiveis(jogoId);
        escondidos.removeAll(conhecidos);
        return escondidos;
    }

    /** O item escondido responde como o que não existe. */
    public void exigirVisivel(Long itemId) {
        itemRepository.findById(itemId).ifPresent(item -> {
            // O item comum, quase todos, não paga a leitura do catálogo
            if (soOMestreDa(item) && escondidos(item.getJogo().getId()).contains(itemId)) {
                throw new ResourceNotFoundException("ItemConfig", itemId);
            }
        });
    }

    /** O que o jogador não vê por si, igual para todos os jogadores do jogo. */
    private Set<Long> escondiveis(Long jogoId) {
        Set<Long> ids = new HashSet<>();
        for (ItemConfig item : itemRepository.findComDadivas(jogoId)) {
            if (soOMestreDa(item)) {
                ids.add(item.getId());
            }
        }
        if (!ids.isEmpty()) {
            ids.removeAll(itemRepository.idsDoEquipamentoDeClasse(jogoId));
            ids.removeAll(itemRepository.idsDoEquipamentoDeRaca(jogoId));
        }
        return ids;
    }

    private static boolean soOMestreDa(ItemConfig item) {
        return item.getRaridade() != null && !item.getRaridade().isPodeJogadorAdicionar() || item.soOMestreEntrega();
    }

    private List<Long> queTem(Long jogoId, Set<Long> entre) {
        Long usuarioId = authorizationService.currentUserId();
        return usuarioId == null || entre.isEmpty()
                ? List.of()
                : itemRepository.idsNasFichasDe(jogoId, usuarioId, entre);
    }
}
