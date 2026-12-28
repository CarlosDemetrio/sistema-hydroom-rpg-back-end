package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultHabilidadesProvider;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseBonus;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.PontosVantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Entrega, uma vez por jogo, os valores do balanceamento aos jogos que já existiam. Só troca o que ainda está
 * como saiu de fábrica: o que o Mestre editou fica.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BalanceamentoService {

    /** Sem trecho: a descrição não cita o dado e não muda. */
    private record Golpe(String nome, String danoAntigo, String danoNovo, String trechoAntigo, String trechoNovo) {
    }

    private static final List<Golpe> GOLPES_FINAIS = List.of(
            d10("Troféu"), d10("Nenhum Dono"), d10("Última Gota"), d10("Obra de uma Vida"), d10("Lufernion"),
            new Golpe("O Caminho de Alteruz", "+5d10 de dano", "+12d10 de dano", null, null),
            d8("Flecha da Última Fronteira"), d8("A Folha que Decide"),
            new Golpe("Ataque Letal", "+5d10 de dano com 3 de Medida", "+12d10 de dano com 3 de Medida",
                    "arma + 2d10", "arma + 9d10"));

    private static final String BLOQUEIO_DE = "Capacidade de absorver impactos com escudo ou arma, derivado do Vigor";
    private static final String REFLEXO_DE =
            "Velocidade de reação a eventos imprevistos ou ataques surpresa, derivado da Agilidade";
    private static final String EFEITO_DE = "+1 Bloqueio por nível de vantagem";
    private static final String EFEITO_PARA = "+2 Bloqueio por nível de vantagem";
    private static final String VANTAGEM_DE = "+1 em Bloqueio e 1 dado de redução de dano (RD) natural por nível. "
            + "O dado começa em D3 e sobe um tipo a cada nível";
    private static final String VANTAGEM_PARA = VANTAGEM_DE.replace("+1 em Bloqueio", "+2 em Bloqueio");

    private final JogoRepository jogoRepository;
    private final DefaultHabilidadesProvider habilidadesProntas;
    private final RecalculoFichasService recalculoFichas;
    private final Eventos eventos;
    private final EntityManager em;

    /** Devolve quantas fichas que estavam com a vida cheia continuaram cheias. Zero se o jogo já recebeu. */
    @Transactional
    public int aplicar(Long jogoId) {
        // A marca e a mudança valem juntas: se algo falhar, o jogo volta a ser tentado
        if (jogoRepository.marcarBalanceamento(jogoId) == 0) {
            return 0;
        }
        int bonus = bonusDeDefesa(jogoId);
        int pontos = pontosDeVantagem(jogoId);
        int treinamento = treinamentoDefensivo(jogoId);
        int tecnomancer = tecnomancer(jogoId);
        int golpes = golpesFinais(jogoId);
        em.flush();

        List<Long> cheias = em.createQuery("select v.id from FichaVida v where v.ficha.jogo.id = :jogo "
                        + "and v.ficha.deletedAt is null and v.ficha.status not in (:fora) "
                        + "and v.vidaAtual >= coalesce(v.teto, v.vidaTotal)", Long.class)
                .setParameter("jogo", jogoId)
                // Rascunho fica fora porque o cálculo já acompanha o máximo
                .setParameter("fora", List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA, FichaStatus.RASCUNHO))
                .getResultList();
        recalculoFichas.recalcular(jogoId);
        em.flush();
        if (!cheias.isEmpty()) {
            em.createQuery("update FichaVida v set v.vidaAtual = coalesce(v.teto, v.vidaTotal) where v.id in :ids")
                    .setParameter("ids", cheias)
                    .executeUpdate();
        }
        em.clear();
        eventos.regras(jogoId);
        log.info("Jogo {}: balanceamento. Bloqueio e Reflexo: {} de 2; pontos de vantagem: {} de 2; "
                        + "Treinamento Defensivo: {} de 1; Tecnomancer: {} de 1; golpes finais: {} de {}. "
                        + "O que falta foi editado ou não existe no jogo e ficou como estava",
                jogoId, bonus, pontos, treinamento, tecnomancer, golpes, GOLPES_FINAIS.size());
        return cheias.size();
    }

    private int bonusDeDefesa(Long jogoId) {
        int mudados = 0;
        for (BonusConfig bonus : em.createQuery("select b from BonusConfig b where b.jogo.id = :jogo "
                + "and b.sigla in ('BLO', 'REF')", BonusConfig.class).setParameter("jogo", jogoId).getResultList()) {
            boolean bloqueio = "BLO".equals(bonus.getSigla());
            String antiga = bloqueio ? "VIG/3" : "AGI/3";
            if (bonus.getFormulaBase() == null
                    || !antiga.equals(bonus.getFormulaBase().replaceAll("\\s", "").toUpperCase(Locale.ROOT))) {
                continue;
            }
            bonus.setFormulaBase((bloqueio ? "VIG" : "AGI") + " / 3 + nivel * 1.5");
            String descricao = bloqueio ? BLOQUEIO_DE : REFLEXO_DE;
            if (descricao.equals(bonus.getDescricao())) {
                bonus.setDescricao(descricao + " e do nível");
            }
            mudados++;
        }
        return mudados;
    }

    private int pontosDeVantagem(Long jogoId) {
        List<PontosVantagemConfig> linhas = em.createQuery("select p from PontosVantagemConfig p "
                        + "where p.jogo.id = :jogo and p.nivel in (25, 35) and p.pontosGanhos = 3",
                        PontosVantagemConfig.class)
                .setParameter("jogo", jogoId).getResultList();
        linhas.forEach(p -> p.setPontosGanhos(10));
        return linhas.size();
    }

    private int treinamentoDefensivo(Long jogoId) {
        int mudados = 0;
        for (VantagemEfeito efeito : em.createQuery("select e from VantagemEfeito e "
                        + "where e.vantagemConfig.jogo.id = :jogo and e.vantagemConfig.sigla = 'VTCD' "
                        + "and e.tipoEfeito = :tipo and e.bonusAlvo.sigla = 'BLO'", VantagemEfeito.class)
                .setParameter("jogo", jogoId).setParameter("tipo", TipoEfeito.BONUS_DERIVADO).getResultList()) {
            if (efeito.getValorPorNivel() == null || efeito.getValorPorNivel().compareTo(BigDecimal.ONE) != 0) {
                continue;
            }
            efeito.setValorPorNivel(BigDecimal.valueOf(2));
            if (EFEITO_DE.equals(efeito.getDescricaoEfeito())) {
                efeito.setDescricaoEfeito(EFEITO_PARA);
            }
            if (VANTAGEM_DE.equals(efeito.getVantagemConfig().getDescricaoEfeito())) {
                efeito.getVantagemConfig().setDescricaoEfeito(VANTAGEM_PARA);
            }
            mudados++;
        }
        return mudados;
    }

    /** Só muda se os dois números ainda são os antigos: mudar um deles deixaria a classe fora do aprovado. */
    private int tecnomancer(Long jogoId) {
        List<ClasseBonus> linhas = em.createQuery("select c from ClasseBonus c where c.classe.jogo.id = :jogo "
                        + "and c.classe.nome = 'Tecnomancer' and c.classe.deletedAt is null", ClasseBonus.class)
                .setParameter("jogo", jogoId).getResultList();
        ClasseBonus magico = doBonus(linhas, "B.B.M", 1);
        ClasseBonus raciocinio = doBonus(linhas, "Raciocínio", 2);
        if (magico == null || raciocinio == null) {
            return 0;
        }
        magico.setValorPorNivel(BigDecimal.valueOf(2));
        raciocinio.setValorPorNivel(BigDecimal.ONE);
        return 1;
    }

    private static ClasseBonus doBonus(List<ClasseBonus> linhas, String nome, int valor) {
        return linhas.stream()
                .filter(c -> nome.equals(c.getBonus().getNome())
                        && c.getValorPorNivel().compareTo(BigDecimal.valueOf(valor)) == 0)
                .findFirst().orElse(null);
    }

    private int golpesFinais(Long jogoId) {
        int mudados = 0;
        for (Golpe golpe : GOLPES_FINAIS) {
            String nova = habilidadesProntas.get().stream().filter(h -> h.nome().equals(golpe.nome()))
                    .findFirst().orElseThrow().descricao();
            String antiga = golpe.trechoAntigo() == null ? nova
                    : nova.replace(golpe.trechoNovo(), golpe.trechoAntigo());
            for (HabilidadeConfig habilidade : em.createQuery("select h from HabilidadeConfig h "
                            + "where h.jogo.id = :jogo and h.nome = :nome", HabilidadeConfig.class)
                    .setParameter("jogo", jogoId).setParameter("nome", golpe.nome()).getResultList()) {
                if (Objects.equals(habilidade.getDanoEfeito(), golpe.danoAntigo())
                        && Objects.equals(habilidade.getDescricao(), antiga)) {
                    habilidade.setDanoEfeito(golpe.danoNovo());
                    habilidade.setDescricao(nova);
                    mudados++;
                }
            }
        }
        return mudados;
    }

    private static Golpe d10(String nome) {
        return new Golpe(nome, "+5d10 de dano", "+12d10 de dano", "arma + 5d10", "arma + 12d10");
    }

    private static Golpe d8(String nome) {
        return new Golpe(nome, "+6d8 de dano", "+12d10 de dano", "arma + 6d8", "arma + 12d10");
    }
}
