package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;
import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.RacaBonusAtributo;
import br.com.hydroom.rpg.fichacontrolador.model.RacaClassePermitida;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaBonusAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RacaClassePermitidaRepository;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaAparenciaRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.service.AvaliadorAparencia;
import br.com.hydroom.rpg.fichacontrolador.service.ImagemDeCadastroService;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Service para gerenciamento de configurações de Raças.
 *
 * <p>Raças definem a espécie/etnia do personagem (Humano, Elfo, Anão, etc.)</p>
 */
@Service
@Transactional(readOnly = true)
@Slf4j
public class RacaConfiguracaoService extends AbstractConfiguracaoService<Raca, ConfiguracaoRacaRepository> {

    @Autowired
    private RacaBonusAtributoRepository bonusAtributoRepository;

    @Autowired
    private RacaClassePermitidaRepository classePermitidaRepository;

    @Autowired
    private ConfiguracaoAtributoRepository atributoRepository;

    @Autowired
    private ConfiguracaoClasseRepository classeRepository;

    @Autowired
    private RecalculoFichasService recalculoFichas;

    @Autowired
    private Eventos eventos;

    @Autowired
    private ImagemDeCadastroService imagens;

    public RacaConfiguracaoService(ConfiguracaoRacaRepository repository) {
        super(repository, "Raça");
    }

    @Override
    public Raca buscarPorId(Long id) {
        return repository.findByIdWithRelationships(id)
            .orElseThrow(() -> new ResourceNotFoundException("Raça", id));
    }

    @Override
    public List<Raca> listar(Long jogoId) {
        log.debug("Listando raças para jogo ID: {}", jogoId);
        return repository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    /**
     * Cria uma Raca, preenchendo {@code ordemExibicao} automaticamente
     * como {@code MAX + 1} se o valor não for informado (null ou 0).
     */
    @Override
    @Transactional
    public Raca criar(Raca configuracao) {
        if (configuracao.getOrdemExibicao() == null || configuracao.getOrdemExibicao() == 0) {
            configuracao.setOrdemExibicao(
                calcularProximaOrdemExibicao(configuracao.getJogo().getId(), "Raca"));
        }
        return super.criar(configuracao);
    }

    public List<Raca> listar(Long jogoId, String nome) {
        if (nome != null && !nome.isBlank()) {
            return repository.findByJogoIdAndNomeContainingIgnoreCaseOrderByOrdemExibicao(jogoId, nome);
        }
        return listar(jogoId);
    }

    @Override
    protected void validarAntesCriar(Raca configuracao) {
        validateUniqueNome(configuracao.getNome(), configuracao.getJogo().getId());
    }

    @Override
    protected void validarAntesAtualizar(Raca configuracaoExistente, Raca configuracaoAtualizada) {
        if (!configuracaoExistente.getNome().equalsIgnoreCase(configuracaoAtualizada.getNome())) {
            validateUniqueNome(configuracaoAtualizada.getNome(), configuracaoExistente.getJogo().getId());
        }
    }

    @Override
    protected void atualizarCampos(Raca existente, Raca atualizado) {
        existente.setNome(atualizado.getNome());
        existente.setDescricao(atualizado.getDescricao());
        existente.setOrdemExibicao(atualizado.getOrdemExibicao());
    }

    /** Excluído fica sem imagem: recriar com o mesmo nome não traz a antiga. */
    @Override
    @Transactional
    public void deletar(Long id) {
        Raca registro = imagens.travar(Raca.class, id);
        super.deletar(id);
        imagens.soltar(Raca.class, registro);
    }

    // ===== APARÊNCIA =====

    /** Substitui faixas e cores da raça: o que vier nulo fica livre. */
    @Transactional
    public Raca atualizarAparencia(Long racaId, RacaAparenciaRequest pedido) {
        Raca raca = buscarPorId(racaId);
        RacaAparenciaRequest conferida = conferirAparencia("Aparência da raça inválida", pedido);

        raca.setAlturaMin(pedido.alturaMin());
        raca.setAlturaMax(pedido.alturaMax());
        raca.setIdadeMin(pedido.idadeMin());
        raca.setIdadeMax(pedido.idadeMax());
        raca.setPesoMin(pedido.pesoMin());
        raca.setPesoMax(pedido.pesoMax());
        raca.setCoresOlhos(conferida.coresOlhos());
        raca.setCoresCabelo(conferida.coresCabelo());
        raca.setCoresPele(conferida.coresPele());
        eventos.regras(raca.getJogo().getId());
        return repository.save(raca);
    }

    /**
     * Confere faixas e cores, para a tela da raça e para a importação.
     *
     * @return o mesmo pedido, com as cores limpas
     * @throws CampoForaDaRegraException com o título dado, se algo estiver fora
     */
    public static RacaAparenciaRequest conferirAparencia(String titulo, RacaAparenciaRequest pedido) {
        Map<String, String> erros = new LinkedHashMap<>();

        conferirFaixa(erros, "altura", numero(pedido.alturaMin()), numero(pedido.alturaMax()), "1", "2000");
        conferirFaixa(erros, "idade", numero(pedido.idadeMin()), numero(pedido.idadeMax()), "0", "100000");
        conferirFaixa(erros, "peso", pedido.pesoMin(), pedido.pesoMax(), "0.01", "999.99");
        List<String> olhos = cores(erros, "coresOlhos", pedido.coresOlhos());
        List<String> cabelo = cores(erros, "coresCabelo", pedido.coresCabelo());
        List<String> pele = cores(erros, "coresPele", pedido.coresPele());
        if (!erros.isEmpty()) {
            throw new CampoForaDaRegraException(titulo, erros);
        }
        return new RacaAparenciaRequest(pedido.alturaMin(), pedido.alturaMax(), pedido.idadeMin(), pedido.idadeMax(),
                pedido.pesoMin(), pedido.pesoMax(), olhos, cabelo, pele);
    }

    private static BigDecimal numero(Integer valor) {
        return valor == null ? null : BigDecimal.valueOf(valor);
    }

    private static void conferirFaixa(Map<String, String> erros, String campo, BigDecimal minimo, BigDecimal maximo,
                                      String menor, String maior) {
        conferirLimite(erros, campo + "Min", minimo, menor, maior);
        conferirLimite(erros, campo + "Max", maximo, menor, maior);
        if (minimo != null && maximo != null && minimo.compareTo(maximo) > 0) {
            erros.putIfAbsent(campo + "Min", "O mínimo não pode passar do máximo");
        }
    }

    private static void conferirLimite(Map<String, String> erros, String campo, BigDecimal valor,
                                       String menor, String maior) {
        if (valor != null && (valor.compareTo(new BigDecimal(menor)) < 0 || valor.compareTo(new BigDecimal(maior)) > 0
                || valor.stripTrailingZeros().scale() > 2)) {
            erros.put(campo, "Informe um valor de " + menor.replace('.', ',') + " a " + maior.replace('.', ','));
        }
    }

    /** Aparadas, sem vazias nem repetidas (caixa e acento não distinguem). */
    private static List<String> cores(Map<String, String> erros, String campo, List<String> pedidas) {
        Map<String, String> unicas = new LinkedHashMap<>();
        if (pedidas != null) {
            pedidas.stream()
                    .filter(c -> c != null && !c.isBlank())
                    .map(c -> c.replaceAll("\\R", " ").strip())
                    .forEach(c -> unicas.putIfAbsent(AvaliadorAparencia.comparavel(c), c));
        }
        if (unicas.size() > 30) {
            erros.put(campo, "Informe no máximo 30 cores");
        } else if (unicas.values().stream().anyMatch(c -> c.length() > 100)) {
            erros.put(campo, "Cada cor deve ter no máximo 100 caracteres");
        }
        return new ArrayList<>(unicas.values());
    }

    // ===== BONUS ATRIBUTO =====

    @Transactional
    public RacaBonusAtributo adicionarBonusAtributo(Long racaId, Long atributoId, Integer bonus) {
        Raca raca = buscarPorId(racaId);
        AtributoConfig atributo = atributoRepository.findById(atributoId)
            .filter(doJogo(raca.getJogo().getId()))
            .orElseThrow(() -> new ResourceNotFoundException("AtributoConfig", atributoId));

        if (bonusAtributoRepository.existsByRacaIdAndAtributoId(racaId, atributoId)) {
            throw new ConflictException(ValidationMessages.RacaBonusAtributo.JA_EXISTE);
        }

        RacaBonusAtributo salvo = bonusAtributoRepository.save(
            RacaBonusAtributo.builder().raca(raca).atributo(atributo).bonus(bonus).build()
        );
        recalculoFichas.recalcular(raca.getJogo().getId());
        eventos.regras(raca.getJogo().getId());
        return salvo;
    }

    @Transactional
    public RacaBonusAtributo mudarBonusAtributo(Long racaId, Long bonusAtributoId, Integer bonus) {
        RacaBonusAtributo rba = bonusAtributoRepository.findById(bonusAtributoId)
            .orElseThrow(() -> new ResourceNotFoundException("RacaBonusAtributo", bonusAtributoId));
        if (!rba.getRaca().getId().equals(racaId)) {
            throw new ValidationException("Bônus de atributo não pertence à raça informada.");
        }
        Long jogoId = rba.getRaca().getJogo().getId();
        rba.setBonus(bonus);
        Hibernate.initialize(rba.getAtributo()); // a resposta leva o nome, já fora da transação
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
        return rba;
    }

    public List<RacaBonusAtributo> listarBonusAtributo(Long racaId) {
        return bonusAtributoRepository.findByRacaIdWithAtributo(racaId);
    }

    @Transactional
    public void removerBonusAtributo(Long racaId, Long bonusAtributoId) {
        RacaBonusAtributo rba = bonusAtributoRepository.findById(bonusAtributoId)
            .orElseThrow(() -> new ResourceNotFoundException("RacaBonusAtributo", bonusAtributoId));
        if (!rba.getRaca().getId().equals(racaId)) {
            throw new ValidationException("Bônus de atributo não pertence à raça informada.");
        }
        Long jogoId = rba.getRaca().getJogo().getId();
        bonusAtributoRepository.delete(rba);
        recalculoFichas.recalcular(jogoId);
        eventos.regras(jogoId);
    }

    // ===== CLASSES PERMITIDAS =====

    @Transactional
    public RacaClassePermitida permitirClasse(Long racaId, Long classeId) {
        Raca raca = buscarPorId(racaId);
        ClassePersonagem classe = classeRepository.findById(classeId)
            .filter(doJogo(raca.getJogo().getId()))
            .orElseThrow(() -> new ResourceNotFoundException("ClassePersonagem", classeId));

        if (classePermitidaRepository.existsByRacaIdAndClasseId(racaId, classeId)) {
            throw new ConflictException(ValidationMessages.RacaClassePermitida.JA_EXISTE);
        }

        eventos.regras(raca.getJogo().getId());
        return classePermitidaRepository.save(
            RacaClassePermitida.builder().raca(raca).classe(classe).build()
        );
    }

    public List<RacaClassePermitida> listarClassesPermitidas(Long racaId) {
        return classePermitidaRepository.findByRacaIdWithClasse(racaId);
    }

    @Transactional
    public void removerClassePermitida(Long racaId, Long classePermitidaId) {
        RacaClassePermitida rcp = classePermitidaRepository.findById(classePermitidaId)
            .orElseThrow(() -> new ResourceNotFoundException("RacaClassePermitida", classePermitidaId));
        if (!rcp.getRaca().getId().equals(racaId)) {
            throw new ValidationException("Classe permitida não pertence à raça informada.");
        }
        classePermitidaRepository.delete(rcp);
        eventos.regras(rcp.getRaca().getJogo().getId());
    }

    private void validateUniqueNome(String nome, Long jogoId) {
        if (repository.existsByJogoIdAndNomeIgnoreCase(jogoId, nome)) {
            throw new ConflictException("Já existe uma raça com o nome '" + nome + "' neste jogo");
        }
    }
}
