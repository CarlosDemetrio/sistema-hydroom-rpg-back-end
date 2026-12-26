package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.model.BaseEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ConfiguracaoEntity;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.BaseConfiguracaoService;
import org.springframework.beans.BeanWrapperImpl;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Executor de cadastro com um DTO de criação e um de edição. Referências, listas e campos com regra
 * própria ficam para quem estende.
 *
 * @param <T> entidade
 * @param <C> DTO de criação do controller
 * @param <U> DTO de edição do controller
 */
class ExecutorSimples<T extends BaseEntity & ConfiguracaoEntity, C, U> implements ExecutorDeCadastro {

    /** Como o cadastro é montado: os DTOs, as conversões do mapper e os textos que podem ficar vazios. */
    record Molde<T, C, U>(TipoCadastroIa tipo, Class<? extends Record> vocabulario,
                          Class<C> criacao, Function<C, T> paraEntidade,
                          Class<U> edicao, BiConsumer<U, T> editar, Set<String> textosOpcionais) {
    }

    protected final ApoioDosExecutores apoio;
    private final Molde<T, C, U> molde;
    private final BaseConfiguracaoService<T> servico;
    private final Set<String> aceitos;

    ExecutorSimples(ApoioDosExecutores apoio, BaseConfiguracaoService<T> servico, Molde<T, C, U> molde) {
        this.apoio = apoio;
        this.servico = servico;
        this.molde = molde;
        this.aceitos = campos(molde.vocabulario());
    }

    static Set<String> campos(Class<? extends Record> vocabulario) {
        Set<String> nomes = new LinkedHashSet<>();
        Arrays.stream(vocabulario.getRecordComponents()).map(RecordComponent::getName).forEach(nomes::add);
        return nomes;
    }

    @Override
    public TipoCadastroIa tipo() {
        return molde.tipo();
    }

    @Override
    public Set<String> camposAceitos() {
        return aceitos;
    }

    @Override
    public Efeito criar(Long jogoId, String nome, Map<String, Object> campos) {
        apoio.conferirCampos(campos, camposAceitos(), "");
        if (campos.get("nome") != null && !campos.get("nome").equals(nome)) {
            throw new CampoRecusadoException("nome", "A operação traz dois nomes diferentes", "Mande o nome uma vez só");
        }
        Map<String, Object> dados = new LinkedHashMap<>(campos);
        dados.put("nome", nome);
        dados.put("jogoId", jogoId);
        Map<String, String> trocados = trocarReferencias(jogoId, dados);
        T nova = molde.paraEntidade().apply(apoio.pedido(molde.criacao(), dados, trocados, ""));
        new BeanWrapperImpl(nova).setPropertyValue("jogo", apoio.jogo(jogoId));
        ligar(nova, jogoId, dados);

        T criada = servico.criar(nova);
        Identidade depois = identidade(criada);
        gravarListas(criada.getId(), jogoId, campos);
        return new Efeito(null, depois);
    }

    @Override
    public Efeito alterar(Long jogoId, String nome, Map<String, Object> campos) {
        apoio.conferirCampos(campos, camposAceitos(), "");
        if (campos.isEmpty()) {
            throw new CampoRecusadoException(null, "Nenhum campo para mudar", "Diga em campos o que muda");
        }
        Long id = apoio.id(tipo(), jogoId, nome, "nome");
        T registro = servico.buscarPorId(id);
        Identidade antes = identidade(registro);
        // O serviço compara com o que está no banco; mudar a instância gerenciada esconderia a diferença
        apoio.soltar(registro);

        Map<String, Object> dados = new LinkedHashMap<>(campos);
        Map<String, String> trocados = trocarReferencias(jogoId, dados);
        manterAusentes(registro, dados);
        campos.forEach((campo, valor) -> {
            if (valor == null) {
                limpar(campo, dados);
            }
        });
        molde.editar().accept(apoio.pedido(molde.edicao(), dados, trocados, ""), registro);
        ligar(registro, jogoId, dados);

        Identidade depois = identidade(servico.atualizar(id, registro));
        gravarListas(id, jogoId, campos);
        return new Efeito(antes, depois);
    }

    @Override
    public Efeito excluir(Long jogoId, String nome) {
        Long id = apoio.id(tipo(), jogoId, nome, "nome");
        Identidade antes = identidade(servico.buscarPorId(id));
        servico.deletar(id);
        return new Efeito(antes, null);
    }

    private Identidade identidade(T registro) {
        BeanWrapperImpl campos = new BeanWrapperImpl(registro);
        String campoSigla = tipo().getCampoSigla();
        return new Identidade((String) campos.getPropertyValue("nome"),
                campoSigla == null ? null : (String) campos.getPropertyValue(campoSigla));
    }

    /** No PUT, nulo mantém e vazio apaga; aqui o nulo explícito apaga. Só vale para o que pode ficar vazio. */
    protected void limpar(String campo, Map<String, Object> dados) {
        if (!molde.textosOpcionais().contains(campo)) {
            throw new CampoRecusadoException(campo, "Este campo não pode ficar vazio",
                    "Mande um valor, ou tire o campo para deixar como está");
        }
        dados.put(campo, "");
    }

    /** Troca o nome de outro cadastro pelo id que o DTO espera. Devolve campo do DTO → campo da operação. */
    protected Map<String, String> trocarReferencias(Long jogoId, Map<String, Object> dados) {
        return Map.of();
    }

    /** Para campo que o PUT apaga quando não vem: põe em {@code dados} o valor de agora. */
    protected void manterAusentes(T registro, Map<String, Object> dados) {
        // A maioria dos campos ausentes já fica como está
    }

    /** Põe na entidade o que o mapper deixa para o controller. */
    protected void ligar(T registro, Long jogoId, Map<String, Object> dados) {
        // Sem referência a outro cadastro
    }

    /** Sub-registros, que têm serviço próprio. Lista ausente fica como está; enviada, substitui a atual. */
    protected void gravarListas(Long id, Long jogoId, Map<String, Object> campos) {
        // Sem listas
    }
}
