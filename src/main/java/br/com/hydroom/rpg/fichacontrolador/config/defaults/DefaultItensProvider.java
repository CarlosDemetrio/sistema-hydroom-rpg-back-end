package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.ItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.RaridadeItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.TipoItemConfigDefault;
import br.com.hydroom.rpg.fichacontrolador.model.enums.CategoriaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.SubcategoriaItem;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DefaultItensProvider {

    /** Descrições de fábrica de antes: a que o jogo ainda tiver igual a uma destas pode ser trocada. */
    public static final Map<String, String> DESCRICOES_ANTERIORES = Map.of(
            "Comum", "Itens mundanos sem encantamento",
            "Incomum", "Levemente encantado ou de qualidade excepcional",
            "Raro", "Encantamento moderado, raramente encontrado",
            "Muito Raro", "Encantamento poderoso, obra de artesão mestre",
            "Épico", "Artefato de grande poder, história própria",
            "Lendário", "Um dos poucos existentes no mundo",
            "Único", "Criação única do Mestre, sem referência de custo");

    public List<RaridadeItemConfigDefault> getRaridades() {
        return List.of(
            new RaridadeItemConfigDefault("Comum",      "#9d9d9d", 1, true,  0, 0, 0, 0, "Peça sem magia. Faz só o básico: o dado da arma, a defesa da armadura, a ajuda da ferramenta."),
            new RaridadeItemConfigDefault("Incomum",    "#1eff00", 2, false, 1, 1, 1, 1, "Um toque de magia: um bônus pequeno."),
            new RaridadeItemConfigDefault("Raro",       "#0070dd", 3, false, 1, 2, 1, 2, "Magia de verdade: bônus de até +2 e um efeito especial simples."),
            new RaridadeItemConfigDefault("Muito Raro", "#a335ee", 4, false, 2, 3, 2, 3, "Obra de mestre: bônus de até +3 e um efeito especial forte."),
            new RaridadeItemConfigDefault("Épico",      "#ff8000", 5, false, 3, 4, 3, 4, "Poder com preço: bônus de até +4, um efeito especial que decide lutas e uma contrapartida."),
            new RaridadeItemConfigDefault("Lendário",   "#e6cc80", 6, false, 4, 5, 4, 5, "Um dos poucos do mundo: vários bônus de até +5 e um poder só dele."),
            new RaridadeItemConfigDefault("Único",      "#e268a8", 7, false, 0, 0, 0, 0, "Criação única do Mestre, sem referência de custo")
        );
    }

    private final List<ItemConfigDefault> itens = CatalogoPadraoDeItens.ler().itens().stream()
            .map(CatalogoPadraoDeItens::paraDefault).toList();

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
