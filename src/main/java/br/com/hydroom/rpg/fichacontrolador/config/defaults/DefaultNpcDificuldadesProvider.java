package br.com.hydroom.rpg.fichacontrolador.config.defaults;

import br.com.hydroom.rpg.fichacontrolador.dto.defaults.NpcDificuldadeConfigDTO;
import br.com.hydroom.rpg.fichacontrolador.model.FocoNpc;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dificuldades de NPC de um jogo novo: cinco níveis por foco.
 *
 * <p>Valores sugeridos, o dono revê (achados/PADROES.md, seção 4). Todos ficam em até 10, o limitador
 * do nível 1, para o NPC novo poder ser salvo.</p>
 */
@Component
public class DefaultNpcDificuldadesProvider {

    private static final List<String> SIGLAS = List.of("FOR", "AGI", "VIG", "SAB", "INT", "INTU", "AST");

    private record Nivel(String nome, int doFoco, int demais, int percentual) {}

    private static final List<Nivel> NIVEIS = List.of(
            new Nivel("Fácil", 3, 2, 70),
            new Nivel("Médio", 5, 3, 100),
            new Nivel("Difícil", 7, 4, 130),
            new Nivel("Elite", 9, 5, 160),
            new Nivel("Chefe", 10, 6, 200));

    public List<NpcDificuldadeConfigDTO> get() {
        List<NpcDificuldadeConfigDTO> modelos = new ArrayList<>();
        for (FocoNpc foco : FocoNpc.values()) {
            String rotulo = foco == FocoNpc.FISICO ? "Físico" : "Mágico";
            List<String> doFoco = foco == FocoNpc.FISICO ? List.of("FOR", "AGI", "VIG") : List.of("SAB", "INT", "INTU");
            for (Nivel nivel : NIVEIS) {
                Map<String, Integer> valores = new LinkedHashMap<>();
                SIGLAS.forEach(s -> valores.put(s, doFoco.contains(s) ? nivel.doFoco() : nivel.demais()));
                modelos.add(new NpcDificuldadeConfigDTO(
                        nivel.nome() + " (" + rotulo + ")", foco, modelos.size() + 1, valores, nivel.percentual()));
            }
        }
        return modelos;
    }
}
