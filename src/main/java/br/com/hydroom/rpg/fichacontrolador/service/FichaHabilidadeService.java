package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaHabilidadeRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Habilidades do personagem. Quem lê e escreve segue as regras do estado de combate. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaHabilidadeService {

    private static final int MAXIMO_POR_FICHA = 50;

    private final FichaHabilidadeRepository repository;
    private final HabilidadeConfigRepository configRepository;
    private final FichaRepository fichaRepository;
    private final FichaVidaService fichaVidaService;
    private final PartesDoJogoService partesDoJogoService;
    private final Eventos eventos;

    public List<FichaHabilidade> listar(Long fichaId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> fichaNaoEncontrada(fichaId));
        fichaVidaService.verificarAcessoLeitura(ficha);
        if (!partesDoJogoService.ligada(ficha.getJogo().getId(), ParteDoJogo.HABILIDADES)) {
            return List.of();
        }
        return repository.findByFichaIdComConfig(fichaId);
    }

    @Transactional
    public FichaHabilidade adicionar(Long fichaId, FichaHabilidadeRequest request) {
        Ficha ficha = paraMudar(fichaId);
        boolean daLista = request.habilidadeConfigId() != null;
        boolean temPropria = preenchido(request.nome()) != null || preenchido(request.danoEfeito()) != null
                || preenchido(request.descricao()) != null || request.custoEssencia() != null;
        if (daLista == temPropria || !daLista && preenchido(request.nome()) == null) {
            throw new BusinessException(ValidationMessages.Habilidade.ESCOLHA_OU_NOMEIE);
        }

        List<FichaHabilidade> atuais = repository.findByFichaIdComConfig(fichaId);
        if (atuais.size() >= MAXIMO_POR_FICHA) {
            throw new BusinessException(ValidationMessages.Habilidade.LIMITE_DA_FICHA);
        }

        FichaHabilidade nova = FichaHabilidade.builder().ficha(ficha).build();
        if (daLista) {
            HabilidadeConfig config = configRepository.findById(request.habilidadeConfigId())
                    .filter(c -> c.getJogo().getId().equals(ficha.getJogo().getId()))
                    .orElseThrow(() -> new BusinessException(ValidationMessages.Habilidade.DE_OUTRO_JOGO));
            if (atuais.stream().anyMatch(h -> !h.daPropriaFicha()
                    && h.getHabilidadeConfig().getId().equals(config.getId()))) {
                throw new BusinessException(ValidationMessages.Habilidade.REPETIDA);
            }
            recusarNomeRepetido(atuais, config.getNome(), null);
            nova.setHabilidadeConfig(config);
        } else {
            preencher(nova, request, atuais);
        }

        FichaHabilidade gravada = repository.save(nova);
        eventos.ficha(ficha, Parte.FICHA, "pôs a habilidade " + gravada.nomeVigente());
        return gravada;
    }

    @Transactional
    public FichaHabilidade atualizar(Long fichaId, Long id, FichaHabilidadeRequest request) {
        Ficha ficha = paraMudar(fichaId);
        FichaHabilidade habilidade = daFicha(fichaId, id);
        if (!habilidade.daPropriaFicha()) {
            throw new BusinessException(ValidationMessages.Habilidade.DA_LISTA_NAO_SE_EDITA);
        }
        if (request.habilidadeConfigId() != null || preenchido(request.nome()) == null) {
            throw new BusinessException(ValidationMessages.Habilidade.ESCOLHA_OU_NOMEIE);
        }
        preencher(habilidade, request, repository.findByFichaIdComConfig(fichaId));
        eventos.ficha(ficha, Parte.FICHA, "mudou a habilidade " + habilidade.getNome());
        return habilidade;
    }

    @Transactional
    public void remover(Long fichaId, Long id) {
        Ficha ficha = paraMudar(fichaId);
        FichaHabilidade habilidade = daFicha(fichaId, id);
        String nome = habilidade.nomeVigente();
        habilidade.delete();
        repository.save(habilidade);
        eventos.ficha(ficha, Parte.FICHA, "tirou a habilidade " + nome);
    }

    /** Com a trava da ficha: dois pedidos juntos não passam do limite nem repetem a mesma. */
    private Ficha paraMudar(Long fichaId) {
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> fichaNaoEncontrada(fichaId));
        fichaVidaService.verificarAcessoEscrita(ficha);
        partesDoJogoService.exigir(ficha.getJogo().getId(), ParteDoJogo.HABILIDADES);
        String encerrada = FichaVidaService.recusaDeEncerrada(ficha);
        if (encerrada != null) {
            throw new BusinessException(encerrada);
        }
        return ficha;
    }

    private FichaHabilidade daFicha(Long fichaId, Long id) {
        return repository.findByIdAndFichaId(id, fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Habilidade não encontrada nesta ficha: " + id));
    }

    private void preencher(FichaHabilidade habilidade, FichaHabilidadeRequest request,
                           List<FichaHabilidade> atuais) {
        String nome = request.nome().trim();
        recusarNomeRepetido(atuais, nome, habilidade.getId());
        habilidade.setNome(nome);
        habilidade.setDanoEfeito(preenchido(request.danoEfeito()));
        habilidade.setDescricao(preenchido(request.descricao()));
        habilidade.setCustoEssencia(HabilidadeConfigService.semZero(request.custoEssencia()));
    }

    private static void recusarNomeRepetido(List<FichaHabilidade> atuais, String nome, Long propriaId) {
        if (atuais.stream().anyMatch(h -> !h.getId().equals(propriaId) && h.nomeVigente().equalsIgnoreCase(nome))) {
            throw new BusinessException(ValidationMessages.Habilidade.REPETIDA);
        }
    }

    private static String preenchido(String texto) {
        return texto == null || texto.isBlank() ? null : texto;
    }

    private static ResourceNotFoundException fichaNaoEncontrada(Long fichaId) {
        return new ResourceNotFoundException("Ficha não encontrada: " + fichaId);
    }
}
