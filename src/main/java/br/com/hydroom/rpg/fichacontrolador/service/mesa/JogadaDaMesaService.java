package br.com.hydroom.rpg.fichacontrolador.service.mesa;

import br.com.hydroom.rpg.fichacontrolador.dto.request.mesa.JogarRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.DadoDaJogada;
import br.com.hydroom.rpg.fichacontrolador.model.DadosLivres;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.MesaJogada;
import br.com.hydroom.rpg.fichacontrolador.model.MesaOnline;
import br.com.hydroom.rpg.fichacontrolador.model.MesaPresenca;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoJogada;
import br.com.hydroom.rpg.fichacontrolador.model.enums.VisibilidadeJogada;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaJogadaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.MesaPresencaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.JogoService;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.service.RenascimentoRegra;
import br.com.hydroom.rpg.fichacontrolador.service.conflito.DadoDoConflito;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Rolar, mostrar e anular. Nada entra na ficha. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class JogadaDaMesaService {

    private static final int MAXIMO_DE_DADOS = 30;
    private static final String SEM_TESTE = "Este personagem não tem esse teste.";
    private static final String LIMITE_DE_DADOS = "Escolha de 1 a 30 dados, de 2 a 1000 lados.";

    private final MesaJogadaRepository jogadaRepository;
    private final MesaPresencaRepository presencaRepository;
    private final FichaRepository fichaRepository;
    private final FichaAptidaoRepository fichaAptidaoRepository;
    private final FichaBonusRepository fichaBonusRepository;
    private final MesaOnlineService mesaOnlineService;
    private final PartesDoJogoService partes;
    private final RenascimentoRegra renascimentoRegra;
    private final AuthorizationService autorizacao;
    private final JogoService jogoService;
    private final DadoDoConflito sorteio;
    private final Eventos eventos;
    private final EntityManager entityManager;

    /** Um dado a rolar. */
    private record Pedido(int faces, String nome) {
    }

    /** O que será rolado: o nome, o bônus do servidor e os dados. */
    private record Rolagem(String titulo, int bonus, List<Pedido> dados) {
    }

    @Transactional
    public MesaJogada jogar(Long jogoId, JogarRequest pedido) {
        autorizacao.exigirPessoa();
        Long autor = jogoService.getUsuarioAtualId();
        var gravada = jogadaRepository.findByJogoIdAndAutorIdAndChave(jogoId, autor, pedido.chave());
        if (gravada.isPresent()) {
            return gravada.get();
        }
        // A trava põe as jogadas em fila: quem esperou o mesmo toque encontra a chave já gravada
        MesaOnline mesa = mesaOnlineService.exigirAbertaComTrava(jogoId);
        gravada = jogadaRepository.findByJogoIdAndAutorIdAndChave(jogoId, autor, pedido.chave());
        if (gravada.isPresent()) {
            return gravada.get();
        }

        boolean mestre = autorizacao.isMestreNoJogo(jogoId);
        VisibilidadeJogada visibilidade = visibilidade(pedido.visibilidade(), mestre);
        Ficha ficha = ficha(jogoId, pedido, mestre, autor);
        if (!mestre && !mesa.isRolagemLivre()) {
            throw new BusinessException("Espere o Mestre chamar.");
        }
        Rolagem rolagem = pedido.tipo() == TipoJogada.LIVRE ? livre(pedido) : teste(jogoId, pedido, ficha);
        List<DadoDaJogada> dados = valores(jogoId, rolagem.dados(), pedido.fisicos());
        int ajuste = Objects.requireNonNullElse(pedido.ajuste(), 0);
        boolean visivel = visibilidade != VisibilidadeJogada.ESCONDIDA;
        LocalDateTime agora = MesaOnlineService.agora();

        MesaJogada jogada = jogadaRepository.save(MesaJogada.builder()
                .id(UUID.randomUUID().toString())
                .mesaId(mesa.getId())
                .jogoId(jogoId)
                .autorId(autor)
                .chave(pedido.chave())
                .fichaId(ficha != null ? ficha.getId() : null)
                .configId(pedido.tipo() == TipoJogada.LIVRE ? null : pedido.configId())
                .tipo(pedido.tipo())
                .titulo(rolagem.titulo())
                .nomeDaFicha(ficha != null ? ficha.getNome() : null)
                .npc(ficha != null && ficha.isNpc())
                .fisico(pedido.fisicos() != null)
                .sorte(pedido.tipo() != TipoJogada.LIVRE
                        && Objects.equals(ficha.getNumeroSorte(), dados.getFirst().valor()))
                .dados(dados)
                .bonus(rolagem.bonus())
                .ajuste(ajuste)
                .total(dados.stream().mapToInt(DadoDaJogada::valor).sum() + rolagem.bonus() + ajuste)
                .visibilidade(visibilidade)
                .criadaEm(agora)
                .visivelEm(visivel ? agora : null)
                .build());

        if (visivel) {
            mesa.setUltimaVisivelEm(agora);
            entrarSeFalta(mesa, autor, jogada.getFichaId(), agora);
            eventos.mesa(jogoId);
        } else {
            eventos.mesaSoDoMestre(jogoId);
        }
        return jogada;
    }

    /** Só anda para a frente; pedir igual ou mais fechado devolve a jogada como está. */
    @Transactional
    public MesaJogada mostrar(Long jogoId, String id, VisibilidadeJogada pedida) {
        autorizacao.exigirPessoa();
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        MesaJogada jogada = buscar(jogoId, id);
        MesaOnline mesa = travar(jogada);
        if (pedida.compareTo(jogada.getVisibilidade()) <= 0) {
            return jogada;
        }
        if (jogada.getVisivelEm() == null) {
            LocalDateTime agora = MesaOnlineService.agora();
            jogada.setVisivelEm(agora);
            // Mostrar em uma mesa que já acabou não a reabre
            if (MesaOnlineService.valendo(mesa)) {
                mesa.setUltimaVisivelEm(agora);
            }
        }
        jogada.setVisibilidade(pedida);
        eventos.mesa(jogoId);
        return jogada;
    }

    @Transactional
    public MesaJogada anular(Long jogoId, String id, String motivo) {
        autorizacao.exigirPessoa();
        partes.exigir(jogoId, ParteDoJogo.MESA_ONLINE);
        MesaJogada jogada = buscar(jogoId, id);
        travar(jogada);
        if (jogada.getAnuladaEm() != null) {
            return jogada;
        }
        jogada.setAnuladaEm(MesaOnlineService.agora());
        jogada.setMotivo(motivo.strip());
        if (jogada.getVisivelEm() == null) {
            eventos.mesaSoDoMestre(jogoId);
        } else {
            eventos.mesa(jogoId);
        }
        return jogada;
    }

    private MesaJogada buscar(Long jogoId, String id) {
        return jogadaRepository.findByIdAndJogoId(id, jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogada não encontrada."));
    }

    /** A mesma trava de quem rola; depois dela, a jogada é relida. */
    private MesaOnline travar(MesaJogada jogada) {
        MesaOnline mesa = mesaOnlineService.travar(jogada.getMesaId());
        entityManager.refresh(jogada);
        return mesa;
    }

    private static VisibilidadeJogada visibilidade(VisibilidadeJogada pedida, boolean mestre) {
        if (mestre) {
            return Objects.requireNonNullElse(pedida, VisibilidadeJogada.ESCONDIDA);
        }
        if (pedida != null && pedida != VisibilidadeJogada.ABERTA) {
            throw new BusinessException("Só o Mestre rola escondido.");
        }
        return VisibilidadeJogada.ABERTA;
    }

    /** O jogador rola com um personagem dele; o Mestre, com qualquer um do jogo ou, em dados livres, sem nenhum. */
    private Ficha ficha(Long jogoId, JogarRequest pedido, boolean mestre, Long autor) {
        if (pedido.fichaId() == null && mestre) {
            if (pedido.tipo() != TipoJogada.LIVRE) {
                throw new BusinessException(SEM_TESTE);
            }
            return null;
        }
        Ficha ficha = (pedido.fichaId() == null ? java.util.Optional.<Ficha>empty()
                : fichaRepository.findById(pedido.fichaId()))
                .filter(f -> f.getJogo().getId().equals(jogoId))
                .filter(f -> mestre || !f.isNpc() && autor.equals(f.getJogadorId()))
                .orElseThrow(() -> new ResourceNotFoundException("Personagem não encontrado."));
        if (ficha.getStatus() != FichaStatus.ATIVA) {
            throw new BusinessException("Este personagem não está em jogo.");
        }
        return ficha;
    }

    private Rolagem teste(Long jogoId, JogarRequest pedido, Ficha ficha) {
        partes.exigir(jogoId, ParteDoJogo.DADO_TESTE);
        String titulo;
        Integer total;
        if (pedido.tipo() == TipoJogada.APTIDAO) {
            partes.exigir(jogoId, ParteDoJogo.APTIDOES);
            var linha = fichaAptidaoRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                    .filter(a -> a.getAptidaoConfig().getId().equals(pedido.configId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(SEM_TESTE));
            titulo = linha.getAptidaoConfig().getNome();
            total = linha.getTotal();
        } else {
            var linha = fichaBonusRepository.findByFichaIdWithConfig(ficha.getId()).stream()
                    .filter(b -> b.getBonusConfig().getId().equals(pedido.configId()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException(SEM_TESTE));
            titulo = linha.getBonusConfig().getNome();
            total = linha.getTotal();
        }

        List<Pedido> dados = new ArrayList<>();
        dados.add(new Pedido(partes.doJogo(jogoId).dadoTeste(), null));
        int ascensoes = Objects.requireNonNullElse(ficha.getAscensoes(), 0);
        if (ascensoes > 0 && partes.ligada(jogoId, ParteDoJogo.RENASCIMENTO)) {
            var etapa = RenascimentoRegra.etapa(renascimentoRegra.doJogo(jogoId).ascensao(), ascensoes);
            if (etapa != null && etapa.dado() != null) {
                dados.add(new Pedido(etapa.dado().faces(), etapa.dado().nome()));
            }
        }
        return new Rolagem(titulo, Objects.requireNonNullElse(total, 0), dados);
    }

    private static Rolagem livre(JogarRequest pedido) {
        DadosLivres livre = pedido.livre();
        if (livre == null || livre.grupos() == null || livre.soma() < -999 || livre.soma() > 999) {
            throw new BusinessException(LIMITE_DE_DADOS);
        }
        List<Pedido> dados = new ArrayList<>();
        for (DadosLivres.Grupo grupo : livre.grupos()) {
            if (grupo == null || grupo.faces() < 2 || grupo.faces() > 1000
                    || grupo.quantos() < 1 || grupo.quantos() > MAXIMO_DE_DADOS - dados.size()) {
                throw new BusinessException(LIMITE_DE_DADOS);
            }
            for (int i = 0; i < grupo.quantos(); i++) {
                dados.add(new Pedido(grupo.faces(), null));
            }
        }
        if (dados.isEmpty()) {
            throw new BusinessException(LIMITE_DE_DADOS);
        }
        String titulo = pedido.titulo() == null || pedido.titulo().isBlank() ? "Livre" : pedido.titulo().strip();
        return new Rolagem(titulo, livre.soma(), dados);
    }

    /** O dado físico digitado, um por dado; sem ele, o sorteio do servidor. */
    private List<DadoDaJogada> valores(Long jogoId, List<Pedido> dados, List<Integer> fisicos) {
        if (fisicos == null) {
            if (!partes.ligada(jogoId, ParteDoJogo.ROLAR_DADOS)) {
                throw new BusinessException("Neste jogo, digite o número do dado físico.");
            }
            return dados.stream()
                    .map(d -> new DadoDaJogada(d.faces(), sorteio.applyAsInt(d.faces()), d.nome()))
                    .toList();
        }
        if (fisicos.size() != dados.size() || fisicos.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException("Digite o número de cada dado.");
        }
        List<DadoDaJogada> digitados = new ArrayList<>();
        for (int i = 0; i < dados.size(); i++) {
            Pedido dado = dados.get(i);
            int valor = fisicos.get(i);
            if (valor < 1 || valor > dado.faces()) {
                throw new BusinessException("O d" + dado.faces() + " vai de 1 a " + dado.faces() + ".");
            }
            digitados.add(new DadoDaJogada(dado.faces(), valor, dado.nome()));
        }
        return digitados;
    }

    /** Quem rola à vista passa a estar na mesa; quem já está fica como está. */
    private void entrarSeFalta(MesaOnline mesa, Long usuarioId, Long fichaId, LocalDateTime agora) {
        var atual = presencaRepository.findByMesaIdAndUsuarioId(mesa.getId(), usuarioId);
        if (atual.isEmpty()) {
            presencaRepository.save(MesaPresenca.builder()
                    .mesaId(mesa.getId())
                    .usuarioId(usuarioId)
                    .fichaId(fichaId)
                    .entrouEm(agora)
                    .build());
        } else if (atual.get().getSaiuEm() != null) {
            atual.get().setSaiuEm(null);
            atual.get().setEntrouEm(agora);
            atual.get().setFichaId(fichaId);
        }
    }
}
