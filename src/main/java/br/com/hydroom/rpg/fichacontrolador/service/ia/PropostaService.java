package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ExcessoDePreviasException;
import br.com.hydroom.rpg.fichacontrolador.exception.OperacaoInvalidaException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.StatusPropostaIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ia.PropostaIaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.AuthorizationService;
import br.com.hydroom.rpg.fichacontrolador.service.ConfigExportImportService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.ia.Comparacao.Mudanca;
import jakarta.persistence.EntityManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Propostas de mudança nos cadastros do jogo. A prévia executa tudo pelos serviços de sempre e volta
 * atrás; o que ela mostrou é o que {@link #aplicar} tem de reproduzir, ou nada é gravado.
 */
@Slf4j
@Service
public class PropostaService {

    static final int MAXIMO_DE_OPERACOES = 50;
    private static final int MAXIMO_DO_RESUMO = 500;
    private static final int MAXIMO_DA_ORIGEM = 100;
    private static final int HORAS_DE_VALIDADE = 24;
    private static final int MAXIMO_POR_PAGINA = 50;
    /** Cada prévia prende uma conexão do banco por segundos. */
    private static final int PREVIAS_NO_SERVIDOR = 2;

    private static final String JOGO_MUDOU = "O jogo mudou depois da prévia. Peça uma nova proposta.";
    private static final TypeReference<List<OperacaoIa>> OPERACOES = new TypeReference<>() {
    };

    /** O jogo não está mais como a prévia viu: a proposta não serve mais. */
    private static final class JogoMudouException extends ConflictException {
        private JogoMudouException() {
            super(JOGO_MUDOU);
        }
    }

    private record Resultado(List<Mudanca> mudancas, RetratoDoJogo depois, int fichas) {
    }

    private final PropostaIaRepository propostas;
    private final JogoRepository jogos;
    private final UsuarioRepository usuarios;
    private final AuthorizationService autorizacao;
    private final ConfigExportImportService exportacao;
    private final NpcExecutor npcs;
    private final RecalculoFichasService recalculo;
    private final Eventos eventos;
    private final EntityManager entityManager;
    private final TransactionTemplate transacao;
    private final Map<TipoCadastroIa, ExecutorDeCadastro> executores = new EnumMap<>(TipoCadastroIa.class);

    private final Set<Long> jogosEmPrevia = ConcurrentHashMap.newKeySet();
    private final Semaphore vagas = new Semaphore(PREVIAS_NO_SERVIDOR);

    public PropostaService(PropostaIaRepository propostas, JogoRepository jogos, UsuarioRepository usuarios,
                           AuthorizationService autorizacao, ConfigExportImportService exportacao,
                           NpcExecutor npcs, RecalculoFichasService recalculo, Eventos eventos,
                           EntityManager entityManager,
                           PlatformTransactionManager transacoes, List<ExecutorDeCadastro> executores) {
        this.propostas = propostas;
        this.jogos = jogos;
        this.usuarios = usuarios;
        this.autorizacao = autorizacao;
        this.exportacao = exportacao;
        this.npcs = npcs;
        this.recalculo = recalculo;
        this.eventos = eventos;
        this.entityManager = entityManager;
        this.transacao = new TransactionTemplate(transacoes);
        // Transação própria: a prévia que volta atrás não pode levar junto a de quem chamou
        this.transacao.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        executores.forEach(executor -> this.executores.put(executor.tipo(), executor));
    }

    // ===== PROPOR =====

    /** Faz a prévia sem deixar rastro no jogo e guarda a proposta. */
    public PropostaIa propor(Long jogoId, String origemNome, String resumo, List<OperacaoIa> operacoes) {
        exigirMestre(jogoId);
        autorizacao.exigirQuePropoe();
        conferirPedido(origemNome, resumo, operacoes);
        return comVagaDePrevia(jogoId, () -> {
            Long versao = versaoDasRegras(jogoId);
            return guardar(jogoId, origemNome, resumo, operacoes, previa(jogoId, operacoes), versao, null);
        });
    }

    /** Proposta inversa da última aplicada, com a mesma prévia. */
    public PropostaIa proporDesfazer(Long jogoId, String origemNome) {
        exigirMestre(jogoId);
        autorizacao.exigirQuePropoe();
        PropostaIa original = propostas
                .findFirstByJogoIdAndStatusOrderByAplicadaEmDescIdDesc(jogoId, StatusPropostaIa.APLICADA)
                .orElseThrow(() -> new ResourceNotFoundException("Não há proposta aplicada para desfazer."));
        exigirSemExclusaoDeNpc(operacoes(original));
        List<Mudanca> mudancas = mudancas(original);
        return comVagaDePrevia(jogoId, () -> {
            exigirSemMudancaPosterior(jogoId, mudancas);
            exigirSemCondicoesDeAptidao(mudancas);
            exigirNpcCriadoIntocado(jogoId, original);
            Long versao = versaoDasRegras(jogoId);
            RuntimeException primeiraRecusa = null;
            for (List<OperacaoIa> operacoes : OperacoesInversas.ordens(mudancas, operacoes(original))) {
                try {
                    Resultado resultado = previa(jogoId, operacoes);
                    exigirVoltaCompleta(mudancas, resultado.depois());
                    exigirSoOQueElaMudou(mudancas, resultado.mudancas());
                    return guardar(jogoId, origemNome, "Desfaz a proposta " + original.getId(), operacoes,
                            resultado, versao, original.getId());
                } catch (OperacaoInvalidaException | ConflictException recusa) {
                    primeiraRecusa = primeiraRecusa == null ? recusa : primeiraRecusa;
                }
            }
            throw new ConflictException("Não dá para desfazer esta proposta. "
                    + (primeiraRecusa instanceof OperacaoInvalidaException operacao
                    ? operacao.getMotivo() : Objects.requireNonNull(primeiraRecusa).getMessage()));
        });
    }

    public PropostaIa proporDesfazer(Long jogoId) {
        return proporDesfazer(jogoId, "Site");
    }

    /** O serviço de fichas não traz NPC excluído de volta. */
    private static void exigirSemExclusaoDeNpc(List<OperacaoIa> operacoes) {
        List<String> excluidos = npcsExcluidos(operacoes);
        if (!excluidos.isEmpty()) {
            throw new ConflictException("Não dá para desfazer: ela excluiu NPC, que não tem como voltar: "
                    + String.join(", ", excluidos) + ".");
        }
    }

    public static List<String> npcsExcluidos(List<OperacaoIa> operacoes) {
        return operacoes.stream()
                .filter(o -> o.tipo() == TipoCadastroIa.NPC && o.acao() == AcaoIa.EXCLUIR)
                .map(o -> o.nome().trim())
                .toList();
    }

    private void conferirPedido(String origemNome, String resumo, List<OperacaoIa> operacoes) {
        if (origemNome == null || origemNome.isBlank() || origemNome.length() > MAXIMO_DA_ORIGEM) {
            throw new ValidationException("Informe de onde vem a proposta, em até " + MAXIMO_DA_ORIGEM + " caracteres.");
        }
        if (resumo != null && resumo.length() > MAXIMO_DO_RESUMO) {
            throw new ValidationException("O resumo tem no máximo " + MAXIMO_DO_RESUMO + " caracteres.");
        }
        if (operacoes == null || operacoes.isEmpty()) {
            throw new ValidationException("Mande ao menos uma operação.");
        }
        if (operacoes.size() > MAXIMO_DE_OPERACOES) {
            throw new ValidationException("Uma proposta tem no máximo " + MAXIMO_DE_OPERACOES
                    + " operações. Divida em mais de uma e aplique cada uma antes de propor a próxima.");
        }
        for (int i = 0; i < operacoes.size(); i++) {
            OperacaoIa operacao = operacoes.get(i);
            String falta = operacao == null || operacao.acao() == null ? "acao"
                    : operacao.tipo() == null ? "tipo"
                    : operacao.nome() == null || operacao.nome().isBlank() ? "nome" : null;
            if (falta != null) {
                throw new OperacaoInvalidaException(i + 1, falta, "Campo obrigatório",
                        "Toda operação tem acao, tipo e nome");
            }
        }
    }

    private Resultado previa(Long jogoId, List<OperacaoIa> operacoes) {
        long inicio = System.nanoTime();
        try {
            Resultado resultado = transacao.execute(situacao -> {
                situacao.setRollbackOnly();
                entityManager.clear();
                return executar(jogoId, operacoes, retrato(jogoId));
            });
            if (resultado.mudancas().isEmpty()) {
                throw new ValidationException("Nada mudaria: o jogo já está como a proposta pede.");
            }
            return resultado;
        } finally {
            // Na requisição do site o contexto é o mesmo da próxima transação: nada da prévia pode sobrar
            entityManager.clear();
            log.info("Prévia de {} operações no jogo {}: {} ms", operacoes.size(), jogoId,
                    (System.nanoTime() - inicio) / 1_000_000);
        }
    }

    private PropostaIa guardar(Long jogoId, String origemNome, String resumo, List<OperacaoIa> operacoes,
                               Resultado resultado, Long versao, Long desfazDe) {
        Long id = transacao.execute(situacao -> propostas.save(PropostaIa.builder()
                .jogo(jogos.getReferenceById(jogoId))
                .usuario(usuarioAtual())
                .origemNome(origemNome.trim())
                .resumo(resumo)
                .operacoes(RetratoDoJogo.JSON.writeValueAsString(operacoes))
                .antes(json(resultado.mudancas(), true))
                .depois(json(resultado.mudancas(), false))
                .fichasAfetadas(resultado.fichas())
                .versaoRegras(versao)
                .desfazDe(desfazDe)
                .expiraEm(agora().plusHours(HORAS_DE_VALIDADE))
                .build()).getId());
        entityManager.clear();
        return propostas.findCompleta(id).orElseThrow();
    }

    /** Uma prévia por jogo e poucas no servidor: quem não cabe tenta de novo, em vez de prender conexão na fila. */
    private <T> T comVagaDePrevia(Long jogoId, Supplier<T> trabalho) {
        if (!jogosEmPrevia.add(jogoId)) {
            throw new ExcessoDePreviasException("Já há uma prévia deste jogo em andamento. Tente de novo em alguns segundos.");
        }
        try {
            if (!vagas.tryAcquire()) {
                throw new ExcessoDePreviasException("Há muitas prévias em andamento. Tente de novo em alguns segundos.");
            }
            try {
                return trabalho.get();
            } finally {
                vagas.release();
            }
        } finally {
            jogosEmPrevia.remove(jogoId);
        }
    }

    /** A proposta não grava condições: recriar a aptidão sem elas seria desfazer pela metade. */
    private static void exigirSemCondicoesDeAptidao(List<Mudanca> mudancas) {
        if (mudancas.stream().anyMatch(m -> m.tipo().equals(TipoCadastroIa.APTIDAO.name())
                && m.depois() == null && m.antes().has("requisitos"))) {
            throw new ConflictException("Esta aptidão tinha requisitos. Cadastre de novo na tela de Aptidões.");
        }
    }

    private void exigirSemMudancaPosterior(Long jogoId, List<Mudanca> mudancas) {
        RetratoDoJogo atual = lerRetrato(jogoId);
        List<String> mudaram = diferentes(mudancas, atual, false);
        if (!mudaram.isEmpty()) {
            throw new ConflictException("Não dá para desfazer: estes registros mudaram depois da proposta: "
                    + String.join(", ", mudaram) + ".");
        }
    }

    /** Desfazer a criação exclui o NPC, e com ele iria o que o Mestre deu a ele depois. */
    private void exigirNpcCriadoIntocado(Long jogoId, PropostaIa original) {
        Set<String> criados = npcsCriados(original);
        if (criados.isEmpty()) {
            return;
        }
        // A hora de aplicação é cortada no milissegundo
        List<String> mexidos = npcs.mexidos(jogoId, criados, original.getAplicadaEm().plus(1, ChronoUnit.MILLIS));
        if (!mexidos.isEmpty()) {
            throw new ConflictException("Não dá para desfazer: estes NPC mudaram depois da proposta: "
                    + String.join(", ", mexidos) + ".");
        }
    }

    private Set<String> npcsCriados(PropostaIa original) {
        return mudancas(original).stream()
                .filter(m -> TipoCadastroIa.NPC.name().equals(m.tipo()) && m.antes() == null)
                .map(Mudanca::nomeDepois)
                .collect(Collectors.toSet());
    }

    /** Há consequência que nenhuma operação devolve, como o atributo que saiu das dificuldades de NPC. */
    private void exigirVoltaCompleta(List<Mudanca> originais, RetratoDoJogo depois) {
        List<String> diferentes = diferentes(originais, depois, true);
        if (!diferentes.isEmpty()) {
            throw new ConflictException("Estes registros não voltariam a ser como eram: "
                    + String.join(", ", diferentes) + ".");
        }
    }

    /** O que muda além disso é trabalho posterior do Mestre, como o valor que ele deu ao atributo criado. */
    private void exigirSoOQueElaMudou(List<Mudanca> originais, List<Mudanca> desfazendo) {
        List<String> alheios = desfazendo.stream()
                .filter(d -> originais.stream()
                        .noneMatch(o -> o.tipo().equals(d.tipo()) && o.nomeDepois().equals(d.nomeAntes())))
                .map(Mudanca::nomeAntes).distinct().toList();
        if (!alheios.isEmpty()) {
            throw new ConflictException("Isso mudaria também o que ela não mudou: " + String.join(", ", alheios) + ".");
        }
    }

    // ===== APLICAR E RECUSAR =====

    /** Grava tudo numa transação só, e apenas se o resultado for o da prévia. */
    public PropostaIa aplicar(Long id, boolean confirmaExclusoes) {
        autorizacao.exigirPessoa();
        Long jogoId = buscar(id).getJogo().getId();
        try {
            transacao.executeWithoutResult(situacao -> aplicarNaTransacao(id, jogoId, confirmaExclusoes));
        } catch (JogoMudouException mudou) {
            entityManager.clear();
            transacao.executeWithoutResult(situacao -> propostas.findByIdParaAlterar(id)
                    .filter(p -> p.getStatus() == StatusPropostaIa.PENDENTE)
                    .ifPresent(p -> p.setStatus(StatusPropostaIa.FALHOU)));
            throw mudou;
        }
        entityManager.clear();
        return propostas.findCompleta(id).orElseThrow();
    }

    private void aplicarNaTransacao(Long id, Long jogoId, boolean confirmaExclusoes) {
        entityManager.clear();
        // O jogo primeiro: as propostas dele entram uma de cada vez e nunca se esperam em círculo
        jogos.findByIdParaAlterar(jogoId).orElseThrow(PropostaService::naoEncontrada);
        PropostaIa proposta = propostas.findByIdParaAlterar(id).orElseThrow(PropostaService::naoEncontrada);
        // De novo, já com a trava: quem esperou na fila pode ter deixado de ser Mestre
        exigirMestre(jogoId);
        exigirPendente(proposta);

        List<Mudanca> previstas = mudancas(proposta);
        List<OperacaoIa> operacoes = operacoes(proposta);
        Long desfazDe = proposta.getDesfazDe();
        if (!confirmaExclusoes && previstas.stream().anyMatch(m -> m.depois() == null)) {
            throw new BusinessException("Esta proposta exclui registros. Confirme as exclusões para aplicar.");
        }
        if (desfazDe != null && propostas.findFirstByJogoIdAndStatusOrderByAplicadaEmDescIdDesc(
                jogoId, StatusPropostaIa.APLICADA).filter(p -> p.getId().equals(desfazDe)).isEmpty()) {
            throw new JogoMudouException();
        }

        if (desfazDe != null) {
            PropostaIa original = propostas.findById(desfazDe).orElseThrow(PropostaService::naoEncontrada);
            // Só ao aplicar: ao propor a transação é de leitura, e o PostgreSQL recusa a trava
            npcs.travar(jogoId, npcsCriados(original));
            exigirNpcCriadoIntocado(jogoId, original);
        }
        RetratoDoJogo atual = retrato(jogoId);
        if (!diferentes(previstas, atual, true).isEmpty()) {
            throw new JogoMudouException();
        }
        eventos.regrasPelaIa(jogoId);
        Resultado resultado;
        try {
            resultado = executar(jogoId, operacoes, atual);
        } catch (OperacaoInvalidaException recusa) {
            log.info("Proposta {} não pôde ser aplicada: {}", id, recusa.getMessage());
            throw new JogoMudouException();
        }
        if (!assinaturas(resultado.mudancas()).equals(assinaturas(previstas))) {
            throw new JogoMudouException();
        }

        // Antes de marcar a hora: o que a proposta grava não pode parecer posterior a ela
        entityManager.flush();
        LocalDateTime agora = agora();
        PropostaIa aplicada = propostas.findById(id).orElseThrow(PropostaService::naoEncontrada);
        aplicada.setStatus(StatusPropostaIa.APLICADA);
        aplicada.setAplicadaEm(agora);
        aplicada.setAplicadaPor(usuarioAtual());
        aplicada.setFichasAfetadas(resultado.fichas());
        if (desfazDe != null) {
            propostas.findById(desfazDe).ifPresent(p -> p.setStatus(StatusPropostaIa.DESFEITA));
        }
    }

    /** Nomes dos registros que não estão no jogo como a proposta os guardou, no antes ou no depois dela. */
    private static List<String> diferentes(List<Mudanca> mudancas, RetratoDoJogo jogo, boolean antes) {
        return mudancas.stream()
                .filter(m -> dados(m, antes) != null || !nomeDeOutro(m, mudancas, antes))
                .filter(m -> !RetratoDoJogo.iguais(dados(m, antes), jogo.dados(m.tipo(), nome(m, antes))))
                .map(m -> nome(m, antes)).distinct().toList();
    }

    /** Quem não existe deste lado pode ter o nome de outro da mesma proposta: um saiu, o outro herdou o nome. */
    private static boolean nomeDeOutro(Mudanca ausente, List<Mudanca> mudancas, boolean antes) {
        return mudancas.stream().anyMatch(m -> dados(m, antes) != null && m.tipo().equals(ausente.tipo())
                && nome(m, antes).equals(nome(ausente, antes)));
    }

    private static JsonNode dados(Mudanca mudanca, boolean antes) {
        return antes ? mudanca.antes() : mudanca.depois();
    }

    private static String nome(Mudanca mudanca, boolean antes) {
        return antes ? mudanca.nomeAntes() : mudanca.nomeDepois();
    }

    private static List<String> assinaturas(List<Mudanca> mudancas) {
        return mudancas.stream().map(Mudanca::assinatura).sorted().toList();
    }

    public PropostaIa recusar(Long id) {
        autorizacao.exigirPessoa();
        buscar(id);
        entityManager.clear();
        transacao.executeWithoutResult(situacao -> {
            PropostaIa proposta = propostas.findByIdParaAlterar(id).orElseThrow(PropostaService::naoEncontrada);
            exigirPendente(proposta);
            proposta.setStatus(StatusPropostaIa.RECUSADA);
        });
        entityManager.clear();
        return propostas.findCompleta(id).orElseThrow();
    }

    private static void exigirPendente(PropostaIa proposta) {
        String motivo = switch (proposta.situacao()) {
            case PENDENTE -> null;
            case APLICADA -> "Esta proposta já foi aplicada.";
            case RECUSADA -> "Esta proposta foi recusada.";
            case DESFEITA -> "Esta proposta já foi aplicada e desfeita.";
            case EXPIRADA -> "Esta proposta venceu. Peça uma nova proposta.";
            case FALHOU -> JOGO_MUDOU;
        };
        if (motivo != null) {
            throw new ConflictException(motivo);
        }
    }

    // ===== LER =====

    /** A proposta, só para o Mestre do jogo dela; para os demais ela não existe. */
    public PropostaIa buscar(Long id) {
        return propostas.findCompleta(id)
                .filter(p -> autorizacao.isMestreNoJogo(p.getJogo().getId()))
                .orElseThrow(PropostaService::naoEncontrada);
    }

    public Page<PropostaIa> listar(Long jogoId, int pagina, int tamanho) {
        exigirMestre(jogoId);
        return propostas.findByJogoIdOrderByIdDesc(jogoId,
                PageRequest.of(Math.max(pagina, 0), Math.clamp(tamanho, 1, MAXIMO_POR_PAGINA)));
    }

    /** Id da única proposta do jogo que pode ser desfeita; nulo se não há. */
    public Long ultimaAplicada(Long jogoId) {
        return propostas.findFirstByJogoIdAndStatusOrderByAplicadaEmDescIdDesc(jogoId, StatusPropostaIa.APLICADA)
                .map(PropostaIa::getId).orElse(null);
    }

    /** O antes e o depois guardados, alinhados. */
    List<Mudanca> mudancas(PropostaIa proposta) {
        JsonNode antes = RetratoDoJogo.JSON.readTree(proposta.getAntes());
        JsonNode depois = RetratoDoJogo.JSON.readTree(proposta.getDepois());
        List<Mudanca> mudancas = new ArrayList<>();
        for (int i = 0; i < antes.size(); i++) {
            mudancas.add(new Mudanca(antes.get(i).path("tipo").asString(),
                    antes.get(i).path("nome").asString(), dados(antes.get(i)),
                    depois.get(i).path("nome").asString(), dados(depois.get(i))));
        }
        return mudancas;
    }

    private static JsonNode dados(JsonNode registro) {
        JsonNode dados = registro.get("dados");
        return dados == null || dados.isNull() ? null : dados;
    }

    private static String json(List<Mudanca> mudancas, boolean antes) {
        ArrayNode lista = RetratoDoJogo.JSON.createArrayNode();
        for (Mudanca mudanca : mudancas) {
            lista.addObject().put("tipo", mudanca.tipo())
                    .put("nome", nome(mudanca, antes))
                    .set("dados", dados(mudanca, antes));
        }
        return RetratoDoJogo.JSON.writeValueAsString(lista);
    }

    private static List<OperacaoIa> operacoes(PropostaIa proposta) {
        return RetratoDoJogo.JSON.readValue(proposta.getOperacoes(), OPERACOES);
    }

    // ===== EXECUTAR =====

    /** Faz as operações em ordem, recalcula as fichas uma vez e compara. Vale na transação de quem chama. */
    private Resultado executar(Long jogoId, List<OperacaoIa> operacoes, RetratoDoJogo antes) {
        Comparacao comparacao = new Comparacao(antes);
        sincronizar();
        int fichas = recalculo.umaVezSo(() -> {
            for (int i = 0; i < operacoes.size(); i++) {
                comparacao.anotar(operacoes.get(i).tipo(), executarUma(jogoId, i + 1, operacoes.get(i)));
            }
        });
        sincronizar();
        RetratoDoJogo depois = retrato(jogoId);
        return new Resultado(comparacao.mudancas(depois), depois, fichas);
    }

    private ExecutorDeCadastro.Efeito executarUma(Long jogoId, int numero, OperacaoIa operacao) {
        ExecutorDeCadastro executor = executores.get(operacao.tipo());
        Map<String, Object> campos = operacao.campos() == null ? Map.of() : operacao.campos();
        try {
            var efeito = switch (operacao.acao()) {
                case CRIAR -> executor.criar(jogoId, operacao.nome().trim(), campos);
                case ALTERAR -> executor.alterar(jogoId, operacao.nome(), campos);
                case EXCLUIR -> executor.excluir(jogoId, operacao.nome());
            };
            // Aqui, e não no fim: a recusa do banco ainda sai com o número desta operação
            sincronizar();
            return efeito;
        } catch (RuntimeException erro) {
            if (TradutorDeRecusa.traduzir(operacao.acao(), operacao.tipo(), erro) instanceof CampoRecusadoException recusa) {
                throw new OperacaoInvalidaException(numero, recusa.getCampo(), recusa.getMessage(), recusa.getComoCorrigir());
            }
            throw erro;
        }
    }

    /** Pelo repositório, que traduz a recusa do banco. */
    private void sincronizar() {
        propostas.flush();
        entityManager.clear();
    }

    /** Todo caminho até aqui já passou por {@link #exigirMestre} ou {@link #buscar}, que aceitam o administrador. */
    private RetratoDoJogo retrato(Long jogoId) {
        return RetratoDoJogo.de(exportacao.exportarSemConferirAcesso(jogoId)).comNpcs(npcs.retratos(jogoId));
    }

    private RetratoDoJogo lerRetrato(Long jogoId) {
        RetratoDoJogo retrato = retrato(jogoId);
        entityManager.clear();
        return retrato;
    }

    private Long versaoDasRegras(Long jogoId) {
        return jogos.findVersaoRegras(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    private void exigirMestre(Long jogoId) {
        if (!autorizacao.isMestreNoJogo(jogoId)) {
            throw new ResourceNotFoundException("Jogo não encontrado: " + jogoId);
        }
    }

    private Usuario usuarioAtual() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return usuarios.findByEmail(email).orElseThrow(() -> new IllegalStateException("Usuário não encontrado"));
    }

    private static ResourceNotFoundException naoEncontrada() {
        return new ResourceNotFoundException("Proposta não encontrada.");
    }

    /** Sem fração menor que o banco guarda. */
    private static LocalDateTime agora() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
