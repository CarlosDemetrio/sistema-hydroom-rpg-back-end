package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.*;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoRequisito;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.PartesDoJogoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemEfeitoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemRequisitoService;
import br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.Referencia;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.chave;

/**
 * Item com efeitos e requisitos. Com uma parte do jogo desligada, não entra nada que dependa dela; o
 * que o item já tinha fica.
 */
@Component
class ItemExecutor extends ExecutorComListas<ItemConfig, ItemConfigRequest, ItemConfigUpdateRequest> {

    private static final String DURACAO = "duracaoPadrao";

    private final ApoioDosExecutores apoio;
    private final SubRegistros sub;
    private final ItemConfigService itens;
    private final ItemEfeitoService efeitos;
    private final ItemRequisitoService requisitos;
    private final PartesDoJogoService partes;

    ItemExecutor(ApoioDosExecutores apoio, SubRegistros sub, ItemConfigService itens, ItemConfigMapper mapper,
                 ItemEfeitoService efeitos, ItemRequisitoService requisitos, PartesDoJogoService partes) {
        super(apoio, itens, new Molde<>(TipoCadastroIa.ITEM, ItemExport.class,
                        ItemConfigRequest.class, mapper::toEntity, ItemConfigUpdateRequest.class, mapper::updateEntity,
                        Set.of("descricao", "propriedades", "icone")),
                Set.of("efeitos", "requisitos"));
        this.apoio = apoio;
        this.sub = sub;
        this.itens = itens;
        this.efeitos = efeitos;
        this.requisitos = requisitos;
        this.partes = partes;
    }

    @Override
    public Efeito criar(Long jogoId, String nome, Map<String, Object> campos) {
        if (campos.get(DURACAO) != null) {
            exigir(jogoId, ParteDoJogo.DURABILIDADE, DURACAO);
        }
        return super.criar(jogoId, nome, campos);
    }

    @Override
    public Efeito alterar(Long jogoId, String nome, Map<String, Object> campos) {
        if (campos.get(DURACAO) != null) {
            ItemConfig atual = itens.buscarPorId(apoio.id(TipoCadastroIa.ITEM, jogoId, nome, "nome"));
            if (!String.valueOf(atual.getDuracaoPadrao()).equals(String.valueOf(campos.get(DURACAO)))) {
                exigir(jogoId, ParteDoJogo.DURABILIDADE, DURACAO);
            }
        }
        return super.alterar(jogoId, nome, campos);
    }

    @Override
    protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
        super.trocarReferencias(jogoId, dados);
        trocar(jogoId, dados, "raridadeNome", "raridadeId", TipoCadastroIa.RARIDADE);
        trocar(jogoId, dados, "tipoNome", "tipoId", TipoCadastroIa.TIPO_ITEM);
        return Map.of("raridadeId", "raridadeNome", "tipoId", "tipoNome");
    }

    private void trocar(Long jogoId, Map<String, Object> dados, String campoNome, String campoId, TipoCadastroIa tipo) {
        if (dados.containsKey(campoNome)) {
            Object nome = dados.remove(campoNome);
            dados.put(campoId, apoio.id(tipo, jogoId, nome == null ? null : nome.toString(), campoNome));
        }
    }

    @Override
    protected void manterAusentes(ItemConfig registro, Map<String, Object> dados) {
        if (!dados.containsKey("valor")) {
            dados.put("valor", registro.getValor());
        }
        if (!dados.containsKey(DURACAO)) {
            dados.put(DURACAO, registro.getDuracaoPadrao());
        }
    }

    @Override
    protected void limpar(String campo, Map<String, Object> dados) {
        if (!campo.equals("valor") && !campo.equals(DURACAO)) {
            super.limpar(campo, dados);
        }
    }

    @Override
    protected void ligar(ItemConfig registro, Long jogoId, Map<String, Object> dados) {
        if (dados.get("raridadeId") instanceof Long raridade) {
            registro.setRaridade(itens.buscarRaridade(raridade, jogoId));
        }
        if (dados.get("tipoId") instanceof Long tipo) {
            registro.setTipo(itens.buscarTipo(tipo, jogoId));
        }
    }

    @Override
    protected void gravarListas(Long id, Long jogoId, Map<String, Object> campos) {
        apoio.sincronizar();
        if (campos.containsKey("efeitos")) {
            var novos = sub.ler(jogoId, campos, "efeitos", ItemEfeitoExport.class, ItemEfeitoRequest.class,
                    new Referencia("atributoNome", "atributoAlvoId", TipoCadastroIa.ATRIBUTO),
                    new Referencia("aptidaoNome", "aptidaoAlvoId", TipoCadastroIa.APTIDAO),
                    new Referencia("bonusNome", "bonusAlvoId", TipoCadastroIa.BONUS));
            apoio.sincronizar();
            Map<Long, String> atuais = new LinkedHashMap<>();
            efeitos.listarEfeitos(id).forEach(e -> atuais.put(e.getId(), chave(e.getTipoEfeito(),
                    e.getAtributoAlvo() == null ? null : e.getAtributoAlvo().getId(),
                    e.getAptidaoAlvo() == null ? null : e.getAptidaoAlvo().getId(),
                    e.getBonusAlvo() == null ? null : e.getBonusAlvo().getId(),
                    e.getValorFixo(), e.getFormula(), e.getDescricaoEfeito(), e.getAlvoFormula(),
                    e.getDadoNome(), e.getDadoFaces(), e.getDadoQuantidade())));
            sub.substituir(novos, atuais,
                    p -> chave(p.tipoEfeito(), p.atributoAlvoId(), p.aptidaoAlvoId(), p.bonusAlvoId(),
                            p.valorFixo(), p.formula(), p.descricaoEfeito(), p.alvoFormula(), p.dadoNome(),
                            p.dadoFaces(), p.dadoQuantidade()),
                    atual -> efeitos.removerEfeito(id, atual),
                    p -> {
                        conferirPartes(jogoId, p);
                        efeitos.adicionarEfeito(id, p);
                    });
        }
        if (campos.containsKey("requisitos")) {
            var novos = sub.ler(jogoId, campos, "requisitos", ItemRequisitoExport.class, ItemRequisitoRequest.class);
            apoio.sincronizar();
            Map<Long, String> atuais = new LinkedHashMap<>();
            requisitos.listarRequisitos(id).forEach(r -> atuais.put(r.getId(),
                    chave(r.getTipo(), r.getAlvo(), r.getValorMinimo())));
            sub.substituir(novos, atuais, p -> chave(p.tipo(), p.alvo(), p.valorMinimo()),
                    atual -> requisitos.removerRequisito(id, atual),
                    p -> {
                        if (p.tipo() == TipoRequisito.APTIDAO) {
                            partes.exigir(jogoId, ParteDoJogo.APTIDOES);
                        }
                        requisitos.adicionarRequisito(id, p);
                    });
        }
    }

    private void conferirPartes(Long jogoId, ItemEfeitoRequest efeito) {
        if (Objects.nonNull(efeito.aptidaoAlvoId())) {
            partes.exigir(jogoId, ParteDoJogo.APTIDOES);
        }
        if (efeito.tipoEfeito() == TipoItemEfeito.BONUS_ESSENCIA || efeito.alvoFormula() == AlvoEfeito.ESSENCIA) {
            partes.exigir(jogoId, ParteDoJogo.ESSENCIA);
        }
    }

    private void exigir(Long jogoId, ParteDoJogo parte, String campo) {
        try {
            partes.exigir(jogoId, parte);
        } catch (RuntimeException recusa) {
            throw TradutorDeRecusa.noCampo(campo, recusa);
        }
    }
}
