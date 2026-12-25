package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.config.defaults.DefaultClassesProvider;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ClasseVantagemPreDefinidaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoClasseRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemEfeitoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
@ActiveProfiles("test")
@DisplayName("Jogo novo nasce com a configuração padrão completa")
class JogoPadraoCompletoIntegrationTest {

    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private ItemEfeitoRepository itemEfeitoRepository;
    @Autowired private DefaultClassesProvider classesProvider;

    private Jogo jogo;

    @BeforeEach
    void setUp() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre Padrão")
                .email(id + "@test.com")
                .provider("google")
                .providerId(id)
                .role("MESTRE")
                .build());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), null, List.of()));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Jogo " + id).build());
    }

    @Test
    @DisplayName("Toda vantagem pré-definida de classe do provider existe no jogo criado")
    void vantagensPreDefinidasDeClasse_saoCriadas() {
        var classes = classeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId());

        for (var dto : classesProvider.get()) {
            var classe = classes.stream().filter(c -> c.getNome().equals(dto.getNome())).findFirst().orElseThrow();
            assertThat(classeVantagemRepository.findByClassePersonagemIdOrderByNivelAscIdAsc(classe.getId()))
                    .as(dto.getNome())
                    .hasSize(dto.getVantagemPreDefinidaDefaults().size());
        }
    }

    @Test
    @DisplayName("Manto de Elvenkind nasce com os dois bônus")
    void mantoDeElvenkind_temBonusDePercepcao() {
        var manto = itemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(i -> i.getNome().equals("Manto de Elvenkind")).findFirst().orElseThrow();

        assertThat(itemEfeitoRepository.findByItemConfigId(manto.getId()))
                .extracting(e -> e.getBonusAlvo() == null ? null : e.getBonusAlvo().getNome())
                .containsExactlyInAnyOrder("Esquiva", "Percepção");
    }
}
