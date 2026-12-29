package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AparenciaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.AparenciaResponse.Violacao;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaDescricaoFisica;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaDescricaoFisicaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Altura, idade, peso, olhos, cabelo, pele e origem do personagem. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaAparenciaService {

    private final FichaRepository fichaRepository;
    private final FichaDescricaoFisicaRepository descricaoRepository;
    private final ConfiguracaoRacaRepository racaRepository;
    private final JogoParticipanteRepository participanteRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final EntityManager entityManager;
    private final Eventos eventos;

    public AparenciaResponse buscar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        conferirAcesso(ficha);

        FichaDescricaoFisica descricao = descricaoRepository.findByFichaId(fichaId)
                .orElseGet(FichaDescricaoFisica::new);
        return resposta(descricao, AvaliadorAparencia.violacoes(racaDa(ficha), descricao));
    }

    /**
     * Grava o estado inteiro. No rascunho qualquer valor entra; depois dele, quem não é Mestre não
     * grava valor novo ou alterado fora da raça, nem apaga altura, idade, olhos ou cabelo já
     * preenchidos. A exceção do Mestre cai quando outra pessoa grava um valor novo fora da raça ou
     * deixa todos dentro dela.
     */
    @Transactional
    public AparenciaResponse salvar(Long fichaId, AparenciaRequest pedido) {
        // Trava e relê antes de decidir: status, raça e valores são os gravados
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        entityManager.refresh(ficha);
        boolean mestre = conferirAcesso(ficha);
        FichaVidaService.exigirAbertaParaJogador(ficha, mestre);

        FichaDescricaoFisica atual = descricaoRepository.findByFichaId(fichaId)
                .orElseGet(() -> FichaDescricaoFisica.builder().ficha(ficha).build());
        FichaDescricaoFisica novo = FichaDescricaoFisica.builder()
                .altura(pedido.altura())
                .peso(pedido.peso())
                .idade(pedido.idade())
                .descricaoOlhos(texto(pedido.olhos()))
                .descricaoCabelos(texto(pedido.cabelo()))
                .descricaoPele(texto(pedido.pele()))
                .origem(texto(pedido.origem()))
                .build();

        Set<String> mudou = camposMudados(atual, novo);
        boolean liberadoAntes = Boolean.TRUE.equals(atual.getForaDaRacaLiberado());
        List<Violacao> violacoes = AvaliadorAparencia.violacoes(racaDa(ficha), novo);
        boolean liberado = mestre
                ? (pedido.foraDaRacaLiberado() != null ? pedido.foraDaRacaLiberado() : liberadoAntes)
                : liberadoAntes && continuaLiberado(violacoes, mudou);
        if (!mestre && ficha.getStatus() != FichaStatus.RASCUNHO) {
            recusar(violacoes, mudou, obrigatoriosApagados(atual, novo));
        }

        boolean alterou = atual.getId() == null || !mudou.isEmpty() || liberado != liberadoAntes
                || !Objects.equals(atual.getOrigem(), novo.getOrigem())
                || !Objects.equals(atual.getDescricaoOlhos(), novo.getDescricaoOlhos())
                || !Objects.equals(atual.getDescricaoCabelos(), novo.getDescricaoCabelos())
                || !Objects.equals(atual.getDescricaoPele(), novo.getDescricaoPele());

        atual.setAltura(novo.getAltura());
        atual.setPeso(novo.getPeso());
        atual.setIdade(novo.getIdade());
        atual.setDescricaoOlhos(novo.getDescricaoOlhos());
        atual.setDescricaoCabelos(novo.getDescricaoCabelos());
        atual.setDescricaoPele(novo.getDescricaoPele());
        atual.setOrigem(novo.getOrigem());
        atual.setForaDaRacaLiberado(liberado);
        descricaoRepository.save(atual);

        if (alterou) {
            eventos.ficha(ficha, Parte.FICHA, "mudou a aparência");
        }
        return resposta(atual, violacoes);
    }

    /**
     * A exceção do Mestre continua se nada limitado mudou, ou se tudo o que mudou está dentro da raça
     * e ainda sobra algum campo fora dela para a exceção cobrir.
     */
    private static boolean continuaLiberado(List<Violacao> violacoes, Set<String> mudou) {
        return mudou.isEmpty()
                || !violacoes.isEmpty() && violacoes.stream().noneMatch(v -> mudou.contains(v.campo()));
    }

    /** Os obrigatórios para concluir que estavam preenchidos e o pedido deixa vazios. */
    private static Map<String, String> obrigatoriosApagados(FichaDescricaoFisica antes, FichaDescricaoFisica depois) {
        Map<String, String> apagados = new LinkedHashMap<>();
        if (antes.getAltura() != null && depois.getAltura() == null) {
            apagados.put("aparencia.altura", "Altura não pode ser apagada depois de concluída a ficha");
        }
        if (antes.getIdade() != null && depois.getIdade() == null) {
            apagados.put("aparencia.idade", "Idade não pode ser apagada depois de concluída a ficha");
        }
        if (texto(antes.getDescricaoOlhos()) != null && depois.getDescricaoOlhos() == null) {
            apagados.put("aparencia.olhos", "Olhos não podem ser apagados depois de concluída a ficha");
        }
        if (texto(antes.getDescricaoCabelos()) != null && depois.getDescricaoCabelos() == null) {
            apagados.put("aparencia.cabelo", "Cabelo não pode ser apagado depois de concluída a ficha");
        }
        return apagados;
    }

    private static void recusar(List<Violacao> violacoes, Set<String> mudou, Map<String, String> apagados) {
        Map<String, String> erros = new LinkedHashMap<>(apagados);
        violacoes.stream()
                .filter(v -> mudou.contains(v.campo()))
                .forEach(v -> erros.put("aparencia." + v.campo(), v.mensagem()));
        if (!erros.isEmpty()) {
            boolean soApagados = erros.size() == apagados.size();
            throw new CampoForaDaRegraException(soApagados
                    ? "Aparência obrigatória não pode ser apagada"
                    : "Aparência fora do que a raça permite", erros);
        }
    }

    /** Os campos que a raça limita e que mudaram de valor; caixa e acento numa cor não contam. */
    private static Set<String> camposMudados(FichaDescricaoFisica antes, FichaDescricaoFisica depois) {
        Set<String> campos = new LinkedHashSet<>();
        if (!Objects.equals(antes.getAltura(), depois.getAltura())) campos.add("altura");
        if (!Objects.equals(antes.getIdade(), depois.getIdade())) campos.add("idade");
        if (!mesmoPeso(antes.getPeso(), depois.getPeso())) campos.add("peso");
        if (!mesmaCor(antes.getDescricaoOlhos(), depois.getDescricaoOlhos())) campos.add("olhos");
        if (!mesmaCor(antes.getDescricaoCabelos(), depois.getDescricaoCabelos())) campos.add("cabelo");
        if (!mesmaCor(antes.getDescricaoPele(), depois.getDescricaoPele())) campos.add("pele");
        return campos;
    }

    private static boolean mesmoPeso(BigDecimal a, BigDecimal b) {
        return a == null || b == null ? a == b : a.compareTo(b) == 0;
    }

    private static boolean mesmaCor(String a, String b) {
        return Objects.equals(AvaliadorAparencia.comparavel(a), AvaliadorAparencia.comparavel(b));
    }

    private static String texto(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }

    private Raca racaDa(Ficha ficha) {
        Long racaId = ReferenciaExcluida.id(ficha.getRaca(), Raca::getId);
        return racaId == null ? null : racaRepository.findById(racaId).orElse(null);
    }

    private static AparenciaResponse resposta(FichaDescricaoFisica d, List<Violacao> violacoes) {
        return new AparenciaResponse(d.getAltura(), d.getPeso(), d.getIdade(), d.getDescricaoOlhos(),
                d.getDescricaoCabelos(), d.getDescricaoPele(), d.getOrigem(),
                Boolean.TRUE.equals(d.getForaDaRacaLiberado()), violacoes);
    }

    /**
     * O Mestre do jogo lê e grava qualquer ficha; o jogador, só a própria, enquanto participa.
     *
     * @return se quem pede é o Mestre
     */
    private boolean conferirAcesso(Ficha ficha) {
        Usuario usuario = getUsuarioAtual();
        Long jogoId = ficha.getJogo().getId();
        if (participanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(jogoId, usuario.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)) {
            return true;
        }
        if (ficha.isNpc()) {
            throw new ForbiddenException("Acesso negado: NPCs só são acessíveis pelo Mestre.");
        }
        if (!usuario.getId().equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você não tem permissão para acessar esta ficha.");
        }
        authorizationService.exigirParticipacao(jogoId, usuario.getId());
        return false;
    }

    private Usuario getUsuarioAtual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            throw new ForbiddenException("Usuário não autenticado.");
        }
        return usuarioRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }
}
