package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.ConfiguracaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.NivelConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoConexaoIa;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ia.ConexaoIaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ia.ConfiguracaoIaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Conexões de IA e o interruptor geral. A chave só existe no retorno de {@link #criarChave}: nunca vai para
 * log, mensagem de erro ou evento.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConexaoIaService {

    private static final String PREFIXO = "hyd_";
    private static final int BYTES_DO_SEGREDO = 32;
    private static final Set<Integer> VALIDADES = Set.of(30, 90, 180);
    private static final int MAXIMO_ATIVAS = 10;
    private static final int MINUTOS_ENTRE_USOS = 5;
    private static final SecureRandom SORTEIO = new SecureRandom();

    private final ConexaoIaRepository conexoes;
    private final ConfiguracaoIaRepository configuracao;
    private final JogoRepository jogos;
    private final UsuarioRepository usuarios;
    private final JogoParticipanteRepository participantes;
    private final AuthorizationService autorizacao;

    // ===== INTERRUPTOR =====

    public boolean ligada() {
        return configuracao.existsByLigadaTrue();
    }

    /** Desligar bloqueia todas as conexões no pedido seguinte, sem apagar nenhuma. */
    @Transactional
    public void definirLigada(boolean ligada) {
        autorizacao.exigirPessoa();
        ConfiguracaoIa atual = configuracao.findById(ConfiguracaoIa.UNICA).orElseGet(ConfiguracaoIa::new);
        atual.setLigada(ligada);
        configuracao.save(atual);
        log.info("Conexões de IA {}", ligada ? "ligadas" : "desligadas");
    }

    // ===== CONEXÕES DA PESSOA =====

    @Transactional
    public ChaveCriada criarChave(Long jogoId, String nome, NivelConexaoIa nivel, int dias) {
        autorizacao.exigirPessoa();
        conferirPedido(nome, nivel, dias);
        Jogo jogo = conferirQuePodeConectar(jogoId);
        String chave = sortearChave();
        ConexaoIa conexao = gravar(jogo, ConexaoIa.builder()
                .nome(nome.trim())
                .nivel(nivel)
                .tipo(TipoConexaoIa.CHAVE)
                .segredoResumo(resumo(chave))
                .final4(chave.substring(chave.length() - 4))
                .expiraEm(agora().plusDays(dias)));
        return new ChaveCriada(conexao, chave);
    }

    /**
     * A conexão de quem entrou pelo login. O nome vem do cliente e só é cortado para caber.
     * Uma por autorização: o segundo clique em "Autorizar" recebe a mesma, em vez de deixar outra ocupando vaga.
     */
    @Transactional
    public ConexaoIa criarPeloLogin(Long jogoId, String nome, NivelConexaoIa nivel, String clienteId,
                                    String autorizacaoId, int dias) {
        // Antes de procurar: o segundo pedido espera o primeiro terminar e enxerga a conexão dele
        usuarios.travar(usuarioAtual().getId());
        Optional<ConexaoIa> jaCriada = conexoes.findByAutorizacaoId(autorizacaoId);
        if (jaCriada.isPresent()) {
            return jaCriada.filter(c -> c.getJogo().getId().equals(jogoId) && c.getNivel() == nivel && vale(c.getId()))
                    .orElseThrow(() -> new ConflictException("Este pedido de autorização já foi usado."));
        }
        Jogo jogo = conferirQuePodeConectar(jogoId);
        return gravar(jogo, ConexaoIa.builder()
                .nome(nome.length() > ConexaoIa.NOME_MAX ? nome.substring(0, ConexaoIa.NOME_MAX) : nome)
                .nivel(nivel)
                .tipo(TipoConexaoIa.OAUTH)
                .clienteId(clienteId)
                .autorizacaoId(autorizacaoId)
                .expiraEm(agora().plusDays(dias)));
    }

    public boolean jaCriada(String autorizacaoId) {
        return conexoes.findByAutorizacaoId(autorizacaoId).isPresent();
    }

    /** Trava a conta: o limite vale também para pedidos simultâneos. */
    @Transactional
    public Jogo conferirQuePodeConectar(Long jogoId) {
        autorizacao.exigirPessoa();
        Jogo jogo = jogos.findById(jogoId).orElseThrow(() -> new ResourceNotFoundException("Jogo", jogoId));
        Usuario usuario = usuarioAtual();
        // Direto na participação: o isMestreNoJogo deixaria passar o administrador
        if (!participantes.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuario.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            throw new ForbiddenException("Apenas o Mestre do jogo pode conectar uma IA a ele.");
        }
        if (!ligada()) {
            throw new ConflictException("As conexões de IA estão desligadas pelo administrador.");
        }
        usuarios.travar(usuario.getId());
        if (conexoes.contarAtivas(usuario.getId(), agora()) >= MAXIMO_ATIVAS) {
            throw new ConflictException("Você já tem " + MAXIMO_ATIVAS + " IAs conectadas. Desconecte uma para conectar outra.");
        }
        return jogo;
    }

    private ConexaoIa gravar(Jogo jogo, ConexaoIa.ConexaoIaBuilder nova) {
        Usuario usuario = usuarioAtual();
        ConexaoIa conexao = conexoes.save(nova.usuario(usuario).jogo(jogo).build());
        // Com a conta travada: quem foi banido ou removido enquanto pedia não fica com uma conexão à espera da volta
        if (conexoes.findQueVale(conexao.getId(), agora()).isEmpty()) {
            throw new ForbiddenException("Apenas o Mestre do jogo pode conectar uma IA a ele.");
        }
        log.info("Conexão de IA {} criada pelo usuário {} no jogo {}", conexao.getId(), usuario.getId(), jogo.getId());
        return conexao;
    }

    /** Os jogos que a pessoa pode ligar a uma IA. */
    public List<Jogo> jogosParaConectar() {
        autorizacao.exigirPessoa();
        return participantes.findByUsuarioIdNotDeleted(usuarioAtual().getId()).stream()
                .filter(p -> p.getRole() == RoleJogo.MESTRE && p.getStatus() == StatusParticipante.APROVADO)
                .map(JogoParticipante::getJogo).distinct().sorted(Comparator.comparing(Jogo::getNome)).toList();
    }

    /** Só as próprias, mesmo para o administrador. */
    public List<ConexaoIa> listar() {
        autorizacao.exigirPessoa();
        return conexoes.findDoUsuario(usuarioAtual().getId());
    }

    /** A própria, ou qualquer uma para o administrador. A alheia responde como se não existisse. */
    @Transactional
    public void revogar(Long id) {
        autorizacao.exigirPessoa();
        Usuario usuario = usuarioAtual();
        ConexaoIa conexao = conexoes.findById(id)
                .filter(c -> c.getUsuario().getId().equals(usuario.getId()) || autorizacao.isAdmin())
                .orElseThrow(() -> new ResourceNotFoundException("Conexão não encontrada."));
        if (conexao.getRevogadaEm() == null) {
            conexao.setRevogadaEm(agora());
            conexoes.apagarAutorizacoesRevogadas();
            log.info("Conexão de IA {} revogada pelo usuário {}", id, usuario.getId());
        }
    }

    // ===== PERDA DE ACESSO =====

    /** De vez: liberar ou promover a conta depois não faz as chaves antigas voltarem a valer. */
    @Transactional
    public void revogarDaConta(Long usuarioId) {
        usuarios.travar(usuarioId);
        registrarPerda(conexoes.revogarDoUsuario(usuarioId, agora()), usuarioId);
    }

    /** Como {@link #revogarDaConta}, só no jogo. Quem perdeu outro papel e segue Mestre dele não perde a conexão. */
    @Transactional
    public void revogarDoJogo(Long jogoId, Long usuarioId) {
        usuarios.travar(usuarioId);
        if (!participantes.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            registrarPerda(conexoes.revogarDoUsuarioNoJogo(usuarioId, jogoId, agora()), usuarioId);
        }
    }

    /**
     * O jogo vai ser excluído: recuperá-lo depois não traz de volta as chaves de ninguém. Chamar antes de
     * encerrar as participações. Trava os Mestres, em ordem, para uma chave criada ao mesmo tempo não escapar.
     */
    @Transactional
    public void revogarDoJogoExcluido(Long jogoId) {
        participantes.findByJogoId(jogoId).stream()
                .filter(p -> p.getRole() == RoleJogo.MESTRE)
                .map(p -> p.getUsuario().getId())
                .distinct().sorted()
                .forEach(usuarios::travar);
        int quantas = conexoes.revogarDoJogo(jogoId, agora());
        if (quantas > 0) {
            conexoes.apagarAutorizacoesRevogadas();
            log.info("{} conexões de IA revogadas pela exclusão do jogo {}", quantas, jogoId);
        }
    }

    private void registrarPerda(int quantas, Long usuarioId) {
        if (quantas > 0) {
            conexoes.apagarAutorizacoesRevogadas();
            log.info("{} conexões de IA do usuário {} revogadas por perda de acesso", quantas, usuarioId);
        }
    }

    // ===== A CADA PEDIDO DA IA =====

    /** Vazio para qualquer recusa, sem dizer qual: quem apresenta a chave ainda não provou quem é. */
    @Transactional
    public Optional<ConexaoIa> autenticar(String chave) {
        if (chave == null || !chave.startsWith(PREFIXO)) {
            return Optional.empty();
        }
        LocalDateTime agora = agora();
        return marcarUso(conexoes.findQueValePorResumo(resumo(chave), agora), agora);
    }

    /** Como {@link #autenticar}, para quem já foi identificado de outro modo. */
    @Transactional
    public Optional<ConexaoIa> validar(Long conexaoId) {
        LocalDateTime agora = agora();
        return marcarUso(conexoes.findQueVale(conexaoId, agora), agora);
    }

    /** Como {@link #validar}, sem contar como uso. */
    public boolean vale(Long conexaoId) {
        return conexoes.findQueVale(conexaoId, agora()).isPresent();
    }

    /** A cada renovação. Falso se a conexão foi revogada nesse meio-tempo. */
    @Transactional
    public boolean estender(Long conexaoId, int dias) {
        return conexoes.estender(conexaoId, agora().plusDays(dias)) > 0;
    }

    /** O próprio servidor encerra: a IA se desconectou ou um token já usado reapareceu. */
    @Transactional
    public void encerrarDaAutorizacao(String autorizacaoId, String motivo) {
        if (conexoes.revogarDaAutorizacao(autorizacaoId, agora()) > 0) {
            conexoes.apagarAutorizacoesRevogadas();
            log.warn("Conexão de IA da autorização {} encerrada: {}", autorizacaoId, motivo);
        }
    }

    private Optional<ConexaoIa> marcarUso(Optional<ConexaoIa> conexao, LocalDateTime agora) {
        LocalDateTime antesDe = agora.minusMinutes(MINUTOS_ENTRE_USOS);
        conexao.filter(c -> c.getUltimoUso() == null || c.getUltimoUso().isBefore(antesDe))
                .ifPresent(c -> conexoes.marcarUso(c.getId(), agora, antesDe));
        return conexao;
    }

    // ===== APOIO =====

    private static void conferirPedido(String nome, NivelConexaoIa nivel, int dias) {
        if (nome == null || nome.isBlank() || nome.trim().length() > ConexaoIa.NOME_MAX) {
            throw new ValidationException("Dê um nome à conexão, em até " + ConexaoIa.NOME_MAX + " caracteres.");
        }
        if (nivel == null) {
            throw new ValidationException("Escolha se a IA só lê ou também propõe.");
        }
        if (!VALIDADES.contains(dias)) {
            throw new ValidationException("A chave vale 30, 90 ou 180 dias.");
        }
    }

    private static String sortearChave() {
        byte[] segredo = new byte[BYTES_DO_SEGREDO];
        SORTEIO.nextBytes(segredo);
        return PREFIXO + Base64.getUrlEncoder().withoutPadding().encodeToString(segredo);
    }

    /** SHA-256 basta: são 256 bits sorteados, e não uma senha que se possa adivinhar. */
    static String resumo(String chave) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(chave.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível", e);
        }
    }

    private Usuario usuarioAtual() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return usuarios.findByEmail(email).orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }

    /** Sem fração menor que o banco guarda. */
    private static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
