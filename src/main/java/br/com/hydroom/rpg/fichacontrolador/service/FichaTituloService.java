package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.TituloResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaTitulo;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoTitulo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaTituloRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVantagemRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVisibilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Títulos da ficha e qual deles aparece junto do nome. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaTituloService {

    private final FichaRepository fichaRepository;
    private final FichaTituloRepository tituloRepository;
    private final FichaVantagemRepository fichaVantagemRepository;
    private final FichaVisibilidadeRepository fichaVisibilidadeRepository;
    private final UsuarioRepository usuarioRepository;
    private final AuthorizationService authorizationService;
    private final Eventos eventos;

    public List<TituloResponse> listar(Long fichaId) {
        Ficha ficha = buscar(fichaId);
        exigirLeitura(ficha);
        Stream<TituloResponse> cadastrados = cadastrados(fichaId).stream()
                .map(fv -> new TituloResponse(TipoTitulo.CADASTRADO, fv.getId(), fv.getVantagemConfig().getNome(),
                        fv.getVantagemConfig().getDescricao(),
                        fv.getId().equals(ficha.getTituloExibidoVantagemId())));
        Stream<TituloResponse> avulsos = tituloRepository.findByFichaIdOrderById(fichaId).stream()
                .map(t -> responder(ficha, t));
        return Stream.concat(cadastrados, avulsos).toList();
    }

    @Transactional
    public TituloResponse criar(Long fichaId, String nome, String descricao) {
        Ficha ficha = buscarParaAlterar(fichaId);
        exigirMestre(ficha);
        FichaTitulo titulo = tituloRepository.save(FichaTitulo.builder()
                .ficha(ficha).nome(nome.strip()).descricao(descricao).build());
        aoReceber(ficha, TipoTitulo.AVULSO, titulo.getId());
        eventos.ficha(ficha, Parte.FICHA, "deu o título " + titulo.getNome());
        return responder(ficha, titulo);
    }

    @Transactional
    public void excluir(Long fichaId, Long tituloId) {
        Ficha ficha = buscarParaAlterar(fichaId);
        exigirMestre(ficha);
        FichaTitulo titulo = tituloRepository.findById(tituloId)
                .filter(t -> t.getFicha().getId().equals(fichaId))
                .orElseThrow(() -> new ResourceNotFoundException("Título não encontrado: " + tituloId));
        titulo.delete();
        tituloRepository.save(titulo);
        if (tituloId.equals(ficha.getTituloExibidoAvulsoId())) {
            ficha.setTituloExibidoAvulsoId(null);
        }
        eventos.ficha(ficha, Parte.FICHA, "retirou o título " + titulo.getNome());
    }

    /** Dono ou Mestre escolhe o que aparece; tipo e id nulos para nenhum. */
    @Transactional
    public void exibir(Long fichaId, TipoTitulo tipo, Long id) {
        Ficha ficha = buscarParaAlterar(fichaId);
        exigirEscrita(ficha);
        if (tipo == null && id == null) {
            apontar(ficha, null, null);
        } else {
            boolean daFicha = tipo != null && id != null && (tipo == TipoTitulo.CADASTRADO
                    ? cadastrados(fichaId).stream().anyMatch(fv -> fv.getId().equals(id))
                    : tituloRepository.findByFichaIdOrderById(fichaId).stream().anyMatch(t -> t.getId().equals(id)));
            if (!daFicha) {
                throw new BusinessException("Este título não é desta ficha");
            }
            apontar(ficha, tipo, id);
        }
        eventos.ficha(ficha, Parte.FICHA, "mudou o título");
    }

    /** O primeiro título da ficha passa a aparecer. Chamar depois de gravar o novo. */
    @Transactional
    public void aoReceber(Ficha ficha, TipoTitulo tipo, Long id) {
        if (cadastrados(ficha.getId()).size() + tituloRepository.findByFichaIdOrderById(ficha.getId()).size() == 1) {
            apontar(ficha, tipo, id);
        }
    }

    /** Título cadastrado retirado: se era o que aparecia, não aparece nenhum, nem quando voltar. */
    public void aoRetirar(Ficha ficha, Long fichaVantagemId) {
        if (fichaVantagemId.equals(ficha.getTituloExibidoVantagemId())) {
            ficha.setTituloExibidoVantagemId(null);
        }
    }

    /** O nome exibido de cada ficha que tem um, em duas consultas para a lista inteira. */
    public Map<Long, String> nomesExibidos(List<Ficha> fichas) {
        List<Long> idsVantagens = fichas.stream().map(Ficha::getTituloExibidoVantagemId)
                .filter(Objects::nonNull).toList();
        List<Long> idsAvulsos = fichas.stream().map(Ficha::getTituloExibidoAvulsoId)
                .filter(Objects::nonNull).toList();
        Map<Long, FichaVantagem> vantagens = idsVantagens.isEmpty() ? Collections.emptyMap()
                : fichaVantagemRepository.findTitulosByIdIn(idsVantagens).stream()
                        .collect(Collectors.toMap(FichaVantagem::getId, Function.identity()));
        Map<Long, FichaTitulo> avulsos = idsAvulsos.isEmpty() ? Collections.emptyMap()
                : tituloRepository.findAllById(idsAvulsos).stream()
                        .collect(Collectors.toMap(FichaTitulo::getId, Function.identity()));

        Map<Long, String> nomes = new HashMap<>();
        for (Ficha ficha : fichas) {
            FichaVantagem fv = vantagens.get(ficha.getTituloExibidoVantagemId());
            FichaTitulo avulso = avulsos.get(ficha.getTituloExibidoAvulsoId());
            if (fv != null && fv.getFicha().getId().equals(ficha.getId())) {
                nomes.put(ficha.getId(), fv.getVantagemConfig().getNome());
            } else if (avulso != null && avulso.getFicha().getId().equals(ficha.getId())) {
                nomes.put(ficha.getId(), avulso.getNome());
            }
        }
        return nomes;
    }

    /** Leva os avulsos e a escolha; os cadastrados já foram copiados com as vantagens. */
    @Transactional
    public void copiar(Ficha original, Ficha copia) {
        for (FichaTitulo t : tituloRepository.findByFichaIdOrderById(original.getId())) {
            FichaTitulo novo = tituloRepository.save(FichaTitulo.builder()
                    .ficha(copia).nome(t.getNome()).descricao(t.getDescricao()).build());
            if (t.getId().equals(original.getTituloExibidoAvulsoId())) {
                apontar(copia, TipoTitulo.AVULSO, novo.getId());
            }
        }
        cadastrados(original.getId()).stream()
                .filter(fv -> fv.getId().equals(original.getTituloExibidoVantagemId()))
                .findFirst()
                .flatMap(fv -> fichaVantagemRepository.findByFichaIdAndVantagemConfigId(
                        copia.getId(), fv.getVantagemConfig().getId()))
                .ifPresent(fv -> apontar(copia, TipoTitulo.CADASTRADO, fv.getId()));
    }

    // ==================== PRIVADOS ====================

    private List<FichaVantagem> cadastrados(Long fichaId) {
        return fichaVantagemRepository.findByFichaIdWithConfig(fichaId).stream()
                .filter(fv -> fv.getVantagemConfig().getTipoVantagem() == TipoVantagem.TITULO)
                .toList();
    }

    private static void apontar(Ficha ficha, TipoTitulo tipo, Long id) {
        ficha.setTituloExibidoVantagemId(tipo == TipoTitulo.CADASTRADO ? id : null);
        ficha.setTituloExibidoAvulsoId(tipo == TipoTitulo.AVULSO ? id : null);
    }

    private static TituloResponse responder(Ficha ficha, FichaTitulo titulo) {
        return new TituloResponse(TipoTitulo.AVULSO, titulo.getId(), titulo.getNome(), titulo.getDescricao(),
                titulo.getId().equals(ficha.getTituloExibidoAvulsoId()));
    }

    private Ficha buscar(Long fichaId) {
        return fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    private Ficha buscarParaAlterar(Long fichaId) {
        return fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
    }

    private void exigirMestre(Ficha ficha) {
        if (!authorizationService.isMestreNoJogo(ficha.getJogo().getId())) {
            throw new ForbiddenException("Apenas o Mestre pode realizar esta operação.");
        }
    }

    private void exigirEscrita(Ficha ficha) {
        if (authorizationService.isMestreNoJogo(ficha.getJogo().getId())) {
            return;
        }
        Long usuarioId = usuarioAtual();
        if (ficha.isNpc() || !usuarioId.equals(ficha.getJogadorId())) {
            throw new ForbiddenException("Acesso negado: você só pode editar suas próprias fichas.");
        }
        authorizationService.exigirParticipacao(ficha.getJogo().getId(), usuarioId);
    }

    /** Como a leitura da ficha: o dono, ou quem recebeu a visibilidade do NPC. */
    private void exigirLeitura(Ficha ficha) {
        if (authorizationService.isMestreNoJogo(ficha.getJogo().getId())) {
            return;
        }
        Long usuarioId = usuarioAtual();
        boolean pode = ficha.isNpc()
                ? fichaVisibilidadeRepository.existsByFichaIdAndJogadorId(ficha.getId(), usuarioId)
                : usuarioId.equals(ficha.getJogadorId());
        if (!pode) {
            throw new ForbiddenException("Acesso negado a esta ficha.");
        }
        authorizationService.exigirParticipacao(ficha.getJogo().getId(), usuarioId);
    }

    private Long usuarioAtual() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return usuarioRepository.findByEmail(email)
                .orElseThrow(() -> new ForbiddenException("Usuário não autenticado."))
                .getId();
    }
}
