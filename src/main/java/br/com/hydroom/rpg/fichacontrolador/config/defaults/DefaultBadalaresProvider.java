package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.BadalarConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoBadalar;
import org.springframework.stereotype.Component;

import java.util.List;

/** Os 11 Badalares de fábrica: 4 fundamentais e 7 avançados. O resto o Mestre cadastra. */
@Component
public class DefaultBadalaresProvider {

    public List<BadalarConfigDTO> get() {
        return List.of(
            new BadalarConfigDTO("Ryūkanki", TipoBadalar.FUNDAMENTAL, null, 3,
                    "Véu de Essência em volta do corpo: barra drenagens, possessões, leitura e pressão de aura, e estabiliza corpo e mente.",
                    "Bloqueio ou Raciocínio",
                    "+8 contra magias que afetam mente ou Essência. Recupera 1 de Essência por turno fora de combate direto.",
                    "Mais Essência amplia o efeito.",
                    "Teste de Raciocínio com Ryūshikan, para achar e forçar brechas no véu.",
                    "Auto Controle + Bloqueio (CD 28); Resistência + Atletismo (CD 30); Percepção + Observação (CD 26). 3 sucessos: Aura Estável (menos penalidade de fadiga, +5 contra aura passiva). 2: +2 contra aura passiva, -1 em testes de Essência sob pressão. 1 ou 0: -2 em Reflexos ou B.B.M por 1 combate."),
            new BadalarConfigDTO("Ryūkage-nin", TipoBadalar.FUNDAMENTAL, null, 3,
                    "Apaga a presença espiritual: some da percepção mágica, passa por sensores de aura e emboscadas e evita magias guiadas por presença.",
                    "Reflexos ou Percepção",
                    "+10 em Furtividade e para resistir a rastreio mágico.",
                    null,
                    "Teste de Percepção com Ryūen’no’Kai, para sentir traços e vibrações.",
                    "Furtividade + Reflexos (CD 31); Arte da Fuga + Prestidigitação (CD 28); Prontidão + Sentir Motivação (CD 30). 3 sucessos: Véu da Essência (até 3 turnos sem detecção mágica, +10 em Furtividade). 2: oculta por 1 turno, revela ao usar magia. 1 ou menos: descoberto, 1d12 de dano mágico ou penalidade narrativa."),
            new BadalarConfigDTO("Ryūenken", TipoBadalar.FUNDAMENTAL, 5, 2,
                    "Libera a Essência num campo de presença: intimida, fortalece ataques físicos ou mágicos e quebra defesas fracas e ilusões.",
                    "B.B.M ou B.B.A",
                    "+6 em ataques físicos ou mágicos e +3d6 de dano. Não regenera.",
                    null,
                    "Teste de Bloqueio com Ryūtensei, para resistir à pressão com defesa em movimento.",
                    "B.B.M ou B.B.A + Auto Controle (CD 32); Resistência + Atletismo ou Aparar (CD 30); Prontidão + Prestidigitação (CD 28). 3 sucessos: Pressão Controlada (1x por combate, +1d8 em ataque ou defesa, ignora 10 de resistência). 2: ativa a Pressão, com 1 turno de exaustão depois. 1 ou menos: 1d10 de dano e aura desregulada por 1 combate."),
            new BadalarConfigDTO("Ryūseiritsu", TipoBadalar.FUNDAMENTAL, 6, null,
                    "A voz própria da alma: desperta uma técnica única do personagem, que ignora muitas regras comuns e evolui com ele.",
                    "Raciocínio ou Percepção",
                    "+10 em testes da especialidade. Pode curar ferimentos ou recuperar 1d4 de Essência, se for genuíno.",
                    "Custa 6 ou mais, conforme o efeito criado.",
                    "Teste de Raciocínio com Ryūkanki, para conter o impacto da alma adversária.",
                    "Raciocínio + aptidão pessoal (CD 35); Sentir Motivação + Auto Controle (CD 32); Observação + Investigação (CD 30). 3 sucessos: habilidade única definitiva. 2: desperta, mas precisa estabilizar depois. 1 ou menos: fragmentos, -2 em concentração até treinar de novo."),
            new BadalarConfigDTO("Ryūshikan", TipoBadalar.AVANCADO, 3, null,
                    "Concentra a Essência nos olhos ou em um ponto do corpo: revela auras, magias invisíveis, ilusões, mentiras e fraquezas.",
                    "Percepção ou Raciocínio",
                    "+12 para detectar Essência, manipulações e disfarces.",
                    null,
                    "Teste de Auto Controle com Ryūmeinin, para manter intenções e aura ocultas.",
                    "Percepção + Investigação + Raciocínio (CD 33); Observação + Sentir Motivação + Bloqueio (CD 31); Prontidão + Auto Controle + B.B.M (CD 32). 2 de 3 sucessos: domínio completo."),
            new BadalarConfigDTO("Ryūmeinin", TipoBadalar.AVANCADO, null, 3,
                    "Esconde por completo a própria Essência, inclusive a de golpes e magias: infiltra áreas protegidas e engana barreiras espirituais.",
                    "Reflexos ou Raciocínio",
                    "+10 contra qualquer detecção espiritual.",
                    null,
                    "Teste de Percepção com Ryūshikan, para notar os rastros mais sutis.",
                    "Furtividade + Reflexos + B.B.A (CD 34); Auto Controle + Prestidigitação + Raciocínio (CD 32); Sentir Motivação + Resistência + Percepção (CD 33). Precisa dos 3 sucessos para domínio completo."),
            new BadalarConfigDTO("Ryūen’no’Kai", TipoBadalar.AVANCADO, 4, null,
                    "Expande a Essência ao redor: mapeia seres, emoções e armadilhas, pressente emboscadas e espalha a ameaça em área.",
                    "Percepção ou Raciocínio",
                    "+10 para detectar ameaças, armadilhas ou emoções. A ativação dura 1 turno.",
                    "Alcance de 1 metro por ponto de Essência total.",
                    "Teste de Reflexos com Ryūkage-nin, para se mover sem deixar vestígios.",
                    "Percepção + Observação + Raciocínio (CD 33); Sentir Motivação + Investigação + Bloqueio (CD 31); Resistência + Auto Controle + Prontidão (CD 32). 2 de 3 sucessos: domínio."),
            new BadalarConfigDTO("Ryūnozan", TipoBadalar.AVANCADO, 3, 1,
                    "Imbui armas, armaduras, runas e objetos com a própria Essência, fortalecendo-os e dando efeitos espirituais.",
                    "B.B.A ou B.B.M",
                    "Bônus de dano ou defesa no objeto imbuído. A ativação é por objeto.",
                    "+1d6 de dano ou defesa a cada 10 de Essência; cada 20 usados dão 1 efeito elemental simples.",
                    "Teste de Bloqueio com Ryūkanki, para se defender da alma infundida no golpe.",
                    "B.B.A + Aparar + Atletismo (CD 34); Auto Controle + Raciocínio + Prestidigitação (CD 33); Resistência + Guarda + Bloqueio (CD 32). Precisa dos 3 sucessos para domínio total."),
            new BadalarConfigDTO("Ryūkyoku", TipoBadalar.AVANCADO, 6, null,
                    "Condensa toda a Essência num único ponto para um golpe ou uma defesa absoluta. Uso constante é arriscado.",
                    "B.B.A, B.B.M, Bloqueio ou Raciocínio",
                    "+15 no teste e ignora defesas comuns.",
                    "Cada 12 de Essência total dá +1d8 de dano ou defesa.",
                    "Teste de Reflexos com Ryūtensei, para se esquivar da força bruta.",
                    "B.B.A + Atletismo + Resistência (CD 35); Auto Controle + Raciocínio + Prontidão (CD 34); Guarda + Reflexos + Sentir Motivação (CD 33). Precisa dos 3 sucessos; técnica de alto risco."),
            new BadalarConfigDTO("Ryūseiken", TipoBadalar.AVANCADO, null, 3,
                    "Postura que junta manter e expandir a aura: armadura viva para lutas longas, base dos demais Badalares.",
                    "Bloqueio ou B.B.M",
                    "+8 em defesas e +2 contra exaustão ou colapso. Cura 1d4 de vida por turno em combate.",
                    "A cada 10 de Essência total, +1 turno sem penalidade.",
                    "Teste de Raciocínio com Ryūkyoku, para explorar aberturas na postura.",
                    "Resistência + Bloqueio + Auto Controle (CD 34); B.B.M + Guarda + Raciocínio (CD 33); Sentir Motivação + Prontidão + Percepção (CD 32). 2 de 3 sucessos: domínio."),
            new BadalarConfigDTO("Ryūtensei", TipoBadalar.AVANCADO, 3, null,
                    "Alterna o fluxo da Essência entre ataque e defesa, fortalecendo uma parte e reduzindo outra para confundir o inimigo.",
                    "Reflexos, B.B.A ou B.B.M",
                    "+6 em reações e duas ações leves sem penalidade. Esquivar trocando recupera 1 de Essência.",
                    "+1 de Essência por troca no mesmo turno. A cada 10 de Essência total, +1 rolagem reativa por combate.",
                    "Teste de Raciocínio com Ryūshikan, para antecipar o ritmo.",
                    "Reflexos + Prontidão + Atletismo (CD 34); Auto Controle + Raciocínio + Sentir Motivação (CD 33); B.B.A + Guarda + Prestidigitação (CD 32). Precisa dos 3 sucessos.")
        );
    }
}
