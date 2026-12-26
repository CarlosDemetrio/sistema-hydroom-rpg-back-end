package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseEquipamentoInicialRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaItemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaEquipamentoInicialRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Entrega no rascunho os itens do kit inicial da classe e da raça. A chave de um item entregue é
 * {@code (origemKit, kitEquipamentoId)}; item sem origem é do Mestre ou do jogador e não é tocado.
 *
 * <p>Não depende do {@link FichaService}, que o chama.</p>
 */
@Service
@Transactional
@RequiredArgsConstructor
public class KitInicialService {

    private final ClasseEquipamentoInicialRepository classeKitRepository;
    private final RacaEquipamentoInicialRepository racaKitRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final FichaItemRepository fichaItemRepository;
    private final AvaliadorRequisitosItem avaliador;
    private final PartesDoJogoService partesDoJogoService;
    private final DinheiroDoKit dinheiroDoKit;

    public record Chave(OrigemKit origem, Long equipamentoId) {}

    public record Linha(Chave chave, String origemNome, ItemConfig item, Integer grupo, int quantidade) {
        public boolean fixa() {
            return grupo == null;
        }
    }

    public record Grupo(OrigemKit origem, String origemNome, Integer numero, List<Linha> opcoes) {}

    public record Kit(List<Linha> fixos, List<Grupo> grupos) {
        public boolean vazio() {
            return fixos.isEmpty() && grupos.isEmpty();
        }
    }

    /** O kit da classe e da raça atuais. Grupo com uma opção só conta como fixo. */
    public Kit kit(Ficha ficha) {
        if (Boolean.TRUE.equals(ficha.getKitFechado())) {
            return new Kit(List.of(), List.of());
        }
        List<Linha> fixos = new ArrayList<>();
        List<Grupo> grupos = new ArrayList<>();
        // Classe ou raça excluída não dá kit; só o id é lido antes, o resto da referência lançaria
        if (ficha.getClasse() != null && classeRepository.existsById(ficha.getClasse().getId())) {
            separar(classeKitRepository.findDoKit(ficha.getClasse().getId()).stream()
                    .filter(c -> c.isObrigatorio() || c.getGrupoEscolha() != null)
                    .map(c -> new Linha(new Chave(OrigemKit.CLASSE, c.getId()), ficha.getClasse().getNome(),
                            c.getItemConfig(), c.isObrigatorio() ? null : c.getGrupoEscolha(), c.getQuantidade()))
                    .toList(), fixos, grupos);
        }
        if (ficha.getRaca() != null && racaRepository.existsById(ficha.getRaca().getId())) {
            separar(racaKitRepository.findDoKit(ficha.getRaca().getId()).stream()
                    .filter(r -> r.isObrigatorio() || r.getGrupoEscolha() != null)
                    .map(r -> new Linha(new Chave(OrigemKit.RACA, r.getId()), ficha.getRaca().getNome(),
                            r.getItemConfig(), r.isObrigatorio() ? null : r.getGrupoEscolha(), r.getQuantidade()))
                    .toList(), fixos, grupos);
        }
        return new Kit(fixos, grupos);
    }

    private static void separar(List<Linha> linhas, List<Linha> fixos, List<Grupo> grupos) {
        linhas.stream().filter(Linha::fixa).forEach(fixos::add);
        linhas.stream().filter(l -> !l.fixa())
                .collect(Collectors.groupingBy(Linha::grupo, TreeMap::new, Collectors.toList()))
                .forEach((numero, opcoes) -> {
                    Linha primeira = opcoes.getFirst();
                    if (opcoes.size() == 1) {
                        fixos.add(primeira);
                    } else {
                        grupos.add(new Grupo(primeira.chave().origem(), primeira.origemNome(), numero, opcoes));
                    }
                });
    }

    /**
     * A opção marcada do grupo. Com mais de uma entregue (o Mestre juntou um fixo ao grupo), vale a
     * que entrou por último na ficha, que é a que o jogador escolheu.
     */
    public static Optional<Linha> escolhida(Grupo grupo, Set<Chave> marcadas, Map<Chave, FichaItem> entregues) {
        return grupo.opcoes().stream()
                .filter(o -> marcadas.contains(o.chave()))
                .max(Comparator.comparingLong(o -> entregues.containsKey(o.chave())
                        ? entregues.get(o.chave()).getId() : 0L));
    }

    private static Map<Chave, FichaItem> maisRecentes(List<FichaItem> itens) {
        return itens.stream().collect(Collectors.toMap(KitInicialService::chave, Function.identity(),
                (antigo, novo) -> novo, LinkedHashMap::new));
    }

    /** Os itens que o kit entregou e continuam na ficha, um por linha do kit. */
    public Map<Chave, FichaItem> entregues(Long fichaId) {
        return doKit(fichaId).stream()
                .collect(Collectors.toMap(KitInicialService::chave, Function.identity(), (a, b) -> a,
                        LinkedHashMap::new));
    }

    public List<FichaItem> doKit(Long fichaId) {
        return fichaItemRepository.findByFichaId(fichaId).stream()
                .filter(i -> i.getOrigemKit() != null)
                .sorted(Comparator.comparing(FichaItem::getId))
                .toList();
    }

    private static Chave chave(FichaItem item) {
        return new Chave(item.getOrigemKit(), item.getKitEquipamentoId());
    }

    /** @return se algum item entrou, saiu ou mudou de quantidade */
    public boolean reconciliar(Ficha ficha) {
        return reconciliar(ficha, null);
    }

    /**
     * Deixa o rascunho com os fixos e as escolhas, sem duplicar. Fora do rascunho, ou com o kit
     * fechado, não faz nada.
     *
     * @param escolhas uma por grupo; nulo mantém as que já foram feitas
     * @return se algum item entrou, saiu ou mudou de quantidade
     */
    public boolean reconciliar(Ficha ficha, Set<Chave> escolhas) {
        if (ficha.getStatus() != FichaStatus.RASCUNHO || Boolean.TRUE.equals(ficha.getKitFechado())) {
            return false;
        }
        Map<Chave, Linha> certos = new LinkedHashMap<>();
        List<FichaItem> atuais = doKit(ficha.getId());
        if (!Boolean.TRUE.equals(ficha.getKitPulado())) {
            Kit kit = kit(ficha);
            kit.fixos().forEach(l -> certos.put(l.chave(), l));
            Set<Chave> marcadas = escolhas != null ? escolhas
                    : atuais.stream().map(KitInicialService::chave).collect(Collectors.toSet());
            Map<Chave, FichaItem> porChave = maisRecentes(atuais);
            kit.grupos().forEach(g -> escolhida(g, marcadas, porChave)
                    .ifPresent(o -> certos.put(o.chave(), o)));
        }

        boolean mudou = false;
        Set<Chave> jaEntregues = new HashSet<>();
        for (FichaItem item : atuais) {
            Linha linha = certos.get(chave(item));
            if (linha == null || !jaEntregues.add(chave(item))) {
                item.delete();
                mudou = true;
            } else if (item.getQuantidade() != linha.quantidade()) {
                item.setQuantidade(linha.quantidade());
                mudou = true;
            }
        }
        for (Linha linha : certos.values()) {
            if (!jaEntregues.contains(linha.chave())) {
                fichaItemRepository.save(novo(ficha, linha));
                mudou = true;
            }
        }
        dinheiroDoKit.reconciliar(ficha);
        // O recálculo relê a ficha do banco: o que mudou aqui tem de estar gravado
        fichaItemRepository.flush();
        return mudou;
    }

    private static FichaItem novo(Ficha ficha, Linha linha) {
        String origem = "Kit da " + (linha.chave().origem() == OrigemKit.CLASSE ? "classe " : "raça ")
                + linha.origemNome();
        return FichaItem.builder()
                .ficha(ficha)
                .itemConfig(linha.item())
                .nome(linha.item().getNome())
                .quantidade(linha.quantidade())
                .duracaoAtual(linha.item().getDuracaoPadrao())
                .adicionadoPor(origem.substring(0, Math.min(origem.length(), 100)))
                .origemKit(linha.chave().origem())
                .kitEquipamentoId(linha.chave().equipamentoId())
                .build();
    }

    public static boolean equipavel(ItemConfig item) {
        return item.getTipo().getCategoria() != CategoriaItem.CONSUMIVEL;
    }

    /**
     * Desequipa o kit, recalcula e equipa os desejados que atendem aos requisitos nesse estado,
     * para a ordem não importar e nenhum item se habilitar com o próprio bônus.
     *
     * @return o retrato usado para decidir
     */
    public AvaliadorRequisitosItem.Situacao aplicarEquipados(Ficha ficha, Set<Chave> desejados, Runnable recalcular) {
        List<FichaItem> itens = doKit(ficha.getId());
        itens.forEach(i -> i.setEquipado(false));
        fichaItemRepository.flush();
        recalcular.run();

        AvaliadorRequisitosItem.Situacao situacao = avaliador.situacao(ficha, List.of());
        doKit(ficha.getId()).stream()
                .filter(i -> desejados.contains(chave(i)) && !quebrado(ficha, i))
                .filter(i -> i.getItemConfig() != null && equipavel(i.getItemConfig())
                        && situacao.motivos(i.getItemConfig()).isEmpty())
                .forEach(i -> i.setEquipado(true));
        fichaItemRepository.flush();
        recalcular.run();
        return situacao;
    }

    /** Com o desgaste desligado, item não quebra. */
    public boolean quebrado(Ficha ficha, FichaItem item) {
        return item.getDuracaoAtual() != null && item.getDuracaoAtual() == 0
                && partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.DURABILIDADE);
    }

    /** As chaves do kit que estão equipadas agora. */
    public Set<Chave> equipados(Long fichaId) {
        return doKit(fichaId).stream()
                .filter(FichaItem::isEquipado)
                .map(KitInicialService::chave)
                .collect(Collectors.toSet());
    }

    /** Grupos sem escolha; nenhum quando o kit foi pulado. */
    public List<Grupo> pendencias(Ficha ficha) {
        if (Boolean.TRUE.equals(ficha.getKitPulado())) {
            return List.of();
        }
        Set<Chave> entregues = entregues(ficha.getId()).keySet();
        return kit(ficha).grupos().stream()
                .filter(g -> g.opcoes().stream().noneMatch(o -> entregues.contains(o.chave())))
                .toList();
    }
}
