package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import jakarta.persistence.EntityManager;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/** Apoio aos testes de duplicação e importação: contagem por tipo de configuração de um jogo. */
final class ContagemConfiguracoes {

    private ContagemConfiguracoes() {
    }

    static Map<String, Long> contar(EntityManager em, Long jogoId) {
        Map<String, String> caminhos = new LinkedHashMap<>();
        for (String entidade : new String[]{"AtributoConfig", "TipoAptidao", "AptidaoConfig", "BonusConfig",
                "ClassePersonagem", "DadoProspeccaoConfig", "GeneroConfig", "IndoleConfig", "MembroCorpoConfig",
                "NivelConfig", "PresencaConfig", "Raca", "VantagemConfig", "CategoriaVantagem",
                "PontosVantagemConfig", "RaridadeItemConfig", "TipoItemConfig", "ItemConfig",
                "HabilidadeConfig", "NpcDificuldadeConfig", "BadalarConfig"}) {
            caminhos.put(entidade, "e.jogo.id");
        }
        caminhos.put("VantagemEfeito", "e.vantagemConfig.jogo.id");
        caminhos.put("VantagemPreRequisito", "e.vantagem.jogo.id");
        caminhos.put("AptidaoRequisito", "e.aptidaoConfig.jogo.id");
        caminhos.put("ClasseBonus", "e.classe.jogo.id");
        caminhos.put("ClasseAptidaoBonus", "e.classe.jogo.id");
        caminhos.put("ClasseEquipamentoInicial", "e.classe.jogo.id");
        caminhos.put("ClassePontosConfig", "e.classePersonagem.jogo.id");
        caminhos.put("ClasseVantagemPreDefinida", "e.classePersonagem.jogo.id");
        caminhos.put("RacaBonusAtributo", "e.raca.jogo.id");
        caminhos.put("RacaClassePermitida", "e.raca.jogo.id");
        caminhos.put("RacaPontosConfig", "e.raca.jogo.id");
        caminhos.put("RacaVantagemPreDefinida", "e.raca.jogo.id");
        caminhos.put("RacaEquipamentoInicial", "e.raca.jogo.id");
        caminhos.put("ItemEfeito", "e.itemConfig.jogo.id");
        caminhos.put("ItemRequisito", "e.itemConfig.jogo.id");
        caminhos.put("NpcDificuldadeAtributo", "e.npcDificuldadeConfig.jogo.id");

        Map<String, Long> contagem = new LinkedHashMap<>();
        caminhos.forEach((entidade, caminho) -> contagem.put(entidade, em.createQuery(
                        "SELECT COUNT(e) FROM " + entidade + " e WHERE " + caminho + " = :jogoId", Long.class)
                .setParameter("jogoId", jogoId)
                .getSingleResult()));
        contagem.put("HabilidadeConfig com anterior", em.createQuery("SELECT COUNT(e) FROM HabilidadeConfig e "
                        + "WHERE e.jogo.id = :jogoId AND e.evoluiDe IS NOT NULL", Long.class)
                .setParameter("jogoId", jogoId)
                .getSingleResult());
        return contagem;
    }

    /** Acrescenta ao jogo padrão um item de cada tipo que ele pode não trazer. */
    static void completar(EntityManager em, Long jogoId) {
        Jogo jogo = em.find(Jogo.class, jogoId);
        AtributoConfig atributo = primeiro(em, AtributoConfig.class, jogoId);
        AptidaoConfig aptidao = primeiro(em, AptidaoConfig.class, jogoId);
        BonusConfig bonus = primeiro(em, BonusConfig.class, jogoId);
        ClassePersonagem classe = ClassePersonagem.builder().jogo(jogo).nome("Classe Extra").build();
        em.persist(classe);
        Raca raca = primeiro(em, Raca.class, jogoId);
        ItemConfig item = primeiro(em, ItemConfig.class, jogoId);

        CategoriaVantagem categoria = CategoriaVantagem.builder().jogo(jogo).nome("Categoria Extra").build();
        em.persist(categoria);
        VantagemConfig requisito = VantagemConfig.builder().jogo(jogo).nome("Requisito Extra")
                .formulaCusto("custo_base").build();
        em.persist(requisito);
        VantagemConfig vantagem = VantagemConfig.builder().jogo(jogo).nome("Insólitus Extra").sigla("ZZZ")
                .formulaCusto("custo_base").tipoVantagem(TipoVantagem.INSOLITUS).categoriaVantagem(categoria).build();
        em.persist(vantagem);
        em.persist(VantagemEfeito.builder().vantagemConfig(vantagem).tipoEfeito(TipoEfeito.BONUS_ATRIBUTO)
                .atributoAlvo(atributo).valorPorNivel(BigDecimal.ONE).build());
        em.persist(VantagemPreRequisito.builder().vantagem(vantagem).tipo(TipoPreRequisito.VANTAGEM)
                .requisito(requisito).nivelMinimo(2).build());
        em.persist(AptidaoRequisito.builder().aptidaoConfig(aptidao).grupo(0).tipo(TipoPreRequisito.VANTAGEM)
                .requisito(vantagem).nivelMinimo(1).build());
        em.persist(AptidaoRequisito.builder().aptidaoConfig(aptidao).grupo(0).tipo(TipoPreRequisito.ATRIBUTO)
                .atributo(atributo).valorMinimo(3).build());
        em.persist(ClasseBonus.builder().classe(classe).bonus(bonus).valorPorNivel(BigDecimal.ONE).build());
        em.persist(ClasseAptidaoBonus.builder().classe(classe).aptidao(aptidao).bonus(2).build());
        em.persist(ClasseEquipamentoInicial.builder().classe(classe).itemConfig(item).obrigatorio(true).build());
        em.persist(RacaEquipamentoInicial.builder().raca(raca).itemConfig(item).obrigatorio(true).build());
        em.persist(ClasseVantagemPreDefinida.builder().classePersonagem(classe).nivel(33).vantagemConfig(vantagem).build());
        em.persist(RacaVantagemPreDefinida.builder().raca(raca).nivel(33).vantagemConfig(vantagem).build());
        em.persist(ItemEfeito.builder().itemConfig(item).tipoEfeito(TipoItemEfeito.BONUS_DERIVADO)
                .bonusAlvo(bonus).valorFixo(1).build());
        em.persist(ItemRequisito.builder().itemConfig(item).tipo(TipoRequisito.NIVEL).valorMinimo(2).build());
        em.persist(RacaClassePermitida.builder().raca(raca).classe(classe).build());
        em.persist(HabilidadeConfig.builder().jogo(jogo).nome("Habilidade Extra").build());
        NpcDificuldadeConfig npc = NpcDificuldadeConfig.builder().jogo(jogo).nome("Chefe Extra")
                .foco(FocoNpc.values()[0]).build();
        npc.getValoresAtributo().add(NpcDificuldadeAtributo.builder()
                .npcDificuldadeConfig(npc).atributoConfig(atributo).valorBase(10).build());
        em.persist(npc);
        em.flush();
        em.clear();
    }

    private static <T> T primeiro(EntityManager em, Class<T> tipo, Long jogoId) {
        return em.createQuery("SELECT e FROM " + tipo.getSimpleName() + " e WHERE e.jogo.id = :jogoId ORDER BY e.id", tipo)
                .setParameter("jogoId", jogoId)
                .setMaxResults(1)
                .getSingleResult();
    }
}
