package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.*;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaPontosConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.Item;
import br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.Referencia;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.chave;

/** Raça com bônus, classes permitidas, pontos, vantagens, aparência, equipamentos e dinheiro. */
@Component
class RacaExecutor extends ExecutorComListas<Raca, CreateRacaRequest, UpdateRacaRequest> {

    private final ApoioDosExecutores apoio;
    private final SubRegistros sub;
    private final RacaConfiguracaoService racas;
    private final RacaPontosConfigService pontos;
    private final RacaPontosConfigMapper pontosMapper;
    private final RacaVantagemPreDefinidaService vantagens;
    private final RacaEquipamentoInicialService equipamentos;
    private final DinheiroInicialService dinheiro;

    RacaExecutor(ApoioDosExecutores apoio, SubRegistros sub, RacaConfiguracaoService racas, RacaMapper mapper,
                 RacaPontosConfigService pontos, RacaPontosConfigMapper pontosMapper,
                 RacaVantagemPreDefinidaService vantagens, RacaEquipamentoInicialService equipamentos,
                 DinheiroInicialService dinheiro) {
        super(apoio, racas, new Molde<>(TipoCadastroIa.RACA, RacaExport.class,
                        CreateRacaRequest.class, mapper::toEntity, UpdateRacaRequest.class, mapper::updateEntity,
                        Set.of("descricao")),
                Set.of("bonusAtributos", "classesPermitidas", "pontos", "vantagensPreDefinidas", "aparencia",
                        "equipamentosIniciais", "dinheiroInicial"));
        this.apoio = apoio;
        this.sub = sub;
        this.racas = racas;
        this.pontos = pontos;
        this.pontosMapper = pontosMapper;
        this.vantagens = vantagens;
        this.equipamentos = equipamentos;
        this.dinheiro = dinheiro;
    }

    @Override
    protected void gravarListas(Long id, Long jogoId, Map<String, Object> campos) {
        apoio.sincronizar();
        if (campos.containsKey("bonusAtributos")) {
            var novos = sub.ler(jogoId, campos, "bonusAtributos", RacaBonusExport.class,
                    RacaBonusAtributoRequest.class,
                    new Referencia("atributoNome", "atributoId", TipoCadastroIa.ATRIBUTO));
            Map<Long, String> atuais = new LinkedHashMap<>();
            racas.listarBonusAtributo(id).forEach(b -> atuais.put(b.getId(),
                    chave(b.getAtributo().getId(), b.getBonus())));
            sub.substituir(novos, atuais, p -> chave(p.atributoId(), p.bonus()),
                    atual -> racas.removerBonusAtributo(id, atual),
                    p -> racas.adicionarBonusAtributo(id, p.atributoId(), p.bonus()));
        }
        if (campos.containsKey("classesPermitidas")) {
            List<Item<Long>> novas = classesPermitidas(jogoId, campos);
            apoio.sincronizar();
            Map<Long, String> atuais = new LinkedHashMap<>();
            racas.listarClassesPermitidas(id).forEach(c -> atuais.put(c.getId(), chave(c.getClasse().getId())));
            sub.substituir(novas, atuais, classe -> chave(classe),
                    atual -> racas.removerClassePermitida(id, atual),
                    classe -> racas.permitirClasse(id, classe));
        }
        if (campos.containsKey("pontos")) {
            var novos = sub.ler(jogoId, campos, "pontos", PontosNivelExport.class, RacaPontosConfigRequest.class);
            Map<Long, String> atuais = new LinkedHashMap<>();
            pontos.listarPorRaca(id).forEach(p -> atuais.put(p.getId(),
                    chave(p.getNivel(), p.getPontosAtributo(), p.getPontosVantagem())));
            sub.substituir(novos, atuais, p -> chave(p.nivel(), p.pontosAtributo(), p.pontosVantagem()),
                    atual -> pontos.deletar(id, atual),
                    p -> pontos.criar(id, pontosMapper.toEntity(p)));
        }
        if (campos.containsKey("vantagensPreDefinidas")) {
            var novos = sub.ler(jogoId, campos, "vantagensPreDefinidas", VantagemPreDefinidaExport.class,
                    RacaVantagemPreDefinidaRequest.class,
                    new Referencia("vantagemNome", "vantagemConfigId", TipoCadastroIa.VANTAGEM));
            Map<Long, String> atuais = new LinkedHashMap<>();
            vantagens.listarPorRaca(id).forEach(v -> atuais.put(v.getId(),
                    chave(v.getNivel(), v.getVantagemConfig().getId())));
            sub.substituir(novos, atuais, p -> chave(p.nivel(), p.vantagemConfigId()),
                    atual -> vantagens.deletar(id, atual),
                    p -> vantagens.criar(id, p));
        }
        if (campos.containsKey("aparencia")) {
            gravarAparencia(id, campos.get("aparencia"));
        }
        if (campos.containsKey("equipamentosIniciais")) {
            var novos = sub.ler(jogoId, campos, "equipamentosIniciais", EquipamentoInicialExport.class,
                    RacaEquipamentoInicialRequest.class,
                    new Referencia("itemNome", "itemConfigId", TipoCadastroIa.ITEM));
            apoio.sincronizar();
            Map<Long, String> atuais = new LinkedHashMap<>();
            equipamentos.listar(id).forEach(e -> atuais.put(e.getId(), chave(e.getItemConfig().getId(),
                    e.isObrigatorio(), e.getGrupoEscolha(), e.getQuantidade())));
            sub.substituir(novos, atuais,
                    p -> chave(p.itemConfigId(), p.obrigatorio(), p.grupoEscolha(), p.quantidade()),
                    atual -> equipamentos.deletar(id, atual),
                    p -> equipamentos.criar(id, p));
        }
        if (campos.containsKey("dinheiroInicial")) {
            apoio.sincronizar();
            DinheiroInicialRequest pedido = sub.dinheiro(jogoId, campos);
            try {
                dinheiro.trocarDaRaca(id, pedido);
            } catch (RuntimeException recusa) {
                throw TradutorDeRecusa.noCampo("dinheiroInicial", recusa);
            }
        }
    }

    private List<Item<Long>> classesPermitidas(Long jogoId, Map<String, Object> campos) {
        List<?> nomes = ApoioDosExecutores.lista(campos.get("classesPermitidas"), "classesPermitidas");
        List<Item<Long>> classes = new ArrayList<>();
        for (int i = 0; i < nomes.size(); i++) {
            String campo = "classesPermitidas[" + i + "]";
            classes.add(new Item<>(campo, apoio.id(TipoCadastroIa.CLASSE, jogoId,
                    nomes.get(i) == null ? null : nomes.get(i).toString(), campo)));
        }
        return classes;
    }

    /** Como na rota dela: o objeto enviado é a aparência inteira. */
    private void gravarAparencia(Long id, Object valor) {
        Map<String, Object> dados = valor == null ? Map.of() : ApoioDosExecutores.objeto(valor, "aparencia");
        apoio.conferirCampos(dados, campos(AparenciaRacaExport.class), "aparencia.");
        RacaAparenciaRequest pedido = apoio.pedido(RacaAparenciaRequest.class, dados, Map.of(), "aparencia.");
        apoio.sincronizar();
        try {
            racas.atualizarAparencia(id, pedido);
        } catch (RuntimeException recusa) {
            throw TradutorDeRecusa.noCampo("aparencia", recusa);
        }
        apoio.sincronizar();
    }
}
