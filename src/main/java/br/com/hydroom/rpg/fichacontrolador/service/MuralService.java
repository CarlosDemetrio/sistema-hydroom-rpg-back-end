package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Aviso;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.AvisoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/** Avisos do Mestre para a mesa. Quem pode é decidido no controller. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MuralService {

    static final int MAXIMO_DE_AVISOS = 200;

    private final AvisoRepository avisoRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final JogoRepository jogoRepository;
    private final UsuarioRepository usuarioRepository;
    private final Eventos eventos;

    public List<Aviso> listar(Long jogoId) {
        exigirJogo(jogoId);
        return avisoRepository.findDoJogo(jogoId);
    }

    /** Quem está lendo: o Mestre não tem avisos novos; os demais, o que veio depois do que marcaram. */
    public record Leitor(boolean mestre, LocalDateTime lidoEm) {
        public boolean ehNovo(Aviso aviso) {
            return !mestre && (lidoEm == null || aviso.getPublicadoEm().isAfter(lidoEm));
        }
    }

    public Leitor leitor(Long jogoId, String email) {
        List<JogoParticipante> linhas = participanteRepository.findDoUsuarioNoJogo(jogoId, email);
        boolean mestre = linhas.stream().anyMatch(p -> p.isMestre() && p.isAprovado());
        LocalDateTime lidoEm = linhas.stream().map(JogoParticipante::getMuralLidoEm)
                .filter(Objects::nonNull).max(Comparator.naturalOrder()).orElse(null);
        return new Leitor(mestre, lidoEm);
    }

    public long contarNovos(Long jogoId, String email) {
        exigirJogo(jogoId);
        Leitor leitor = leitor(jogoId, email);
        if (leitor.mestre()) {
            return 0;
        }
        return leitor.lidoEm() == null
                ? avisoRepository.countByJogoId(jogoId)
                : avisoRepository.countByJogoIdAndPublicadoEmAfter(jogoId, leitor.lidoEm());
    }

    /**
     * {@code ate} é o maior {@code publicadoEm} que a tela mostrou, não a hora de agora: o que foi
     * publicado entre o ler e o marcar continua novo.
     */
    @Transactional
    public void marcarLido(Long jogoId, String email, LocalDateTime ate) {
        exigirJogo(jogoId);
        LocalDateTime agora = agora();
        participanteRepository.avancarMuralLido(jogoId, email, ate.isAfter(agora) ? agora : ate);
    }

    @Transactional
    public Aviso publicar(Long jogoId, String emailDoAutor, String titulo, String conteudo, boolean fixado) {
        Jogo jogo = exigirJogo(jogoId);
        if (avisoRepository.countByJogoId(jogoId) >= MAXIMO_DE_AVISOS) {
            throw new BusinessException(ValidationMessages.Mural.CHEIO);
        }
        Usuario autor = usuarioRepository.findByEmail(emailDoAutor)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado."));
        eventos.mural(jogoId, "publicou um aviso no mural");
        return avisoRepository.save(Aviso.builder()
                .jogo(jogo).autor(autor).titulo(titulo).conteudo(conteudo).fixado(fixado)
                .publicadoEm(agora())
                .build());
    }

    /** Mudar o título ou o texto publica de novo: o aviso volta a ser novo para os jogadores. */
    @Transactional
    public Aviso editar(Long jogoId, Long id, String titulo, String conteudo) {
        Aviso aviso = buscar(jogoId, id);
        if (!aviso.getTitulo().equals(titulo) || !aviso.getConteudo().equals(conteudo)) {
            aviso.setTitulo(titulo);
            aviso.setConteudo(conteudo);
            aviso.setPublicadoEm(agora());
            eventos.mural(jogoId, "editou um aviso do mural");
        }
        return aviso;
    }

    @Transactional
    public Aviso fixar(Long jogoId, Long id, boolean fixado) {
        Aviso aviso = buscar(jogoId, id);
        if (aviso.isFixado() != fixado) {
            aviso.setFixado(fixado);
            eventos.mural(jogoId, fixado ? "fixou um aviso no mural" : "desafixou um aviso do mural");
        }
        return aviso;
    }

    @Transactional
    public void apagar(Long jogoId, Long id) {
        buscar(jogoId, id).delete();
        eventos.mural(jogoId, "apagou um aviso do mural");
    }

    private Aviso buscar(Long jogoId, Long id) {
        exigirJogo(jogoId);
        Aviso aviso = avisoRepository.findByIdAndJogoId(id, jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Aviso", id));
        // Carrega o autor enquanto há sessão: a resposta leva o nome
        aviso.getAutor().getNome();
        return aviso;
    }

    private Jogo exigirJogo(Long jogoId) {
        return jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));
    }

    private static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
