package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.DinheiroInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse.DinheiroExport;
import br.com.hydroom.rpg.fichacontrolador.model.MoedaConfig;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** Listas de sub-registros das operações: lê cada item pelo DTO do controller e troca a lista atual pela enviada. */
@Component
@RequiredArgsConstructor
class SubRegistros {

    /** Campo com que o item cita outro cadastro pelo nome, e o campo do DTO que recebe o id. */
    record Referencia(String campoNome, String campoId, TipoCadastroIa tipo) {
    }

    /** Um item já conferido; {@code campo} é como ele aparece nas recusas. */
    record Item<P>(String campo, P pedido) {
    }

    private final ApoioDosExecutores apoio;

    /** O que um item de lista pede além das referências. Recebe o campo do DTO → campo da operação, para as recusas. */
    interface Ajuste {
        void aplicar(Map<String, Object> dados, Map<String, String> trocados, String prefixo);
    }

    <P> List<Item<P>> ler(Long jogoId, Map<String, Object> campos, String lista, Class<? extends Record> vocabulario,
                          Class<P> tipoDoPedido, Referencia... referencias) {
        return ler(jogoId, campos, lista, vocabulario, tipoDoPedido, (dados, trocados, prefixo) -> {
        }, referencias);
    }

    <P> List<Item<P>> ler(Long jogoId, Map<String, Object> campos, String lista, Class<? extends Record> vocabulario,
                          Class<P> tipoDoPedido, Ajuste ajuste, Referencia... referencias) {
        Set<String> aceitos = ExecutorSimples.campos(vocabulario);
        List<?> itens = ApoioDosExecutores.lista(campos.get(lista), lista);
        List<Item<P>> lidos = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            String campo = lista + "[" + i + "]";
            String prefixo = campo + ".";
            Map<String, Object> dados = ApoioDosExecutores.objeto(itens.get(i), campo);
            apoio.conferirCampos(dados, aceitos, prefixo);
            Map<String, String> trocados = new LinkedHashMap<>();
            for (Referencia referencia : referencias) {
                Object nome = dados.remove(referencia.campoNome());
                trocados.put(referencia.campoId(), referencia.campoNome());
                if (nome != null) {
                    dados.put(referencia.campoId(), apoio.id(referencia.tipo(), jogoId, nome.toString(),
                            prefixo + referencia.campoNome()));
                }
            }
            ajuste.aplicar(dados, trocados, prefixo);
            lidos.add(new Item<>(campo, apoio.pedido(tipoDoPedido, dados, trocados, prefixo)));
        }
        return lidos;
    }

    /** O dinheiro inicial é trocado inteiro pelo serviço; aqui a moeda vira id. */
    DinheiroInicialRequest dinheiro(Long jogoId, Map<String, Object> campos) {
        Set<String> aceitos = ExecutorSimples.campos(DinheiroExport.class);
        List<?> itens = ApoioDosExecutores.lista(campos.get("dinheiroInicial"), "dinheiroInicial");
        List<DinheiroInicialRequest.Item> lidos = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            String campo = "dinheiroInicial[" + i + "]";
            String prefixo = campo + ".";
            Map<String, Object> dados = ApoioDosExecutores.objeto(itens.get(i), campo);
            apoio.conferirCampos(dados, aceitos, prefixo);
            Object nome = dados.remove("moedaNome");
            if (nome != null) {
                dados.put("moedaId", apoio.id(MoedaConfig.class, "moeda", null, jogoId, nome.toString(),
                        prefixo + "moedaNome"));
            }
            lidos.add(apoio.pedido(DinheiroInicialRequest.Item.class, dados, Map.of("moedaId", "moedaNome"), prefixo));
        }
        return new DinheiroInicialRequest(lidos);
    }

    /**
     * Deixa a lista como a enviada. O item que já está igual não é tocado: apagar e criar de novo zera
     * o que depende dele nas fichas.
     *
     * @param atuais id de cada item de hoje e os valores dele, na ordem de {@link #chave}
     */
    <P> void substituir(List<Item<P>> novos, Map<Long, String> atuais, Function<P, String> chaveDoPedido,
                        Consumer<Long> remover, Consumer<P> criar) {
        Map<Long, String> sobram = new LinkedHashMap<>(atuais);
        List<Item<P>> faltam = new ArrayList<>();
        for (Item<P> novo : novos) {
            String chave = chaveDoPedido.apply(novo.pedido());
            sobram.entrySet().stream().filter(atual -> Objects.equals(atual.getValue(), chave))
                    .map(Map.Entry::getKey).findFirst()
                    .ifPresentOrElse(sobram::remove, () -> faltam.add(novo));
        }
        for (Long id : sobram.keySet()) {
            apoio.sincronizar();
            remover.accept(id);
        }
        for (Item<P> novo : faltam) {
            apoio.sincronizar();
            try {
                criar.accept(novo.pedido());
            } catch (RuntimeException recusa) {
                throw TradutorDeRecusa.noCampo(novo.campo(), recusa);
            }
        }
        apoio.sincronizar();
    }

    static String chave(Object... valores) {
        return Arrays.toString(valores);
    }
}
