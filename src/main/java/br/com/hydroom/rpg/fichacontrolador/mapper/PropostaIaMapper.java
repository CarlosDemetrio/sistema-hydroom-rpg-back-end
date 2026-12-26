package br.com.hydroom.rpg.fichacontrolador.mapper;

import br.com.hydroom.rpg.fichacontrolador.dto.request.ia.OperacaoIa;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PropostaIaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PropostaIaResponse.Exclusao;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PropostaIaResponse.Registro;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ia.PropostaIaResumoResponse;
import br.com.hydroom.rpg.fichacontrolador.model.ia.PropostaIa;
import br.com.hydroom.rpg.fichacontrolador.service.ia.PropostaService;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.stream.IntStream;

/** À mão, e não pelo MapStruct: quase tudo aqui sai do JSON guardado. */
@Component
public class PropostaIaMapper {

    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final TypeReference<List<Registro>> REGISTROS = new TypeReference<>() {
    };

    private static final TypeReference<List<OperacaoIa>> OPERACOES = new TypeReference<>() {
    };

    public PropostaIaResponse toResponse(PropostaIa proposta, int pessoasConectadas) {
        List<Registro> antes = JSON.readValue(proposta.getAntes(), REGISTROS);
        List<Registro> depois = JSON.readValue(proposta.getDepois(), REGISTROS);
        List<Exclusao> exclusoes = IntStream.range(0, antes.size())
                .filter(i -> vazio(depois.get(i)))
                .mapToObj(i -> new Exclusao(antes.get(i).tipo(), antes.get(i).nome()))
                .toList();
        return new PropostaIaResponse(proposta.getId(), proposta.getJogo().getId(), proposta.getJogo().getNome(),
                proposta.getOrigemNome(), proposta.situacao(), proposta.getResumo(), antes, depois, exclusoes, avisos(proposta),
                proposta.getFichasAfetadas(), pessoasConectadas, proposta.getDesfazDe(),
                proposta.getUsuario().getNome(), quemAplicou(proposta),
                proposta.getCreatedAt(), proposta.getAplicadaEm(), proposta.getExpiraEm());
    }

    public PropostaIaResumoResponse toResumo(PropostaIa proposta, Long ultimaAplicada) {
        return new PropostaIaResumoResponse(proposta.getId(), proposta.getOrigemNome(), proposta.situacao(),
                proposta.getResumo(), proposta.getFichasAfetadas(), proposta.getDesfazDe(),
                proposta.getId().equals(ultimaAplicada), proposta.getUsuario().getNome(), quemAplicou(proposta),
                proposta.getCreatedAt(), proposta.getAplicadaEm(), proposta.getExpiraEm());
    }

    private static List<String> avisos(PropostaIa proposta) {
        return PropostaService.npcsExcluidos(JSON.readValue(proposta.getOperacoes(), OPERACOES)).stream()
                .map(nome -> "A exclusão do NPC '" + nome + "' não pode ser desfeita.")
                .toList();
    }

    private static boolean vazio(Registro registro) {
        return registro.dados() == null || registro.dados().isNull();
    }

    private static String quemAplicou(PropostaIa proposta) {
        return proposta.getAplicadaPor() == null ? null : proposta.getAplicadaPor().getNome();
    }
}
