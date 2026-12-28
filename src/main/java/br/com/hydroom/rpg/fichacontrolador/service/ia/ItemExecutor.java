package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.*;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ItemConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Dadiva;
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
                    (dados, trocados, prefixo) -> lerDadiva(jogoId, dados, trocados, prefixo),
                    new Referencia("atributoNome", "atributoAlvoId", TipoCadastroIa.ATRIBUTO),
                    new Referencia("aptidaoNome", "aptidaoAlvoId", TipoCadastroIa.APTIDAO),
                    new Referencia("bonusNome", "bonusAlvoId", TipoCadastroIa.BONUS),
                    new Referencia("vantagemNome", "vantagemAlvoId", TipoCadastroIa.VANTAGEM),
                    new Referencia("habilidadeNome", "habilidadeAlvoId", TipoCadastroIa.HABILIDADE));
            apoio.sincronizar();
            Map<Long, String> atuais = new LinkedHashMap<>();
            efeitos.listarEfeitos(id).forEach(e -> atuais.put(e.getId(), chave(e.getTipoEfeito(),
                    e.getAtributoAlvo() == null ? null : e.getAtributoAlvo().getId(),
                    e.getAptidaoAlvo() == null ? null : e.getAptidaoAlvo().getId(),
                    e.getBonusAlvo() == null ? null : e.getBonusAlvo().getId(),
                    e.getValorFixo(), e.getFormula(), e.getDescricaoEfeito(), e.getAlvoFormula(),
                    e.getDadoNome(), e.getDadoFaces(), e.getDadoQuantidade(), chaveDaDadiva(e.dadivaOuVazia()))));
            sub.substituir(novos, atuais,
                    p -> chave(p.tipoEfeito(), p.atributoAlvoId(), p.aptidaoAlvoId(), p.bonusAlvoId(),
                            p.valorFixo(), p.formula(), p.descricaoEfeito(), p.alvoFormula(), p.dadoNome(),
                            p.dadoFaces(), p.dadoQuantidade(), chave(p.vantagemAlvoId(), p.vantagemNivel(),
                                    p.condicaoAlvoId(), p.habilidadeAlvoId(), p.habilidadeNome(), p.habilidadeDano(),
                                    p.habilidadeDescricao(), p.habilidadeCusto())),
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

    /** A condição, por nome, e a habilidade escrita só no item, que vem num bloco à parte. */
    private void lerDadiva(Long jogoId, Map<String, Object> dados, Map<String, String> trocados, String prefixo) {
        Object condicao = dados.remove("condicaoNome");
        trocados.put("condicaoAlvoId", "condicaoNome");
        if (condicao != null) {
            dados.put("condicaoAlvoId", apoio.id(CondicaoConfig.class, "condição", null, jogoId,
                    condicao.toString(), prefixo + "condicaoNome"));
        }
        Object propria = dados.remove("habilidadePropria");
        if (propria == null) {
            return;
        }
        String bloco = prefixo + "habilidadePropria";
        Map<String, Object> campos = ApoioDosExecutores.objeto(propria, bloco);
        apoio.conferirCampos(campos, ExecutorSimples.campos(HabilidadePropriaExport.class), bloco + ".");
        for (String campo : ExecutorSimples.campos(HabilidadePropriaExport.class)) {
            String pedido = "habilidade" + Character.toUpperCase(campo.charAt(0)) + campo.substring(1);
            trocados.put(pedido, "habilidadePropria." + campo);
            if (campos.containsKey(campo)) {
                dados.put(pedido, campos.get(campo));
            }
        }
    }

    private static String chaveDaDadiva(Dadiva dadiva) {
        return chave(dadiva.getVantagemAlvo() == null ? null : dadiva.getVantagemAlvo().getId(),
                dadiva.getVantagemNivel(),
                dadiva.getCondicaoAlvo() == null ? null : dadiva.getCondicaoAlvo().getId(),
                dadiva.getHabilidadeAlvo() == null ? null : dadiva.getHabilidadeAlvo().getId(),
                dadiva.getHabilidadeNome(), dadiva.getHabilidadeDano(), dadiva.getHabilidadeDescricao(),
                dadiva.getHabilidadeCusto());
    }

    private void conferirPartes(Long jogoId, ItemEfeitoRequest efeito) {
        if (efeito.tipoEfeito() != null && efeito.tipoEfeito().daAlgo()) {
            partes.exigir(jogoId, ParteDoJogo.ITENS_QUE_DAO);
        }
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
