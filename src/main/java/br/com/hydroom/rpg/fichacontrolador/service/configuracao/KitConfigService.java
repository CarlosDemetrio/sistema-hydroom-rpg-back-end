package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.PecasDoKit;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.mapper.TextoOpcional;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitConfig;
import br.com.hydroom.rpg.fichacontrolador.model.KitItem;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.KitConfigRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Kits de aventureiro do jogo. As peças são gravadas junto com o kit. */
@Service
@Transactional(readOnly = true)
public class KitConfigService extends AbstractConfiguracaoService<KitConfig, KitConfigRepository> {

    public static final int MAXIMO_DE_PECAS = 40;
    public static final int MAXIMO_POR_PECA = 99;

    private final ItemConfigRepository itemRepository;

    public KitConfigService(KitConfigRepository repository, ItemConfigRepository itemRepository) {
        super(repository, "KitConfig");
        this.itemRepository = itemRepository;
    }

    @Override
    public List<KitConfig> listar(Long jogoId) {
        repository.itensDosKits(jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    @Override
    @Transactional
    public KitConfig criar(KitConfig kit) {
        if (kit.getOrdemExibicao() == 0) {
            kit.setOrdemExibicao(calcularProximaOrdemExibicao(kit.getJogo().getId(), "KitConfig"));
        }
        return super.criar(kit);
    }

    @Override
    protected void validarAntesCriar(KitConfig kit) {
        validarNome(kit.getJogo().getId(), kit.getNome());
        kit.setPecas(conferir(kit.getPecas(), kit.getJogo().getId(), kit));
    }

    @Override
    protected void validarAntesAtualizar(KitConfig existente, KitConfig atualizado) {
        if (atualizado.getNome() != null && !existente.getNome().equalsIgnoreCase(atualizado.getNome())) {
            validarNome(existente.getJogo().getId(), atualizado.getNome());
        }
        if (atualizado.getPecas() != null) {
            atualizado.setPecas(conferir(atualizado.getPecas(), existente.getJogo().getId(), existente));
        }
    }

    @Override
    protected void atualizarCampos(KitConfig existente, KitConfig atualizado) {
        if (atualizado.getNome() != null) {
            existente.setNome(atualizado.getNome());
        }
        if (atualizado.getDescricao() != null) {
            existente.setDescricao(TextoOpcional.vazioApaga(atualizado.getDescricao()));
        }
        if (atualizado.getIcone() != null) {
            existente.setIcone(TextoOpcional.vazioApaga(atualizado.getIcone()));
        }
        if (atualizado.getOrdemExibicao() > 0) {
            existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        }
        if (atualizado.getPecas() != null) {
            substituir(existente, atualizado.getPecas());
        }
    }

    @Override
    protected void copiarSubRegistros(KitConfig restaurado, KitConfig nova) {
        // As linhas antigas já saíram do banco; a coleção do restaurado recebe só as novas
        restaurado.getPecas().clear();
        nova.getPecas().forEach(peca -> peca.setKit(restaurado));
        restaurado.getPecas().addAll(nova.getPecas());
    }

    private void validarNome(Long jogoId, String nome) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(jogoId, nome)) {
            throw new ConflictException("Já existe um kit com o nome '" + nome + "' neste jogo");
        }
    }

    /** De 1 a 40 peças do próprio jogo, sem repetir item, cada uma com 1 a 99. */
    private List<KitItem> conferir(List<KitItem> pecas, Long jogoId, KitConfig kit) {
        if (pecas == null || pecas.isEmpty() || pecas.size() > MAXIMO_DE_PECAS) {
            throw new ValidationException("O kit precisa ter de 1 a " + MAXIMO_DE_PECAS + " peças");
        }
        Set<Long> itens = new HashSet<>();
        List<KitItem> conferidas = new ArrayList<>();
        for (KitItem peca : pecas) {
            Long itemId = peca.getItemConfig().getId();
            ItemConfig item = itemRepository.findById(itemId).filter(doJogo(jogoId))
                    .orElseThrow(() -> new ResourceNotFoundException("ItemConfig", itemId));
            if (!itens.add(itemId)) {
                throw new ValidationException("O item '" + item.getNome() + "' aparece mais de uma vez no kit");
            }
            if (peca.getQuantidade() < 1 || peca.getQuantidade() > MAXIMO_POR_PECA) {
                throw new ValidationException("A quantidade vai de 1 a " + MAXIMO_POR_PECA);
            }
            conferidas.add(KitItem.builder().kit(kit).itemConfig(item).quantidade(peca.getQuantidade())
                    .ordem(conferidas.size() + 1).build());
        }
        return conferidas;
    }

    /** A linha do item que continua é reaproveitada: apagar e inserir de novo bateria na chave única. */
    private void substituir(KitConfig kit, List<KitItem> novas) {
        // Peça de item excluído por fora sai aqui, junto com as que o pedido tirou
        Map<Long, KitItem> atuais = PecasDoKit.comItem(kit).stream()
                .collect(Collectors.toMap(p -> p.getItemConfig().getId(), Function.identity()));
        List<KitItem> finais = novas.stream().map(nova -> {
            KitItem atual = atuais.get(nova.getItemConfig().getId());
            if (atual == null) {
                nova.setKit(kit);
                return nova;
            }
            atual.setQuantidade(nova.getQuantidade());
            atual.setOrdem(nova.getOrdem());
            return atual;
        }).toList();
        kit.getPecas().clear();
        kit.getPecas().addAll(finais);
    }
}
