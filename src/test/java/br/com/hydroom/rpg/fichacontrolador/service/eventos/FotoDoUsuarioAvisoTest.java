package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoParticipanteRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.JogoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.FotoDoUsuarioService;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:foto-aviso;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@DisplayName("Foto do usuário: quem é avisado da troca")
class FotoDoUsuarioAvisoTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};

    @Autowired private FotoDoUsuarioService service;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private JogoRepository jogos;
    @Autowired private JogoParticipanteRepository participantes;
    @MockitoBean private ArmazenamentoImagens armazenamento;
    @MockitoSpyBean private CanalEventos canal;

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    private Usuario pessoa(Jogo jogo, RoleJogo papel, StatusParticipante situacao) {
        String unico = UUID.randomUUID().toString();
        Usuario usuario = usuarios.save(Usuario.builder().nome("Pessoa").email(unico + "@test.com")
                .provider("google").providerId(unico).build());
        participar(jogo, usuario, papel, situacao);
        return usuario;
    }

    private void participar(Jogo jogo, Usuario usuario, RoleJogo papel, StatusParticipante situacao) {
        participantes.save(JogoParticipante.builder().jogo(jogo).usuario(usuario).role(papel).status(situacao).build());
    }

    @Test
    @DisplayName("Todos os aprovados de cada jogo; onde a pessoa ainda não entrou, só o Mestre")
    void quemRecebe() {
        Jogo mesa = jogos.save(Jogo.builder().nome("Mesa " + UUID.randomUUID()).build());
        Jogo pedido = jogos.save(Jogo.builder().nome("Pedido " + UUID.randomUUID()).build());
        Usuario mestre = pessoa(mesa, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        Usuario colega = pessoa(mesa, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Usuario dono = pessoa(mesa, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        Usuario outroMestre = pessoa(pedido, RoleJogo.MESTRE, StatusParticipante.APROVADO);
        Usuario outroColega = pessoa(pedido, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        participar(pedido, dono, RoleJogo.JOGADOR, StatusParticipante.PENDENTE);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(dono.getEmail(), "n/a", List.of()));

        service.por(new MockMultipartFile("arquivo", "a.png", "image/png", PNG), null);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<String>> destinos = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<Evento> eventos = ArgumentCaptor.forClass(Evento.class);
        verify(canal, times(2)).enviar(destinos.capture(), eventos.capture());
        for (int i = 0; i < 2; i++) {
            assertThat(eventos.getAllValues().get(i).tipo()).isEqualTo("participantes");
            if (eventos.getAllValues().get(i).jogoId().equals(mesa.getId())) {
                assertThat(destinos.getAllValues().get(i)).containsExactlyInAnyOrder(
                        mestre.getEmail(), colega.getEmail(), dono.getEmail());
            } else {
                assertThat(destinos.getAllValues().get(i))
                        .containsExactlyInAnyOrder(outroMestre.getEmail(), dono.getEmail())
                        .doesNotContain(outroColega.getEmail());
            }
        }
    }
}
