package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.KitInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.KitInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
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

    private final FichaRepository fichaRepository;
    private final JogoParticipanteRepository jogoParticipanteRepository;
    private final KitInicialService kitInicialService;
    private final AvaliadorRequisitosItem avaliador;
    private final FichaItemService fichaItemService;
    private final FichaService fichaService;
    private final Eventos eventos;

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
        return jogoParticipanteRepository.existsByJogoIdAndUsuarioIdAndRole(
                ficha.getJogo().getId(), usuarioId, RoleJogo.MESTRE);
    }

    private KitInicialResponse responder(Ficha ficha, AvaliadorRequisitosItem.Situacao situacao, Long usuarioId) {
        KitInicialService.Kit kit = kitInicialService.kit(ficha);
        Map<KitInicialService.Chave, FichaItem> entregues = kitInicialService.entregues(ficha.getId());
        boolean editavel = ficha.getStatus() == FichaStatus.RASCUNHO;
        boolean pulado = Boolean.TRUE.equals(ficha.getKitPulado());

        List<KitInicialResponse.Grupo> grupos = kit.grupos().stream()
                .map(g -> new KitInicialResponse.Grupo(g.origem(), g.origemNome(), g.numero(),
                        g.opcoes().stream()
                                .map(KitInicialService.Linha::chave)
                                .filter(entregues::containsKey)
                                .map(KitInicialService.Chave::equipamentoId)
                                .findFirst().orElse(null),
                        g.opcoes().stream().map(l -> item(ficha, l, entregues.get(l.chave()), situacao)).toList()))
                .toList();
        List<KitInicialResponse.Pendencia> pendencias = pulado ? List.of() : grupos.stream()
                .filter(g -> g.escolhidoId() == null)
                .map(g -> new KitInicialResponse.Pendencia(g.origem(), g.origemNome(), g.grupo()))
                .toList();

        return new KitInicialResponse(!kit.vazio(), editavel, pulado,
                editavel && ficha.isNpc() && mestre(ficha, usuarioId), pendencias,
                kit.fixos().stream().map(l -> item(ficha, l, entregues.get(l.chave()), situacao)).toList(),
                grupos);
    }

    private KitInicialResponse.Item item(Ficha ficha, KitInicialService.Linha linha, FichaItem entregue,
                                         AvaliadorRequisitosItem.Situacao situacao) {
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
                config.getEfeitos().stream().map(KitInicialFichaService::descrever).filter(Objects::nonNull).toList(),
                equipavel, equipavel && motivos.isEmpty(), motivos,
                entregue != null && entregue.isEquipado());
    }

    /** "+1 Defesa", "+5 de vida"; efeito sem número só aparece se o Mestre o descreveu. */
    private static String descrever(ItemEfeito efeito) {
        String alvo = switch (efeito.getTipoEfeito()) {
            case BONUS_ATRIBUTO -> efeito.getAtributoAlvo() == null ? null : efeito.getAtributoAlvo().getNome();
            case BONUS_APTIDAO -> efeito.getAptidaoAlvo() == null ? null : efeito.getAptidaoAlvo().getNome();
            case BONUS_DERIVADO -> efeito.getBonusAlvo() == null ? null : efeito.getBonusAlvo().getNome();
            case BONUS_VIDA -> "de vida";
            case BONUS_ESSENCIA -> "de essência";
            case FORMULA_CUSTOMIZADA, EFEITO_DADO -> null;
        };
        if (alvo == null || efeito.getValorFixo() == null) {
            return efeito.getDescricaoEfeito();
        }
        return String.format("%+d %s", efeito.getValorFixo(), alvo);
    }
}
