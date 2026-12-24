package br.com.hydroom.rpg.fichacontrolador.dto;

import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarVisibilidadeRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.DuplicarFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemCustomizadoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemDuracaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.CreateNivelRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.TipoItemConfigRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.ObjectMapper;

import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("Requests - campo opcional ausente ou nulo usa o padrão")
class RequestsOpcionaisTest {

    @Autowired
    private ObjectMapper objectMapper;

    static Stream<Arguments> camposOpcionais() {
        return Stream.of(
                campo(DuplicarFichaRequest.class, "manterJogador", DuplicarFichaRequest::manterJogador, false),
                campo(FichaItemAdicionarRequest.class, "forcarAdicao", FichaItemAdicionarRequest::forcarAdicao, false),
                campo(FichaItemDuracaoRequest.class, "restaurar", FichaItemDuracaoRequest::restaurar, false),
                campo(AtualizarVisibilidadeRequest.class, "substituir", AtualizarVisibilidadeRequest::substituir, false),
                campo(TipoItemConfigRequest.class, "requerDuasMaos", TipoItemConfigRequest::requerDuasMaos, false),
                campo(FichaItemAdicionarRequest.class, "quantidade", FichaItemAdicionarRequest::quantidade, 1),
                campo(FichaItemCustomizadoRequest.class, "quantidade", FichaItemCustomizadoRequest::quantidade, 1),
                campo(ClasseEquipamentoInicialRequest.class, "quantidade", ClasseEquipamentoInicialRequest::quantidade, 1),
                campo(CreateNivelRequest.class, "permitirRenascimento", CreateNivelRequest::permitirRenascimento, false));
    }

    private static <T> Arguments campo(Class<T> tipo, String nome, Function<T, Object> leitor, Object padrao) {
        return Arguments.of(tipo, nome, leitor, padrao);
    }

    @ParameterizedTest(name = "{0}.{1} ausente = {3}")
    @MethodSource("camposOpcionais")
    <T> void campoAusenteUsaPadrao(Class<T> tipo, String nome, Function<T, Object> leitor, Object padrao) {
        T request = objectMapper.readValue("{}", tipo);

        assertThat(leitor.apply(request)).isEqualTo(padrao);
    }

    @ParameterizedTest(name = "{0}.{1} nulo = {3}")
    @MethodSource("camposOpcionais")
    <T> void campoNuloUsaPadrao(Class<T> tipo, String nome, Function<T, Object> leitor, Object padrao) {
        T request = objectMapper.readValue("{\"" + nome + "\":null}", tipo);

        assertThat(leitor.apply(request)).isEqualTo(padrao);
    }
}
