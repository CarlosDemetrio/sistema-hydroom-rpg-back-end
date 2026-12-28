package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.GameDefaultConfigProvider;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.CatalogoPadraoDeItens;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultItensProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AtualizacaoDeItensResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItensAtualizadosResultado;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse.Situacao;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItensDoPadraoResultado;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.MoedaConfigService;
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
 * Trazer não muda nada que já está no jogo; atualizar só mexe no item pronto que o Mestre não alterou.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ItensDoPadraoService {

    /** O catálogo está escrito em Prata: quanto ela vale na menor das moedas padrão. */
    private static final long PRATA_EM_BASE = MoedaConfigService.padrao(null).stream()
            .filter(m -> m.getNome().equals("Prata")).findFirst().orElseThrow().getValorBase();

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
    private final EfeitosSemAlvo efeitosSemAlvo;
    private final Eventos eventos;
    private final RecalculoFichasService recalculoFichas;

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
        Map<String, ItemConfigDefault> catalogo = catalogo();
        recusarDesconhecidos(nomes, catalogo);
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

    public AtualizacaoDeItensResponse previaDaAtualizacao(Long jogoId) {
        Jogo jogo = jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        MontagemDeItem.Alvos alvos = alvos(jogoId);
        Map<String, ItemConfig> doJogo = itensAtivos(jogoId);
        Map<String, ItemConfigDefault> anteriores = anteriores();
        Set<String> apagados = apagados("item_configs", jogoId).keySet();

        List<AtualizacaoDeItensResponse.Item> itens = new ArrayList<>();
        int novos = 0;
        for (ItemConfigDefault dto : padrao.getDefaultItens()) {
            ItemConfig item = doJogo.get(chave(dto.nome()));
            if (item == null) {
                novos += apagados.contains(chave(dto.nome())) ? 0 : 1;
                continue;
            }
            Comparacao comparacao = comparar(jogo, item, dto, anteriores.get(dto.nome()), alvos);
            if (comparacao == null) {
                continue;
            }
            List<String> entra = List.of();
            List<String> sai = List.of();
            if (comparacao.situacao() == AtualizacaoDeItensResponse.Situacao.ATUALIZA) {
                entra = soNoPrimeiro(comparacao.novo().getEfeitos(), item.getEfeitos());
                sai = soNoPrimeiro(item.getEfeitos(), comparacao.novo().getEfeitos());
            }
            boolean atualiza = comparacao.situacao() == AtualizacaoDeItensResponse.Situacao.ATUALIZA;
            itens.add(new AtualizacaoDeItensResponse.Item(item.getId(), dto.nome(), item.getTipo().getNome(),
                    item.getRaridade().getNome(), item.getIcone(), comparacao.situacao(), entra, sai,
                    atualiza ? dto.descricao() : null, atualiza ? comparacao.avisos() : List.of()));
        }
        return new AtualizacaoDeItensResponse(itens, novos);
    }

    @Transactional
    public ItensAtualizadosResultado atualizar(Long jogoId, List<String> nomes) {
        Jogo jogo = jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        Map<String, ItemConfigDefault> catalogo = catalogo();
        recusarDesconhecidos(nomes, catalogo);
        MontagemDeItem.Alvos alvos = alvos(jogoId);
        Map<String, ItemConfig> doJogo = itensAtivos(jogoId);
        Map<String, ItemConfigDefault> anteriores = anteriores();

        int atualizados = 0;
        int ignorados = 0;
        List<String> avisos = new ArrayList<>();
        for (String nome : nomes.stream().distinct().toList()) {
            ItemConfig item = doJogo.get(chave(nome));
            Comparacao comparacao = item == null ? null
                    : comparar(jogo, item, catalogo.get(nome), anteriores.get(nome), alvos);
            if (comparacao == null || comparacao.situacao() != AtualizacaoDeItensResponse.Situacao.ATUALIZA) {
                ignorados++;
                continue;
            }
            item.setDescricao(comparacao.novo().getDescricao());
            item.getEfeitos().clear();
            comparacao.novo().getEfeitos().forEach(e -> {
                e.setItemConfig(item);
                item.getEfeitos().add(e);
            });
            comparacao.avisos().forEach(aviso -> avisos.add(nome + ": " + aviso));
            atualizados++;
        }
        if (atualizados > 0) {
            atualizarRaridades(jogoId);
            recalculoFichas.recalcular(jogoId);
            eventos.regras(jogoId);
        }
        return new ItensAtualizadosResultado(atualizados, ignorados, avisos);
    }

    private void atualizarRaridades(Long jogoId) {
        Map<String, String> novas = padrao.getDefaultRaridades().stream()
                .collect(Collectors.toMap(r -> r.nome(), r -> r.descricao()));
        raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogoId).forEach(raridade -> {
            String antiga = DefaultItensProvider.DESCRICOES_ANTERIORES.get(raridade.getNome());
            if (antiga != null && antiga.equals(raridade.getDescricao())) {
                raridade.setDescricao(novas.get(raridade.getNome()));
            }
        });
    }

    private record Comparacao(AtualizacaoDeItensResponse.Situacao situacao, ItemConfig novo, List<String> avisos) {}

    /** Nulo quando não há o que mostrar: o catálogo não mudou este item, ou o jogo já está como o novo. */
    private Comparacao comparar(Jogo jogo, ItemConfig item, ItemConfigDefault novo, ItemConfigDefault anterior,
                                MontagemDeItem.Alvos alvos) {
        if (anterior == null) {
            return null;
        }
        // O nível que virou atributo não conta como mudança do Mestre: vale com o de antes ou com o de agora
        ItemConfigDefault trocado = new ItemConfigDefault(anterior.nome(), anterior.raridadeNome(),
                anterior.tipoNome(), anterior.peso(), anterior.valor(), anterior.duracaoPadrao(), novo.nivelMinimo(),
                anterior.propriedades(), anterior.ordemExibicao(), anterior.efeitos(), anterior.descricao(),
                anterior.icone(), novo.requisitos());
        if (anterior.equals(novo) || trocado.equals(novo)) {
            return null;
        }
        List<String> avisos = new ArrayList<>();
        ItemConfig esperado = montagem.item(jogo, novo, null, null, alvos, avisos);
        if (igual(item, novo, esperado)) {
            return null;
        }
        boolean intacto = Stream.of(anterior, trocado).anyMatch(de -> igual(item, de,
                montagem.item(jogo, de, null, null, alvos, new ArrayList<>())));
        return new Comparacao(intacto ? AtualizacaoDeItensResponse.Situacao.ATUALIZA
                : AtualizacaoDeItensResponse.Situacao.ALTERADO, esperado, avisos);
    }

    /** Preço, ordem, imagem e tags ficam de fora: são do Mestre e a atualização não mexe neles. */
    private static boolean igual(ItemConfig item, ItemConfigDefault dto, ItemConfig esperado) {
        return item.getTipo().getNome().equalsIgnoreCase(dto.tipoNome())
                && item.getRaridade().getNome().equalsIgnoreCase(dto.raridadeNome())
                && (item.getPeso() == null || esperado.getPeso() == null ? item.getPeso() == esperado.getPeso()
                        : item.getPeso().compareTo(esperado.getPeso()) == 0)
                && Objects.equals(item.getDuracaoPadrao(), esperado.getDuracaoPadrao())
                && item.getNivelMinimo() == esperado.getNivelMinimo()
                && Objects.equals(item.getPropriedades(), esperado.getPropriedades())
                && Objects.equals(descricao(item.getDescricao()), descricao(esperado.getDescricao()))
                && Objects.equals(item.getIcone(), esperado.getIcone())
                && contar(item.getRequisitos(), Requisito::de).equals(contar(esperado.getRequisitos(), Requisito::de))
                && contar(item.getEfeitos(), Efeito::de).equals(contar(esperado.getEfeitos(), Efeito::de));
    }

    /** A primeira versão do catálogo saiu com a frase mais curta. */
    private static String descricao(String texto) {
        return texto == null ? null
                : texto.replace("Some a vida na aba Sessão.", "Some os pontos à vida na aba Sessão.");
    }

    private record Requisito(TipoRequisito tipo, String alvo, Integer valorMinimo) {
        static Requisito de(ItemRequisito r) {
            return new Requisito(r.getTipo(), r.getAlvo(), r.getValorMinimo());
        }
    }

    private record Efeito(TipoItemEfeito tipo, Long atributo, Long aptidao, Long bonus, Integer valorFixo,
                          String formula, String descricaoEfeito, AlvoEfeito alvoFormula, String dadoNome,
                          Integer dadoFaces, Integer dadoQuantidade) {
        static Efeito de(ItemEfeito e) {
            return new Efeito(e.getTipoEfeito(),
                    e.getAtributoAlvo() == null ? null : e.getAtributoAlvo().getId(),
                    e.getAptidaoAlvo() == null ? null : e.getAptidaoAlvo().getId(),
                    e.getBonusAlvo() == null ? null : e.getBonusAlvo().getId(),
                    e.getValorFixo(), e.getFormula(), e.getDescricaoEfeito(), e.getAlvoFormula(),
                    e.getDadoNome(), e.getDadoFaces(), e.getDadoQuantidade());
        }
    }

    private static <T, R> Map<R, Long> contar(List<T> lista, Function<T, R> chave) {
        return lista.stream().collect(Collectors.groupingBy(chave, Collectors.counting()));
    }

    /** O texto dos efeitos de {@code a} que não têm par em {@code b}. */
    private static List<String> soNoPrimeiro(List<ItemEfeito> a, List<ItemEfeito> b) {
        Map<Efeito, Long> resto = new HashMap<>(contar(b, Efeito::de));
        List<String> textos = new ArrayList<>();
        for (ItemEfeito efeito : a) {
            Efeito chave = Efeito.de(efeito);
            if (resto.getOrDefault(chave, 0L) > 0) {
                resto.merge(chave, -1L, Long::sum);
            } else {
                textos.add(TextoEfeitoItem.descrever(efeito));
            }
        }
        return textos;
    }

    private Map<String, ItemConfig> itensAtivos(Long jogoId) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(i -> chave(i.getNome()), Function.identity(), (a, b) -> a));
    }

    private Map<String, ItemConfigDefault> catalogo() {
        return padrao.getDefaultItens().stream()
                .collect(Collectors.toMap(ItemConfigDefault::nome, Function.identity()));
    }

    private static Map<String, ItemConfigDefault> anteriores() {
        return CatalogoPadraoDeItens.itensAnteriores().stream()
                .collect(Collectors.toMap(ItemConfigDefault::nome, Function.identity()));
    }

    private static void recusarDesconhecidos(List<String> nomes, Map<String, ItemConfigDefault> catalogo) {
        List<String> desconhecidos = nomes.stream().filter(n -> !catalogo.containsKey(n)).distinct().toList();
        if (!desconhecidos.isEmpty()) {
            throw new ValidationException("Item fora do catálogo padrão: " + String.join(", ", desconhecidos));
        }
    }

    record Preco(Integer valor, String aviso) {}

    /** O preço do catálogo na moeda em que o jogo guarda os preços. */
    static Preco preco(ItemConfigDefault dto, MoedaConfig moeda) {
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
        List<String> avisos = efeitosSemAlvo.tirarDoItem(itemId).stream()
                .map(nome -> "Volta sem o bônus em " + nome + ": o jogo não tem mais esse alvo.")
                .toList();
        ativar("raridade_item_configs",
                "select raridade_id from item_configs where id = :id", itemId);
        ativar("tipo_item_configs", "select tipo_id from item_configs where id = :id", itemId);
        reativar(ItemConfig.class, "item_configs", itemId);
        return avisos;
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
