package br.com.hydroom.rpg.fichacontrolador.service.mesa;

import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.EstadoDaMesaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoJogadorResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.mesa.MesaDoMestreResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPresencaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.CanalEventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Monta o estado da mesa como cada papel pode vê-lo. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MesaLeitura {

    /** A tela escondida fecha o canal sozinha: só conta como fora depois desta folga. */
    private static final Duration FOLGA = Duration.ofMinutes(2);

    private final MesaOnlineService mesaOnlineService;
    private final MesaPresencaRepository presencaRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final FichaRepository fichaRepository;
    private final AuthorizationService autorizacao;
    private final JogoService jogoService;
    private final CanalEventos canal;

    /** Uma presença de quem continua aprovado no jogo, já com o que as duas telas mostram. */
    private record Presente(MesaPresenca presenca, Usuario usuario, String nome, boolean mestre, boolean fora) {
    }

    public EstadoDaMesaResponse estado(Long jogoId) {
        boolean mestre = autorizacao.isMestreNoJogo(jogoId);
        MesaOnline mesa = mesaOnlineService.aberta(jogoId).orElse(null);
        if (mesa == null) {
            return mestre ? MesaDoMestreResponse.FECHADA : MesaDoJogadorResponse.FECHADA;
        }
        Long eu = jogoService.getUsuarioAtualId();
        List<Presente> presentes = presentes(jogoId, mesa);
        MesaPresenca minha = presentes.stream()
                .map(Presente::presenca)
                .filter(p -> p.getUsuarioId().equals(eu))
                .findFirst()
                .orElse(null);
        boolean entrei = minha != null;
        boolean queroRolar = entrei && minha.getQuerRolarEm() != null;

        if (mestre) {
            var pessoas = presentes.stream()
                    .map(p -> new MesaDoMestreResponse.Pessoa(p.nome(), null, p.usuario().urlDaFotoPequena(),
                            p.mestre(), p.usuario().getId().equals(eu), p.fora(), p.presenca().getFichaId(),
                            p.usuario().getNome(), p.presenca().getQuerRolarEm() != null))
                    .toList();
            return new MesaDoMestreResponse(true, mesa.getCodigo(), mesa.isRolagemLivre(), entrei, queroRolar,
                    pessoas, List.of(), List.of(), false, List.of());
        }
        var pessoas = presentes.stream()
                .map(p -> new MesaDoJogadorResponse.Pessoa(p.nome(), null, p.usuario().urlDaFotoPequena(),
                        p.mestre(), p.usuario().getId().equals(eu), p.fora()))
                .toList();
        return new MesaDoJogadorResponse(true, mesa.getCodigo(), mesa.isRolagemLivre(), entrei, queroRolar,
                pessoas, List.of(), List.of(), false);
    }

    /** Mestre primeiro, depois a ordem de entrada. */
    private List<Presente> presentes(Long jogoId, MesaOnline mesa) {
        List<Object[]> aprovados = participanteRepository.findAprovadosParaEventos(jogoId, UsuarioStatus.BANIDO);
        Set<Long> ids = aprovados.stream().map(p -> (Long) p[0]).collect(Collectors.toSet());
        Set<Long> mestres = aprovados.stream()
                .filter(p -> p[2] == RoleJogo.MESTRE)
                .map(p -> (Long) p[0])
                .collect(Collectors.toSet());
        List<MesaPresenca> presencas = presencaRepository.findByMesaIdAndSaiuEmIsNull(mesa.getId()).stream()
                .filter(p -> ids.contains(p.getUsuarioId()))
                .sorted(Comparator.comparing((MesaPresenca p) -> !mestres.contains(p.getUsuarioId()))
                        .thenComparing(MesaPresenca::getEntrouEm)
                        .thenComparing(MesaPresenca::getId))
                .toList();
        Map<Long, Usuario> usuarios = usuarioRepository
                .findAllById(presencas.stream().map(MesaPresenca::getUsuarioId).toList()).stream()
                .collect(Collectors.toMap(Usuario::getId, Function.identity()));
        Map<Long, String> nomes = fichaRepository
                .findAllById(presencas.stream().map(MesaPresenca::getFichaId).filter(Objects::nonNull).toList())
                .stream()
                .collect(Collectors.toMap(Ficha::getId, Ficha::getNome));

        return presencas.stream()
                .map(p -> {
                    Usuario usuario = usuarios.get(p.getUsuarioId());
                    boolean mestre = mestres.contains(p.getUsuarioId());
                    // Sem o personagem, nunca o nome da conta: os jogadores leem esta lista
                    String nome = mestre ? "Mestre" : nomes.getOrDefault(p.getFichaId(), "Personagem");
                    return new Presente(p, usuario, nome, mestre, canal.foraHa(usuario.getEmail(), FOLGA));
                })
                .toList();
    }
}
