package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.*;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ClassePersonagemMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ClassePontosConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.*;
import br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.Referencia;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static br.com.hydroom.rpg.fichacontrolador.service.ia.SubRegistros.chave;

/** Classe com bônus, pontos, vantagens, equipamentos e dinheiro, cada lista pelo serviço dela. */
@Component
class ClasseExecutor extends ExecutorComListas<ClassePersonagem, CreateClasseRequest, UpdateClasseRequest> {

    private final SubRegistros sub;
    private final ApoioDosExecutores apoio;
    private final ClasseConfiguracaoService classes;
    private final ClassePontosConfigService pontos;
    private final ClassePontosConfigMapper pontosMapper;
    private final ClasseVantagemPreDefinidaService vantagens;
    private final ClasseEquipamentoInicialService equipamentos;
    private final DinheiroInicialService dinheiro;

    ClasseExecutor(ApoioDosExecutores apoio, SubRegistros sub, ClasseConfiguracaoService classes,
                   ClassePersonagemMapper mapper, ClassePontosConfigService pontos,
                   ClassePontosConfigMapper pontosMapper, ClasseVantagemPreDefinidaService vantagens,
                   ClasseEquipamentoInicialService equipamentos, DinheiroInicialService dinheiro) {
        super(apoio, classes, new Molde<>(TipoCadastroIa.CLASSE, ClasseExport.class,
                        CreateClasseRequest.class, mapper::toEntity, UpdateClasseRequest.class, mapper::updateEntity,
                        Set.of("descricao")),
                Set.of("bonus", "aptidaoBonus", "pontos", "vantagensPreDefinidas", "equipamentosIniciais",
                        "dinheiroInicial"));
        this.apoio = apoio;
        this.sub = sub;
        this.classes = classes;
        this.pontos = pontos;
        this.pontosMapper = pontosMapper;
        this.vantagens = vantagens;
        this.equipamentos = equipamentos;
        this.dinheiro = dinheiro;
    }

    /** {@code racas} vem por nome; o DTO espera {@code racaIds}. */
    @Override
    protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
        super.trocarReferencias(jogoId, dados);
        if (dados.remove("racas") instanceof Object racas) {
            if (!(racas instanceof List<?> nomes)) {
                throw new CampoRecusadoException("racas", "Mande uma lista de nomes de raça",
                        "Use [\"Nome da raça\"], ou [] para qualquer raça");
            }
            dados.put("racaIds", nomes.stream()
                    .map(n -> apoio.id(TipoCadastroIa.RACA, jogoId, String.valueOf(n), "racas"))
                    .toList());
        }
        return Map.of("racaIds", "racas");
    }

    @Override
    protected void limpar(String campo, Map<String, Object> dados) {
        if (campo.equals("racas")) {
            dados.put("racaIds", List.of());
        } else {
            super.limpar(campo, dados);
        }
    }

    @Override
    protected void ligar(ClassePersonagem registro, Long jogoId, Map<String, Object> dados) {
        var pedido = apoio.pedido(UpdateClasseRequest.class, new LinkedHashMap<>(dados),
                Map.of("racaIds", "racas"), "");
        classes.ligar(registro, jogoId, pedido.racaIds());
    }

    @Override
    protected void gravarListas(Long id, Long jogoId, Map<String, Object> campos) {
        apoio.sincronizar();
        if (campos.containsKey("bonus")) {
            var novos = sub.ler(jogoId, campos, "bonus", ClasseBonusExport.class, ClasseBonusRequest.class,
                    new Referencia("bonusNome", "bonusId", TipoCadastroIa.BONUS));
            Map<Long, String> atuais = new LinkedHashMap<>();
            classes.listarBonus(id).forEach(b -> atuais.put(b.getId(),
                    chave(b.getBonus().getId(), b.getValorPorNivel().stripTrailingZeros().toPlainString())));
            sub.substituir(novos, atuais,
                    p -> chave(p.bonusId(), p.valorPorNivel().stripTrailingZeros().toPlainString()),
                    atual -> classes.removerBonus(id, atual),
                    p -> classes.adicionarBonus(id, p.bonusId(), p.valorPorNivel()));
        }
        if (campos.containsKey("aptidaoBonus")) {
            var novos = sub.ler(jogoId, campos, "aptidaoBonus", ClasseAptidaoBonusExport.class,
                    ClasseAptidaoBonusRequest.class,
                    new Referencia("aptidaoNome", "aptidaoId", TipoCadastroIa.APTIDAO));
            Map<Long, String> atuais = new LinkedHashMap<>();
            classes.listarAptidaoBonus(id).forEach(b -> atuais.put(b.getId(),
                    chave(b.getAptidao().getId(), b.getBonus())));
            sub.substituir(novos, atuais, p -> chave(p.aptidaoId(), p.bonus()),
                    atual -> classes.removerAptidaoBonus(id, atual),
                    p -> classes.adicionarAptidaoBonus(id, p.aptidaoId(), p.bonus()));
        }
        if (campos.containsKey("pontos")) {
            var novos = sub.ler(jogoId, campos, "pontos", PontosNivelExport.class, ClassePontosConfigRequest.class);
            Map<Long, String> atuais = new LinkedHashMap<>();
            pontos.listarPorClasse(id).forEach(p -> atuais.put(p.getId(),
                    chave(p.getNivel(), p.getPontosAtributo(), p.getPontosVantagem())));
            sub.substituir(novos, atuais, p -> chave(p.nivel(), p.pontosAtributo(), p.pontosVantagem()),
                    atual -> pontos.deletar(id, atual),
                    p -> pontos.criar(id, pontosMapper.toEntity(p)));
        }
        if (campos.containsKey("vantagensPreDefinidas")) {
            var novos = sub.ler(jogoId, campos, "vantagensPreDefinidas", VantagemPreDefinidaExport.class,
                    ClasseVantagemPreDefinidaRequest.class,
                    new Referencia("vantagemNome", "vantagemConfigId", TipoCadastroIa.VANTAGEM));
            Map<Long, String> atuais = new LinkedHashMap<>();
            vantagens.listarPorClasse(id).forEach(v -> atuais.put(v.getId(),
                    chave(v.getNivel(), v.getVantagemConfig().getId())));
            sub.substituir(novos, atuais, p -> chave(p.nivel(), p.vantagemConfigId()),
                    atual -> vantagens.deletar(id, atual),
                    p -> vantagens.criar(id, p));
        }
        if (campos.containsKey("equipamentosIniciais")) {
            var novos = sub.ler(jogoId, campos, "equipamentosIniciais", EquipamentoInicialExport.class,
                    ClasseEquipamentoInicialRequest.class,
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
                dinheiro.trocarDaClasse(id, pedido);
            } catch (RuntimeException recusa) {
                throw TradutorDeRecusa.noCampo("dinheiroInicial", recusa);
            }
        }
    }
}
