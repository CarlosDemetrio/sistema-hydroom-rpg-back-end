package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.CatalogoPadraoDeItens;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ItemDoPadraoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseEquipamentoInicial;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.RacaEquipamentoInicial;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Troca, uma vez por jogo, o item único "Kit de Aventureiro" dos jogos antigos pelas peças, que se gastam uma
 * a uma. Só o item igual ao de fábrica; a linha com anotação, efeito próprio ou outro nome fica como está.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KitAntigoService {

    private static final String ANTIGO = "Kit de Aventureiro";
    /** Com e sem acento: as duas saíram de fábrica. */
    private static final Set<String> PROPRIEDADES = Set.of("mochila, ração 10 dias, corda, archote",
            "mochila, racao 10 dias, corda, archote");
    private static final String MOCHILA = "Mochila";
    private static final String RACAO = "Ração de Viagem";
    /** O que o item antigo prometia; o kit de jogo novo traz menos. */
    private static final int DIAS_DE_RACAO = 10;
    private static final List<String> CORDAS = List.of("Corda (15 m)", "Corda");
    private static final int QUANTIDADE_MAXIMA = 9999;

    private final JogoRepository jogoRepository;
    private final ItemConfigRepository itemRepository;
    private final FichaRepository fichaRepository;
    private final FichaItemRepository fichaItemRepository;
    private final ItensDoPadraoService itensDoPadrao;
    private final GameConfigInitializerService initializer;
    private final RecalculoFichasService recalculoFichas;
    private final Eventos eventos;

    @PersistenceContext
    private EntityManager entityManager;

    /** A linha nova do kit inicial que responde por uma peça. */
    private record LinhaNova(Long id, int quantidade) {}

    private record Antiga(OrigemKit origem, Long equipamentoId) {}

    /** Quantas linhas de ficha foram trocadas; zero se o jogo já tinha passado por aqui. */
    @Transactional
    public int trocar(Long jogoId) {
        if (jogoRepository.marcarKitAntigoTrocado(jogoId) == 0) {
            return 0;
        }
        ItemConfig antigo = catalogo(jogoId).get(ANTIGO);
        if (antigo == null || !deFabrica(antigo)) {
            return 0;
        }
        var kitDeFabrica = CatalogoPadraoDeItens.kitsDeAventureiro().stream()
                .filter(k -> k.nome().equals(ANTIGO)).findFirst().orElseThrow();
        criarOQueFalta(jogoId, kitDeFabrica);

        Map<String, ItemConfig> itens = catalogo(jogoId);
        // Peça que o Mestre apagou: trocar tiraria coisa da ficha, então fica tudo como está
        List<String> faltam = kitDeFabrica.pecas().stream().map(CatalogoPadraoDeItens.Linha::item)
                .filter(nome -> !itens.containsKey(nome)).toList();
        if (!faltam.isEmpty()) {
            log.warn("Jogo {}: kit antigo fica, o catálogo não tem {}", jogoId, faltam);
            return 0;
        }

        Map<Antiga, Map<Long, LinhaNova>> novasLinhas = trocarKitsIniciais(antigo, kitDeFabrica, itens);
        Map<ItemConfig, Integer> pecas = new LinkedHashMap<>();
        kitDeFabrica.pecas().forEach(l -> pecas.put(itens.get(l.item()),
                l.item().equals(RACAO) ? DIAS_DE_RACAO : l.quantidade()));
        CORDAS.stream().map(itens::get).filter(Objects::nonNull).findFirst().ifPresent(c -> pecas.put(c, 1));
        int trocadas = trocarNasFichas(antigo, pecas, novasLinhas);

        entityManager.flush();
        boolean saiu = semUso(antigo.getId());
        if (saiu) {
            antigo.delete();
            entityManager.flush();
        }
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        log.info("Jogo {}: {} linha(s) do kit antigo viraram peças; item antigo {}", jogoId, trocadas,
                saiu ? "saiu do catálogo" : "fica, ainda em uso");
        return trocadas;
    }

    private Map<String, ItemConfig> catalogo(Long jogoId) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(i -> i.getDeletedAt() == null)
                .collect(Collectors.toMap(ItemConfig::getNome, i -> i, (a, b) -> a));
    }

    private static boolean deFabrica(ItemConfig item) {
        return PROPRIEDADES.contains(item.getPropriedades())
                && item.getPeso().compareTo(new BigDecimal("12")) == 0
                && item.getDuracaoPadrao() == null
                && (item.getDescricao() == null || item.getDescricao().isBlank())
                && item.getEfeitos().isEmpty() && item.getRequisitos().isEmpty();
    }

    /** Jogo sem kit nenhum, nem apagado, ganha os de fábrica; os outros, só as peças da troca. */
    private void criarOQueFalta(Long jogoId, CatalogoPadraoDeItens.KitDeAventureiro kitDeFabrica) {
        boolean semKit = ((Number) entityManager.createNativeQuery("select count(*) from kit_config where jogo_id = ?1")
                .setParameter(1, jogoId).getSingleResult()).intValue() == 0;
        Set<String> nomes = (semKit ? CatalogoPadraoDeItens.kitsDeAventureiro() : List.of(kitDeFabrica)).stream()
                .flatMap(k -> k.pecas().stream()).map(CatalogoPadraoDeItens.Linha::item)
                .collect(Collectors.toSet());
        List<String> novos = itensDoPadrao.previa(jogoId).stream()
                .filter(i -> i.situacao() == ItemDoPadraoResponse.Situacao.NOVO && nomes.contains(i.nome()))
                .map(ItemDoPadraoResponse::nome)
                .toList();
        if (!novos.isEmpty()) {
            itensDoPadrao.acrescentar(jogoId, novos);
            entityManager.flush();
        }
        if (semKit) {
            initializer.createKitsDeAventureiro(jogoRepository.findById(jogoId).orElseThrow(), catalogo(jogoId));
        }
    }

    /**
     * A linha fixa do kit inicial de classe ou raça vira uma por peça, como no jogo novo. A que está num
     * grupo de escolha fica: várias peças virariam várias opções.
     */
    private Map<Antiga, Map<Long, LinhaNova>> trocarKitsIniciais(ItemConfig antigo,
            CatalogoPadraoDeItens.KitDeAventureiro kit, Map<String, ItemConfig> itens) {
        Map<Antiga, Map<Long, LinhaNova>> novas = new HashMap<>();
        for (ClasseEquipamentoInicial linha : entityManager.createQuery("select e from ClasseEquipamentoInicial e "
                        + "where e.itemConfig = :item and e.grupoEscolha is null", ClasseEquipamentoInicial.class)
                .setParameter("item", antigo).getResultList()) {
            Map<Long, LinhaNova> porItem = new HashMap<>();
            for (var peca : kit.pecas()) {
                ItemConfig item = itens.get(peca.item());
                int quantidade = peca.quantidade() * linha.getQuantidade();
                ClasseEquipamentoInicial igual = entityManager.createQuery("select e from ClasseEquipamentoInicial e "
                                + "where e.classe = :dono and e.itemConfig = :item and e.grupoEscolha is null",
                                ClasseEquipamentoInicial.class)
                        .setParameter("dono", linha.getClasse()).setParameter("item", item)
                        .getResultStream().findFirst().orElse(null);
                if (igual == null) {
                    igual = ClasseEquipamentoInicial.builder().classe(linha.getClasse()).itemConfig(item)
                            .obrigatorio(linha.isObrigatorio()).quantidade(quantidade).build();
                    entityManager.persist(igual);
                } else {
                    igual.setQuantidade(igual.getQuantidade() + quantidade);
                }
                porItem.put(item.getId(), new LinhaNova(igual.getId(), igual.getQuantidade()));
            }
            novas.put(new Antiga(OrigemKit.CLASSE, linha.getId()), porItem);
            linha.delete();
        }
        for (RacaEquipamentoInicial linha : entityManager.createQuery("select e from RacaEquipamentoInicial e "
                        + "where e.itemConfig = :item and e.grupoEscolha is null", RacaEquipamentoInicial.class)
                .setParameter("item", antigo).getResultList()) {
            Map<Long, LinhaNova> porItem = new HashMap<>();
            for (var peca : kit.pecas()) {
                ItemConfig item = itens.get(peca.item());
                int quantidade = peca.quantidade() * linha.getQuantidade();
                RacaEquipamentoInicial igual = entityManager.createQuery("select e from RacaEquipamentoInicial e "
                                + "where e.raca = :dono and e.itemConfig = :item and e.grupoEscolha is null",
                                RacaEquipamentoInicial.class)
                        .setParameter("dono", linha.getRaca()).setParameter("item", item)
                        .getResultStream().findFirst().orElse(null);
                if (igual == null) {
                    igual = RacaEquipamentoInicial.builder().raca(linha.getRaca()).itemConfig(item)
                            .obrigatorio(linha.isObrigatorio()).quantidade(quantidade).build();
                    entityManager.persist(igual);
                } else {
                    igual.setQuantidade(igual.getQuantidade() + quantidade);
                }
                porItem.put(item.getId(), new LinhaNova(igual.getId(), igual.getQuantidade()));
            }
            novas.put(new Antiga(OrigemKit.RACA, linha.getId()), porItem);
            linha.delete();
        }
        entityManager.flush();
        return novas;
    }

    private int trocarNasFichas(ItemConfig antigo, Map<ItemConfig, Integer> pecas,
                                Map<Antiga, Map<Long, LinhaNova>> novasLinhas) {
        // A trava vem antes de ler a mochila: o servidor já atende enquanto a carga roda
        entityManager.createQuery("select distinct i.ficha.id from FichaItem i where i.itemConfig = :item order by 1",
                        Long.class)
                .setParameter("item", antigo).getResultList()
                .forEach(fichaRepository::findByIdParaAlterar);
        List<FichaItem> kits = entityManager.createQuery(
                        "select i from FichaItem i join fetch i.ficha where i.itemConfig = :item order by i.id",
                        FichaItem.class)
                .setParameter("item", antigo).getResultList();
        int trocadas = 0;
        for (FichaItem velho : kits) {
            Ficha ficha = velho.getFicha();
            // No rascunho o assistente ainda apaga e refaz as linhas do kit inicial
            boolean assistenteTroca = ficha.getStatus() == FichaStatus.RASCUNHO
                    && !Boolean.TRUE.equals(ficha.getKitFechado());
            boolean doMestreOuDoJogador = !velho.getNome().equals(antigo.getNome())
                    || velho.getNotas() != null && !velho.getNotas().isBlank()
                    || !velho.getEfeitosProprios().isEmpty()
                    || !velho.getDadivas().isEmpty();
            if (doMestreOuDoJogador) {
                // Sem isto o assistente apagaria a linha, que saiu do kit da classe
                if (assistenteTroca && novasLinhas.containsKey(
                        new Antiga(velho.getOrigemKit(), velho.getKitEquipamentoId()))) {
                    velho.setOrigemKit(null);
                    velho.setKitEquipamentoId(null);
                }
                continue;
            }
            abrir(velho, pecas, assistenteTroca
                    ? novasLinhas.getOrDefault(new Antiga(velho.getOrigemKit(), velho.getKitEquipamentoId()), Map.of())
                    : Map.of(), assistenteTroca);
            velho.delete();
            trocadas++;
        }
        return trocadas;
    }

    private void abrir(FichaItem velho, Map<ItemConfig, Integer> pecas, Map<Long, LinhaNova> doAssistente,
                       boolean assistenteTroca) {
        Ficha ficha = velho.getFicha();
        List<FichaItem> mochila = new ArrayList<>(fichaItemRepository.findByFichaId(ficha.getId()));
        boolean equipar = velho.isEquipado()
                && mochila.stream().noneMatch(i -> i.isEquipado() && i.getNome().startsWith(MOCHILA));
        for (var peca : pecas.entrySet()) {
            ItemConfig item = peca.getKey();
            int resta = (int) Math.min((long) peca.getValue() * velho.getQuantidade(), QUANTIDADE_MAXIMA);
            if (resta <= 0) {
                continue;
            }
            // A parte que o assistente do rascunho reconhece; o que passa dela é item comum
            LinhaNova linhaNova = doAssistente.get(item.getId());
            if (linhaNova != null) {
                FichaItem doKit = mochila.stream()
                        .filter(i -> i.getOrigemKit() == velho.getOrigemKit()
                                && Objects.equals(i.getKitEquipamentoId(), linhaNova.id()))
                        .findFirst().orElse(null);
                int parte = Math.min(resta, linhaNova.quantidade() - (doKit == null ? 0 : doKit.getQuantidade()));
                if (parte > 0) {
                    if (doKit == null) {
                        doKit = nova(velho, item, parte);
                        doKit.setOrigemKit(velho.getOrigemKit());
                        doKit.setKitEquipamentoId(linhaNova.id());
                        mochila.add(fichaItemRepository.save(doKit));
                    } else {
                        doKit.setQuantidade(doKit.getQuantidade() + parte);
                    }
                    if (equipar && item.getNome().equals(MOCHILA)) {
                        doKit.setEquipado(true);
                        equipar = false;
                    }
                    resta -= parte;
                }
            }
            if (resta > 0 && equipar && item.getNome().equals(MOCHILA)) {
                FichaItem emUso = nova(velho, item, 1);
                emUso.setEquipado(true);
                mochila.add(fichaItemRepository.save(emUso));
                equipar = false;
                resta--;
            }
            if (resta <= 0) {
                continue;
            }
            int sobra = resta;
            FichaItem igual = mochila.stream()
                    .filter(i -> aceitaSomar(i, item, sobra, assistenteTroca))
                    .findFirst().orElse(null);
            if (igual != null) {
                igual.setQuantidade(igual.getQuantidade() + sobra);
            } else {
                mochila.add(fichaItemRepository.save(nova(velho, item, sobra)));
            }
        }
        fichaItemRepository.flush();
    }

    private static FichaItem nova(FichaItem velho, ItemConfig item, int quantidade) {
        return FichaItem.builder()
                .ficha(velho.getFicha())
                .itemConfig(item)
                .nome(item.getNome())
                .quantidade(quantidade)
                .duracaoAtual(item.getDuracaoPadrao())
                .adicionadoPor(velho.getAdicionadoPor())
                .build();
    }

    /** As regras de abrir um kit: não passa por cima de anotação, desgaste nem efeito próprio. */
    private static boolean aceitaSomar(FichaItem linha, ItemConfig item, int quantidade, boolean assistenteTroca) {
        return linha.getDeletedAt() == null
                && linha.getItemConfig() != null
                && linha.getItemConfig().getId().equals(item.getId())
                && !linha.isEquipado()
                && linha.getQuantidade() <= QUANTIDADE_MAXIMA - quantidade
                && (linha.getOrigemKit() == null || !assistenteTroca)
                && (linha.getNotas() == null || linha.getNotas().isBlank())
                && Objects.equals(linha.getDuracaoAtual(), item.getDuracaoPadrao())
                && linha.getEfeitosProprios().isEmpty()
                && linha.getDadivas().isEmpty();
    }

    /** Conta também o gasto que ainda se desfaz: a linha volta apontando para o item. */
    private boolean semUso(Long itemId) {
        return Stream.of(
                        "select count(*) from ficha_itens i join fichas f on f.id = i.ficha_id "
                                + "where i.item_config_id = ?1 and i.deleted_at is null and f.deleted_at is null",
                        "select count(*) from ficha_item_movimentos m join ficha_itens i on i.id = m.item_id "
                                + "where i.item_config_id = ?1 and m.tipo = 'GASTOU' and m.desfeito = false",
                        "select count(*) from classe_equipamentos_iniciais where item_config_id = ?1 "
                                + "and deleted_at is null",
                        "select count(*) from raca_equipamentos_iniciais where item_config_id = ?1 "
                                + "and deleted_at is null",
                        "select count(*) from kit_item where item_config_id = ?1")
                .allMatch(sql -> ((Number) entityManager.createNativeQuery(sql)
                        .setParameter(1, itemId).getSingleResult()).intValue() == 0);
    }
}
