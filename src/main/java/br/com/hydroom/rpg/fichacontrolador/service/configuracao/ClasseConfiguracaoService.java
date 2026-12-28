package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.AptidaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.BonusConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseAptidaoBonus;
import br.com.hydroom.rpg.fichacontrolador.model.ClasseBonus;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseAptidaoBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseBonusRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.BonusConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Service para gerenciamento de configurações de Classes de Personagem.
 *
 * <p>Classes definem o arquétipo do personagem (Guerreiro, Mago, Ladino, etc.)</p>
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class ClasseConfiguracaoService extends AbstractConfiguracaoService<ClassePersonagem, ConfiguracaoClasseRepository> {

    @Autowired
    private ClasseBonusRepository classeBonusRepository;

    @Autowired
    private ClasseAptidaoBonusRepository classeAptidaoBonusRepository;

    @Autowired
    private BonusConfigRepository bonusConfigRepository;

    @Autowired
    private ConfiguracaoAptidaoRepository aptidaoRepository;

    @Autowired
    private RecalculoFichasService recalculoFichas;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    @Autowired
    private Eventos eventos;

    @Autowired
    private ConfiguracaoRacaRepository racaRepository;

    public ClasseConfiguracaoService(ConfiguracaoClasseRepository repository) {
        super(repository, "Classe");
    }

    @Override
    public ClassePersonagem buscarPorId(Long id) {
        return repository.findByIdWithBonuses(id)
            .orElseThrow(() -> new ResourceNotFoundException("Classe", id));
    }

    @Override
    public List<ClassePersonagem> listar(Long jogoId) {
        log.debug("Listando classes para jogo ID: {}", jogoId);
        // BUG-007: usar JOIN FETCH para inicializar bonusConfig e aptidaoBonus
        // antes do retorno, evitando LazyInitializationException no mapper do controller
        return repository.findByJogoIdWithBonusesOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria uma ClassePersonagem, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public ClassePersonagem criar(ClassePersonagem configuracao) {
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "ClassePersonagem"));
        }
        return super.criar(configuracao);
    }

    public List<ClassePersonagem> listar(Long jogoId, String nome) {
        if (nome != null && !nome.isBlank()) {
            return repository.findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(jogoId, nome);
        }
        return listar(jogoId);
    }

    @Override
    protected void validarAntesCriar(ClassePersonagem configuracao) {
        validateUniqueNome(configuracao.getNome(), configuracao.getJogo().getId());
    }

    @Override
    protected void validarAntesAtualizar(ClassePersonagem configuracaoExistente, ClassePersonagem configuracaoAtualizada) {
        if (!configuracaoExistente.getNome().equalsIgnoreCase(configuracaoAtualizada.getNome())) {
            validateUniqueNome(configuracaoAtualizada.getNome(), configuracaoExistente.getJogo().getId());
        }
    }

    @Override
    protected void atualizarCampos(ClassePersonagem existente, ClassePersonagem atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setDescricao(atualizado.getDescricao());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
        existente.setRacaIds(new ArrayList<>(atualizado.getRacaIds()));
        existente.setInsolita(atualizado.getInsolita());
    }

    /** O restaurado preserva as coleções: sem isto as raças antigas voltariam. */
    @Override
    protected void copiarSubRegistros(ClassePersonagem restaurado, ClassePersonagem nova) {
        restaurado.setRacaIds(new ArrayList<>(nova.getRacaIds()));
    }

    /**
     * Põe as raças, que o mapper deixa de fora. Nulo mantém o que está; lista vazia limpa. Id que a classe
     * já tinha passa, mesmo com a raça excluída.
     */
    public void ligar(ClassePersonagem classe, Long jogoId, List<Long> racaIds) {
        if (racaIds == null) {
            return;
        }
        List<Long> racas = racaIds.stream().filter(Objects::nonNull).distinct()
                .collect(Collectors.toCollection(ArrayList::new));
        racas.stream()
                .filter(id -> !classe.getRacaIds().contains(id))
                .forEach(id -> racaRepository.findById(id).filter(doJogo(jogoId))
                        .orElseThrow(() -> new ResourceNotFoundException("Raca", id)));
        classe.setRacaIds(racas);
    }

    // ===== CLASSE BONUS =====

    @Transactional
    public ClasseBonus adicionarBonus(Long classeId, Long bonusId, BigDecimal valorPorNivel) {
        if (valorPorNivel.signum() == 0) {
            throw new BusinessException("Informe um valor diferente de zero");
        }
        ClassePersonagem classe = buscarPorId(classeId);
        BonusConfig bonus = bonusConfigRepository.findById(bonusId)
            .filter(doJogo(classe.getJogo().getId()))
            .orElseThrow(() -> new ResourceNotFoundException("BonusConfig", bonusId));

        if (classeBonusRepository.existsByClasseIdAndBonusId(classeId, bonusId)) {
            throw new ConflictException(ValidationMessages.ClasseBonus.JA_EXISTE);
        }

        ClasseBonus salvo = classeBonusRepository.save(
            ClasseBonus.builder().classe(classe).bonus(bonus).valorPorNivel(valorPorNivel).build()
        );
        recalculoFichas.recalcular(classe.getJogo().getId());
        eventos.regras(classe.getJogo().getId());
        return salvo;
    }

    @Transactional
    public ClasseBonus mudarBonus(Long classeId, Long classeBonusId, BigDecimal valorPorNivel) {
        if (valorPorNivel.signum() == 0) {
            throw new BusinessException("Informe um valor diferente de zero");
        }
        ClasseBonus cb = classeBonusRepository.findById(classeBonusId)
            .orElseThrow(() -> new ResourceNotFoundException("ClasseBonus", classeBonusId));
        if (!cb.getClasse().getId().equals(classeId)) {
            throw new ValidationException("Bônus não pertence à classe informada.");
        }
        Long jogoId = cb.getClasse().getJogo().getId();
        cb.setValorPorNivel(valorPorNivel);
        Hibernate.initialize(cb.getBonus()); // a resposta leva o nome, já fora da transação
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        return cb;
    }

    public List<ClasseBonus> listarBonus(Long classeId) {
        return classeBonusRepository.findByClasseIdWithBonusConfig(classeId);
    }

    @Transactional
    public void removerBonus(Long classeId, Long classeBonusId) {
        ClasseBonus cb = classeBonusRepository.findById(classeBonusId)
            .orElseThrow(() -> new ResourceNotFoundException("ClasseBonus", classeBonusId));
        if (!cb.getClasse().getId().equals(classeId)) {
            throw new ValidationException("Bônus não pertence à classe informada.");
        }
        Long jogoId = cb.getClasse().getJogo().getId();
        classeBonusRepository.delete(cb);
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
    }

    // ===== CLASSE APTIDAO BONUS =====

    @Transactional
    public ClasseAptidaoBonus adicionarAptidaoBonus(Long classeId, Long aptidaoId, Integer bonus) {
        ClassePersonagem classe = buscarPorId(classeId);
        AptidaoConfig aptidao = aptidaoRepository.findById(aptidaoId)
            .filter(doJogo(classe.getJogo().getId()))
            .orElseThrow(() -> new ResourceNotFoundException("AptidaoConfig", aptidaoId));

        if (classeAptidaoBonusRepository.existsByClasseIdAndAptidaoId(classeId, aptidaoId)) {
            throw new ConflictException(ValidationMessages.ClasseAptidaoBonus.JA_EXISTE);
        }

        ClasseAptidaoBonus salvo = classeAptidaoBonusRepository.save(
            ClasseAptidaoBonus.builder().classe(classe).aptidao(aptidao).bonus(bonus).build()
        );
        recalculoFichas.recalcular(classe.getJogo().getId());
        eventos.regras(classe.getJogo().getId());
        return salvo;
    }

    /** O recálculo sobrescreve o valor na ficha, inclusive com zero. */
    @Transactional
    public ClasseAptidaoBonus mudarAptidaoBonus(Long classeId, Long classeAptidaoBonusId, Integer bonus) {
        ClasseAptidaoBonus cab = classeAptidaoBonusRepository.findById(classeAptidaoBonusId)
            .orElseThrow(() -> new ResourceNotFoundException("ClasseAptidaoBonus", classeAptidaoBonusId));
        if (!cab.getClasse().getId().equals(classeId)) {
            throw new ValidationException("Bônus de aptidão não pertence à classe informada.");
        }
        Long jogoId = cab.getClasse().getJogo().getId();
        cab.setBonus(bonus);
        Hibernate.initialize(cab.getAptidao());
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        return cab;
    }

    public List<ClasseAptidaoBonus> listarAptidaoBonus(Long classeId) {
        return classeAptidaoBonusRepository.findByClasseIdWithAptidao(classeId);
    }

    @Transactional
    public void removerAptidaoBonus(Long classeId, Long classeAptidaoBonusId) {
        ClasseAptidaoBonus cab = classeAptidaoBonusRepository.findById(classeAptidaoBonusId)
            .orElseThrow(() -> new ResourceNotFoundException("ClasseAptidaoBonus", classeAptidaoBonusId));
        if (!cab.getClasse().getId().equals(classeId)) {
            throw new ValidationException("Bônus de aptidão não pertence à classe informada.");
        }
        Long jogoId = cab.getClasse().getJogo().getId();
        // O recálculo não zera FichaAptidao.classe (o Mestre também o digita): zera aqui,
        // só nas fichas desta classe e só nesta aptidão.
        entityManager.createQuery(
                "select a from FichaAptidao a where a.ficha.classe.id = :classe and a.aptidaoConfig.id = :aptidao",
                br.com.hydroom.rpg.fichacontrolador.model.FichaAptidao.class)
            .setParameter("classe", classeId)
            .setParameter("aptidao", cab.getAptidao().getId())
            .getResultList()
            .forEach(a -> a.setClasse(0));
        classeAptidaoBonusRepository.delete(cab);
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
    }

    private void validateUniqueNome(String nome, Long jogoId) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(jogoId, nome)) {
            throw new ConflictException("Já existe uma classe com o nome '" + nome + "' neste jogo");
        }
    }
}
