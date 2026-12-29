package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateVantagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CriarVantagemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.UpdateVantagemRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.VantagemPreRequisitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.VantagemConfigMapper;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.MembroCorpoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CategoriaVantagemService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemEfeitoService;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Vantagem com os efeitos e os pré-requisitos, cada lista pelo serviço dela. */
@Component
class VantagemExecutor extends ExecutorSimples<VantagemConfig, CreateVantagemRequest, UpdateVantagemRequest> {

    private static final String CATEGORIA = "categoriaNome";
    private static final String CATEGORIA_ID = "categoriaVantagemId";

    private static final Set<String> CAMPOS_DO_EFEITO = campos(ConfigExportResponse.VantagemEfeitoExport.class);
    private static final Set<String> CAMPOS_DO_PRE_REQUISITO = campos(ConfigExportResponse.PreRequisitoExport.class);

    /** Um cadastro citado por nome dentro de um item de lista, e o campo do DTO que recebe o id. */
    private record Alvo(String campo, String campoId, Class<?> entidade, String rotulo, String campoSigla) {
        private static Alvo de(TipoCadastroIa tipo, String campoId) {
            return new Alvo(tipo.getCampoReferencia(), campoId, tipo.getEntidade(), tipo.getRotulo(), tipo.getCampoSigla());
        }
    }

    private static final List<Alvo> ALVOS_DO_EFEITO = List.of(
            Alvo.de(TipoCadastroIa.ATRIBUTO, "atributoAlvoId"),
            Alvo.de(TipoCadastroIa.APTIDAO, "aptidaoAlvoId"),
            Alvo.de(TipoCadastroIa.BONUS, "bonusAlvoId"),
            new Alvo("membroNome", "membroAlvoId", MembroCorpoConfig.class, "membro do corpo", null));

    private static final List<Alvo> ALVOS_DO_PRE_REQUISITO = List.of(
            Alvo.de(TipoCadastroIa.VANTAGEM, "requisitoId"),
            Alvo.de(TipoCadastroIa.ATRIBUTO, "atributoId"),
            Alvo.de(TipoCadastroIa.APTIDAO, "aptidaoId"),
            Alvo.de(TipoCadastroIa.BONUS, "bonusId"),
            new Alvo("racaNome", "racaId", Raca.class, "raça", null),
            new Alvo("classeNome", "classeId", ClassePersonagem.class, "classe", null));

    private final VantagemConfiguracaoService vantagens;
    private final VantagemEfeitoService efeitos;
    private final CategoriaVantagemService categorias;

    VantagemExecutor(ApoioDosExecutores apoio, VantagemConfiguracaoService vantagens, VantagemEfeitoService efeitos,
                     CategoriaVantagemService categorias, VantagemConfigMapper mapper) {
        super(apoio, vantagens, new Molde<>(TipoCadastroIa.VANTAGEM, ConfigExportResponse.VantagemExport.class,
                CreateVantagemRequest.class, mapper::toEntity, UpdateVantagemRequest.class, mapper::updateEntity,
                Set.of("descricao", "sigla", "descricaoEfeito")));
        this.vantagens = vantagens;
        this.efeitos = efeitos;
        this.categorias = categorias;
    }

    @Override
    protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
        dados.remove("efeitos");
        dados.remove("preRequisitos");
        if (dados.containsKey(CATEGORIA)) {
            Object nome = dados.remove(CATEGORIA);
            dados.put(CATEGORIA_ID, nome == null ? null
                    : apoio.id(TipoCadastroIa.CATEGORIA_VANTAGEM, jogoId, nome.toString(), CATEGORIA));
        }
        return Map.of(CATEGORIA_ID, CATEGORIA);
    }

    @Override
    protected void limpar(String campo, Map<String, Object> dados) {
        if (!Set.of(CATEGORIA, "efeitos", "preRequisitos").contains(campo)) {
            super.limpar(campo, dados);
        }
    }

    @Override
    protected void ligar(VantagemConfig registro, Long jogoId, Map<String, Object> dados) {
        if (dados.containsKey(CATEGORIA_ID)) {
            registro.setCategoriaVantagem(dados.get(CATEGORIA_ID) instanceof Long categoria
                    ? categorias.buscarDoJogo(categoria, jogoId) : null);
        }
    }

    @Override
    protected void gravarListas(Long id, Long jogoId, Map<String, Object> campos) {
        if (campos.containsKey("efeitos")) {
            List<?> novos = ApoioDosExecutores.lista(campos.get("efeitos"), "efeitos");
            apoio.sincronizar();
            List<Long> atuais = efeitos.listarPorVantagem(id).stream().map(e -> e.getId()).toList();
            for (Long atual : atuais) {
                apoio.sincronizar();
                efeitos.deletar(atual, id, jogoId);
            }
            gravar(novos, "efeitos", CAMPOS_DO_EFEITO, ALVOS_DO_EFEITO, jogoId, CriarVantagemEfeitoRequest.class,
                    pedido -> efeitos.criar(id, jogoId, pedido));
        }
        if (campos.containsKey("preRequisitos")) {
            List<?> novos = ApoioDosExecutores.lista(campos.get("preRequisitos"), "preRequisitos");
            apoio.sincronizar();
            List<Long> atuais = vantagens.listarPreRequisitos(id).stream().map(p -> p.getId()).toList();
            for (Long atual : atuais) {
                apoio.sincronizar();
                vantagens.removerPreRequisito(id, atual);
            }
            gravar(novos, "preRequisitos", CAMPOS_DO_PRE_REQUISITO, ALVOS_DO_PRE_REQUISITO, jogoId,
                    VantagemPreRequisitoRequest.class, pedido -> vantagens.adicionarPreRequisito(id, pedido));
        }
    }

    private <P> void gravar(List<?> itens, String lista, Set<String> aceitos, List<Alvo> alvos, Long jogoId,
                            Class<P> tipoDoPedido, java.util.function.Consumer<P> gravacao) {
        for (int i = 0; i < itens.size(); i++) {
            String campo = lista + "[" + i + "]";
            String prefixo = campo + ".";
            Map<String, Object> dados = ApoioDosExecutores.objeto(itens.get(i), campo);
            apoio.conferirCampos(dados, aceitos, prefixo);
            apoio.sincronizar();
            Map<String, String> trocados = new LinkedHashMap<>();
            for (Alvo alvo : alvos) {
                Object nome = dados.remove(alvo.campo());
                trocados.put(alvo.campoId(), alvo.campo());
                if (nome != null) {
                    dados.put(alvo.campoId(), apoio.id(alvo.entidade(), alvo.rotulo(), alvo.campoSigla(), jogoId,
                            nome.toString(), prefixo + alvo.campo()));
                }
            }
            P pedido = apoio.pedido(tipoDoPedido, dados, trocados, prefixo);
            try {
                gravacao.accept(pedido);
            } catch (RuntimeException recusa) {
                throw TradutorDeRecusa.noCampo(campo, recusa);
            }
        }
    }
}
