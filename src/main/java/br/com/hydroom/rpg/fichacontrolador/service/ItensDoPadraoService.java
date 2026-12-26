package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.GameDefaultConfigProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse.Situacao;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItensDoPadraoResultado;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Itens do catálogo padrão para um jogo que já existe: o Mestre vê o que falta e escolhe o que entra.
 * Nada que já está no jogo muda.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ItensDoPadraoService {

    /** O catálogo está em Prata, que vale 100 na menor moeda padrão. */
    private static final long PRATA_EM_BASE = 100;

    private final JogoRepository jogoRepository;
    private final ItemConfigRepository itemRepository;
    private final RaridadeItemConfigRepository raridadeRepository;
    private final TipoItemConfigRepository tipoRepository;
    private final MoedaConfigRepository moedaRepository;
    private final BonusConfigRepository bonusRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final ConfiguracaoAptidaoRepository aptidaoRepository;
    private final GameDefaultConfigProvider padrao;
    private final MontagemDeItem montagem;
    private final Eventos eventos;

    @PersistenceContext
    private EntityManager entityManager;

    public List<ItemDoPadraoResponse> previa(Long jogoId) {
        Jogo jogo = jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        Set<String> ativos = nomesAtivos(jogoId);
        Map<String, Long> apagados = apagados("item_configs", jogoId);
        MoedaConfig moeda = moedaDosPrecos(jogoId);
        MontagemDeItem.Alvos alvos = alvos(jogoId);
        Set<String> raridades = nomesComApagados("raridade_item_configs", jogoId,
                raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream().map(RaridadeItemConfig::getNome));
        Set<String> tipos = nomesComApagados("tipo_item_configs", jogoId,
                tipoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream().map(TipoItemConfig::getNome));

        return padrao.getDefaultItens().stream().map(dto -> {
            String chave = chave(dto.nome());
            Situacao situacao = ativos.contains(chave) ? Situacao.JA_EXISTE
                    : apagados.containsKey(chave) ? Situacao.APAGADO : Situacao.NOVO;
            List<String> avisos = new ArrayList<>();
            Preco preco = preco(dto, moeda);
            if (situacao == Situacao.NOVO) {
                if (!raridades.contains(chave(dto.raridadeNome()))) {
                    avisos.add("Cria a raridade " + dto.raridadeNome() + ".");
                }
                if (!tipos.contains(chave(dto.tipoNome()))) {
                    avisos.add("Cria o tipo " + dto.tipoNome() + ".");
                }
                // Só para colher os avisos: nada é gravado
                montagem.item(jogo, dto, null, null, alvos, avisos);
                if (preco.aviso() != null) {
                    avisos.add(preco.aviso());
                }
            }
            return new ItemDoPadraoResponse(dto.nome(), dto.tipoNome(), dto.raridadeNome(), dto.descricao(),
                    dto.icone(), dto.peso(), preco.valor(), moeda == null ? null : moeda.getNome(), situacao,
                    avisos);
        }).toList();
    }

    @Transactional
    public ItensDoPadraoResultado acrescentar(Long jogoId, List<String> nomes) {
        // Dois pedidos ao mesmo tempo: o segundo espera e encontra os itens já criados
        Jogo jogo = jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        Map<String, ItemConfigDefault> catalogo = padrao.getDefaultItens().stream()
                .collect(Collectors.toMap(ItemConfigDefault::nome, Function.identity()));
        List<String> desconhecidos = nomes.stream().filter(n -> !catalogo.containsKey(n)).distinct().toList();
        if (!desconhecidos.isEmpty()) {
            throw new ValidationException("Item fora do catálogo padrão: " + String.join(", ", desconhecidos));
        }
        List<ItemConfigDefault> pedidos = nomes.stream().distinct().map(catalogo::get)
                .sorted(Comparator.comparingInt(ItemConfigDefault::ordemExibicao)).toList();

        Set<String> ativos = nomesAtivos(jogoId);
        Map<String, Long> apagados = apagados("item_configs", jogoId);
        MoedaConfig moeda = moedaDosPrecos(jogoId);
        MontagemDeItem.Alvos alvos = alvos(jogoId);
        int ordem = itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .mapToInt(ItemConfig::getOrdemExibicao).max().orElse(0);

        Map<String, RaridadeItemConfig> raridades = new HashMap<>();
        Map<String, TipoItemConfig> tipos = new HashMap<>();
        int criados = 0;
        int restaurados = 0;
        int ignorados = 0;
        List<String> avisos = new ArrayList<>();
        for (ItemConfigDefault dto : pedidos) {
            String chave = chave(dto.nome());
            if (ativos.contains(chave)) {
                ignorados++;
            } else if (apagados.containsKey(chave)) {
                restaurar(apagados.get(chave)).forEach(aviso -> avisos.add(dto.nome() + ": " + aviso));
                restaurados++;
            } else {
                RaridadeItemConfig raridade = raridades.computeIfAbsent(dto.raridadeNome(), n -> raridade(jogo, n));
                TipoItemConfig tipo = tipos.computeIfAbsent(dto.tipoNome(), n -> tipo(jogo, n));
                List<String> doItem = new ArrayList<>();
                ItemConfig item = montagem.item(jogo, dto, raridade, tipo, alvos, doItem);
                Preco preco = preco(dto, moeda);
                item.setValor(preco.valor());
                item.setOrdemExibicao(++ordem);
                if (preco.aviso() != null) {
                    doItem.add(preco.aviso());
                }
                itemRepository.save(item);
                doItem.forEach(aviso -> avisos.add(dto.nome() + ": " + aviso));
                criados++;
            }
        }
        if (criados + restaurados > 0) {
            eventos.regras(jogoId);
        }
        return new ItensDoPadraoResultado(criados, restaurados, ignorados, avisos);
    }

    private record Preco(Integer valor, String aviso) {}

    private static Preco preco(ItemConfigDefault dto, MoedaConfig moeda) {
        if (dto.valor() == null) {
            return new Preco(null, null);
        }
        if (moeda == null || moeda.getValorBase() == null) {
            return new Preco(null, "Sem moeda de preço no jogo");
        }
        long emBase = dto.valor() * PRATA_EM_BASE;
        long base = moeda.getValorBase();
        long valor = Math.max(1, emBase / base + (emBase % base == 0 ? 0 : 1));
        if (valor > Integer.MAX_VALUE) {
            throw new ValidationException("O preço do item '" + dto.nome() + "' passa do limite.");
        }
        return new Preco((int) valor, valor * base == emBase ? null
                : "Preço arredondado para " + valor + " " + moeda.getNome() + ".");
    }

    private MoedaConfig moedaDosPrecos(Long jogoId) {
        return moedaRepository.findByJogoIdOrderByOrdemExibicaoAscIdAsc(jogoId).stream()
                .filter(MoedaConfig::isPrecoCatalogo).findFirst().orElse(null);
    }

    private MontagemDeItem.Alvos alvos(Long jogoId) {
        return new MontagemDeItem.Alvos(
                bonusRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                        .collect(Collectors.toMap(BonusConfig::getNome, Function.identity(), (a, b) -> a)),
                atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                        .collect(Collectors.toMap(AtributoConfig::getAbreviacao, Function.identity(), (a, b) -> a)),
                aptidaoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                        .collect(Collectors.toMap(AptidaoConfig::getNome, Function.identity(), (a, b) -> a)));
    }

    /** Excluído conta como existente: ele volta em vez de ser criado. */
    private Set<String> nomesComApagados(String tabela, Long jogoId, Stream<String> ativos) {
        Set<String> nomes = new HashSet<>(apagados(tabela, jogoId).keySet());
        ativos.forEach(nome -> nomes.add(chave(nome)));
        return nomes;
    }

    private Set<String> nomesAtivos(Long jogoId) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(i -> chave(i.getNome())).collect(Collectors.toSet());
    }

    /** O do jogo com esse nome; excluído volta como estava; senão é criado com os dados do padrão. */
    private RaridadeItemConfig raridade(Jogo jogo, String nome) {
        return raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(r -> r.getNome().equalsIgnoreCase(nome)).findFirst()
                .or(() -> Optional.ofNullable(apagados("raridade_item_configs", jogo.getId()).get(chave(nome)))
                        .map(id -> reativar(RaridadeItemConfig.class, "raridade_item_configs", id)))
                .orElseGet(() -> raridadeRepository.save(montagem.raridade(jogo, padrao.getDefaultRaridades().stream()
                        .filter(r -> r.nome().equals(nome)).findFirst().orElseThrow())));
    }

    private TipoItemConfig tipo(Jogo jogo, String nome) {
        return tipoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(t -> t.getNome().equalsIgnoreCase(nome)).findFirst()
                .or(() -> Optional.ofNullable(apagados("tipo_item_configs", jogo.getId()).get(chave(nome)))
                        .map(id -> reativar(TipoItemConfig.class, "tipo_item_configs", id)))
                .orElseGet(() -> tipoRepository.save(montagem.tipo(jogo, padrao.getDefaultTipos().stream()
                        .filter(t -> t.nome().equals(nome)).findFirst().orElseThrow())));
    }

    /**
     * O item volta como estava, com a raridade e o tipo que ele já tinha. O efeito cujo alvo foi excluído
     * nesse meio-tempo sai, com aviso: apontando para nada, ele derrubaria a mochila de quem tem o item.
     */
    private List<String> restaurar(Long itemId) {
        List<String> avisos = new ArrayList<>();
        semAlvo("atributo_alvo_id", "atributo_config", itemId, avisos);
        semAlvo("bonus_alvo_id", "bonus_config", itemId, avisos);
        semAlvo("aptidao_alvo_id", "aptidao_config", itemId, avisos);
        ativar("raridade_item_configs",
                "select raridade_id from item_configs where id = :id", itemId);
        ativar("tipo_item_configs", "select tipo_id from item_configs where id = :id", itemId);
        reativar(ItemConfig.class, "item_configs", itemId);
        return avisos;
    }

    @SuppressWarnings("unchecked")
    private void semAlvo(String coluna, String tabela, Long itemId, List<String> avisos) {
        List<Object[]> efeitos = entityManager.createNativeQuery("select e.id, a.nome from item_efeitos e join "
                        + tabela + " a on a.id = e." + coluna + " where e.item_config_id = :id and a.deleted_at is not null")
                .setParameter("id", itemId)
                .getResultList();
        for (Object[] efeito : efeitos) {
            entityManager.createNativeQuery("delete from item_efeitos where id = :id")
                    .setParameter("id", ((Number) efeito[0]).longValue())
                    .executeUpdate();
            avisos.add("Volta sem o bônus em " + efeito[1] + ": o jogo não tem mais esse alvo.");
        }
    }

    private void ativar(String tabela, String consulta, Long itemId) {
        entityManager.createNativeQuery("update " + tabela + " set deleted_at = null where id in (" + consulta + ")")
                .setParameter("id", itemId)
                .executeUpdate();
    }

    private <T> T reativar(Class<T> tipo, String tabela, Long id) {
        entityManager.createNativeQuery("update " + tabela + " set deleted_at = null where id = :id")
                .setParameter("id", id)
                .executeUpdate();
        return entityManager.find(tipo, id);
    }

    /** Excluídos do jogo por nome. SQL nativo porque o filtro das entidades os esconde; a tabela vem do código. */
    @SuppressWarnings("unchecked")
    private Map<String, Long> apagados(String tabela, Long jogoId) {
        List<Object[]> linhas = entityManager.createNativeQuery("select id, nome from " + tabela
                        + " where jogo_id = :jogoId and deleted_at is not null order by id")
                .setParameter("jogoId", jogoId)
                .getResultList();
        Map<String, Long> porNome = new HashMap<>();
        linhas.forEach(l -> porNome.putIfAbsent(chave((String) l[1]), ((Number) l[0]).longValue()));
        return porNome;
    }

    private static String chave(String nome) {
        return nome.toLowerCase(Locale.ROOT);
    }
}
