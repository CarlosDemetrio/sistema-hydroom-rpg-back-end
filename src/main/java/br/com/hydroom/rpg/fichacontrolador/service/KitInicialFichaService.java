package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.function.Supplier;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.ImagemCadastroResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.request.KitInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.KitInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/** Consulta e escolha do kit inicial de uma ficha. */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class KitInicialFichaService {

    private final VisibilidadeDeVantagens visibilidade;
    private final FichaRepository fichaRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final KitInicialService kitInicialService;
    private final AvaliadorRequisitosItem avaliador;
    private final FichaItemService fichaItemService;
    private final FichaService fichaService;
    private final Eventos eventos;
    private final DinheiroDoKit dinheiroDoKit;

    public KitInicialResponse obter(Long fichaId, Long usuarioId) {
        Ficha ficha = fichaRepository.findById(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        fichaItemService.verificarAcessoLeitura(ficha, usuarioId);
        // Sem o bônus do próprio kit, como na hora de equipar
        return responder(ficha, avaliador.situacao(ficha, kitInicialService.doKit(fichaId)), usuarioId);
    }

    @Transactional
    public KitInicialResponse salvar(Long fichaId, KitInicialRequest pedido, Long usuarioId) {
        // Antes de qualquer leitura: dois pedidos juntos não entregam o mesmo item duas vezes
        Ficha ficha = fichaRepository.findByIdParaAlterar(fichaId)
                .orElseThrow(() -> new ResourceNotFoundException("Ficha não encontrada: " + fichaId));
        boolean mestre = mestre(ficha, usuarioId);
        fichaItemService.verificarAcessoEscrita(ficha, usuarioId, mestre);
        if (Boolean.TRUE.equals(pedido.pular()) && !(mestre && ficha.isNpc())) {
            throw new ForbiddenException("Só o Mestre pode pular o kit inicial, e apenas de um NPC.");
        }
        if (ficha.getStatus() != FichaStatus.RASCUNHO) {
            throw recusar("ficha", "O kit inicial só pode ser mudado no rascunho.");
        }
        if (pedido.pular() != null) {
            ficha.setKitPulado(pedido.pular());
        }

        Set<KitInicialService.Chave> escolhas = chaves(pedido.escolhas());
        if (escolhas != null && !Boolean.TRUE.equals(ficha.getKitPulado())) {
            conferirEscolhas(kitInicialService.kit(ficha), escolhas);
        }
        Set<KitInicialService.Chave> equipados = chaves(pedido.equipados());
        Set<KitInicialService.Chave> antes = kitInicialService.equipados(fichaId);
        kitInicialService.reconciliar(ficha, escolhas);
        if (equipados != null && !kitInicialService.entregues(fichaId).keySet().containsAll(equipados)) {
            throw recusar("equipados", "Só dá para equipar item do kit que a ficha recebeu.");
        }

        AvaliadorRequisitosItem.Situacao situacao = kitInicialService.aplicarEquipados(ficha,
                equipados != null ? equipados : antes, () -> fichaService.recalcularFicha(fichaId));
        eventos.ficha(ficha, Parte.ITENS, "mudou o kit inicial");
        return responder(ficha, situacao, usuarioId);
    }

    private static Set<KitInicialService.Chave> chaves(List<KitInicialRequest.ItemDoKit> itens) {
        return itens == null ? null : itens.stream()
                .map(i -> new KitInicialService.Chave(i.origem(), i.equipamentoId()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static void conferirEscolhas(KitInicialService.Kit kit, Set<KitInicialService.Chave> escolhas) {
        Set<KitInicialService.Chave> restantes = new LinkedHashSet<>(escolhas);
        kit.fixos().forEach(l -> restantes.remove(l.chave()));
        for (KitInicialService.Grupo grupo : kit.grupos()) {
            long marcadas = grupo.opcoes().stream().filter(o -> restantes.remove(o.chave())).count();
            if (marcadas > 1) {
                throw recusar("escolhas", "Escolha um item só em cada grupo.");
            }
        }
        if (!restantes.isEmpty()) {
            throw recusar("escolhas", "Item fora do kit atual da classe e da raça.");
        }
    }

    private static CampoForaDaRegraException recusar(String campo, String mensagem) {
        return new CampoForaDaRegraException(mensagem, Map.of(campo, mensagem));
    }

    private boolean mestre(Ficha ficha, Long usuarioId) {
        return jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                ficha.getJogo().getId(), usuarioId, RoleJogo.MESTRE, StatusParticipante.APROVADO);
    }

    private KitInicialResponse responder(Ficha ficha, AvaliadorRequisitosItem.Situacao situacao, Long usuarioId) {
        KitInicialService.Kit kit = kitInicialService.kit(ficha);
        Map<KitInicialService.Chave, FichaItem> entregues = kitInicialService.entregues(ficha.getId());
        boolean editavel = ficha.getStatus() == FichaStatus.RASCUNHO;
        boolean pulado = Boolean.TRUE.equals(ficha.getKitPulado());
        Supplier<VisibilidadeDeVantagens.Visao> visao = visibilidade.adiada(ficha.getJogo().getId());

        List<KitInicialResponse.Grupo> grupos = kit.grupos().stream()
                .map(g -> new KitInicialResponse.Grupo(g.origem(), g.origemNome(), g.numero(),
                        KitInicialService.escolhida(g, entregues.keySet(), entregues)
                                .map(l -> l.chave().equipamentoId()).orElse(null),
                        g.opcoes().stream().map(l -> item(ficha, l, entregues.get(l.chave()), situacao, visao)).toList()))
                .toList();
        List<KitInicialResponse.Pendencia> pendencias = pulado ? List.of() : grupos.stream()
                .filter(g -> g.escolhidoId() == null)
                .map(g -> new KitInicialResponse.Pendencia(g.origem(), g.origemNome(), g.grupo()))
                .toList();

        List<KitInicialResponse.Dinheiro> dinheiro = dinheiroDoKit.previsto(ficha).stream()
                .map(l -> new KitInicialResponse.Dinheiro(l.moeda().getId(), l.moeda().getNome(), l.moeda().getCor(),
                        l.quantidade(), l.origem(), l.origemNome()))
                .toList();

        return new KitInicialResponse(!kit.vazio() || !dinheiro.isEmpty(), editavel, pulado,
                editavel && ficha.isNpc() && mestre(ficha, usuarioId), pendencias,
                kit.fixos().stream().map(l -> item(ficha, l, entregues.get(l.chave()), situacao, visao)).toList(),
                grupos, dinheiro);
    }

    private KitInicialResponse.Item item(Ficha ficha, KitInicialService.Linha linha, FichaItem entregue,
                                         AvaliadorRequisitosItem.Situacao situacao,
                                         Supplier<VisibilidadeDeVantagens.Visao> visao) {
        ItemConfig config = linha.item();
        List<String> motivos = new ArrayList<>(situacao.motivos(config));
        if (entregue != null && kitInicialService.quebrado(ficha, entregue)) {
            motivos.add("Item quebrado");
        }
        boolean equipavel = KitInicialService.equipavel(config);
        return new KitInicialResponse.Item(
                linha.chave().origem(), linha.origemNome(), linha.chave().equipamentoId(), config.getId(),
                entregue == null ? null : entregue.getId(),
                config.getNome(), linha.quantidade(), config.getDescricao(), config.getPropriedades(),
                config.getPeso(), config.getTipo().getCategoria(),
                config.getRaridade().getNome(), config.getRaridade().getCor(),
                config.getEfeitos().stream().map(e -> TextoEfeitoItem.descrever(e, visao)).filter(Objects::nonNull).toList(),
                equipavel, equipavel && motivos.isEmpty(), motivos,
                entregue != null && entregue.isEquipado(), config.getIcone(),
                ImagemCadastroResponse.de("itens", config.getId(), config.getImagem()));
    }

}
