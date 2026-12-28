package br.com.hydroom.rpg.fichacontrolador.service.configuracao;

import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.ClassePersonagemMapper;
import br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.RacaMapper;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Listas de classe e raça voltam em ordem fixa")
class ListasEmOrdemFixaIntegrationTest {

    @Autowired private ClasseConfiguracaoService classes;
    @Autowired private RacaConfiguracaoService racas;
    @Autowired private ClassePersonagemMapper classeMapper;
    @Autowired private RacaMapper racaMapper;
    @Autowired private EntityManager em;

    // Cadastrados fora de ordem: a ordem do cadastro é o contrário da ordem de criação
    private static final List<String> EM_ORDEM = List.of("n1", "n2", "n3", "n4", "n5", "n6");

    private Long classeId;
    private Long racaId;

    @BeforeEach
    void setUp() {
        Jogo jogo = salvar(Jogo.builder().nome("Ordem fixa").dataInicio(LocalDate.now()).jogoAtivo(true).build());
        TipoAptidao tipo = salvar(TipoAptidao.builder().jogo(jogo).nome("Tipo").ordemExibicao(1).build());
        ClassePersonagem classe = salvar(ClassePersonagem.builder().jogo(jogo).nome("Classe").ordemExibicao(0).build());
        Raca raca = salvar(Raca.builder().jogo(jogo).nome("Raça").build());
        classeId = classe.getId();
        racaId = raca.getId();

        for (int i = EM_ORDEM.size(); i >= 1; i--) {
            String nome = "n" + i;
            BonusConfig bonus = salvar(BonusConfig.builder().jogo(jogo).nome(nome).sigla("B" + i)
                    .formulaBase("nivel").ordemExibicao(i).build());
            AptidaoConfig aptidao = salvar(AptidaoConfig.builder().jogo(jogo).tipoAptidao(tipo).nome(nome)
                    .ordemExibicao(i).build());
            AtributoConfig atributo = salvar(AtributoConfig.builder().jogo(jogo).nome(nome).abreviacao("A" + i)
                    .ordemExibicao(i).build());
            ClassePersonagem permitida = salvar(ClassePersonagem.builder().jogo(jogo).nome(nome)
                    .ordemExibicao(i).build());
            salvar(ClasseBonus.builder().classe(classe).bonus(bonus).valorPorNivel(BigDecimal.ONE).build());
            salvar(ClasseAptidaoBonus.builder().classe(classe).aptidao(aptidao).bonus(1).build());
            salvar(RacaBonusAtributo.builder().raca(raca).atributo(atributo).bonus(1).build());
            salvar(RacaClassePermitida.builder().raca(raca).classe(permitida).build());
        }
        em.flush();
        em.clear();
    }

    @Test
    @DisplayName("resposta da classe e da raça, pela ordem do cadastro")
    void respostaEmOrdem() {
        var classe = classeMapper.toResponse(classes.buscarPorId(classeId));
        var raca = racaMapper.toResponse(racas.buscarPorId(racaId));

        assertThat(classe.bonusConfig()).extracting(b -> b.bonusNome()).containsExactlyElementsOf(EM_ORDEM);
        assertThat(classe.aptidaoBonus()).extracting(a -> a.aptidaoNome()).containsExactlyElementsOf(EM_ORDEM);
        assertThat(raca.bonusAtributos()).extracting(a -> a.atributoNome()).containsExactlyElementsOf(EM_ORDEM);
        assertThat(raca.classesPermitidas()).extracting(c -> c.classeNome()).containsExactlyElementsOf(EM_ORDEM);
    }

    @Test
    @DisplayName("sub-rotas de listagem, pela ordem do cadastro")
    void subRotasEmOrdem() {
        assertThat(classes.listarBonus(classeId)).extracting(b -> b.getBonus().getNome())
                .containsExactlyElementsOf(EM_ORDEM);
        assertThat(classes.listarAptidaoBonus(classeId)).extracting(a -> a.getAptidao().getNome())
                .containsExactlyElementsOf(EM_ORDEM);
        assertThat(racas.listarBonusAtributo(racaId)).extracting(a -> a.getAtributo().getNome())
                .containsExactlyElementsOf(EM_ORDEM);
        assertThat(racas.listarClassesPermitidas(racaId)).extracting(c -> c.getClasse().getNome())
                .containsExactlyElementsOf(EM_ORDEM);
    }

    private <T> T salvar(T entidade) {
        em.persist(entidade);
        return entidade;
    }
}
