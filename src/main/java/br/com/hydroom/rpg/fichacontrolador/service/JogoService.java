package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.ia.ConexaoIaService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.EditarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.JogoPublicoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.dto.response.MeuJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Set;

/**
 * Service para gerenciar Jogos/Campanhas.
 * Apenas o Mestre do jogo pode criar/editar/deletar.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class JogoService {

    private final JogoRepository jogoRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final GameConfigInitializerService configInitializerService;
    private final FichaRepository fichaRepository;
    private final RegrasJogoRepository regrasJogoRepository;
    private final Eventos eventos;
    private final ConexaoIaService conexoesIa;

    public List<Jogo> listarJogosDoUsuario() {
        Usuario usuarioAtual = getUsuarioAtual();
        return jogoRepository.findByParticipantesUsuarioId(usuarioAtual.getId());
    }

    /** Uma consulta só para a lista inteira. */
    public Set<Long> comEntradaPorAprovacao(List<Jogo> jogos) {
        return regrasJogoRepository.jogosComAprovacao(jogos.stream().map(Jogo::getId).toList());
    }

    /**
     * Lista os jogos que o usuário atual ainda pode solicitar para entrar.
     */
    public List<JogoPublicoResponse> listarPublicos() {
        var jogos = jogoRepository.findSemParticipacaoDoUsuario(getUsuarioAtual().getId());
        var comAprovacao = comEntradaPorAprovacao(jogos);
        return jogos.stream()
                .map(jogo -> new JogoPublicoResponse(
                        jogo.getId(),
                        jogo.getNome(),
                        jogo.getDescricao(),
                        jogo.getParticipantes().stream()
                                .filter(p -> p.isActive() && p.isMestre() && p.isAprovado())
                                .map(p -> p.getUsuario().getNome())
                                .findFirst()
                                .orElse(null),
                        jogo.contarJogadoresAprovados(),
                        comAprovacao.contains(jogo.getId())))
                .toList();
    }

    /**
     * Lista os jogos do usuário atual com informações de role e quantidade de personagens.
     */
    public List<MeuJogoResponse> listarMeus() {
        Usuario usuarioAtual = getUsuarioAtual();
        List<JogoParticipante> participacoes = jogoParticipanteRepository.findByUsuarioIdNotDeleted(usuarioAtual.getId());

        // A linha de Mestre sem valor não repete o jogo de quem tem outro papel nele
        Set<Long> comOutroPapel = participacoes.stream()
                .filter(p -> !p.isMestreSemValor())
                .map(p -> p.getJogo().getId())
                .collect(Collectors.toSet());

        return participacoes.stream()
                .filter(p -> !p.isMestreSemValor() || !comOutroPapel.contains(p.getJogo().getId()))
                .map(p -> {
                    Jogo jogo = p.getJogo();
                    boolean isMestre = p.isMestre() && p.isAprovado();
                    int meusPersonagens = (int) fichaRepository.countByJogoIdAndJogadorIdAndIsNpcFalseAndDonoFichaIdIsNull(
                            jogo.getId(), usuarioAtual.getId());
                    return new MeuJogoResponse(jogo.getId(), jogo.getNome(), isMestre, meusPersonagens);
                })
                .toList();
    }

    public Jogo buscarJogo(Long id) {
        return buscarJogoEntity(id);
    }

    private Jogo buscarJogoEntity(Long id) {
        Jogo jogo = jogoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + id));

        Usuario usuarioAtual = getUsuarioAtual();
        if (!usuarioPertenceAoJogo(usuarioAtual.getId(), id)) {
            throw new AccessDeniedException("Você não tem acesso a este jogo");
        }

        return jogo;
    }

    @Transactional
    public Jogo criarJogo(CriarJogoRequest request) {
        Usuario usuarioAtual = getUsuarioAtual();

        // Verificar se já existe algum jogo ativo para este mestre
        boolean temJogoAtivo = !jogoRepository.findByMestreIdAndJogoAtivoTrue(usuarioAtual.getId()).isEmpty();

        Jogo novoJogo = new Jogo();
        novoJogo.setNome(request.getNome());
        novoJogo.setDescricao(request.getDescricao());
        novoJogo.setDataInicio(request.getDataInicio());

        // Se não houver nenhum jogo ativo, este será o jogo ativo automaticamente
        if (!temJogoAtivo) {
            novoJogo.setJogoAtivo(true);
        }

        Jogo jogoSalvo = jogoRepository.save(novoJogo);

        // Adicionar mestre como participante
        JogoParticipante participacao = JogoParticipante.builder()
                .jogo(jogoSalvo)
                .usuario(usuarioAtual)
                .role(RoleJogo.MESTRE)
                .build();

        jogoParticipanteRepository.save(participacao);

        // Inicializar configurações padrão do jogo
        configInitializerService.initializeGameConfigs(jogoSalvo.getId());

        return jogoSalvo;
    }

    @Transactional
    public Jogo atualizarJogo(Long id, EditarJogoRequest request) {
        Jogo jogo = jogoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + id));

        Usuario usuarioAtual = getUsuarioAtual();
        if (!usuarioEhMestreDoJogo(usuarioAtual.getId(), id)) {
            throw new AccessDeniedException("Apenas o Mestre do jogo pode editá-lo");
        }

        jogo.setNome(request.getNome());
        // Campo não enviado mantém o valor atual
        if (request.getDescricao() != null) jogo.setDescricao(request.getDescricao());
        if (request.getImagemUrl() != null) jogo.setImagemUrl(request.getImagemUrl());
        if (request.getDataInicio() != null) jogo.setDataInicio(request.getDataInicio());
        if (request.getDataFim() != null) jogo.setDataFim(request.getDataFim());

        eventos.jogo(id, "mudou os dados do jogo");
        return jogoRepository.save(jogo);
    }

    @Transactional
    public void deletarJogo(Long id) {
        // Trava o jogo antes das pessoas, na ordem de remover e banir
        Jogo jogo = jogoRepository.findByIdParaAlterar(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + id));

        Usuario usuarioAtual = getUsuarioAtual();
        if (!usuarioEhMestreDoJogo(usuarioAtual.getId(), id)) {
            throw new AccessDeniedException("Apenas o Mestre do jogo pode deletá-lo");
        }

        // Avisa antes: depois já não há participante a quem avisar
        eventos.jogo(id, "excluiu o jogo");

        conexoesIa.revogarDoJogoExcluido(id);

        // As participações são encerradas junto com o jogo
        jogoParticipanteRepository.findByJogoId(id).forEach(JogoParticipante::delete);

        // Soft delete (seta deleted_at)
        jogo.delete();
        jogoRepository.save(jogo);
    }

    @Transactional
    public Jogo ativarJogo(Long id) {
        Jogo jogo = jogoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + id));

        Usuario usuarioAtual = getUsuarioAtual();
        if (!usuarioEhMestreDoJogo(usuarioAtual.getId(), id)) {
            throw new AccessDeniedException("Apenas o Mestre do jogo pode ativá-lo");
        }

        // REGRA: Apenas 1 jogo pode estar ativo por mestre
        // Desativa todos os outros jogos do mestre
        List<Jogo> jogosDoMestre = jogoRepository.findByMestreId(usuarioAtual.getId());
        for (Jogo j : jogosDoMestre) {
            if (j.getJogoAtivo() && !j.getId().equals(id)) {
                j.setJogoAtivo(false);
                jogoRepository.save(j);
            }
        }

        // Ativa o jogo selecionado
        jogo.restore(); // Remove soft delete se houver
        jogo.setJogoAtivo(true);
        eventos.jogo(id, "ativou o jogo");
        return jogoRepository.save(jogo);
    }

    /**
     * Busca o jogo ativo do mestre logado.
     * Jogo ativo = jogo selecionado atualmente (jogoAtivo=true).
     *
     * @return Jogo ativo
     * @throws ResourceNotFoundException se não houver jogo ativo
     */
    public Jogo buscarJogoAtivo() {
        Usuario usuarioAtual = getUsuarioAtual();
        return jogoRepository.findByMestreIdAndJogoAtivoTrue(usuarioAtual.getId()).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Nenhum jogo ativo encontrado"));
    }

    public boolean usuarioEhMestreDoJogo(Long usuarioId, Long jogoId) {
        return jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogoId, usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    public boolean usuarioPertenceAoJogo(Long usuarioId, Long jogoId) {
        return jogoParticipanteRepository.existsByUsuarioIdAndJogoId(usuarioId, jogoId);
    }

    public Long getUsuarioAtualId() {
        return getUsuarioAtual().getId();
    }

    public RoleJogo getMeuRole(Long usuarioId, Long jogoId) {
        List<RoleJogo> roles = jogoParticipanteRepository.findRolesByJogoIdAndUsuarioId(jogoId, usuarioId);
        if (roles.contains(RoleJogo.MESTRE)) {
            return RoleJogo.MESTRE;
        }
        return roles.isEmpty() ? null : roles.get(0);
    }

    /** O papel do usuário em cada jogo, com uma consulta só. Mesma regra de {@link #getMeuRole}. */
    public Map<Long, RoleJogo> getMeusRoles(Long usuarioId) {
        return jogoParticipanteRepository.findJogoIdERoleByUsuarioId(usuarioId).stream()
                .collect(Collectors.toMap(
                        linha -> (Long) linha[0],
                        linha -> (RoleJogo) linha[1],
                        (um, outro) -> um == RoleJogo.MESTRE ? um : outro));
    }

    private Usuario getUsuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assert authentication != null;
        String email = authentication.getName();
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
