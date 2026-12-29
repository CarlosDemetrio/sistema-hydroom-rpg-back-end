package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.CategoriaVantagemDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.VantagemConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.VantagemEfeitoDefault;
import br.com.hydroom.rpg.fichacontrolador.dto.defaults.VantagemPreRequisitoDefault;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoPreRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoEfeito;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class DefaultVantagensProvider {

    public List<CategoriaVantagemDTO> getCategorias() {
        return List.of(
            CategoriaVantagemDTO.of("Treinamento Físico",       "#e74c3c", 1),
            CategoriaVantagemDTO.of("Treinamento Mental",       "#8e44ad", 2),
            CategoriaVantagemDTO.of("Ação",                     "#e67e22", 3),
            CategoriaVantagemDTO.of("Reação",                   "#27ae60", 4),
            CategoriaVantagemDTO.of("Vantagem de Atributo",     "#2980b9", 5),
            CategoriaVantagemDTO.of("Vantagem Geral",           "#95a5a6", 6),
            CategoriaVantagemDTO.of("Vantagem Histórica",       "#f39c12", 7),
            CategoriaVantagemDTO.of("Vantagem de Renascimento", "#1abc9c", 8),
            CategoriaVantagemDTO.of("Vantagem Racial",          "#7f8c8d", 9),
            CategoriaVantagemDTO.of("Desvantagem",              "#c0392b", 10),
            CategoriaVantagemDTO.of("Título",                   "#d4af37", 11)
        );
    }

    public List<VantagemConfigDTO> getVantagens() {
        List<VantagemConfigDTO> result = new ArrayList<>();
        result.addAll(buildTreinamentoFisico());
        result.addAll(buildTreinamentoMental());
        result.addAll(buildAcao());
        result.addAll(buildReacao());
        result.addAll(buildAtributo());
        result.addAll(buildGeral());
        result.addAll(buildHistorica());
        result.addAll(buildRenascimento());
        result.addAll(buildRaciais());
        result.addAll(buildDesvantagens());
        result.addAll(buildTitulos());
        return Collections.unmodifiableList(result);
    }

    // === Helper para reduzir boilerplate ===
    private VantagemConfigDTO vantagem(String sigla, String nome, String descricao,
                                       int nivelMax, String formulaCusto,
                                       String efeito, String tipo,
                                       String categoria, int ordem) {
        return VantagemConfigDTO.builder()
                .sigla(sigla)
                .nome(nome)
                .descricao(descricao)
                .nivelMaximoVantagem(nivelMax)
                .formulaCusto(formulaCusto)
                .valorBonusFormula(efeito)
                .efeitos(getEfeitos(sigla))
                .preRequisitos(getPreRequisitos(sigla))
                .tipoVantagem(tipo)
                .categoriaNome(categoria)
                .ordemExibicao(ordem)
                .build();
    }

    private VantagemConfigDTO desvantagem(String sigla, String nome, String descricao, int nivelMax,
                                          String efeito, boolean jogadorEscolhe, int ordem) {
        VantagemConfigDTO dto = vantagem(sigla, nome, descricao, nivelMax, "0", efeito,
                "DESVANTAGEM", "Desvantagem", ordem);
        dto.setPermiteEscolhaJogador(jogadorEscolhe);
        dto.setPontosDevolvidos(0);
        return dto;
    }

    private List<VantagemConfigDTO> buildDesvantagens() {
        return List.of(
            desvantagem("DCFR", "Corpo Fraco",
                "O corpo do personagem é frágil e cansa depressa.", 1, "-2 de Vigor", true, 66),
            desvantagem("DDES", "Desajeitado",
                "Falta coordenação ao personagem, que tropeça e derruba o que segura.", 1, "-2 de Agilidade", true, 67),
            desvantagem("DSFR", "Saúde Frágil",
                "Doenças e ferimentos pesam mais sobre o personagem.", 3, "-5 de Vida por nível", true, 68),
            desvantagem("DSPE", "Sangue Pesado",
                "O personagem é forte, mas lento.", 1, "+3 de Força e -1 de Agilidade", true, 69),
            desvantagem("DMAL", "Maldição do Vazio",
                "Uma maldição drena a essência do personagem. Só o Mestre pode impô-la.", 3,
                "-5 de Essência por nível", false, 70)
        );
    }

    private VantagemConfigDTO titulo(String sigla, String nome, String descricao, String efeito, int ordem) {
        return vantagem(sigla, nome, descricao, 1, "0", efeito, "TITULO", "Título", ordem);
    }

    private List<VantagemConfigDTO> buildTitulos() {
        return List.of(
            titulo("TMDR", "o Matador de Dragões",
                "Abateu um dragão e carrega a fama disso.", "+1 em Bônus Base de Ataque (B.B.A)", 71),
            titulo("TAND", "o Andarilho",
                "Já cruzou mais estradas do que consegue contar.", "Sem efeito", 72),
            titulo("TPER", "o Perjuro",
                "Quebrou um juramento, e a culpa pesa na hora de reagir.", "-1 de Reflexo", 73)
        );
    }

    private VantagemEfeitoDefault efeito(TipoEfeito tipoEfeito, String atributoAlvoSigla,
                                         String aptidaoAlvoNome, String bonusAlvoNome, String membroAlvoNome,
                                         BigDecimal valorFixo, BigDecimal valorPorNivel,
                                         String formula, String descricaoEfeito) {
        return new VantagemEfeitoDefault(
            tipoEfeito,
            atributoAlvoSigla,
            aptidaoAlvoNome,
            bonusAlvoNome,
            membroAlvoNome,
            valorFixo,
            valorPorNivel,
            formula,
            descricaoEfeito
        );
    }

    private VantagemEfeitoDefault dado(String nome, String faces, boolean reinicia, String descricaoEfeito) {
        return new VantagemEfeitoDefault(TipoEfeito.DADO_UP, null, null, null, null, null, null, null,
                descricaoEfeito, nome, faces, reinicia);
    }

    private VantagemPreRequisitoDefault prerequisito(String requisitoSigla, Integer nivelMinimo) {
        return new VantagemPreRequisitoDefault(requisitoSigla, nivelMinimo);
    }

    private List<VantagemEfeitoDefault> getEfeitos(String sigla) {
        return switch (sigla) {
            case "VTCO" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.A", null, null, new BigDecimal("1"), null, "+1 em Bônus Base de Ataque (B.B.A) por nível de vantagem"),
                dado("Dano ofensivo", "3,4,5,6,7,8,9,10", true, "1 dado de dano ofensivo: começa em D3 e sobe um tipo a cada nível, até D10 (D3→D4→D5→D6→D7→D8→D9→D10). Depois do D10, um novo dado começa em D3")
            );
            case "VTCD" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "Bloqueio", null, null, new BigDecimal("1"), null, "+1 Bloqueio por nível de vantagem"),
                dado("RD natural (contusão)", "3,4,5,6,7,8,9,10", true, "1 dado de redução de dano (RD) natural contra contusão: começa em D3 e sobe um tipo a cada nível, até D10 (D3→D4→D5→D6→D7→D8→D9→D10). Depois do D10, um novo dado começa em D3")
            );
            case "VTCE" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "Reflexo", null, null, new BigDecimal("2"), null, "+2 Reflexo por nível (bônus dobrado em relação aos outros treinamentos)")
            );
            case "VTM" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.M", null, null, new BigDecimal("1"), null, "+1 em Bônus Base Mágico (B.B.M) por nível de vantagem"),
                dado("Dano mágico", "3,4,5,6,7,8,9,10", true, "1 dado de dano mágico: começa em D3 e sobe um tipo a cada nível, até D10 (D3→D4→D5→D6→D7→D8→D9→D10). Depois do D10, um novo dado começa em D3")
            );
            case "VTPM" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "Percepção", null, null, new BigDecimal("2"), null, "+2 Percepção por nível")
            );
            case "VTL" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.M", null, null, new BigDecimal("1"), null, "+1 em Bônus Base Mágico (B.B.M) por nível de vantagem")
            );
            case "VTMA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("2"), "nivel * 2", "+2 em Aptidões Mentais por nível (jogador escolhe qual aptidão mental)")
            );
            case "VAA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Garante 1 ataque adicional após a ação ofensiva principal por turno")
            );
            case "VAS" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Em ataque conjunto força percepção do alvo e usa maior soma dos participantes")
            );
            case "VCA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Reação: pode atacar de volta com dificuldade +5 ao ser atacado")
            );
            case "VITC" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Reação: interrompe ação do oponente antes de ela acontecer")
            );
            case "VRE" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Reações padrão podem ser executadas com habilidades especiais por nível")
            );
            case "VIH" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Usa ação padrão para salvar um aliado de perigo iminente")
            );
            case "VDH" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Usa ação padrão para salvar a si mesmo e outro com dificuldade +5")
            );
            case "VISB" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, "nivel * -1", "-1 por nível na soma de dificuldade ao desviar de ataques de múltiplos alvos")
            );
            case "VRA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, "nivel * -1", "-1 por nível na soma de dificuldade ao tentar reduzir dano pela metade")
            );
            case "VCFM" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Concede 1D3 de dano por contusão ao atacar com Força máxima (base para Domínio de Força)"),
                dado("Força máxima", "3", false, "1D3 de dano por contusão com a Força máxima")
            );
            case "VDM" -> List.of(
                dado("Força máxima", "4,5,6,7,8,9", false, "Sobe o dado da Capacidade de Força Máxima um tipo por nível: D3→D4→D5→D6→D7→D8→D9 (no máximo 6 vezes)")
            );
            case "VTEN" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Concede 1D3 de redução de dano (RD) por contusão ao usar Vigor máximo (base para Domínio de Vigor)"),
                dado("Tenacidade", "3", false, "1D3 de redução de dano (RD) por contusão com o Vigor máximo")
            );
            case "VDV" -> List.of(
                dado("Tenacidade", "4,5", false, "Sobe o dado da Tenacidade um tipo por nível: D3→D4→D5 (no máximo 2 vezes)")
            );
            case "VDF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "-1 em penalidade de local ou terreno difícil (por cada 10 em Agilidade)")
            );
            case "VSG" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: eleva 1 aspecto mágico em 1 grau (Dano, Defesa, Bônus, Duração ou Área - escolha)")
            );
            case "VSAG" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("2"), "nivel * 2", "+2 de Percepção em 1 sentido específico por nível (audição, visão, olfato, tato ou paladar)")
            );
            case "VIN" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: +0,5x no multiplicador de Raciocínio (nível 1 = 1,5x, nível 2 = 2,0x, nível 3 = 2,5x)")
            );
            case "VSFE" -> List.of(
                efeito(TipoEfeito.BONUS_VIDA, null, null, null, null, null, new BigDecimal("5"), null, "+5 pontos de Vida por nível")
            );
            case "VCON" -> List.of(
                efeito(TipoEfeito.BONUS_ESSENCIA, null, null, null, null, null, new BigDecimal("5"), null, "+5 pontos de Animus por nível")
            );
            case "VSRQ" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Saca armas sem custo de Ponto de Ação - 1 saque gratuito por nível por turno")
            );
            case "VAMB" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Remove penalidade por usar mão não dominante - domínio bilateral de armas e ações")
            );
            case "VMF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Memória visual fotográfica plena de tudo que foi visto (requer Raciocínio 10+)")
            );
            case "VHER" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Rola 1D3 e aplica resultado como Grade de Riqueza inicial do personagem")
            );
            case "VRIQ" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("1"), "nivel", "+1 Grade de Riqueza por nível (3 níveis, que custam 5, 10 e 15 pontos)")
            );
            case "VIA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("1"), "nivel", "Permite mudar índole com 1 alvo adicional por nível de vantagem")
            );
            case "VOFI" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("1"), "nivel", "+1 Profissão ou Ofício conhecido por nível")
            );
            case "VTOF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("1"), "nivel", "+1 por nível em testes para exercer ofícios e profissões")
            );
            case "VVO" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: influência em organização com dezenas de membros")
            );
            case "VCAP" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("1"), "nivel", "+1 aliado ou capanga leal por nível (total = nível da vantagem)")
            );
            case "VCDA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Após rolar dano decide quanto do resultado efetivamente aplicar ao alvo")
            );
            case "VUSI" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Oculta completamente a manifestação visual e sensorial de habilidades mágicas")
            );
            case "VESC" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: técnicas de ataque falso e manobras avançadas de combate")
            );
            case "VPCO" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: +1 em Defesa, Ofensiva ou Reatividade (escolha na compra de cada nível)")
            );
            case "VAI" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.A", null, null, new BigDecimal("1"), null, "+1 em Bônus Base de Ataque (B.B.A) por nível com armas improvisadas"),
                efeito(TipoEfeito.DADO_UP, null, null, null, null, null, null, null, "1 dado de dano com armas improvisadas: começa em D3 e sobe um tipo a cada nível, até D10 (D3→D4→D5→D6→D7→D8→D9→D10). Depois do D10, um novo dado começa em D3")
            );
            case "VDNL" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Todos os danos causados são convertidos para tipo contusão (não letal)")
            );
            case "VAEC" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Permite realizar uma ação e atacar durante o Ataque Adicional no mesmo turno")
            );
            case "VATD" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("1"), "nivel", "+1 metro de raio de atenção ao redor por nível (até 10 metros no nível 10)")
            );
            case "VSNM" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Cálculos e estimativas numéricas com precisão absoluta e instantânea")
            );
            case "VPBF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Executa uma ação Independente e uma ação Padrão simultaneamente no mesmo turno")
            );
            case "VMEI" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Memória completa e precisa de experiências passadas com todos os sentidos")
            );
            case "VENF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Afinidade com fogo: exposição a chamas restaura 1D3 de Vida por rodada e concede +1 em Bônus Base Mágico (B.B.M) em feitiços de fogo")
            );
            case "VIEF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Imunidade total a danos do tipo fogo - natural, mágico ou ambiental (vulcões, forjas, etc.)")
            );
            case "VESD" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Pode ingerir substâncias tóxicas, ácidas ou ígneas sem efeito adverso")
            );
            case "VASA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Voo sustentado: velocidade aérea = velocidade terrestre base")
            );
            case "VADA" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Sem penalidades por altitude extrema, pressão reduzida ou ventos de força até intensidade 10")
            );
            case "VCAL" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.A", null, null, new BigDecimal("1"), null, "+1 em Bônus Base de Ataque (B.B.A) em combate aéreo por nível de vantagem (máximo: nível 3)"),
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "Esquiva", null, null, new BigDecimal("1"), null, "+1 Esquiva usando asas defensivamente por nível de vantagem (máximo: nível 3)")
            );
            case "VPIR" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Piercings rúnicos: amplificam habilidades sobrenaturais em +1 grau de intensidade")
            );
            case "VCEG" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Bônus em aptidão Furtividade e -2 em penalidades de movimentação por espaços apertados ou estreitos")
            );
            case "VVEM" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Visão espiritual passiva: percebe criaturas planares, portais e energias de planos alternativos num raio de 10 metros")
            );
            case "VAHU" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Escolhe 1 aptidão ao criar o personagem: +2 permanente em todos os testes dessa aptidão (sem restrição de tipo)")
            );
            case "VRHU" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Recuperação acelerada: veneno, doença e condições debilitantes têm duração e intensidade reduzidas à metade")
            );
            case "VVHU" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Remove pré-requisitos raciais para compra de vantagens de qualquer categoria ou origem no sistema")
            );
            case "VEIN" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("5"), null, "+5 de resistência em testes contra efeitos mentais (medo, encantamento, manipulação, sedução sobrenatural)")
            );
            case "VLCI" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, new BigDecimal("3"), null, "+3 em testes de negociação, diplomacia e interação social com qualquer raça inteligente de Klayrah")
            );
            case "VMAB" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "4 braços funcionais: empunha até 4 armas de 1 mão (ou 2 de 2 mãos)")
            );
            case "VANA" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.A", null, null, new BigDecimal("3"), null, "+3 permanente em Bônus Base de Ataque (B.B.A) em ataques realizados com armas naturais (garras, presas, cauda)")
            );
            case "VDES" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Modo de movimento especial sem penalidades: escalar (velocidade normal), saltar (+3m/ação) ou rastejar (sem penalidade)")
            );
            case "VAAR" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "1 ataque adicional por turno com armas naturais - restrição: alvo deve ser de tamanho igual ou menor que o personagem")
            );
            case "DCFR" -> List.of(
                efeito(TipoEfeito.BONUS_ATRIBUTO, "VIG", null, null, null, null, new BigDecimal("-2"), null, "-2 de Vigor")
            );
            case "DDES" -> List.of(
                efeito(TipoEfeito.BONUS_ATRIBUTO, "AGI", null, null, null, null, new BigDecimal("-2"), null, "-2 de Agilidade")
            );
            case "DSFR" -> List.of(
                efeito(TipoEfeito.BONUS_VIDA, null, null, null, null, null, new BigDecimal("-5"), null, "-5 pontos de Vida por nível")
            );
            case "DSPE" -> List.of(
                efeito(TipoEfeito.BONUS_ATRIBUTO, "FOR", null, null, null, null, new BigDecimal("3"), null, "+3 de Força"),
                efeito(TipoEfeito.BONUS_ATRIBUTO, "AGI", null, null, null, null, new BigDecimal("-1"), null, "-1 de Agilidade")
            );
            case "DMAL" -> List.of(
                efeito(TipoEfeito.BONUS_ESSENCIA, null, null, null, null, null, new BigDecimal("-5"), null, "-5 pontos de Essência por nível")
            );
            case "TMDR" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "B.B.A", null, null, new BigDecimal("1"), null, "+1 em Bônus Base de Ataque (B.B.A)")
            );
            case "TPER" -> List.of(
                efeito(TipoEfeito.BONUS_DERIVADO, null, null, "Reflexo", null, null, new BigDecimal("-1"), null, "-1 de Reflexo")
            );
            case "VCCO" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Estima o bônus principal do alvo; cada nível reduz o erro em 10")
            );
            case "VAMO" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Soma 25% da Ameaça à força percebida do ataque")
            );
            case "VIGU" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "1 troca de ação por nível, aproveitando a mesma soma")
            );
            case "VPRF" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Estanca sangramentos com teste de Resistência")
            );
            case "VFOL" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: 1 aptidão escolhida soma ao bônus principal")
            );
            case "VHAD" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: 1 aptidão escolhida soma aos bônus secundários físicos")
            );
            case "VHSI" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Por nível: 1 aptidão escolhida soma aos bônus secundários mentais")
            );
            case "VIAH" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Ataca durante o ataque inimigo para salvar um aliado")
            );
            case "VCFO" -> List.of(
                efeito(TipoEfeito.FORMULA_CUSTOMIZADA, null, null, null, null, null, null, null, "Golpes de contusão podem mudar a natureza do dano")
            );
            default -> List.of();
        };
    }

    private VantagemPreRequisitoDefault renascimentos(int quantos) {
        return new VantagemPreRequisitoDefault(null, null, TipoPreRequisito.RENASCIMENTO, quantos, null);
    }

    private VantagemPreRequisitoDefault atributo(String sigla, int minimo) {
        return new VantagemPreRequisitoDefault(null, null, TipoPreRequisito.ATRIBUTO, minimo, sigla);
    }

    private VantagemPreRequisitoDefault bonus(String sigla, int minimo) {
        return new VantagemPreRequisitoDefault(null, null, TipoPreRequisito.BONUS, minimo, sigla);
    }

    /** "Bônus Base" e "Bônus Ofensivo" valem pelo de ataque ou pelo mágico, o que for maior. */
    private List<VantagemPreRequisitoDefault> ataqueOuMagico(int minimo) {
        return List.of(bonus("BBA", minimo), bonus("BBM", minimo));
    }

    private List<VantagemPreRequisitoDefault> getPreRequisitos(String sigla) {
        return switch (sigla) {
            case "VDM" -> List.of(prerequisito("VCFM", 1));
            case "VDV" -> List.of(prerequisito("VTEN", 1));
            case "VAEC" -> List.of(prerequisito("VAA", 1), renascimentos(1));
            case "VPCO" -> List.of(renascimentos(2));
            case "VCDA", "VUSI", "VESC", "VAI", "VDNL", "VATD", "VSNM", "VPBF", "VMEI",
                    "VCCO", "VAMO", "VIGU", "VPRF",
                    "VFOL", "VHAD", "VHSI", "VIAH", "VCFO" -> List.of(renascimentos(1));
            // O que a descrição já pede; VRE fica só no texto, porque não há bônus P.MAG de fábrica
            case "VTL", "VAS" -> List.of(bonus("RAC", 5));
            case "VTMA" -> List.of(bonus("BBM", 8));
            case "VAA" -> ataqueOuMagico(15);
            case "VCA", "VITC" -> ataqueOuMagico(10);
            case "VIH", "VDH" -> ataqueOuMagico(18);
            case "VISB", "VRA" -> List.of(bonus("REF", 7));
            case "VIN" -> List.of(bonus("RAC", 7));
            case "VMF" -> List.of(bonus("RAC", 10));
            case "VSAG" -> List.of(atributo("SAB", 3));
            case "VSFE" -> List.of(atributo("VIG", 3));
            case "VSRQ" -> List.of(atributo("AGI", 10));
            case "VCFM" -> List.of(atributo("FOR", 10));
            case "VTEN" -> List.of(atributo("VIG", 10));
            case "VDF" -> List.of(atributo("AGI", 10));
            case "VSG" -> List.of(atributo("SAB", 10));
            default -> List.of();
        };
    }

    private List<VantagemConfigDTO> buildTreinamentoFisico() {
        final String CAT = "Treinamento Físico";
        return List.of(
            vantagem("VTCO", "Treinamento em Combate Ofensivo",
                "Treinamento especializado em técnicas ofensivas de combate físico. O dado é elevado até D10 onde um novo dado se inicia no D3.",
                10, "4", "+1 em Bônus Base de Ataque (B.B.A) e 1 dado de dano por nível. O dado começa em D3 e sobe um tipo a cada nível", "VANTAGEM", CAT, 1),
            vantagem("VTCD", "Treinamento em Combate Defensivo",
                "Treinamento especializado em técnicas defensivas. Os dados geram RD natural resistente a danos por contusão.",
                10, "4", "+1 em Bloqueio e 1 dado de redução de dano (RD) natural por nível. O dado começa em D3 e sobe um tipo a cada nível", "VANTAGEM", CAT, 2),
            vantagem("VTCE", "Treinamento em Combate Evasivo",
                "Treinamento especializado em evasão. Recebe 2 de bônus de Reflexo por nível ao invés de 1.",
                10, "2", "+2 Reflexo por nível", "VANTAGEM", CAT, 3)
        );
    }

    private List<VantagemConfigDTO> buildTreinamentoMental() {
        final String CAT = "Treinamento Mental";
        return List.of(
            vantagem("VTM",  "Treinamento Mágico",
                "Treinamento especializado em técnicas mágicas. O dado é elevado até D10 onde um novo dado se inicia no D3.",
                10, "4", "+1 em Bônus Base Mágico (B.B.M) e 1 dado de dano mágico por nível. O dado começa em D3 e sobe um tipo a cada nível", "VANTAGEM", CAT, 4),
            vantagem("VTPM", "Treinamento em Percepção Mágica",
                "Treinamento em percepção de auras e manifestações mágicas. Recebe 2 de bônus por nível.",
                10, "2", "+2 Percepção por nível", "VANTAGEM", CAT, 5),
            vantagem("VTL",  "Treinamento Lógico",
                "Treinamento especializado em raciocínio lógico e dedutivo. Requer Raciocínio (B.RAC) 5+.",
                5,  "4", "+1 em Bônus Base Mágico (B.B.M) por nível", "VANTAGEM", CAT, 6),
            vantagem("VTMA", "Treinamento em Manipulação",
                "Treinamento em técnicas mentais de manipulação. Requer Bônus Base Mágico (B.B.M) 8+.",
                3,  "3", "+2 em Aptidões Mentais por nível", "VANTAGEM", CAT, 7)
        );
    }

    private List<VantagemConfigDTO> buildAcao() {
        final String CAT = "Ação";
        return List.of(
            vantagem("VAA", "Ataque Adicional",
                "Permite realizar um ataque extra após a ação ofensiva principal. Requer Bônus Ofensivo 15+.",
                1, "10", "Um ataque adicional após a ação ofensiva", "VANTAGEM", CAT, 8),
            vantagem("VAS", "Ataque Sentai",
                "Em ataque conjunto força percepção do alvo usando a maior soma dos atacantes. Requer Raciocínio 5+.",
                1, "10", "Ataque conjunto usa maior soma e força percepção do alvo", "VANTAGEM", CAT, 9)
        );
    }

    private List<VantagemConfigDTO> buildReacao() {
        final String CAT = "Reação";
        return List.of(
            vantagem("VCA",  "Contra-Ataque",
                "Pode reagir a um ataque atacando de volta com dificuldade +5. Requer Bônus Base 10+.",
                1, "5", "Reação: atacar de volta com dificuldade +5", "VANTAGEM", CAT, 10),
            vantagem("VITC", "Interceptação",
                "Interrompe uma ação antes dela de fato acontecer. Requer Bônus Base 10+.",
                1, "5", "Reação: interrompe ação do oponente antes de ocorrer", "VANTAGEM", CAT, 11),
            vantagem("VRE",  "Reflexos Especiais",
                "Reações padrão podem ser executadas utilizando habilidades especiais. Requer Reflexo (B.REF) ou P.MAG 30+.",
                3, "5", "Reações padrão executadas com habilidades por nível", "VANTAGEM", CAT, 12),
            vantagem("VIH",  "Instinto Heroico",
                "Usar a ação padrão para salvar um aliado em perigo iminente. Requer Bônus Ofensivo 18+.",
                1, "5", "Ação padrão usada para salvar um aliado", "VANTAGEM", CAT, 13),
            vantagem("VDH",  "Deflexão Heroica",
                "Usar a ação padrão para salvar a si mesmo e outro com dificuldade +5. Requer Bônus Ofensivo 18+.",
                1, "5", "Ação padrão para salvar a si e outro com dificuldade +5", "VANTAGEM", CAT, 14),
            vantagem("VISB", "Instinto de Sobrevivência",
                "Reduz somas de dificuldade para desviar ataques de múltiplos alvos. Requer Base Reflexos 7+.",
                3, "3", "-1 por nível na dificuldade ao desviar de ataques múltiplos", "VANTAGEM", CAT, 15),
            vantagem("VRA",  "Reflexos Aprimorados",
                "Reduz somas de dificuldade para reduzir dano pela metade. Requer Base Reflexos 7+.",
                3, "3", "-1 por nível na dificuldade ao reduzir dano pela metade", "VANTAGEM", CAT, 16)
        );
    }

    private List<VantagemConfigDTO> buildAtributo() {
        final String CAT = "Vantagem de Atributo";
        return List.of(
            vantagem("VCFM", "Capacidade de Força Máxima",
                "Desbloqueia uso da Força máxima em danos por contusão. Desbloqueada a cada 10 em Força.",
                1, "6", "Concede 1D3 de dano por contusão com Força máxima", "VANTAGEM", CAT, 17),
            vantagem("VDM",  "Domínio de Força",
                "Eleva o dado de dano por contusão concedido pela Capacidade de Força Máxima.",
                6, "2", "Sobe o dado de dano por contusão um tipo por nível (começa em D3 e vai até D9)", "VANTAGEM", CAT, 18),
            vantagem("VTEN", "Tenacidade",
                "Desbloqueia uso do Vigor máximo em redução de dano (RD) por contusão. Desbloqueada a cada 10 em Vigor.",
                1, "6", "Concede 1D3 de redução de dano (RD) por contusão com o Vigor máximo", "VANTAGEM", CAT, 19),
            vantagem("VDV",  "Domínio de Vigor",
                "Eleva o dado de redução de dano (RD) por contusão concedido pela Tenacidade.",
                2, "2", "Sobe o dado de redução de dano (RD) por contusão um tipo por nível (D3→D4→D5)", "VANTAGEM", CAT, 20),
            vantagem("VDF",  "Destreza Felina",
                "Reduz penalidades em locais e terrenos difíceis. Desbloqueada a cada 10 em Agilidade.",
                1, "5", "-1 em penalidade de local ou terreno difícil", "VANTAGEM", CAT, 21),
            vantagem("VSG",  "Sabedoria de Gamaiel",
                "Aumenta um aspecto mágico por nível. Aspectos: Dano, Defesa, Bônus, Duração ou Área. Desbloqueada a cada 10 em Sabedoria (SAB).",
                3, "3", "+1 nível em aspecto mágico por nível de vantagem", "VANTAGEM", CAT, 22),
            vantagem("VSAG", "Sentidos Aguçados",
                "Aguça um sentido específico concedendo bônus de percepção. Requer Sabedoria 3+.",
                5, "3", "+2 de Percepção em 1 sentido específico por nível", "VANTAGEM", CAT, 23),
            vantagem("VIN",  "Inteligência de Nyck",
                "Aumenta o multiplicador de raciocínio em 0,5x por nível. Requer Base de Raciocínio (RAC) 7+.",
                3, "2", "+0.5x no multiplicador de Raciocínio por nível", "VANTAGEM", CAT, 24)
        );
    }

    private List<VantagemConfigDTO> buildGeral() {
        final String CAT = "Vantagem Geral";
        return List.of(
            vantagem("VSFE", "Saúde de Ferro",
                "Aumenta os pontos de vida do personagem. Requer Vigor 3+.",
                4, "3", "+5 de Vida por nível", "VANTAGEM", CAT, 25),
            vantagem("VCON", "Concentração",
                "Aumenta os pontos de animus (essência) do personagem.",
                4, "3", "+5 de Animus por nível", "VANTAGEM", CAT, 26),
            vantagem("VSRQ", "Saque Rápido",
                "Permite sacar armas sem gastar Ponto de Ação. Requer Agilidade 10+.",
                2, "3", "Saca 1 arma por nível a cada turno sem gastar Ponto de Ação (P.A)", "VANTAGEM", CAT, 27),
            vantagem("VAMB", "Ambidestria",
                "Remove penalidade de usar mão não dominante. Domínio bilateral de armas e ações.",
                1, "5", "Domínio bilateral sem penalidade para mão não dominante", "VANTAGEM", CAT, 28),
            vantagem("VMF",  "Memória Fotográfica",
                "Possibilita memória visual plena de tudo que foi visto. Requer Raciocínio 10+.",
                1, "10", "Memória visual completa e fotográfica", "VANTAGEM", CAT, 29)
        );
    }

    private List<VantagemConfigDTO> buildHistorica() {
        final String CAT = "Vantagem Histórica";
        return List.of(
            vantagem("VHER", "Herança",
                "Bens herdados de família ou mentor; rola 1D3 de Riqueza aplicada. Na moeda da mesa, por nível: 1 item valioso, venda única de 10 Ouro; 2 casa ou oficina, 2 Ouro por ciclo; 3 negócio estável, 5 Ouro; 4 propriedade estratégica, 12 Ouro; 5 domínio produtivo, 25 Ouro. Até 3 níveis na criação.",
                1, "5", "Rola 1D3 de Riqueza inicial aplicada", "VANTAGEM", CAT, 30),
            vantagem("VRIQ", "Riqueza",
                "Bens e riquezas; cada nível custa mais que o anterior. Reserva na moeda da mesa, em Ouro, por nível: 1 estável, 5; 2 confortável, 15; 3 próspero, 30; 4 abastado, 60; 5 rico, 120; 6 magnata local, 250; 7 senhor urbano, 500; 8 nobre menor, 900; 9 grande senhor, 1500; 10 magnata lendário, 3000 ou mais. Até o 7 na criação.",
                3, "nivel * 5", "+1 Grade de Riqueza por nível (o nível 1 custa 5 pontos, o 2 custa 10 e o 3 custa 15)", "VANTAGEM", CAT, 31),
            vantagem("VIA",  "Índole Aplicada",
                "Permite alterar a índole do personagem em relação a um alvo adicional por nível.",
                5, "2", "Muda índole com 1 alvo adicional por nível", "VANTAGEM", CAT, 32),
            vantagem("VOFI", "Ofícios",
                "O personagem conhece profissões e ofícios variados do mundo.",
                2, "2", "+1 Profissão ou Ofício conhecido por nível", "VANTAGEM", CAT, 33),
            vantagem("VTOF", "Treino de Ofício",
                "Desempenho em ofícios e profissões. Salário mensal na moeda da mesa, por nível: 1 aprendiz, 5 Bronze; 2 trabalhador, 1 Prata; 3 oficial, 3 Prata; 4 especialista, 6 Prata; 5 mestre local, 12 Prata; 6 mestre regional, 20 Prata; 7 referência, 35 Prata; 8 lenda viva, 60 Prata; 9 grão-mestre, 100 Prata; 10 arquimestre, 20 Ouro ou mais.",
                10, "4", "+1 por nível em testes para exercer ofícios", "VANTAGEM", CAT, 34),
            vantagem("VVO",  "Vínculo com Organização",
                "Influência e contatos em uma organização. Posição por nível: 1 associado, 2 membro, 3 respeitado, 4 oficial, 5 líder local, 6 conselho, 7 alto comando, 8 líder regional, 9 líder supremo, 10 controlador oculto.",
                3, "7", "Influência em organização com dezenas de membros por nível", "VANTAGEM", CAT, 35),
            vantagem("VCAP", "Capangas",
                "Seguidores leais. Por nível (máximo, força): 1: 1 fraco; 2: 2 fracos; 3: 3 regulares; 4: 5 regulares; 5: 8 treinados; 6: 12 treinados; 7: 20 veteranos; 8: 30 veteranos; 9: 50 de elite; 10: 100+ de elite superior. Manutenção mensal por indivíduo, na moeda da mesa: fraco 5 Bronze, regular 1 Prata, treinado 3 Prata, veterano 1 Ouro, elite 3 Ouro, elite superior 5 Ouro.",
                5, "5", "+1 aliado ou capanga leal por nível", "VANTAGEM", CAT, 36)
        );
    }

    private List<VantagemConfigDTO> buildRenascimento() {
        final String CAT = "Vantagem de Renascimento";
        return List.of(
            vantagem("VCDA", "Controle de Dano",
                "Permite rolar o dado de dano e decidir quanto efetivamente aplicar. Requer 1 Renascimento.",
                1,  "5",  "Decide quanto do dano rolado aplicar ao alvo", "VANTAGEM", CAT, 37),
            vantagem("VUSI", "Último Sigilo",
                "Oculta completamente a manifestação visual e sensorial de habilidades mágicas. Requer 1 Renascimento.",
                1,  "5",  "Oculta manifestação mágica de habilidades", "VANTAGEM", CAT, 38),
            vantagem("VESC", "Escaramuça",
                "Permite realizar ataques falsos e manobras avançadas de combate. Requer 1 Renascimento.",
                3,  "3",  "Ataques falsos e manobras avançadas de combate por nível", "VANTAGEM", CAT, 39),
            vantagem("VPCO", "Previsão em Combate",
                "Antecipa ações em combate afetando Defesa, Ofensiva ou Reatividade. Requer 2 Renascimentos.",
                3,  "15", "Por nível: +1 em Defesa, Ofensiva ou Reatividade (escolha)", "VANTAGEM", CAT, 40),
            vantagem("VAI",  "Armas Improvisadas",
                "Permite usar armas improvisadas com eficácia crescente. Requer 1 Renascimento.",
                10, "4",  "+1 em Bônus Base de Ataque (B.B.A) e 1 dado de dano por nível com armas improvisadas. O dado começa em D3 e sobe um tipo a cada nível", "VANTAGEM", CAT, 41),
            vantagem("VDNL", "Dano Não Letal",
                "Converte todos os danos causados em danos não letais por contusão. Requer 1 Renascimento.",
                1,  "5",  "Converte danos para tipo contusão (não letal)", "VANTAGEM", CAT, 42),
            vantagem("VAEC", "Ação em Cadeia",
                "Permite agir e atacar durante o Ataque Adicional no mesmo turno. Requer 1 Renascimento.",
                1,  "10", "Agir e atacar durante o Ataque Adicional", "VANTAGEM", CAT, 43),
            vantagem("VATD", "Atenção Difusa",
                "Expande o raio de atenção ao redor do personagem em 1 metro por nível. Requer 1 Renascimento.",
                10, "5",  "+1 metro de raio de atenção ao redor por nível", "VANTAGEM", CAT, 44),
            vantagem("VSNM", "Senso Numérico",
                "Habilidade de precisão numérica excepcional para cálculos instantâneos. Requer 1 Renascimento.",
                1,  "10", "Precisão numérica instantânea em qualquer cálculo", "VANTAGEM", CAT, 45),
            vantagem("VPBF", "Pensamento Bifurcado",
                "Permite executar ações Independente e Padrão simultaneamente no mesmo turno. Requer 1 Renascimento.",
                1,  "10", "Executa ações Independente e Padrão ao mesmo tempo", "VANTAGEM", CAT, 46),
            vantagem("VMEI", "Memória Eidética",
                "Lembra de experiências com detalhes completos de todos os sentidos. Requer 1 Renascimento.",
                1,  "10", "Memória completa e precisa com todos os sentidos", "VANTAGEM", CAT, 47),
            vantagem("VCCO", "Consciência de Combate",
                "Teste de destino (CD 10, com Glória ou Renascimentos) para estimar o bônus principal do alvo. O Mestre rola em segredo 1d100 e 1d6, que diz se o desvio é para cima ou para baixo. Cada nível reduz o desvio em 10. Requer 1 Renascimento.",
                5, "5", "Estima o bônus principal do alvo; cada nível reduz o erro em 10", "VANTAGEM", CAT, 74),
            vantagem("VAMO", "Ameaça Ofensiva",
                "Usa parte da Ameaça (25%) para o alvo perceber um ataque mais forte: com bônus final 100 e Ameaça 100, ele percebe 125 e pode ter de mudar a reação. Requer 1 Renascimento.",
                1, "5", "Soma 25% da Ameaça à força percebida do ataque", "VANTAGEM", CAT, 75),
            vantagem("VIGU", "Instintos de Guerra",
                "Uma vez por nível, usa a soma já rolada em outra ação (rolar para contra-atacar e decidir bloquear no fim), desde que caiba na cena. Requer 1 Renascimento.",
                3, "5", "1 troca de ação por nível, aproveitando a mesma soma", "VANTAGEM", CAT, 76),
            vantagem("VPRF", "Propriocepção Física",
                "Com um teste de Resistência, o personagem se concentra nos ferimentos e estanca sangramentos. Requer 1 Renascimento.",
                1, "5", "Estanca sangramentos com teste de Resistência", "VANTAGEM", CAT, 77),
            vantagem("VFOL", "Foco Lendário",
                "Quem domina o bônus principal escolhe, por nível, uma aptidão para somar a ele, se a narração justificar. Requer 1 Renascimento.",
                3, "5", "Por nível: 1 aptidão escolhida soma ao bônus principal", "VANTAGEM", CAT, 78),
            vantagem("VHAD", "Herdeiro de Adônis",
                "Quem domina os bônus secundários físicos escolhe, por nível, uma aptidão para somar a eles, se a narração justificar. Requer 1 Renascimento.",
                3, "5", "Por nível: 1 aptidão escolhida soma aos bônus secundários físicos", "VANTAGEM", CAT, 79),
            vantagem("VHSI", "Herdeiro de Sísifo",
                "Quem domina os bônus secundários mentais escolhe, por nível, uma aptidão para somar a eles, se a narração justificar. Requer 1 Renascimento.",
                3, "5", "Por nível: 1 aptidão escolhida soma aos bônus secundários mentais", "VANTAGEM", CAT, 80),
            vantagem("VIAH", "Instinto Anti-Heroico",
                "Ataca o inimigo no meio do ataque dele, forçando um teste de percepção. O objetivo continua sendo salvar o aliado que seria acertado. Requer 1 Renascimento.",
                1, "5", "Ataca durante o ataque inimigo para salvar um aliado", "VANTAGEM", CAT, 81),
            vantagem("VCFO", "Corpo Forjado",
                "Aprendendo com as armas, os golpes físicos de contusão podem assumir outra natureza: corte, perfuração, esmagamento, cisalhamento ou laceração. Requer 1 Renascimento.",
                1, "10", "Golpes de contusão podem mudar a natureza do dano", "VANTAGEM", CAT, 82)
        );
    }

    private List<VantagemConfigDTO> buildRaciais() {
        final String CAT = "Vantagem Racial";
        final String TIPO = "INSOLITUS";
        final String CUSTO = "0";
        return List.of(
            // Karzarcryer
            vantagem("VENF", "Elemento Natural: Fogo",
                "Os Karzarcryer possuem afinidade elemental inata com o fogo. Seu sangue draconiano reage ao fogo como fonte de vida, convertendo exposição ao calor extremo em energia vital.",
                1, CUSTO, "Afinidade com fogo como fonte de vida", TIPO, CAT, 48),
            vantagem("VIEF", "Imunidade Elemental: Fogo",
                "Herança draconiana confere imunidade total a qualquer forma de dano do elemento fogo, sejam chamas naturais, feitiços ígneos ou ambientes vulcânicos.",
                1, CUSTO, "Imunidade total a dano do elemento fogo", TIPO, CAT, 49),
            vantagem("VESD", "Estômago de Dragão",
                "O sistema digestivo dos Karzarcryer pode processar substâncias tóxicas, ígneas ou corrosivas sem qualquer efeito adverso. Podem consumir metal fundido, venenos ou compostos ácidos.",
                1, CUSTO, "Processa substâncias tóxicas, ígneas ou corrosivas sem efeitos", TIPO, CAT, 50),
            // Ikaruz
            vantagem("VASA", "Membro Adicional: Asas",
                "Os Ikarúz possuem asas funcionais que permitem voo sustentado. Apesar do nanismo corporal, suas asas são proporcionalmente grandes e poderosas.",
                1, CUSTO, "Asas funcionais que permitem voo sustentado", TIPO, CAT, 51),
            vantagem("VADA", "Adaptação Atmosférica",
                "Biologicamente adaptados a qualquer altitude e pressão atmosférica, os Ikarúz não sofrem penalidades por ambiente de altitude extrema, pressão reduzida ou ventos violentos.",
                1, CUSTO, "Sem penalidades por altitude extrema ou pressão reduzida", TIPO, CAT, 52),
            vantagem("VCAL", "Combate Alado",
                "Técnicas de combate que exploram a mobilidade aérea única dos Ikarúz. Utilizam asas como armas auxiliares e para manobras evasivas em combate.",
                3, CUSTO, "Asas usadas como armas e para manobras evasivas em combate", TIPO, CAT, 53),
            // Hankraz
            vantagem("VPIR", "Piercings Raciais",
                "Os Hankráz nascem com piercings de metal rúnico integrados ao corpo. Estes piercings amplificam capacidades sobrenaturais e funcionam como condutores de energia mística.",
                1, CUSTO, "Piercings rúnicos amplificam capacidades sobrenaturais", TIPO, CAT, 54),
            vantagem("VCEG", "Corpo Esguio",
                "A estrutura corporal extremamente delgada dos Hankráz confere vantagens naturais em furtividade, passagens estreitas e esquiva de ataques.",
                1, CUSTO, "Vantagens em furtividade, passagens estreitas e esquiva", TIPO, CAT, 55),
            vantagem("VVEM", "Vagante entre Mundos",
                "Habilidade única dos Hankráz de perceber e, em alguns casos, acessar brevemente planos de existência paralelos. Podem sentir ecos de outros mundos e criaturas planares.",
                1, CUSTO, "Percebe e acessa brevemente planos de existência paralelos", TIPO, CAT, 56),
            // Humano
            vantagem("VAHU", "Adaptabilidade Humana",
                "Os humanos são mestres da adaptação. Esta vantagem reflete sua capacidade única de desenvolver proficiência em qualquer área de conhecimento ou habilidade.",
                1, CUSTO, "Proficiência em qualquer área de conhecimento ou habilidade", TIPO, CAT, 57),
            vantagem("VRHU", "Resiliência Humana",
                "A força de vontade humana permite recuperação acelerada de condições adversas como veneno, doenças, fadiga e condições debilitantes.",
                1, CUSTO, "Recuperação acelerada de veneno, doenças, fadiga e debilitações", TIPO, CAT, 58),
            vantagem("VVHU", "Versatilidade Humana",
                "Os humanos não possuem restrições raciais no aprendizado. Podem aprender vantagens de qualquer categoria sem pré-requisitos relacionados à raça ou linhagem.",
                1, CUSTO, "Aprende vantagens de qualquer categoria sem restrições raciais", TIPO, CAT, 59),
            vantagem("VEIN", "Espírito Inabalável",
                "A mente humana possui resistência natural a influências sobrenaturais. Efeitos de medo, encantamento e manipulação mental têm eficácia reduzida contra humanos.",
                1, CUSTO, "Resistência natural a medo, encantamento e manipulação mental", TIPO, CAT, 60),
            vantagem("VLCI", "Legado de Civilização",
                "Os humanos construíram as maiores civilizações de Klayrah. Esta herança confere habilidades naturais em negociação, diplomacia e navegação em estruturas sociais.",
                1, CUSTO, "Habilidades em negociação, diplomacia e estruturas sociais", TIPO, CAT, 61),
            // Anakarys
            vantagem("VANA", "Armas Naturais Aprimoradas",
                "Os Anakarys possuem garras, presas e membros naturais de combate aprimorados. Suas armas naturais são mais afiadas e poderosas que as de outras raças.",
                1, CUSTO, "Garras e presas mais afiadas e poderosas", TIPO, CAT, 62),
            vantagem("VDES", "Deslocamento Especial",
                "Os Anakarys possuem um modo único de movimento — escalar, rastejar ou saltar com eficiência sobrenatural, navegando terrenos intransponíveis para outras raças.",
                1, CUSTO, "Escalar, rastejar e saltar com eficiência sobrenatural", TIPO, CAT, 63),
            vantagem("VAAR", "Ataque Adicional Racial",
                "Versão racial e limitada do Ataque Adicional. Os Anakarys podem realizar um ataque extra por turno, mas apenas com armas naturais e somente contra alvos de tamanho igual ou menor.",
                1, CUSTO, "Ataque extra por turno apenas com armas naturais vs alvos iguais ou menores", TIPO, CAT, 64),
            // Atlas
            vantagem("VMAB", "Membros Adicionais: Braços",
                "Os Atlas possuem dois pares de braços plenamente funcionais — quatro braços no total. Esta anatomia monstruosa permite empunhar múltiplas armas ou escudos simultaneamente, realizar ações de alcance com pares independentes e carregar cargas que seriam impossíveis para raças bípedes comuns.",
                1, CUSTO, "4 braços funcionais: pode empunhar até 4 armas de uma mão (ou 2 de duas mãos), segurar escudo e arma simultaneamente em ambos os pares, e carregar o dobro da capacidade normal", TIPO, CAT, 65)
        );
    }
}
