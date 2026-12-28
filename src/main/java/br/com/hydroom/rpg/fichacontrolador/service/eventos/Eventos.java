package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.UsuarioStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Publica as mudanças. Quem chama é o service que grava, dentro da sua transação: os
 * destinatários são resolvidos na hora, na mesma conexão, e o envio só acontece depois do commit.
 *
 * <p>{@code oQue} completa a frase depois de quem fez ("deu 5 de dano"); pode ser nulo. Não leva
 * nome de NPC nem título ou texto de anotação.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class Eventos {

    public static final String CABECALHO_CLIENTE = "X-Cliente-Id";
    private static final Pattern CLIENTE_VALIDO = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final CanalEventos canal;
    private final JogoParticipanteRepository participanteRepository;
    private final FichaVisibilidadeRepository visibilidadeRepository;
    private final JogoRepository jogoRepository;
    private final UsuarioRepository usuarioRepository;

    /** Uma parte da ficha mudou. Anotação usa {@link #anotacao}. */
    public void ficha(Ficha ficha, Parte parte, String oQue) {
        mudancaNaFicha(ficha, parte, true, parte == Parte.FICHA || parte == Parte.ESTADO, oQue);
    }

    /** Mudou imagem que quem vê o NPC enxerga: ele também precisa saber. */
    public void imagens(Ficha ficha, String oQue) {
        mudancaNaFicha(ficha, Parte.IMAGENS, true, true, oQue);
    }

    /** O dono só fica sabendo se a anotação é (ou era) visível para ele. */
    public void anotacao(Ficha ficha, boolean visivelAoDono, String oQue) {
        mudancaNaFicha(ficha, Parte.ANOTACOES, visivelAoDono, false, oQue);
    }

    private void mudancaNaFicha(Ficha ficha, Parte parte, boolean avisaDono, boolean avisaQuemVeONpc,
                                String oQue) {
        Long jogoId = ficha.getJogo().getId();
        List<Pessoa> aprovados = aprovados(jogoId);
        Evento evento = evento("ficha", jogoId, ficha.getId(), parte.codigo(), agora(), aprovados, oQue);
        Set<String> mestres = mestres(aprovados);

        if (!ficha.isNpc()) {
            if (avisaDono) {
                mestres.addAll(emails(aprovados, ficha.getJogadorId()));
            }
            publicar(mestres, evento);
            return;
        }
        publicar(mestres, evento);
        if (avisaQuemVeONpc) {
            Set<String> podemVer = quemVeONpc(ficha, aprovados);
            podemVer.removeAll(mestres);
            publicar(podemVer, evento.semTexto());
        }
    }

    /** A lista de fichas do jogo mudou (ficha criada, excluída ou com outro status). */
    public void fichas(Ficha ficha, String oQue) {
        Long jogoId = ficha.getJogo().getId();
        List<Pessoa> aprovados = aprovados(jogoId);
        Evento evento = evento("fichas", jogoId, null, null, agora(), aprovados, oQue);
        Set<String> mestres = mestres(aprovados);

        if (!ficha.isNpc()) {
            mestres.addAll(emails(aprovados, ficha.getJogadorId()));
            publicar(mestres, evento);
            return;
        }
        publicar(mestres, evento);
        Set<String> podemVer = quemVeONpc(ficha, aprovados);
        podemVer.removeAll(mestres);
        publicar(podemVer, evento.semTexto());
    }

    /** Quem vê um NPC mudou: todos recarregam a lista, sem saber qual nem por quê. */
    public void visibilidade(Long jogoId) {
        List<Pessoa> aprovados = aprovados(jogoId);
        publicar(todos(aprovados), evento("fichas", jogoId, null, null, agora(), aprovados, null).semTexto());
    }

    /** Vai para os Mestres e para a pessoa afetada, esteja em que situação estiver. */
    public void participantes(Long jogoId, Long usuarioId, String oQue) {
        List<Pessoa> aprovados = aprovados(jogoId);
        Set<String> destinos = mestres(aprovados);
        usuarioRepository.findById(usuarioId).ifPresent(afetado -> destinos.add(afetado.getEmail()));
        publicar(destinos, evento("participantes", jogoId, null, null, agora(), aprovados, oQue));
    }

    /** Alguém da mesa mudou de aparência: todos os aprovados releem os participantes. */
    public void aparencia(Long jogoId) {
        List<Pessoa> aprovados = aprovados(jogoId);
        publicar(todos(aprovados), evento("participantes", jogoId, null, null, agora(), aprovados, null));
    }

    /** O jogo mudou. Em exclusão, chamar antes de remover as participações. */
    public void jogo(Long jogoId, String oQue) {
        List<Pessoa> aprovados = aprovados(jogoId);
        publicar(todos(aprovados), evento("jogo", jogoId, null, null, agora(), aprovados, oQue));
    }

    /** Aviso publicado, editado, fixado ou apagado: a mesa relê o mural. Sem título nem texto. */
    public void mural(Long jogoId, String oQue) {
        List<Pessoa> aprovados = aprovados(jogoId);
        publicar(todos(aprovados), evento("jogo", jogoId, null, "mural", agora(), aprovados, oQue));
    }

    /** Algo que todos da mesa online podem ver. Sem frase: a tela relê pela API. */
    public void mesa(Long jogoId) {
        List<Pessoa> aprovados = aprovados(jogoId);
        publicar(todos(aprovados), evento("mesa", jogoId, null, null, agora(), aprovados, null));
    }

    /** Jogada escondida e o que só o Mestre sabe. Nunca troque por {@link #mesa}: denunciaria a jogada. */
    public void mesaSoDoMestre(Long jogoId) {
        List<Pessoa> aprovados = aprovados(jogoId);
        publicar(mestres(aprovados), evento("mesa", jogoId, null, null, agora(), aprovados, null));
    }

    /** Chamada da mesa: os Mestres e os donos das fichas chamadas. */
    public void mesaPara(Long jogoId, Collection<Long> usuarioIds) {
        List<Pessoa> aprovados = aprovados(jogoId);
        Set<String> destinos = mestres(aprovados);
        usuarioIds.forEach(id -> destinos.addAll(emails(aprovados, id)));
        publicar(destinos, evento("mesa", jogoId, null, null, agora(), aprovados, null));
    }

    /** Conta bloqueada: os canais dela fecham depois do commit; a tela reabre e recebe 401. */
    public void contaBloqueada(String email) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                canal.desconectar(email);
            }
        });
    }

    /**
     * Toda gravação de configuração: soma a versão das regras do jogo e avisa. Fica para o fim da
     * transação, uma vez por jogo: criar um jogo ou importar passa por aqui centenas de vezes.
     */
    public void regras(Long jogoId) {
        boolean marcado = TransactionSynchronizationManager.getSynchronizations().stream()
                .anyMatch(s -> s instanceof AvisoDeRegras aviso && aviso.jogoId.equals(jogoId));
        if (!marcado) {
            TransactionSynchronizationManager.registerSynchronization(new AvisoDeRegras(jogoId));
        }
    }

    /** Proposta da IA que o Mestre aplicou. Chamar antes das gravações, que também chamam {@link #regras}. */
    public void regrasPelaIa(Long jogoId) {
        regras(jogoId);
        TransactionSynchronizationManager.getSynchronizations().stream()
                .filter(s -> s instanceof AvisoDeRegras aviso && aviso.jogoId.equals(jogoId))
                .forEach(s -> ((AvisoDeRegras) s).pelaIa = true);
    }

    /** Quantas pessoas do jogo, fora quem pergunta, estão com o site aberto agora. */
    public int pessoasConectadas(Long jogoId, String emailDeQuemPergunta) {
        return canal.quantosConectados(todos(aprovados(jogoId)), emailDeQuemPergunta);
    }

    private final class AvisoDeRegras implements TransactionSynchronization {
        private final Long jogoId;
        private boolean pelaIa;

        private AvisoDeRegras(Long jogoId) {
            this.jogoId = jogoId;
        }

        @Override
        public void beforeCommit(boolean readOnly) {
            jogoRepository.somarVersaoRegras(jogoId);
            Long versao = jogoRepository.findVersaoRegras(jogoId).orElse(null);
            List<Pessoa> aprovados = aprovados(jogoId);
            Evento evento = evento("regras", jogoId, null, null, versao, aprovados, "mudou as regras do jogo");
            publicar(todos(aprovados), pelaIa ? evento.comResumo("O Mestre, pela IA, mudou as regras do jogo") : evento);
        }
    }

    private record Pessoa(Long usuarioId, String email, RoleJogo role) {
    }

    private List<Pessoa> aprovados(Long jogoId) {
        return participanteRepository.findAprovadosParaEventos(jogoId, UsuarioStatus.BANIDO).stream()
                .map(p -> new Pessoa((Long) p[0], (String) p[1], (RoleJogo) p[2]))
                .toList();
    }

    private static Set<String> mestres(List<Pessoa> aprovados) {
        Set<String> emails = new LinkedHashSet<>();
        aprovados.stream().filter(p -> p.role() == RoleJogo.MESTRE).forEach(p -> emails.add(p.email()));
        return emails;
    }

    private static Set<String> todos(List<Pessoa> aprovados) {
        Set<String> emails = new LinkedHashSet<>();
        aprovados.forEach(p -> emails.add(p.email()));
        return emails;
    }

    private static List<String> emails(List<Pessoa> aprovados, Long usuarioId) {
        return aprovados.stream().filter(p -> p.usuarioId().equals(usuarioId)).map(Pessoa::email).toList();
    }

    private Set<String> quemVeONpc(Ficha npc, List<Pessoa> aprovados) {
        if (npc.isVisivelGlobalmente()) {
            return todos(aprovados);
        }
        Set<String> emails = new LinkedHashSet<>();
        visibilidadeRepository.findJogadorIdsByFichaId(npc.getId())
                .forEach(jogadorId -> emails.addAll(emails(aprovados, jogadorId)));
        return emails;
    }

    private Evento evento(String tipo, Long jogoId, Long fichaId, String parte, Long v,
                          List<Pessoa> aprovados, String oQue) {
        String autor = autor(aprovados);
        String resumo = autor == null || oQue == null
                ? null
                : (autor.equals("MESTRE") ? "O Mestre " : "O jogador ") + oQue;
        return new Evento(tipo, jogoId, fichaId, parte, v, origem(), autor, resumo);
    }

    private static String autor(List<Pessoa> aprovados) {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null) {
            return null;
        }
        boolean mestre = autenticacao.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))
                || aprovados.stream().anyMatch(p -> p.role() == RoleJogo.MESTRE
                && p.email().equals(autenticacao.getName()));
        return mestre ? "MESTRE" : "JOGADOR";
    }

    /** Devolvido para as outras pessoas, por isso só passa o formato esperado. */
    private static String origem() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes requisicao)) {
            return null;
        }
        String cliente = requisicao.getRequest().getHeader(CABECALHO_CLIENTE);
        return cliente != null && CLIENTE_VALIDO.matcher(cliente).matches() ? cliente : null;
    }

    private static long agora() {
        return System.currentTimeMillis();
    }

    private void publicar(Set<String> emails, Evento evento) {
        if (emails.isEmpty()) {
            return;
        }
        List<String> destinos = new ArrayList<>(emails);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                canal.enviar(destinos, evento);
            }
        });
    }
}
