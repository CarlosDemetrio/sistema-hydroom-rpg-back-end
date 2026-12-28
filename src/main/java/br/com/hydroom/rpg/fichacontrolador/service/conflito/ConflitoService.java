package br.com.hydroom.rpg.fichacontrolador.service.conflito;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.AcaoSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest.TipoAcaoSessao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.ConflitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConflitoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Conflito;
import br.com.hydroom.rpg.fichacontrolador.model.ConflitoRelato;
import br.com.hydroom.rpg.fichacontrolador.model.ParticipanteConflito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EstadoConflito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VencedorConflito;
import br.com.hydroom.rpg.fichacontrolador.repository.ConflitoRelatoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConflitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.BuscaAnotacoesService;
import br.com.hydroom.rpg.fichacontrolador.service.FichaVidaService;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** Luta, guarda e, só quando o Mestre mandar, tira das fichas a vida perdida. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ConflitoService {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int POR_PAGINA = 20;
    private static final int LANCES_POR_PAGINA = 50;

    private final ConflitoRepository conflitoRepository;
    private final ConflitoRelatoRepository relatoRepository;
    private final LutadoresService lutadoresService;
    private final DadoDoConflito dado;
    private final FichaVidaService fichaVidaService;
    private final PartesDoJogoService partesDoJogoService;
    private final UsuarioRepository usuarioRepository;
    private final EntityManager entityManager;

    public ConflitoResponse.Previa previa(Long jogoId, ConflitoRequest request) {
        var preparo = lutadoresService.preparar(jogoId, request);
        return new ConflitoResponse.Previa(preparo.nomeA(), preparo.nomeB(), preparo.participantes(),
                preparo.deFora());
    }

    @Transactional
    public ConflitoResponse.Detalhe lutar(Long jogoId, ConflitoRequest request) {
        var preparo = lutadoresService.preparar(jogoId, request);
        var config = preparo.config();
        var resultado = MotorDeConflito.lutar(preparo.ladoA(), preparo.ladoB(),
                new MotorDeConflito.Regras(config.superSucesso(), config.erroFatal(), config.rodadas(),
                        config.preparoMagia(), config.dadoMagia(), config.limiteDiferenca()), dado);

        List<ParticipanteConflito> participantes = new ArrayList<>();
        int a = 0;
        int b = 0;
        for (var p : preparo.participantes()) {
            boolean ladoA = p.lado().equals("A");
            participantes.add(p.comVidaDepois(resultado.vida()[ladoA ? 0 : 1][ladoA ? a++ : b++]));
        }
        String busca = BuscaAnotacoesService.comparavel(preparo.nomeA() + "\n" + preparo.nomeB() + "\n"
                + participantes.stream().map(ParticipanteConflito::nome).collect(Collectors.joining("\n")));
        Conflito conflito = conflitoRepository.saveAndFlush(Conflito.builder()
                .jogoId(jogoId)
                .nomeA(preparo.nomeA())
                .nomeB(preparo.nomeB())
                .vencedor(resultado.vencedor() == MotorDeConflito.A ? VencedorConflito.A
                        : resultado.vencedor() == MotorDeConflito.B ? VencedorConflito.B : VencedorConflito.EMPATE)
                .rodadas(resultado.rodadas())
                .peloLimite(resultado.peloLimite())
                .participantes(participantes)
                .busca(busca)
                .estado(EstadoConflito.NAO_APLICADO)
                .build());
        relatoRepository.save(new ConflitoRelato(conflito.getId(), JSON.writeValueAsString(resultado.lances())));
        return detalhe(conflito, List.of());
    }

    public ConflitoResponse.Lista listar(Long jogoId, String busca, int pagina) {
        String procurado = BuscaAnotacoesService.comparavel(busca == null ? "" : busca.strip())
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        var achados = conflitoRepository.buscar(jogoId, "%" + procurado + "%",
                PageRequest.of(Math.max(0, pagina), POR_PAGINA));
        return new ConflitoResponse.Lista(achados.stream()
                .map(c -> new ConflitoResponse.Item(c.getId(), c.getNomeA(), c.getNomeB(), c.getVencedor(),
                        c.getRodadas(), c.isPeloLimite(), c.getEstado(), c.getCreatedAt()))
                .toList(), achados.getTotalElements(), Math.max(0, pagina));
    }

    public ConflitoResponse.Detalhe buscar(Long jogoId, Long id) {
        return detalhe(doJogo(conflitoRepository.findById(id), jogoId, id), List.of());
    }

    public ConflitoResponse.Relato relato(Long jogoId, Long id, int pagina) {
        doJogo(conflitoRepository.findById(id), jogoId, id);
        JsonNode lances = relatoRepository.findById(id).map(r -> JSON.readTree(r.getLances())).orElse(null);
        int total = lances == null ? 0 : lances.size();
        int inicio = (int) Math.min(total, (long) Math.max(0, pagina) * LANCES_POR_PAGINA);
        List<JsonNode> daPagina = new ArrayList<>();
        for (int i = inicio; i < Math.min(total, inicio + LANCES_POR_PAGINA); i++) {
            daPagina.add(lances.get(i));
        }
        return new ConflitoResponse.Relato(daPagina, total, Math.max(0, pagina));
    }

    /** Tira a perda, não põe o valor final: o que mudou depois da luta continua valendo. */
    @Transactional
    public ConflitoResponse.Detalhe aplicar(Long jogoId, Long id) {
        partesDoJogoService.exigir(jogoId, ParteDoJogo.CONFLITO);
        Conflito conflito = doJogo(conflitoRepository.findByIdParaAlterar(id), jogoId, id);
        if (conflito.getEstado() == EstadoConflito.APLICADO) {
            return detalhe(conflito, List.of());
        }
        if (conflito.getEstado() == EstadoConflito.DESFEITO) {
            throw new ValidationException("Este resultado já foi desfeito. Role de novo.");
        }
        List<ConflitoResponse.NaoMudou> naoMudaram = new ArrayList<>();
        boolean mudou = mexer(conflito, naoMudaram, p -> new AcaoSessaoRequest(acao("conflito", id, p),
                TipoAcaoSessao.VIDA, p.vidaDepois() - p.vidaAntes(), null, null));
        if (mudou) {
            conflito.setEstado(EstadoConflito.APLICADO);
            conflito.setAplicadoPor(nomeDoUsuario());
            conflito.setAplicadoEm(LocalDateTime.now());
            conflitoRepository.saveAndFlush(conflito);
        }
        return detalhe(conflito, naoMudaram);
    }

    @Transactional
    public ConflitoResponse.Detalhe desfazer(Long jogoId, Long id) {
        Conflito conflito = doJogo(conflitoRepository.findByIdParaAlterar(id), jogoId, id);
        if (conflito.getEstado() != EstadoConflito.APLICADO) {
            throw new ValidationException("Este resultado não está aplicado.");
        }
        List<ConflitoResponse.NaoMudou> naoMudaram = new ArrayList<>();
        boolean mudou = mexer(conflito, naoMudaram, p -> new AcaoSessaoRequest(acao("desfaz", id, p),
                TipoAcaoSessao.DESFAZER, null, null, acao("conflito", id, p)));
        if (mudou) {
            conflito.setEstado(EstadoConflito.DESFEITO);
            conflito.setDesfeitoEm(LocalDateTime.now());
            conflitoRepository.saveAndFlush(conflito);
        }
        return detalhe(conflito, naoMudaram);
    }

    @Transactional
    public void apagar(Long jogoId, Long id) {
        doJogo(conflitoRepository.findById(id), jogoId, id).delete();
    }

    private static String acao(String prefixo, Long conflitoId, ParticipanteConflito p) {
        return prefixo + "-" + conflitoId + "-" + p.fichaId();
    }

    /** Uma ação por ficha que perdeu vida, em ordem de id. Diz se alguma ficha mudou. */
    private boolean mexer(Conflito conflito, List<ConflitoResponse.NaoMudou> naoMudaram,
                          java.util.function.Function<ParticipanteConflito, AcaoSessaoRequest> acao) {
        var perderam = conflito.getParticipantes().stream()
                .filter(p -> p.vidaAntes() > p.vidaDepois())
                .sorted(Comparator.comparing(ParticipanteConflito::fichaId))
                .toList();
        if (perderam.isEmpty()) {
            return false;
        }
        // Só os ids: carregar a ficha aqui deixaria a vida lida antes da trava de aplicarAcoes
        Set<Long> existem = new HashSet<>(entityManager
                .createQuery("select f.id from Ficha f where f.id in (:ids)", Long.class)
                .setParameter("ids", perderam.stream().map(ParticipanteConflito::fichaId).toList())
                .getResultList());
        boolean mudou = false;
        for (var p : perderam) {
            if (!existem.contains(p.fichaId())) {
                naoMudaram.add(new ConflitoResponse.NaoMudou(p.nome(), "não existe mais"));
                continue;
            }
            String motivo = fichaVidaService.aplicarAcoes(p.fichaId(), List.of(acao.apply(p)))
                    .resultados().getFirst().motivo();
            if (motivo == null) {
                mudou = true;
            } else {
                naoMudaram.add(new ConflitoResponse.NaoMudou(p.nome(), motivo));
            }
        }
        return mudou;
    }

    private String nomeDoUsuario() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return usuarioRepository.findByEmail(email).map(u -> u.getNome()).orElse(email);
    }

    private static Conflito doJogo(Optional<Conflito> conflito, Long jogoId, Long id) {
        return conflito.filter(c -> c.getJogoId().equals(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("Conflito não encontrado: " + id));
    }

    private static ConflitoResponse.Detalhe detalhe(Conflito c, List<ConflitoResponse.NaoMudou> naoMudaram) {
        return new ConflitoResponse.Detalhe(c.getId(), c.getNomeA(), c.getNomeB(), c.getVencedor(), c.getRodadas(),
                c.isPeloLimite(), c.getEstado(), c.getCreatedAt(), c.getAplicadoPor(), c.getAplicadoEm(),
                c.getDesfeitoEm(), c.getParticipantes(), naoMudaram);
    }
}
