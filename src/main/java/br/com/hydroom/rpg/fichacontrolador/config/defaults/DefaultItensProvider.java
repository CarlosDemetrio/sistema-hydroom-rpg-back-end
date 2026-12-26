package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.RaridadeItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.TipoItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SubcategoriaItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DefaultItensProvider {

    public List<RaridadeItemConfigDefault> getRaridades() {
        return List.of(
            new RaridadeItemConfigDefault("Comum",      "#9d9d9d", 1, true,  0, 0, 0, 0, "Itens mundanos sem encantamento"),
            new RaridadeItemConfigDefault("Incomum",    "#1eff00", 2, false, 1, 1, 1, 1, "Levemente encantado ou de qualidade excepcional"),
            new RaridadeItemConfigDefault("Raro",       "#0070dd", 3, false, 1, 2, 1, 2, "Encantamento moderado, raramente encontrado"),
            new RaridadeItemConfigDefault("Muito Raro", "#a335ee", 4, false, 2, 3, 2, 3, "Encantamento poderoso, obra de artesão mestre"),
            new RaridadeItemConfigDefault("Épico",      "#ff8000", 5, false, 3, 4, 3, 4, "Artefato de grande poder, história própria"),
            new RaridadeItemConfigDefault("Lendário",   "#e6cc80", 6, false, 4, 5, 4, 5, "Um dos poucos existentes no mundo"),
            new RaridadeItemConfigDefault("Único",      "#e268a8", 7, false, 0, 0, 0, 0, "Criação única do Mestre, sem referência de custo")
        );
    }

    private final List<ItemConfigDefault> itens = CatalogoPadraoDeItens.ler().itens().stream()
            .map(i -> new ItemConfigDefault(i.nome(), i.raridade(), i.tipo(), i.peso(), i.valorEmPrata(),
                    i.duracaoPadrao(), i.nivelMinimo(), i.propriedades(), i.ordemExibicao(),
                    i.efeitos().stream().map(CatalogoPadraoDeItens.Efeito::paraDefault).toList(),
                    i.descricao(), i.icone(), i.requisitos()))
            .toList();

    public List<TipoItemConfigDefault> getTipos() {
        return List.of(
            new TipoItemConfigDefault("Espada Curta",            CategoriaItem.ARMA,       SubcategoriaItem.ESPADA,          false, 1),
            new TipoItemConfigDefault("Espada Longa",            CategoriaItem.ARMA,       SubcategoriaItem.ESPADA,          false, 2),
            new TipoItemConfigDefault("Espada Dupla",            CategoriaItem.ARMA,       SubcategoriaItem.ESPADA,          true,  3),
            new TipoItemConfigDefault("Arco Curto",              CategoriaItem.ARMA,       SubcategoriaItem.ARCO,            true,  4),
            new TipoItemConfigDefault("Arco Longo",              CategoriaItem.ARMA,       SubcategoriaItem.ARCO,            true,  5),
            new TipoItemConfigDefault("Adaga",                   CategoriaItem.ARMA,       SubcategoriaItem.ADAGA,           false, 6),
            new TipoItemConfigDefault("Machado de Batalha",      CategoriaItem.ARMA,       SubcategoriaItem.MACHADO,         false, 7),
            new TipoItemConfigDefault("Machado Grande",          CategoriaItem.ARMA,       SubcategoriaItem.MACHADO,         true,  8),
            new TipoItemConfigDefault("Martelo de Guerra",       CategoriaItem.ARMA,       SubcategoriaItem.MARTELO,         false, 9),
            new TipoItemConfigDefault("Cajado",                  CategoriaItem.ARMA,       SubcategoriaItem.CAJADO,          true,  10),
            new TipoItemConfigDefault("Lança",                   CategoriaItem.ARMA,       SubcategoriaItem.LANCA,           false, 11),
            new TipoItemConfigDefault("Armadura Leve",           CategoriaItem.ARMADURA,   SubcategoriaItem.ARMADURA_LEVE,   false, 12),
            new TipoItemConfigDefault("Armadura Média",          CategoriaItem.ARMADURA,   SubcategoriaItem.ARMADURA_MEDIA,  false, 13),
            new TipoItemConfigDefault("Armadura Pesada",         CategoriaItem.ARMADURA,   SubcategoriaItem.ARMADURA_PESADA, false, 14),
            new TipoItemConfigDefault("Escudo",                  CategoriaItem.ARMADURA,   SubcategoriaItem.ESCUDO,          false, 15),
            new TipoItemConfigDefault("Anel",                    CategoriaItem.ACESSORIO,  SubcategoriaItem.ANEL,            false, 16),
            new TipoItemConfigDefault("Amuleto",                 CategoriaItem.ACESSORIO,  SubcategoriaItem.AMULETO,         false, 17),
            new TipoItemConfigDefault("Poção",                   CategoriaItem.CONSUMIVEL, SubcategoriaItem.POCAO,           false, 18),
            new TipoItemConfigDefault("Munição",                 CategoriaItem.CONSUMIVEL, SubcategoriaItem.MUNICAO,         false, 19),
            new TipoItemConfigDefault("Equipamento de Aventura", CategoriaItem.AVENTURA,   SubcategoriaItem.OUTROS,          false, 20),
            new TipoItemConfigDefault("Martelo Grande",          CategoriaItem.ARMA,       SubcategoriaItem.MARTELO,         true, 21),
            new TipoItemConfigDefault("Arma de Haste",           CategoriaItem.ARMA,       SubcategoriaItem.LANCA,           true, 22),
            new TipoItemConfigDefault("Arma de Punho",           CategoriaItem.ARMA,       SubcategoriaItem.OUTROS,          false, 23),
            new TipoItemConfigDefault("Besta",                   CategoriaItem.ARMA,       SubcategoriaItem.BESTA,           false, 24),
            new TipoItemConfigDefault("Arma de Arremesso",       CategoriaItem.ARMA,       SubcategoriaItem.ARREMESSO,       false, 25),
            new TipoItemConfigDefault("Elmo",                    CategoriaItem.ARMADURA,   SubcategoriaItem.OUTROS,          false, 26),
            new TipoItemConfigDefault("Botas",                   CategoriaItem.ACESSORIO,  SubcategoriaItem.BOTAS,           false, 27),
            new TipoItemConfigDefault("Luvas",                   CategoriaItem.ACESSORIO,  SubcategoriaItem.LUVAS,           false, 28),
            new TipoItemConfigDefault("Capa",                    CategoriaItem.ACESSORIO,  SubcategoriaItem.CAPA,            false, 29),
            new TipoItemConfigDefault("Foco",                    CategoriaItem.FERRAMENTA, SubcategoriaItem.OUTROS,          false, 30),
            new TipoItemConfigDefault("Ferramenta",              CategoriaItem.FERRAMENTA, SubcategoriaItem.OUTROS,          false, 31),
            new TipoItemConfigDefault("Provisão",                CategoriaItem.CONSUMIVEL, SubcategoriaItem.OUTROS,          false, 32)
        );
    }

    public List<ItemConfigDefault> getItens() {
        return itens;
    }
}
