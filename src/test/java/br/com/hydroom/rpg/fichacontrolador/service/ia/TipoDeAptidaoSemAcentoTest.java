package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.OperacaoInvalidaException;
import br.com.hydroom.rpg.fichacontrolador.model.TipoAptidao;
import br.com.hydroom.rpg.fichacontrolador.repository.TipoAptidaoRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.TipoAptidaoConfiguracaoService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa.*;
import static br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Tipo de aptidão: o nome casa sem olhar acento, no cadastro e na proposta da IA")
class TipoDeAptidaoSemAcentoTest extends PropostaTestBase {

    @Autowired private TipoAptidaoConfiguracaoService tipos;
    @Autowired private TipoAptidaoRepository repositorio;

    @Test
    @DisplayName("Cadastrar um tipo que só difere por acento é recusado como nome repetido")
    void criarRepetido() {
        assertThatThrownBy(() -> tipos.criar(tipo("FISICA")))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Já existe um tipo de aptidão com o nome 'FISICA' neste jogo");
    }

    @Test
    @DisplayName("Renomear: pôr ou tirar o acento do próprio tipo vale; o nome de outro, não")
    void renomear() {
        tipos.atualizar(id("Física"), tipo("Fisica"));
        tipos.atualizar(id("Fisica"), tipo("Física"));

        assertThatThrownBy(() -> tipos.atualizar(id("Mental"), tipo("fisica")))
                .isInstanceOf(ConflictException.class);
        assertThat(nomes()).containsExactly("Física", "Mental");
    }

    @Test
    @DisplayName("A proposta acha o tipo sem acento, na aptidão e no próprio tipo, e dá para desfazer")
    void proposta() {
        service.aplicar(propor(
                op(CRIAR, APTIDAO, "Forja", "tipoAptidaoNome", "FISICA"),
                op(ALTERAR, TIPO_APTIDAO, "fisica", "descricao", "Do corpo")).getId(), false);

        assertThat(exportar().aptidoes()).anySatisfy(a -> {
            assertThat(a.nome()).isEqualTo("Forja");
            assertThat(a.tipoAptidaoNome()).isEqualTo("Física");
        });
        assertThat(exportar().tiposAptidao()).anySatisfy(t -> {
            assertThat(t.nome()).isEqualTo("Física");
            assertThat(t.descricao()).isEqualTo("Do corpo");
        });

        service.aplicar(service.proporDesfazer(jogoId).getId(), true);
        assertThat(exportar().aptidoes()).noneMatch(a -> a.nome().equals("Forja"));
    }

    @Test
    @DisplayName("Criar pela proposta um tipo que só difere por acento é recusado")
    void propostaRepetida() {
        assertThatThrownBy(() -> propor(op(CRIAR, TIPO_APTIDAO, "FISICA")))
                .isInstanceOf(OperacaoInvalidaException.class)
                .hasMessageContaining("Já existe um tipo de aptidão com o nome 'FISICA'");
    }

    private TipoAptidao tipo(String nome) {
        return TipoAptidao.builder().jogo(jogoRepository.findById(jogoId).orElseThrow())
                .nome(nome).ordemExibicao(1).build();
    }

    private Long id(String nome) {
        return repositorio.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(t -> t.getNome().equals(nome)).findFirst().orElseThrow().getId();
    }

    private List<String> nomes() {
        return repositorio.findByJogoIdOrderByOrdemExibicao(jogoId).stream().map(TipoAptidao::getNome).sorted().toList();
    }
}
