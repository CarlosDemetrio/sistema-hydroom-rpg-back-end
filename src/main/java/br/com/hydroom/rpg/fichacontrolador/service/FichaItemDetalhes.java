package br.com.hydroom.rpg.fichacontrolador.service;

import java.util.function.Supplier;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.FichaItemMapper;
import br.com.hydroom.rpg.fichacontrolador.model.FichaItem;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Monta a resposta dos itens do inventário, com o que o jogo tem ligado. */
@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class FichaItemDetalhes {

    private final VisibilidadeDeVantagens visibilidade;
    private final FichaItemMapper fichaItemMapper;
    private final CargaService cargaService;
    private final PartesDoJogoService partesDoJogoService;
    private final NomesDosAlvos nomesDosAlvos;
    private final AvaliadorRequisitosItem avaliadorRequisitosItem;

    public FichaItemResponse responder(FichaItem item) {
        return responder(List.of(item)).getFirst();
    }

    /** Todos da mesma ficha. */
    public List<FichaItemResponse> responder(List<FichaItem> itens) {
        if (itens.isEmpty()) {
            return List.of();
        }
        Long jogoId = itens.getFirst().getFicha().getJogo().getId();
        PartesDoJogo partes = partesDoJogoService.doJogo(jogoId);
        // Só lê as configurações se algum item tiver efeito próprio
        Map<AlvoEfeito, Map<Long, String>> nomes = itens.stream().allMatch(i -> i.getEfeitosProprios().isEmpty())
                ? Map.of() : nomesDosAlvos.doJogo(jogoId);
        // Uma leitura da ficha para todos, sobre os totais de agora
        AvaliadorRequisitosItem.Situacao situacao =
                avaliadorRequisitosItem.situacao(itens.getFirst().getFicha(), List.of());
        Supplier<VisibilidadeDeVantagens.Visao> visao = visibilidade.adiada(jogoId);
        return itens.stream().map(item -> responder(item, partes, nomes, visao,
                item.getItemConfig() == null ? List.of() : situacao.motivos(item.getItemConfig()))).toList();
    }

    private FichaItemResponse responder(FichaItem item, PartesDoJogo partes,
                                        Map<AlvoEfeito, Map<Long, String>> nomes,
                                        Supplier<VisibilidadeDeVantagens.Visao> visao, List<String> motivos) {
        boolean pesa = partes.ligada(ParteDoJogo.PESO_CARGA);
        boolean desgasta = partes.ligada(ParteDoJogo.DURABILIDADE);
        boolean inteiro = !desgasta || item.getDuracaoAtual() == null || item.getDuracaoAtual() != 0;
        FichaItemResponse base = fichaItemMapper.toResponse(item);
        return new FichaItemResponse(
                base.id(),
                base.fichaId(),
                base.itemConfigId(),
                base.nome(),
                base.equipado(),
                desgasta ? base.duracaoAtual() : null,
                desgasta ? base.duracaoPadrao() : null,
                base.quantidade(),
                pesa ? base.peso() : null,
                pesa ? cargaService.pesoDe(item) : null,
                base.notas(),
                base.adicionadoPor(),
                base.raridadeId(),
                base.raridadeNome(),
                base.raridadeCor(),
                base.dataCriacao(),
                base.categoria(),
                FichaVidaService.consumivel(item),
                item.getItemConfig() == null ? List.of() : item.getItemConfig().getEfeitos().stream()
                        .map(e -> TextoEfeitoItem.descrever(e, visao))
                        .filter(Objects::nonNull)
                        .toList(),
                item.getEfeitosProprios().stream().map(e -> NomesDosAlvos.responder(e, nomes)).toList(),
                item.isEquipado() && inteiro
                        ? TextoEfeitoItem.dados(item).stream()
                                .map(d -> new FichaItemResponse.DadoItem(d.nome(), d.dado()))
                                .toList()
                        : List.of(),
                motivos.isEmpty(),
                motivos,
                base.descricao(),
                base.imagem(),
                base.icone(),
                item.getDadivas().stream().map(d -> DadivaDeExemplar.responder(d, visao)).toList()
        );
    }
}
