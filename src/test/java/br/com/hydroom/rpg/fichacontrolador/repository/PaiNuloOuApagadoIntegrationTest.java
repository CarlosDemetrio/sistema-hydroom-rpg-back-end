package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.AnotacaoPasta;
import br.com.hydroom.rpg.fichacontrolador.model.ClassePersonagem;
import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.JogoParticipante;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.RoleJogo;
import br.com.hydroom.rpg.fichacontrolador.model.enums.StatusParticipante;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/** O que as consultas por {@code associacao.id} devolvem quando o pai é nulo ou foi apagado. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
@DisplayName("Consultas por associacao.id com pai nulo ou apagado")
class PaiNuloOuApagadoIntegrationTest {

    @Autowired private EntityManager em;
    @Autowired private FichaRepository fichas;
    @Autowired private AnotacaoPastaRepository pastas;
    @Autowired private JogoParticipanteRepository participantes;
    @Autowired private ConfiguracaoRacaRepository racas;

    private Jogo jogo;
    private Usuario mestre;
    private Raca raca;
    private ClassePersonagem classe;

    @BeforeEach
    void setUp() {
        String sufixo = "-" + System.nanoTime();
        mestre = Usuario.builder().nome("Mestre").email("pai" + sufixo + "@test.com").provider("google")
                .providerId("pai" + sufixo).build();
        em.persist(mestre);
        jogo = Jogo.builder().nome("Jogo" + sufixo).build();
        em.persist(jogo);
        raca = Raca.builder().jogo(jogo).nome("Elfo").ordemExibicao(1).build();
        em.persist(raca);
        classe = ClassePersonagem.builder().jogo(jogo).nome("Mago").ordemExibicao(1).build();
        em.persist(classe);
    }

    private Ficha ficha(String nome, Raca daRaca, ClassePersonagem daClasse) {
        Ficha ficha = Ficha.builder().jogo(jogo).nome(nome).jogadorId(mestre.getId())
                .raca(daRaca).classe(daClasse).build();
        em.persist(ficha);
        return ficha;
    }

    private void gravar() {
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("Ficha sem raça e sem classe aparece na lista do Mestre e na do jogador")
    void fichaSemRacaNemClasse() {
        ficha("Completa", raca, classe);
        ficha("Rascunho", null, null);
        gravar();

        assertThat(fichas.findByJogoIdWithFilters(jogo.getId(), null, null, null))
                .extracting(Ficha::getNome).containsExactly("Completa", "Rascunho");
        assertThat(fichas.findByJogoIdAndJogadorIdWithFilters(jogo.getId(), mestre.getId(), null, null, null))
                .extracting(Ficha::getNome).containsExactly("Completa", "Rascunho");
    }

    @Test
    @DisplayName("Ficha com raça e classe apagadas continua na lista e no filtro por elas")
    void fichaComRacaEClasseApagadas() {
        ficha("Antiga", raca, classe);
        raca.delete();
        classe.delete();
        gravar();

        assertThat(fichas.findByJogoIdWithFilters(jogo.getId(), null, null, null)).hasSize(1);
        assertThat(fichas.findByJogoIdWithFilters(jogo.getId(), classe.getId(), raca.getId(), null)).hasSize(1);
    }

    @Test
    @DisplayName("Pasta da raiz: 'pai nulo' acha a da raiz e não a que tem pai apagado")
    void pastaDaRaiz() {
        Ficha ficha = ficha("Dona", raca, classe);
        AnotacaoPasta pai = AnotacaoPasta.builder().ficha(ficha).nome("Pai").build();
        em.persist(pai);
        AnotacaoPasta filha = AnotacaoPasta.builder().ficha(ficha).nome("Filha").pastaPai(pai).build();
        em.persist(filha);
        em.persist(AnotacaoPasta.builder().ficha(ficha).nome("Raiz").build());
        em.flush();
        pai.delete();
        gravar();

        assertThat(pastas.existsByFichaIdAndPastaPaiIsNullAndNome(ficha.getId(), "Raiz")).isTrue();
        assertThat(pastas.existsByFichaIdAndPastaPaiIsNullAndNome(ficha.getId(), "Filha")).isFalse();
        assertThat(pastas.existsByFichaIdAndPastaPaiIdAndNome(ficha.getId(), pai.getId(), "Filha")).isTrue();
        assertThat(pastas.findByPastaPaiIdOrderByOrdemExibicaoAsc(pai.getId()))
                .extracting(AnotacaoPasta::getNome).containsExactly("Filha");
        assertThat(pastas.findByFichaIdAndPastaPaiIsNullOrderByOrdemExibicaoAsc(ficha.getId()))
                .extracting(AnotacaoPasta::getNome).containsExactly("Raiz");
    }

    @Test
    @DisplayName("Jogo apagado: a participação e as configurações dele continuam alcançáveis pelo id do jogo")
    void jogoApagado() {
        em.persist(JogoParticipante.builder().jogo(jogo).usuario(mestre).role(RoleJogo.MESTRE)
                .status(StatusParticipante.APROVADO).build());
        ficha("Guardada", raca, classe);
        em.flush();
        jogo.delete();
        gravar();

        assertThat(participantes.existsByJogoIdAndUsuarioIdAndRoleAndStatus(
                jogo.getId(), mestre.getId(), RoleJogo.MESTRE, StatusParticipante.APROVADO)).isTrue();
        assertThat(participantes.findJogoIdERoleByUsuarioId(mestre.getId()))
                .extracting(linha -> linha[0]).containsExactly(jogo.getId());
        // A que pergunta pelo próprio jogo continua sem trazê-lo
        assertThat(participantes.findByUsuarioIdNotDeleted(mestre.getId())).isEmpty();
        assertThat(racas.findByJogoIdOrderByOrdemExibicao(jogo.getId())).hasSize(1);
        // A ficha é a exceção: a restrição dela esconde a de jogo apagado
        assertThat(fichas.findByJogoIdAndJogadorId(jogo.getId(), mestre.getId())).isEmpty();
    }
}
