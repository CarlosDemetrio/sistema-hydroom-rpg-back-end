package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseEquipamentoInicial;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseEquipamentoInicialRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service para gerenciamento de equipamentos iniciais de classes de personagem.
 *
 * <p>Valida que o item pertence ao mesmo jogo da classe (RN-T3-01).</p>
 */
@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class ClasseEquipamentoInicialService {

    private final ClasseEquipamentoInicialRepository equipamentoRepository;
    private final ConfiguracaoClasseRepository classeRepository;
    private final ItemConfigRepository itemConfigRepository;
    private final Eventos eventos;

    /**
     * Lista todos os equipamentos iniciais de uma classe com itens carregados.
     */
    public List<ClasseEquipamentoInicial> listar(Long classeId) {
        log.debug("Listando equipamentos iniciais da classe ID: {}", classeId);
        if (!classeRepository.existsById(classeId)) {
            throw new ResourceNotFoundException("ClassePersonagem", classeId);
        }
        return naOrdemDaRota(equipamentoRepository.findByClasseIdWithItems(classeId));
    }

    /** As de várias classes numa consulta só, cada uma na ordem de {@link #listar}. */
    public List<ClasseEquipamentoInicial> listarDeVarias(List<Long> ids) {
        return naOrdemDaRota(equipamentoRepository.findDeVarios(ids));
    }

    // A ordem por nome é feita aqui: ordenar na consulta esconderia a linha de item excluído.
    private static List<ClasseEquipamentoInicial> naOrdemDaRota(List<ClasseEquipamentoInicial> equipamentos) {
        return equipamentos.stream()
                .sorted(java.util.Comparator
                        .comparing((ClasseEquipamentoInicial e) -> !e.isObrigatorio())
                        .thenComparing(ClasseEquipamentoInicial::getGrupoEscolha,
                                java.util.Comparator.nullsFirst(java.util.Comparator.<Integer>naturalOrder()))
                        .thenComparing(e -> br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida
                                .ler(e.getItemConfig(), ItemConfig::getNome)))
                .toList();
    }

    /**
     * Cria um novo equipamento inicial para uma classe.
     *
     * <p>RN-T3-01: o item deve pertencer ao mesmo jogo que a classe.</p>
     */
    @Transactional
    public ClasseEquipamentoInicial criar(Long classeId, ClasseEquipamentoInicialRequest request) {
        log.debug("Criando equipamento inicial para classe ID: {}, item ID: {}", classeId, request.itemConfigId());

        ClassePersonagem classe = classeRepository.findById(classeId)
                .orElseThrow(() -> new ResourceNotFoundException("ClassePersonagem", classeId));

        ItemConfig itemConfig = itemConfigRepository.findById(request.itemConfigId())
                .filter(doJogo(classe.getJogo().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("ItemConfig", request.itemConfigId()));


        int quantidade = request.quantidade() > 0 ? request.quantidade() : 1;

        ClasseEquipamentoInicial equipamento = ClasseEquipamentoInicial.builder()
                .classe(classe)
                .itemConfig(itemConfig)
                .obrigatorio(request.obrigatorio())
                .grupoEscolha(GrupoDeEscolha.conferir(request.obrigatorio(), request.grupoEscolha()))
                .quantidade(quantidade)
                .build();

        ClasseEquipamentoInicial salvo = equipamentoRepository.save(equipamento);
        log.info("Equipamento inicial criado. ID: {}, Classe: {}, Item: {}", salvo.getId(), classeId, request.itemConfigId());
        eventos.regras(classe.getJogo().getId());
        return salvo;
    }

    /**
     * Atualiza campos de um equipamento inicial existente.
     */
    @Transactional
    public ClasseEquipamentoInicial atualizar(Long classeId, Long id, ClasseEquipamentoInicialUpdateRequest request) {
        log.debug("Atualizando equipamento inicial ID: {} da classe ID: {}", id, classeId);

        ClasseEquipamentoInicial equipamento = equipamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ClasseEquipamentoInicial", id));

        if (!equipamento.getClasse().getId().equals(classeId)) {
            throw new ValidationException("O equipamento não pertence à classe informada");
        }

        boolean obrigatorio = request.obrigatorio() != null ? request.obrigatorio() : equipamento.isObrigatorio();
        // Conferido antes de mexer na entidade: a recusa não deixa a linha pela metade
        Integer grupo = GrupoDeEscolha.conferir(obrigatorio,
                request.grupoEscolha() != null ? request.grupoEscolha() : equipamento.getGrupoEscolha());
        equipamento.setObrigatorio(obrigatorio);
        equipamento.setGrupoEscolha(grupo);
        if (request.quantidade() != null) {
            equipamento.setQuantidade(request.quantidade());
        }

        ClasseEquipamentoInicial atualizado = equipamentoRepository.save(equipamento);
        log.info("Equipamento inicial ID: {} atualizado com sucesso", id);
        eventos.regras(equipamento.getClasse().getJogo().getId());
        return atualizado;
    }

    /**
     * Realiza soft delete de um equipamento inicial.
     */
    @Transactional
    public void deletar(Long classeId, Long id) {
        log.debug("Deletando equipamento inicial ID: {} da classe ID: {}", id, classeId);

        ClasseEquipamentoInicial equipamento = equipamentoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ClasseEquipamentoInicial", id));

        if (!equipamento.getClasse().getId().equals(classeId)) {
            throw new ValidationException("O equipamento não pertence à classe informada");
        }

        equipamento.delete();
        equipamentoRepository.save(equipamento);
        log.info("Equipamento inicial ID: {} deletado (soft delete) da classe ID: {}", id, classeId);
        eventos.regras(equipamento.getClasse().getJogo().getId());
    }
}
