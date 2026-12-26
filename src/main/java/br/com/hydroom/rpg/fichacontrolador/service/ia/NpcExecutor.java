package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.NpcCreateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.UpdateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.mapper.ReferenciaExcluida;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.FichaService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.Attribute;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * NPC pelas mesmas chamadas da tela dele. Só procura entre os NPCs do jogo: personagem de jogador não
 * existe para uma proposta.
 */
@Component
@RequiredArgsConstructor
class NpcExecutor implements ExecutorDeCadastro {

    /** Cadastro que o NPC cita: o campo da operação e o campo dos DTOs de ficha. */
    private record Citado(String campoNome, String campoId, TipoCadastroIa tipo, Function<Ficha, String> nome) {
    }

    private static final List<Citado> CITADOS = List.of(
            citado("racaNome", "racaId", TipoCadastroIa.RACA,
                    f -> ReferenciaExcluida.ler(f.getRaca(), Raca::getNome)),
            citado("classeNome", "classeId", TipoCadastroIa.CLASSE,
                    f -> ReferenciaExcluida.ler(f.getClasse(), ClassePersonagem::getNome)),
            citado("generoNome", "generoId", TipoCadastroIa.GENERO,
                    f -> ReferenciaExcluida.ler(f.getGenero(), GeneroConfig::getNome)),
            citado("indoleNome", "indoleId", TipoCadastroIa.INDOLE,
                    f -> ReferenciaExcluida.ler(f.getIndole(), IndoleConfig::getNome)),
            citado("presencaNome", "presencaId", TipoCadastroIa.PRESENCA,
                    f -> ReferenciaExcluida.ler(f.getPresenca(), PresencaConfig::getNome)));

    private static final Set<String> ACEITOS = Set.of("nome", "racaNome", "classeNome", "generoNome", "indoleNome",
            "presencaNome", "descricao", "visivelGlobalmente");

    private static final String RENOMEIE = "Peça ao Mestre que renomeie um deles";

    private final ApoioDosExecutores apoio;
    private final FichaService fichas;
    private final FichaRepository fichaRepository;
    private final EntityManager entityManager;

    private static Citado citado(String campoNome, String campoId, TipoCadastroIa tipo, Function<Ficha, String> nome) {
        return new Citado(campoNome, campoId, tipo, nome);
    }

    @Override
    public TipoCadastroIa tipo() {
        return TipoCadastroIa.NPC;
    }

    @Override
    public Set<String> camposAceitos() {
        return ACEITOS;
    }

    @Override
    public Efeito criar(Long jogoId, String nome, Map<String, Object> campos) {
        apoio.conferirCampos(campos, ACEITOS, "");
        if (campos.get("nome") != null && !campos.get("nome").equals(nome)) {
            throw new CampoRecusadoException("nome", "A operação traz dois nomes diferentes", "Mande o nome uma vez só");
        }
        conferirNomeLivre(jogoId, nome, null);
        Map<String, Object> dados = new LinkedHashMap<>(campos);
        dados.put("nome", nome.trim());
        Map<String, String> trocados = trocarReferencias(jogoId, dados);
        NpcCreateRequest pedido = apoio.pedido(NpcCreateRequest.class, dados, trocados, "");

        Ficha npc = fichas.criar(new CreateFichaRequest(jogoId, pedido.nome(), null, pedido.racaId(),
                pedido.classeId(), pedido.generoId(), pedido.indoleId(), pedido.presencaId(), true));
        if (pedido.descricao() != null) {
            npc = fichas.atualizarDescricao(npc.getId(), pedido.descricao());
        }
        if (Boolean.TRUE.equals(pedido.visivelGlobalmente())) {
            npc = fichas.atualizarVisivelGlobalmente(npc.getId(), true);
        }
        return new Efeito(null, new Identidade(npc.getNome(), null));
    }

    @Override
    public Efeito alterar(Long jogoId, String nome, Map<String, Object> campos) {
        apoio.conferirCampos(campos, ACEITOS, "");
        if (campos.isEmpty()) {
            throw new CampoRecusadoException(null, "Nenhum campo para mudar", "Diga em campos o que muda");
        }
        Ficha npc = achar(jogoId, nome);
        Long id = npc.getId();
        Identidade antes = new Identidade(npc.getNome(), null);

        Map<String, Object> dados = new LinkedHashMap<>(campos);
        for (var campo : campos.entrySet()) {
            if (campo.getValue() == null && !campo.getKey().equals("descricao")) {
                throw new CampoRecusadoException(campo.getKey(), "Este campo não pode ficar vazio",
                        "Mande um valor, ou tire o campo para deixar como está");
            }
        }
        if (dados.containsKey("descricao") && dados.get("descricao") == null) {
            dados.put("descricao", "");
        }
        dados.computeIfPresent("nome", (chave, valor) -> valor instanceof String texto ? texto.trim() : valor);
        if (dados.containsKey("nome")) {
            conferirNomeLivre(jogoId, String.valueOf(dados.get("nome")), id);
        } else {
            dados.put("nome", npc.getNome());
        }
        Map<String, String> trocados = trocarReferencias(jogoId, dados);
        // A validação do cadastro de NPC vale também para o que muda
        NpcCreateRequest conferido = apoio.pedido(NpcCreateRequest.class, dados, trocados, "");
        apoio.sincronizar();

        String depois = antes.nome();
        if (campos.keySet().stream().anyMatch(c -> !c.equals("visivelGlobalmente"))) {
            UpdateFichaRequest pedido = apoio.pedido(UpdateFichaRequest.class,
                    semVisibilidade(dados), trocados, "");
            depois = fichas.atualizar(id, pedido).getNome();
        }
        if (campos.containsKey("visivelGlobalmente")) {
            apoio.sincronizar();
            fichas.atualizarVisivelGlobalmente(id, Boolean.TRUE.equals(conferido.visivelGlobalmente()));
        }
        return new Efeito(antes, new Identidade(depois, null));
    }

    @Override
    public Efeito excluir(Long jogoId, String nome) {
        Ficha npc = achar(jogoId, nome);
        Identidade antes = new Identidade(npc.getNome(), null);
        // Com a trava antes da pergunta: não nasce companheiro entre ela e a exclusão
        fichaRepository.findByIdParaAlterar(npc.getId());
        List<Ficha> companheiros = fichaRepository.findCompanheiros(jogoId, npc.getId(), null);
        if (!companheiros.isEmpty()) {
            throw new CampoRecusadoException("nome", "'" + npc.getNome() + "' tem companheiro, que seria excluído junto: "
                    + companheiros.stream().map(Ficha::getNome).collect(Collectors.joining(", ")),
                    "Tire a exclusão da proposta, ou peça ao Mestre que exclua pela ficha do NPC");
        }
        fichas.excluirNpc(npc.getId());
        return new Efeito(antes, null);
    }

    /** O NPC não está na exportação: este é o retrato dele, por nome. Quem chama já conferiu o acesso. */
    @Transactional(readOnly = true)
    public Map<String, Map<String, Object>> retratos(Long jogoId) {
        List<Ficha> npcs = fichaRepository.findByJogoIdAndIsNpcTrueWithRelationships(jogoId).stream()
                .sorted(Comparator.comparing(Ficha::getId)).toList();
        Map<String, Long> repetidos = npcs.stream()
                .collect(Collectors.groupingBy(Ficha::getNome, Collectors.counting()));
        Map<String, Map<String, Object>> retratos = new LinkedHashMap<>();
        for (Ficha npc : npcs) {
            Map<String, Object> dados = new LinkedHashMap<>();
            dados.put("nome", npc.getNome());
            CITADOS.forEach(citado -> dados.put(citado.campoNome(), citado.nome().apply(npc)));
            dados.put("descricao", npc.getDescricao());
            dados.put("visivelGlobalmente", npc.isVisivelGlobalmente());
            String chave = repetidos.get(npc.getNome()) > 1 ? npc.getNome() + " (#" + npc.getId() + ")" : npc.getNome();
            retratos.put(chave, dados);
        }
        return retratos;
    }

    /**
     * Dos NPCs citados, os que mudaram depois de {@code desde}: a ficha ou qualquer linha ligada a ela. O
     * sinal é o carimbo de data, e as tabelas vêm do próprio mapeamento, para uma tabela nova já entrar.
     * Ganhar companheiro ou virar companheiro também conta, com qualquer data.
     */
    @Transactional(readOnly = true)
    public List<String> mexidos(Long jogoId, Set<String> nomes, LocalDateTime desde) {
        List<Ficha> npcs = fichaRepository.findByJogoIdAndIsNpcTrueWithRelationships(jogoId);
        List<Ficha> companheiros = fichaRepository.findCompanheiros(jogoId, null, null);
        Set<Long> donos = companheiros.stream().map(Ficha::getDonoFichaId).collect(Collectors.toSet());
        Set<String> semDono = npcs.stream().map(Ficha::getNome).collect(Collectors.toSet());
        Stream<Ficha> mudaram = npcs.stream()
                .filter(npc -> nomes.contains(npc.getNome())
                        && (donos.contains(npc.getId()) || mudouDepois(npc, desde)));
        // Quem virou companheiro saiu da lista de NPCs: só é achado entre os companheiros
        Stream<Ficha> viraram = companheiros.stream()
                .filter(c -> nomes.contains(c.getNome()) && !semDono.contains(c.getNome()));
        return Stream.concat(mudaram, viraram).map(Ficha::getNome).distinct().toList();
    }

    /**
     * Trava as fichas dos NPCs citados, em ordem de id, para o que o Mestre der a eles esperar o desfazer.
     * O contexto é limpo: a conferência a seguir tem de ler o que foi gravado antes da trava.
     */
    @Transactional
    public void travar(Long jogoId, Set<String> nomes) {
        if (nomes.isEmpty()) {
            return;
        }
        fichaRepository.findByJogoIdAndIsNpcTrueWithRelationships(jogoId).stream()
                .filter(npc -> nomes.contains(npc.getNome()))
                .map(Ficha::getId)
                .sorted()
                .toList()
                .forEach(fichaRepository::findByIdParaAlterar);
        entityManager.clear();
    }

    private boolean mudouDepois(Ficha npc, LocalDateTime desde) {
        if (npc.getUpdatedAt().isAfter(desde)) {
            return true;
        }
        return entityManager.getMetamodel().getEntities().stream().anyMatch(entidade -> {
            Set<String> atributos = entidade.getAttributes().stream()
                    .map(Attribute::getName).collect(Collectors.toSet());
            String ficha = atributos.contains("ficha") ? "e.ficha.id"
                    : atributos.contains("fichaId") ? "e.fichaId"
                    // O efeito próprio de um item só chega à ficha pelo item
                    : atributos.contains("fichaItem") ? "e.fichaItem.ficha.id" : null;
            String quando = atributos.contains("updatedAt") ? "e.updatedAt"
                    : atributos.contains("criadoEm") ? "e.criadoEm" : null;
            return ficha != null && quando != null && entityManager.createQuery(
                            "SELECT COUNT(e) FROM " + entidade.getName() + " e WHERE " + ficha + " = :ficha AND "
                                    + quando + " > :desde", Long.class)
                    .setParameter("ficha", npc.getId())
                    .setParameter("desde", desde)
                    .getSingleResult() > 0;
        });
    }

    private Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
        Map<String, String> trocados = new LinkedHashMap<>();
        for (Citado citado : CITADOS) {
            Object nome = dados.remove(citado.campoNome());
            trocados.put(citado.campoId(), citado.campoNome());
            if (nome != null) {
                dados.put(citado.campoId(), apoio.id(citado.tipo(), jogoId, nome.toString(), citado.campoNome()));
            }
        }
        return trocados;
    }

    private static Map<String, Object> semVisibilidade(Map<String, Object> dados) {
        Map<String, Object> resto = new LinkedHashMap<>(dados);
        resto.remove("visivelGlobalmente");
        return resto;
    }

    private Ficha achar(Long jogoId, String nome) {
        List<Ficha> achados = comONome(jogoId, nome);
        if (achados.isEmpty() && fichaRepository.findCompanheiros(jogoId, null, null).stream()
                .anyMatch(c -> c.getNome().trim().equalsIgnoreCase(nome.trim()))) {
            throw new CampoRecusadoException("nome",
                    "'" + nome.trim() + "' é companheiro, e proposta não altera nem exclui companheiro",
                    "Peça ao Mestre que mude pela ficha do companheiro");
        }
        if (achados.isEmpty()) {
            throw new CampoRecusadoException("nome", "Não existe NPC '" + nome.trim() + "' neste jogo",
                    "Use o nome de um NPC como aparece no jogo");
        }
        if (achados.size() > 1) {
            throw new CampoRecusadoException("nome", "Há mais de um NPC chamado '" + nome.trim() + "'", RENOMEIE);
        }
        return achados.getFirst();
    }

    private void conferirNomeLivre(Long jogoId, String nome, Long proprio) {
        if (comONome(jogoId, nome).stream().anyMatch(npc -> !npc.getId().equals(proprio))) {
            throw new CampoRecusadoException("nome", "Já existe um NPC chamado '" + nome.trim() + "' neste jogo",
                    "Use outro nome, ou peça ao Mestre que renomeie o que existe");
        }
    }

    private List<Ficha> comONome(Long jogoId, String nome) {
        return fichas.listarNpcs(jogoId).stream()
                .filter(npc -> npc.getNome().trim().equalsIgnoreCase(nome.trim()))
                .toList();
    }
}
