package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.Arrays;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.config.defaults.EscadaPadrao;
import br.com.hydroom.rpg.fichacontrolador.dto.request.EscadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.EtapaExport;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.RenascimentoExport;
import br.com.hydroom.rpg.fichacontrolador.model.DadoProspeccaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.EtapaRenascimento;
import br.com.hydroom.rpg.fichacontrolador.repository.DadoProspeccaoConfigRepository;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoAtributoRepository;
import br.com.hydroom.rpg.fichacontrolador.model.AtributoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoCustoVantagem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ModoPegarItem;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FaixasCargaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FaixaCargaResponse;
import br.com.hydroom.rpg.fichacontrolador.model.FaixaCarga;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import java.util.ArrayList;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.EfeitoParteResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.RegrasJogoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.RegrasJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EntregaHabilidade;
import br.com.hydroom.rpg.fichacontrolador.model.enums.EvolucaoCompanheiro;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ProspeccaoUsoStatus;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.RegrasJogoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RecalculoFichasService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/** Leitura e troca das regras do jogo pela API. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RegrasJogoService {

    private static final String NINGUEM = "Ninguém usa ainda.";
    private static final Set<Integer> DADOS = Set.of(4, 6, 8, 10, 12, 20);
    /** Só mudam a tela: não entram em conta nenhuma nem guardam nada na ficha. */
    private static final Set<ParteDoJogo> SO_DE_TELA = Set.of(ParteDoJogo.DADO_TESTE, ParteDoJogo.ROLAR_DADOS,
            ParteDoJogo.BADALARES, ParteDoJogo.CONFLITO, ParteDoJogo.MESA_ONLINE);

    /** Ligar ou desligar não recalcula ficha nenhuma. */
    private static final Set<ParteDoJogo> SEM_RECALCULO = Stream
            .concat(SO_DE_TELA.stream(), Stream.of(ParteDoJogo.RENASCIMENTO, ParteDoJogo.COMPANHEIROS,
                    ParteDoJogo.INFLUENCIA))
            .collect(Collectors.toUnmodifiableSet());

    private static final String TIPOS_QUE_DAO = Arrays.stream(TipoItemEfeito.values())
            .filter(TipoItemEfeito::daAlgo)
            .map(tipo -> TipoItemEfeito.class.getName() + "." + tipo.name())
            .collect(Collectors.joining(", "));

    private final RenascimentoRegra renascimentoRegra;
    private final DadoProspeccaoConfigRepository dadoRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final RegrasJogoRepository regrasJogoRepository;
    private final JogoRepository jogoRepository;
    private final RecalculoFichasService recalculoFichasService;
    private final EntityManager entityManager;
    private final Eventos eventos;
    private final CargaService cargaService;
    private final FichaRepository fichaRepository;
    private final ConfiguracaoAtributoRepository atributoRepository;
    private final CompanheirosService companheirosService;

    /** O que o participante recebe: a quem não é Mestre, a Influência escondida vai como desligada. */
    public RegrasJogoResponse buscar(Long jogoId, boolean mestre) {
        RegrasJogoResponse regras = buscar(jogoId);
        if (!mestre && !regrasJogoRepository.findByJogoId(jogoId)
                .map(RegrasJogo::getInfluencia)
                .map(c -> Boolean.TRUE.equals(c.jogadorVe()))
                .orElse(false)) {
            regras.partes().put(ParteDoJogo.INFLUENCIA, false);
        }
        return regras;
    }

    public RegrasJogoResponse buscar(Long jogoId) {
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        Map<ParteDoJogo, Boolean> ligadas = new EnumMap<>(ParteDoJogo.class);
        for (ParteDoJogo parte : ParteDoJogo.values()) {
            ligadas.put(parte, partes.ligada(parte));
        }
        PapeisDeAtributo efetivos = partes.papeis().efetivos(atributosDoJogo(jogoId));
        return new RegrasJogoResponse(partes.ligada(ParteDoJogo.DANO_MEMBRO),
                partes.danoMembroAfetaVidaTotal(), ligadas,
                partes.modoCustoVantagem(),
                efetivos.vida(), efetivos.essencia(), efetivos.carga(), partes.subirNivelRecupera(),
                partes.dadoTeste(), partes.evolucaoCompanheiro(), partes.limiteCompanheiros(),
                partes.entradaComAprovacao(), partes.danoExcedenteContinua(),
                partes.entregaHabilidade(), partes.jogadoresPassamItens(),
                partes.renascidoCumpreNivelDoItem(),
                partes.jogadorRedistribuiPontos(), partes.modoPegarItem(), partes.jogadorSomaDinheiro(),
                partes.jogadorCuraTudo(), partes.jogadorVeItensDoMestre(), partes.numeroSorteTravado(),
                // A dica da mesa aberta é posta pelo controller: este retrato também vai no pacote guardado
                null);
    }

    /** Recalcula as fichas só quando algo mudou de fato. */
    @Transactional
    public RegrasJogoResponse atualizar(Long jogoId, AtualizarRegrasJogoRequest request) {
        Integer dado = request.dadoTeste();
        if (dado != null && !DADOS.contains(dado)) {
            throw new BusinessException("Escolha um dado de d4 a d20.");
        }
        Integer limite = request.limiteCompanheiros();
        if (limite != null && (limite < 0 || limite > 20)) {
            throw new BusinessException("Escolha um limite de 1 a 20.");
        }
        // O jogo primeiro: dois pedidos juntos entram um de cada vez, e o segundo compara com o que o primeiro gravou
        jogoRepository.findByIdParaAlterar(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
        // Se a linha já estava na memória desde antes da trava, relê do banco
        regrasJogoRepository.findByJogoId(jogoId).ifPresent(entityManager::refresh);
        PartesDoJogo antes = partesDoJogoService.doJogo(jogoId);
        boolean mudaDado = dado != null && dado != antes.dadoTeste();
        Set<ParteDoJogo> ligar = new LinkedHashSet<>();
        Set<ParteDoJogo> desligar = new LinkedHashSet<>();
        if (request.partes() != null) {
            request.partes().forEach((parte, ligada) -> {
                if (ligada != null && ligada != antes.ligada(parte)) {
                    (ligada ? ligar : desligar).add(parte);
                }
            });
        }
        Boolean afetaVida = request.danoMembroAfetaVidaTotal();
        boolean mudaVida = afetaVida != null && afetaVida != antes.danoMembroAfetaVidaTotal();

        // Só vale para o próximo golpe: não recalcula ficha
        Boolean excedente = request.danoExcedenteContinua();
        boolean mudaExcedente = excedente != null && excedente != antes.danoExcedenteContinua();

        Boolean passam = request.jogadoresPassamItens();
        boolean mudaPassar = passam != null && passam != antes.jogadoresPassamItens();

        Boolean recupera = request.subirNivelRecupera();
        boolean mudaRecupera = recupera != null && recupera != antes.subirNivelRecupera();

        Boolean aprovacao = request.entradaComAprovacao();
        boolean mudaEntrada = aprovacao != null && aprovacao != antes.entradaComAprovacao();
        EvolucaoCompanheiro evolucao = request.evolucaoCompanheiro();
        boolean mudaEvolucao = evolucao != null && evolucao != antes.evolucaoCompanheiro();
        EntregaHabilidade entrega = request.entregaHabilidade();
        boolean mudaEntrega = entrega != null && entrega != antes.entregaHabilidade();
        boolean voltaAoNivelDoDono = mudaEvolucao && evolucao == EvolucaoCompanheiro.NIVEL_DO_DONO;
        // 0 é o pedido de tirar o limite
        boolean mudaLimite = limite != null
                && !Objects.equals(limite == 0 ? null : limite, antes.limiteCompanheiros());

        Boolean renascido = request.renascidoCumpreNivelDoItem();
        boolean mudaRenascido = renascido != null && renascido != antes.renascidoCumpreNivelDoItem();

        // Só guardam a escolha: nenhuma delas recalcula ficha
        Boolean redistribui = request.jogadorRedistribuiPontos();
        boolean mudaRedistribuir = redistribui != null && redistribui != antes.jogadorRedistribuiPontos();
        ModoPegarItem pegar = request.modoPegarItem();
        boolean mudaPegar = pegar != null && pegar != antes.modoPegarItem();
        Boolean soma = request.jogadorSomaDinheiro();
        boolean mudaSoma = soma != null && soma != antes.jogadorSomaDinheiro();
        Boolean cura = request.jogadorCuraTudo();
        boolean mudaCura = cura != null && cura != antes.jogadorCuraTudo();
        Boolean veItens = request.jogadorVeItensDoMestre();
        boolean mudaVerItens = veItens != null && veItens != antes.jogadorVeItensDoMestre();
        Boolean sorte = request.numeroSorteTravado();
        boolean mudaSorte = sorte != null && sorte != antes.numeroSorteTravado();

        ModoCustoVantagem modo = request.modoCustoVantagem();
        boolean mudaModo = modo != null && modo != antes.modoCustoVantagem();
        // Escolher o atributo que já vale pela sigla grava a escolha, sem recalcular
        PapeisDeAtributo pedidos = new PapeisDeAtributo(request.atributoVidaId(),
                request.atributoEssenciaId(), request.atributoCargaId());
        Map<PapeisDeAtributo.Papel, AtributoConfig> escolhas = new EnumMap<>(PapeisDeAtributo.Papel.class);
        boolean mudaPapel = false;
        if (!pedidos.equals(PapeisDeAtributo.PELA_SIGLA)) {
            List<AtributoConfig> atributos = atributosDoJogo(jogoId);
            PapeisDeAtributo efetivos = antes.papeis().efetivos(atributos);
            for (PapeisDeAtributo.Papel papel : PapeisDeAtributo.Papel.values()) {
                Long id = pedidos.escolhido(papel);
                if (id == null) {
                    continue;
                }
                AtributoConfig atributo = atributos.stream().filter(a -> a.getId().equals(id)).findFirst()
                        .orElseThrow(() -> new BusinessException("Escolha um atributo que exista neste jogo."));
                if (!id.equals(antes.papeis().escolhido(papel))) {
                    escolhas.put(papel, atributo);
                }
                mudaPapel |= !id.equals(efetivos.escolhido(papel));
            }
        }
        boolean mudaParte = !ligar.isEmpty() || !desligar.isEmpty();
        boolean mudaCalculo = Stream.concat(ligar.stream(), desligar.stream())
                .anyMatch(parte -> !SEM_RECALCULO.contains(parte)) || mudaVida || mudaPapel;

        if (mudaCalculo || mudaParte || mudaDado || mudaModo || mudaRecupera
                || mudaEvolucao || mudaLimite || mudaEntrada || mudaExcedente || mudaEntrega || mudaPassar || mudaRenascido
                || mudaRedistribuir || mudaPegar || mudaSoma || mudaCura || mudaVerItens || mudaSorte
                || !escolhas.isEmpty()) {
            // Trocar a evolução espera o XP que está sendo dado, e trava todas, na ordem, antes de gravar a primeira
            if (mudaModo || mudaEvolucao) {
                esperarCompras(jogoId);
            }
            RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId)
                    .orElseGet(() -> RegrasJogo.builder().jogo(buscarJogo(jogoId)).build());
            Set<String> desligadas = new LinkedHashSet<>(regras.getPartesDesligadas());
            ligar.forEach(parte -> desligadas.remove(parte.name()));
            desligar.forEach(parte -> desligadas.add(parte.name()));
            // A Influência tem coluna própria, porque sem escolha está desligada
            desligadas.remove(ParteDoJogo.INFLUENCIA.name());
            if (ligar.contains(ParteDoJogo.INFLUENCIA) || desligar.contains(ParteDoJogo.INFLUENCIA)) {
                regras.setInfluenciaLigada(ligar.contains(ParteDoJogo.INFLUENCIA));
            }
            // Os Badalares têm coluna própria, porque sem escolha estão desligados
            desligadas.remove(ParteDoJogo.BADALARES.name());
            if (ligar.contains(ParteDoJogo.BADALARES) || desligar.contains(ParteDoJogo.BADALARES)) {
                regras.setBadalaresLigados(ligar.contains(ParteDoJogo.BADALARES));
            }
            // A mesa online também tem coluna própria e nasce desligada
            desligadas.remove(ParteDoJogo.MESA_ONLINE.name());
            if (ligar.contains(ParteDoJogo.MESA_ONLINE) || desligar.contains(ParteDoJogo.MESA_ONLINE)) {
                regras.setMesaOnlineLigada(ligar.contains(ParteDoJogo.MESA_ONLINE));
            }
            regras.setPartesDesligadas(desligadas);
            if (mudaVida) {
                regras.setDanoMembroAfetaVidaTotal(afetaVida);
            }
            if (mudaModo) {
                regras.setModoCustoVantagem(modo);
            }
            if (mudaRenascido) {
                regras.setRenascidoCumpreNivelDoItem(renascido);
            }
            if (mudaExcedente) {
                regras.setDanoExcedenteContinua(excedente);
            }
            if (mudaPassar) {
                regras.setJogadoresPassamItens(passam);
            }
            if (mudaRedistribuir) {
                regras.setJogadorRedistribuiPontos(redistribui);
            }
            if (mudaPegar) {
                regras.setModoPegarItem(pegar);
            }
            if (mudaSoma) {
                regras.setJogadorSomaDinheiro(soma);
            }
            if (mudaCura) {
                regras.setJogadorCuraTudo(cura);
            }
            if (mudaVerItens) {
                regras.setJogadorVeItensDoMestre(veItens);
            }
            if (mudaSorte) {
                regras.setNumeroSorteTravado(sorte);
            }
            if (mudaRecupera) {
                regras.setSubirNivelRecupera(recupera);
            }
            if (mudaEntrada) {
                regras.setEntradaComAprovacao(aprovacao);
            }
            if (mudaDado) {
                regras.setDadoTeste(dado);
            }
            if (mudaEvolucao) {
                regras.setEvolucaoCompanheiro(evolucao);
            }
            if (mudaEntrega) {
                regras.setEntregaHabilidade(entrega);
            }
            if (mudaLimite) {
                regras.setLimiteCompanheiros(limite == 0 ? null : limite);
            }
            escolhas.forEach((papel, atributo) -> {
                switch (papel) {
                    case VIDA -> regras.setAtributoVida(atributo);
                    case ESSENCIA -> regras.setAtributoEssencia(atributo);
                    case CARGA -> regras.setAtributoCarga(atributo);
                }
            });
            regrasJogoRepository.saveAndFlush(regras);
            // O modo de custo vale só para a próxima compra: o que foi pago fica
            if (mudaCalculo) {
                recalculoFichasService.recalcular(jogoId);
            }
            if (voltaAoNivelDoDono) {
                igualarAosDonos(jogoId);
            }
            eventos.regras(jogoId);
        }
        return buscar(jogoId);
    }

    /**
     * Quem compra trava a ficha antes de ler o modo: travar as do jogo faz a troca esperar a compra
     * aberta, e a compra seguinte esperar a troca.
     */
    private void esperarCompras(Long jogoId) {
        // Fora do contexto: senão o recálculo que vier depois revisaria todas a cada ficha
        fichaRepository.travarDoJogo(jogoId, List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA))
                .forEach(entityManager::detach);
    }

    private void igualarAosDonos(Long jogoId) {
        List<Long> donos = entityManager.createQuery(
                        "select distinct f.donoFichaId from Ficha f where f.jogo.id = :jogo "
                                + "and f.donoFichaId is not null order by f.donoFichaId", Long.class)
                .setParameter("jogo", jogoId)
                .getResultList();
        for (Long donoId : donos) {
            // Dono excluído não vem. O morto não entrou na trava do jogo, por isso a trava aqui
            fichaRepository.findByIdParaAlterar(donoId).ifPresent(companheirosService::acompanharDono);
        }
    }

    public List<FaixaCargaResponse> faixasDeCarga(Long jogoId) {
        return cargaService.faixasComNome(jogoId);
    }

    @Transactional
    public List<FaixaCargaResponse> salvarFaixasDeCarga(Long jogoId, FaixasCargaRequest request) {
        Map<AlvoEfeito, Map<Long, String>> nomes = cargaService.nomesDosAlvos(jogoId);
        Set<Integer> cortes = new LinkedHashSet<>();
        List<FaixaCarga> faixas = new ArrayList<>();
        for (FaixasCargaRequest.Faixa faixa : request.faixas()) {
            // O arquivo de importação não passa pela validação do pedido
            if (faixa.aPartirDe() == null || faixa.aPartirDe() < 100 || faixa.aPartirDe() > 1000
                    || faixa.penalidades().stream().anyMatch(p -> p.valor() == null || p.valor() < 1 || p.valor() > 999)) {
                throw new BusinessException("Cada faixa começa entre 100% e 1000% e cada queda vai de 1 a 999.");
            }
            if (!cortes.add(faixa.aPartirDe())) {
                throw new BusinessException("Há duas faixas a partir de " + faixa.aPartirDe() + "%.");
            }
            Set<String> alvos = new LinkedHashSet<>();
            faixas.add(new FaixaCarga(faixa.aPartirDe(), faixa.penalidades().stream().map(p -> {
                Long configId = p.alvo().temConfig() ? p.alvoConfigId() : null;
                if (p.alvo().temConfig() && (configId == null || !nomes.get(p.alvo()).containsKey(configId))) {
                    throw new BusinessException("Escolha um alvo que exista neste jogo.");
                }
                if (!alvos.add(p.alvo() + ":" + configId)) {
                    throw new BusinessException("O mesmo alvo aparece duas vezes numa faixa.");
                }
                return new FaixaCarga.Penalidade(p.alvo(), configId, p.valor());
            }).toList()));
        }
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId)
                .orElseGet(() -> RegrasJogo.builder().jogo(buscarJogo(jogoId)).build());
        if (!faixas.equals(regras.getFaixasCarga())) {
            regras.setFaixasCarga(faixas);
            regrasJogoRepository.saveAndFlush(regras);
            recalculoFichasService.recalcular(jogoId);
            eventos.regras(jogoId);
        }
        return faixasDeCarga(jogoId);
    }

    public RenascimentoRegra.Escada escada(Long jogoId) {
        return renascimentoRegra.doJogo(jogoId);
    }

    /** Só grava; nenhuma ficha é recalculada por mudar a escada. */
    @Transactional
    public RenascimentoRegra.Escada salvarEscada(Long jogoId, EscadaRequest request) {
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId)
                .orElseGet(() -> RegrasJogo.builder().jogo(buscarJogo(jogoId)).build());
        boolean mudou = Boolean.TRUE.equals(request.voltarAoPadrao())
                ? voltarEscadaAoPadrao(regras)
                : trocarEscada(jogoId, regras, request);
        if (mudou) {
            regrasJogoRepository.saveAndFlush(regras);
            eventos.regras(jogoId);
        }
        return escada(jogoId);
    }

    private static boolean voltarEscadaAoPadrao(RegrasJogo regras) {
        boolean tinha = regras.getEtapasRenascimento() != null || regras.getEtapasAscensao() != null
                || regras.getGloriaPorCiclo() != null || regras.getGloriaParaAscender() != null
                || regras.getGanhaCom20() != null || regras.getPerdeNoFim() != null
                || regras.getRenascerDadoBase() != null || regras.getRenascerPontosVantagem() != null
                || regras.getRenascerPontosOutros() != null;
        regras.setEtapasRenascimento(null);
        regras.setEtapasAscensao(null);
        regras.setGloriaPorCiclo(null);
        regras.setGloriaParaAscender(null);
        regras.setGanhaCom20(null);
        regras.setPerdeNoFim(null);
        regras.setRenascerDadoBase(null);
        regras.setRenascerPontosVantagem(null);
        regras.setRenascerPontosOutros(null);
        return tinha;
    }

    private boolean trocarEscada(Long jogoId, RegrasJogo regras, EscadaRequest request) {
        // Confere tudo antes de mexer em qualquer campo
        gloria(request.gloriaPorCiclo());
        gloria(request.gloriaParaAscender());
        conferirGanho(request.renascerDadoBase(), 100, "O dado da base vai de 0 a 100 faces.");
        conferirGanho(request.renascerPontosVantagem(), 999, "Os pontos de vantagem vão de 0 a 999.");
        conferirGanho(request.renascerPontosOutros(), 999, "Os pontos para Outros vão de 0 a 999.");
        conferirGanho(request.renascerXpAMais(), 999, "O XP a mais vai de 0 a 999%.");
        Set<Long> dados = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .map(DadoProspeccaoConfig::getId).collect(Collectors.toSet());
        List<EtapaRenascimento> renascimento = etapas(request.renascimento(), dados);
        List<EtapaRenascimento> ascensao = etapas(request.ascensao(), dados);
        boolean mudou = false;
        if (renascimento != null && !renascimento.equals(regras.getEtapasRenascimento())) {
            regras.setEtapasRenascimento(renascimento);
            mudou = true;
        }
        if (ascensao != null && !ascensao.equals(regras.getEtapasAscensao())) {
            regras.setEtapasAscensao(ascensao);
            mudou = true;
        }
        Integer porCiclo = gloria(request.gloriaPorCiclo());
        if (porCiclo != null && porCiclo != Objects.requireNonNullElse(
                regras.getGloriaPorCiclo(), EscadaPadrao.GLORIA_POR_CICLO).intValue()) {
            regras.setGloriaPorCiclo(porCiclo);
            mudou = true;
        }
        Integer paraAscender = gloria(request.gloriaParaAscender());
        if (paraAscender != null && paraAscender != Objects.requireNonNullElse(
                regras.getGloriaParaAscender(), EscadaPadrao.GLORIA_PARA_ASCENDER).intValue()) {
            regras.setGloriaParaAscender(paraAscender);
            mudou = true;
        }
        Boolean ganha = request.ganhaCom20();
        if (ganha != null && ganha == Boolean.FALSE.equals(regras.getGanhaCom20())) {
            regras.setGanhaCom20(ganha);
            mudou = true;
        }
        Boolean perde = request.perdeNoFim();
        if (perde != null && perde == Boolean.FALSE.equals(regras.getPerdeNoFim())) {
            regras.setPerdeNoFim(perde);
            mudou = true;
        }
        if (mudouGanho(request.renascerDadoBase(), regras.getRenascerDadoBase(), EscadaPadrao.RENASCER_DADO_BASE)) {
            regras.setRenascerDadoBase(request.renascerDadoBase());
            mudou = true;
        }
        if (mudouGanho(request.renascerPontosVantagem(), regras.getRenascerPontosVantagem(),
                EscadaPadrao.RENASCER_PONTOS_VANTAGEM)) {
            regras.setRenascerPontosVantagem(request.renascerPontosVantagem());
            mudou = true;
        }
        if (mudouGanho(request.renascerPontosOutros(), regras.getRenascerPontosOutros(),
                EscadaPadrao.RENASCER_PONTOS_OUTROS)) {
            regras.setRenascerPontosOutros(request.renascerPontosOutros());
            mudou = true;
        }
        if (mudouGanho(request.renascerXpAMais(), regras.getRenascerXpAMais(), 0)) {
            regras.setRenascerXpAMais(request.renascerXpAMais());
            mudou = true;
        }
        return mudou;
    }

    private static boolean mudouGanho(Integer pedido, Integer gravado, int padrao) {
        return pedido != null && pedido != Objects.requireNonNullElse(gravado, padrao).intValue();
    }

    private static void conferirGanho(Integer pedido, int maximo, String recusa) {
        if (pedido != null && (pedido < 0 || pedido > maximo)) {
            throw new BusinessException(recusa);
        }
    }

    private static Integer gloria(Integer pedida) {
        if (pedida != null && (pedida < 0 || pedida > 999)) {
            throw new BusinessException("A Glória vai de 0 a 999.");
        }
        return pedida;
    }

    /** O arquivo de importação não passa pela validação do pedido: os limites se repetem aqui. */
    private static List<EtapaRenascimento> etapas(List<EscadaRequest.Etapa> pedidas, Set<Long> dadosDoJogo) {
        if (pedidas == null) {
            return null;
        }
        if (pedidas.size() > 20 || pedidas.stream().anyMatch(e -> e == null
                || e.maximo() != null && (e.maximo() < 0 || e.maximo() > 100))) {
            throw new BusinessException("A escada vai até 20 etapas e cada uma guarda de 0 a 100 prospecções.");
        }
        return pedidas.stream().map(e -> {
            if (e.dadoId() != null && !dadosDoJogo.contains(e.dadoId())) {
                throw new BusinessException("Escolha um dado deste jogo.");
            }
            return new EtapaRenascimento(e.dadoId(), e.maximo());
        }).toList();
    }

    /** Nulo quando o jogo usa o padrão. Os dados vão pelo nome. */
    public RenascimentoExport exportarEscada(Long jogoId) {
        RenascimentoRegra.Escada escada = renascimentoRegra.doJogo(jogoId);
        // O destino pode ser um jogo novo, que nasce com 10: o 0 daqui vai escrito
        if (escada.padrao() && escada.renascerXpAMais() == EscadaPadrao.RENASCER_XP_A_MAIS_JOGO_NOVO) {
            return null;
        }
        RegrasJogo regras = regrasJogoRepository.findByJogoId(jogoId).orElseGet(RegrasJogo::new);
        Map<Long, String> nomes = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(DadoProspeccaoConfig::getId, DadoProspeccaoConfig::getNome));
        return new RenascimentoExport(exportar(regras.getEtapasRenascimento(), nomes),
                exportar(regras.getEtapasAscensao(), nomes),
                regras.getGloriaPorCiclo(), regras.getGloriaParaAscender(),
                regras.getGanhaCom20(), regras.getPerdeNoFim(),
                regras.getRenascerDadoBase(), regras.getRenascerPontosVantagem(), regras.getRenascerPontosOutros(),
                escada.renascerXpAMais());
    }

    private static List<EtapaExport> exportar(List<EtapaRenascimento> etapas, Map<Long, String> nomes) {
        return etapas == null ? null : etapas.stream()
                .map(e -> new EtapaExport(e.dadoId() == null ? null : nomes.get(e.dadoId()), e.maximo()))
                .toList();
    }

    /** O que o arquivo não traz fica como está; dado que o jogo não tem vira etapa sem dado. */
    @Transactional
    public void importarEscada(Long jogoId, RenascimentoExport arquivo) {
        if (arquivo == null) {
            return;
        }
        Map<String, Long> ids = dadoRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .collect(Collectors.toMap(d -> d.getNome().toLowerCase(Locale.ROOT), DadoProspeccaoConfig::getId,
                        (primeiro, outro) -> primeiro));
        salvarEscada(jogoId, new EscadaRequest(importar(arquivo.renascimento(), ids),
                importar(arquivo.ascensao(), ids), false,
                arquivo.gloriaPorCiclo(), arquivo.gloriaParaAscender(),
                arquivo.ganhaCom20(), arquivo.perdeNoFim(),
                arquivo.renascerDadoBase(), arquivo.renascerPontosVantagem(), arquivo.renascerPontosOutros(),
                arquivo.renascerXpAMais()));
    }

    private static List<EscadaRequest.Etapa> importar(List<EtapaExport> etapas, Map<String, Long> ids) {
        // O arquivo não passa pela validação dos campos: a etapa vazia é recusada aqui
        if (etapas != null && etapas.stream().anyMatch(Objects::isNull)) {
            throw new BusinessException("O arquivo tem uma etapa vazia na escada.");
        }
        return etapas == null ? null : etapas.stream()
                .map(e -> new EscadaRequest.Etapa(
                        e.dadoNome() == null ? null : ids.get(e.dadoNome().toLowerCase(Locale.ROOT)),
                        e.maximo()))
                .toList();
    }

    /** Quantos personagens em jogo usam a parte. Mortos e abandonados não contam. */
    public EfeitoParteResponse efeito(Long jogoId, ParteDoJogo parte) {
        if (parte == ParteDoJogo.HABILIDADES) {
            return efeitoDasHabilidades(jogoId);
        }
        if (SO_DE_TELA.contains(parte)) {
            return new EfeitoParteResponse(parte, 0, NINGUEM);
        }
        if (parte == ParteDoJogo.COMPANHEIROS) {
            return efeitoDosCompanheiros(jogoId);
        }
        long personagens = contarFichas(jogoId, condicaoDeUso(parte), parte);
        if (personagens == 0) {
            return new EfeitoParteResponse(parte, 0, NINGUEM);
        }
        String quantos = personagens == 1 ? "1 personagem usa. " : personagens + " personagens usam. ";
        return new EfeitoParteResponse(parte, personagens, quantos + consequencia(parte));
    }

    private EfeitoParteResponse efeitoDasHabilidades(Long jogoId) {
        long total = entityManager.createQuery(
                        "select count(h) from HabilidadeConfig h where h.jogo.id = :jogo", Long.class)
                .setParameter("jogo", jogoId)
                .getSingleResult();
        String mensagem = total == 0 ? NINGUEM
                : total == 1 ? "1 habilidade cadastrada. Ela some do menu."
                : total + " habilidades cadastradas. Elas somem do menu.";
        return new EfeitoParteResponse(ParteDoJogo.HABILIDADES, total, mensagem);
    }

    private EfeitoParteResponse efeitoDosCompanheiros(Long jogoId) {
        long total = contarFichas(jogoId, "f.donoFichaId is not null", ParteDoJogo.COMPANHEIROS);
        String mensagem = total == 0 ? NINGUEM
                : (total == 1 ? "1 companheiro em jogo." : total + " companheiros em jogo.")
                + " Os companheiros somem das telas e continuam guardados.";
        return new EfeitoParteResponse(ParteDoJogo.COMPANHEIROS, total, mensagem);
    }

    private long contarFichas(Long jogoId, String condicao, ParteDoJogo parte) {
        var consulta = entityManager.createQuery(
                        "select count(f) from Ficha f where f.jogo.id = :jogo and f.status not in (:paradas) "
                                + "and (" + condicao + ")", Long.class)
                .setParameter("jogo", jogoId)
                .setParameter("paradas", List.of(FichaStatus.MORTA, FichaStatus.ABANDONADA));
        if (parte == ParteDoJogo.PROSPECCAO) {
            consulta.setParameter("pendente", ProspeccaoUsoStatus.PENDENTE);
        }
        return consulta.getSingleResult();
    }

    private static String condicaoDeUso(ParteDoJogo parte) {
        return switch (parte) {
            case PESO_CARGA -> "exists (select 1 from FichaItem i left join i.itemConfig c "
                    + "where i.ficha = f and coalesce(i.peso, c.peso) > 0)";
            case DURABILIDADE -> "exists (select 1 from FichaItem i left join i.itemConfig c "
                    + "where i.ficha = f and (i.duracaoAtual is not null or c.duracaoPadrao is not null))";
            case DANO_MEMBRO -> "exists (select 1 from FichaVidaMembro m "
                    + "where m.ficha = f and m.danoRecebido > 0)";
            case ESSENCIA -> "exists (select 1 from FichaEssencia e where e.ficha = f and e.total > 0)";
            case AMEACA -> "exists (select 1 from FichaAmeaca a where a.ficha = f and a.total > 0)";
            case PROSPECCAO -> "exists (select 1 from FichaProspeccao p where p.ficha = f and p.quantidade > 0) "
                    + "or exists (select 1 from ProspeccaoUso u "
                    + "where u.fichaProspeccao.ficha = f and u.status = :pendente) "
                    + "or exists (select 1 from FichaProspeccaoGanho g where g.ficha = f and "
                    + SaldoDaSessao.GANHO_COM_SALDO + ")";
            case APTIDOES -> "exists (select 1 from FichaAptidao a where a.ficha = f and a.base > 0)";
            case CONDICOES -> "exists (select 1 from FichaCondicao c where c.ficha = f)";
            case RENASCIMENTO -> "f.renascimentos > 0 or coalesce(f.ascensoes, 0) > 0";
            case INFLUENCIA -> "exists (select 1 from InfluenciaLancamento l "
                    + "where l.fichaId = f.id and l.desfeito = false)";
            case ITENS_QUE_DAO -> "exists (select 1 from FichaItem i join i.itemConfig c join c.efeitos e "
                    + "where i.ficha = f and i.equipado = true and e.tipoEfeito in (" + TIPOS_QUE_DAO + ")) "
                    + "or exists (select 1 from FichaItem i join i.dadivas d "
                    + "where i.ficha = f and i.equipado = true)";
            case HABILIDADES, DADO_TESTE, ROLAR_DADOS, COMPANHEIROS, BADALARES, CONFLITO, MESA_ONLINE ->
                    throw new IllegalStateException("A parte não conta fichas");
        };
    }

    private static String consequencia(ParteDoJogo parte) {
        return switch (parte) {
            case PESO_CARGA -> "Ninguém mais fica sobrecarregado.";
            case DURABILIDADE -> "Itens quebrados voltam a valer enquanto equipados.";
            case DANO_MEMBRO -> "O dano por membro some; a vida total fica como está.";
            case ESSENCIA -> "A essência some da ficha e da Sessão.";
            case AMEACA -> "O número de ameaça some.";
            case PROSPECCAO -> "Dados e pedidos pendentes ficam guardados.";
            case APTIDOES -> "Os testes de aptidão somem.";
            case CONDICOES -> "As condições deixam de contar e ficam guardadas.";
            case RENASCIMENTO -> "Os dados da escada somem. O que já conta na ficha fica.";
            case INFLUENCIA -> "Os níveis somem das telas. Os lançamentos ficam guardados.";
            case ITENS_QUE_DAO -> "Os itens deixam de dar vantagem, condição e habilidade.";
            case HABILIDADES, DADO_TESTE, ROLAR_DADOS, COMPANHEIROS, BADALARES, CONFLITO, MESA_ONLINE ->
                    throw new IllegalStateException("A parte não conta fichas");
        };
    }

    private List<AtributoConfig> atributosDoJogo(Long jogoId) {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogoId);
    }

    private Jogo buscarJogo(Long jogoId) {
        return jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }
}
