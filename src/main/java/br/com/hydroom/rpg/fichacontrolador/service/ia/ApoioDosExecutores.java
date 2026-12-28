package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.TipoAptidao;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DatabindException;
import tools.jackson.databind.exc.InvalidFormatException;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** O que os executores têm em comum: achar por nome, montar o DTO e validá-lo. */
@Component
@RequiredArgsConstructor
class ApoioDosExecutores {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final int NOMES_SUGERIDOS = 30;

    private final EntityManager entityManager;
    private final Validator validator;
    private final JogoRepository jogoRepository;

    /** O acesso já foi conferido pela proposta; o administrador passa sem ser participante. */
    Jogo jogo(Long jogoId) {
        return jogoRepository.findById(jogoId)
                .orElseThrow(() -> new ResourceNotFoundException("Jogo não encontrado: " + jogoId));
    }

    /** Grava o que está pendente e esvazia o contexto: a próxima leitura vem do banco. */
    void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }

    void soltar(Object entidade) {
        entityManager.detach(entidade);
    }

    Long id(TipoCadastroIa tipo, Long jogoId, String nome, String campo) {
        return id(tipo.getEntidade(), tipo.getRotulo(), tipo.getCampoSigla(), jogoId, nome, campo);
    }

    /** Procura só dentro do jogo: primeiro pelo nome, depois pela sigla, sem diferenciar maiúsculas. */
    Long id(Class<?> entidade, String rotulo, String campoSigla, Long jogoId, String nome, String campo) {
        if (nome == null || nome.isBlank()) {
            throw new CampoRecusadoException(campo, "Falta o nome do registro (" + rotulo + ")",
                    "Informe o nome como aparece no jogo");
        }
        List<Long> achados = porTexto(entidade, "nome", jogoId, nome);
        if (achados.isEmpty() && entidade == TipoAptidao.class) {
            achados = tipoDeAptidaoSemAcento(jogoId, nome);
        }
        if (achados.isEmpty() && campoSigla != null) {
            achados = porTexto(entidade, campoSigla, jogoId, nome);
        }
        if (achados.isEmpty()) {
            throw new CampoRecusadoException(campo, "Não existe " + rotulo + " '" + nome.trim() + "' neste jogo",
                    sugestao(entidade, jogoId));
        }
        return achados.getFirst();
    }

    private List<Long> porTexto(Class<?> entidade, String propriedade, Long jogoId, String texto) {
        return entityManager.createQuery("select e.id from " + entidade.getSimpleName() + " e where e.jogo.id = :jogo "
                        + "and e.deletedAt is null and lower(e." + propriedade + ") = lower(:texto) order by e.id", Long.class)
                .setParameter("jogo", jogoId)
                .setParameter("texto", texto.trim())
                .getResultList();
    }

    private List<Long> tipoDeAptidaoSemAcento(Long jogoId, String nome) {
        return entityManager.createQuery("select e from TipoAptidao e where e.jogo.id = :jogo "
                        + "and e.deletedAt is null order by e.id", TipoAptidao.class)
                .setParameter("jogo", jogoId)
                .getResultStream()
                .filter(t -> TipoAptidao.mesmoNome(t.getNome(), nome.trim()))
                .map(TipoAptidao::getId)
                .toList();
    }

    private String sugestao(Class<?> entidade, Long jogoId) {
        List<String> nomes = entityManager.createQuery("select e.nome from " + entidade.getSimpleName()
                        + " e where e.jogo.id = :jogo and e.deletedAt is null order by e.nome", String.class)
                .setParameter("jogo", jogoId)
                .setMaxResults(NOMES_SUGERIDOS)
                .getResultList();
        return nomes.isEmpty() ? "Crie o registro antes, na mesma proposta"
                : "Use um nome que exista (" + String.join(", ", nomes) + ") ou crie o registro antes, na mesma proposta";
    }

    void conferirCampos(Map<String, Object> campos, Set<String> aceitos, String prefixo) {
        campos.keySet().stream().filter(campo -> !aceitos.contains(campo)).findFirst().ifPresent(campo -> {
            throw new CampoRecusadoException(prefixo + campo, "Campo desconhecido",
                    "Os campos aceitos são: " + String.join(", ", aceitos));
        });
    }

    /**
     * Monta o DTO do controller e roda a validação dele. {@code nomesDosCampos} devolve o nome que a
     * operação usa para um campo do DTO que se chama de outro jeito.
     */
    <P> P pedido(Class<P> tipo, Map<String, Object> dados, Map<String, String> nomesDosCampos, String prefixo) {
        P pedido;
        try {
            pedido = JSON.convertValue(dados, tipo);
        } catch (JacksonException erro) {
            throw new CampoRecusadoException(campoDe(erro, prefixo, nomesDosCampos), "Valor em formato errado",
                    erro instanceof InvalidFormatException formato && formato.getTargetType() != null
                            && formato.getTargetType().isEnum()
                            ? "Use um destes: " + Arrays.stream(formato.getTargetType().getEnumConstants())
                                    .map(v -> ((Enum<?>) v).name()).collect(Collectors.joining(", "))
                            : "Confira se é texto, número ou verdadeiro/falso, conforme o campo");
        }
        Collection<ConstraintViolation<P>> recusas = validator.validate(pedido);
        recusas.stream().min(Comparator.comparing(r -> r.getPropertyPath().toString() + r.getMessage())).ifPresent(r -> {
            String campo = r.getPropertyPath().toString();
            throw new CampoRecusadoException(prefixo + nomesDosCampos.getOrDefault(campo, campo), r.getMessage(),
                    "Corrija o valor e proponha de novo");
        });
        return pedido;
    }

    private static String campoDe(JacksonException erro, String prefixo, Map<String, String> nomesDosCampos) {
        if (!(erro instanceof DatabindException ligacao) || ligacao.getPath().isEmpty()) {
            return prefixo.isEmpty() ? null : prefixo.substring(0, prefixo.length() - 1);
        }
        String campo = ligacao.getPath().getFirst().getPropertyName();
        return prefixo + nomesDosCampos.getOrDefault(campo, campo);
    }

    /** Um item de lista da operação, que tem de ser um objeto. */
    static Map<String, Object> objeto(Object item, String campo) {
        if (!(item instanceof Map<?, ?> mapa)) {
            throw new CampoRecusadoException(campo, "Cada item da lista tem de ser um objeto", "Mande um objeto com os campos do item");
        }
        Map<String, Object> dados = new LinkedHashMap<>();
        mapa.forEach((chave, valor) -> dados.put(String.valueOf(chave), valor));
        return dados;
    }

    static List<?> lista(Object valor, String campo) {
        if (valor == null) {
            return List.of();
        }
        if (!(valor instanceof List<?> lista)) {
            throw new CampoRecusadoException(campo, "Este campo é uma lista", "Mande a lista inteira: em ALTERAR ela substitui a atual, e a lista ausente fica como está");
        }
        return lista;
    }
}
