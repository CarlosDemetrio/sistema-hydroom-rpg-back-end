package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.ConfigExportResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.AlvoEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.DuracaoCondicao;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Condições ao exportar, importar e duplicar")
class CondicaoCopiaIntegrationTest {

    private static final String NOME = "Maldito";

    @Autowired private CondicaoConfiguracaoService condicaoService;
    @Autowired private ConfigExportImportService exportService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private JogoService jogoService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CondicaoConfigRepository condicaoRepository;
    @Autowired private ConfiguracaoAtributoRepository atributoRepository;
    @Autowired private EntityManager entityManager;

    private Jogo origem;

    @BeforeEach
    void montar() {
        String email = UUID.randomUUID() + "@teste.local";
        usuarioRepository.save(Usuario.builder().email(email).nome("Mestre").provider("google")
                .providerId(email).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, "x", List.of(new SimpleGrantedAuthority("ROLE_MESTRE"))));
        origem = criarJogo();
        CondicaoConfig maldito = CondicaoConfig.builder().jogo(origem).nome(NOME).descricao("Azar").cor("#112233")
                .duracaoTipo(DuracaoCondicao.RODADAS).duracaoRodadas(4).acumula(true).jogadorPodeAplicar(true)
                .danoPorRodada(3).build();
        maldito.setEfeitos(new ArrayList<>(List.of(
                new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor(origem).getId(), -5),
                new EfeitoAlvo(AlvoEfeito.VIDA, null, -2))));
        condicaoService.criar(maldito);
        sincronizar();
    }

    @Test
    @DisplayName("Duplicar religa o efeito ao atributo do jogo novo")
    void duplicar() {
        Jogo copia = duplicacaoService.duplicar(origem.getId(), "Cópia " + UUID.randomUUID());
        sincronizar();
        conferir(copia);
    }

    @Test
    @DisplayName("Exportar e importar leva a condição, ligando o alvo pelo nome")
    void exportarEImportar() {
        ConfigImportRequest arquivo = arquivo(exportService.exportar(origem.getId()));
        Jogo destino = criarJogo();
        sincronizar();
        exportService.importar(destino.getId(), arquivo);
        sincronizar();
        conferir(destino);

        // Excluída e importada de novo: volta com o que o arquivo traz, sem efeito dobrado
        condicaoService.deletar(maldito(destino).getId());
        sincronizar();
        exportService.importar(destino.getId(), arquivo);
        sincronizar();
        conferir(destino);
    }

    @Test
    @DisplayName("Arquivo antigo, sem condições, continua entrando; valor fora do limite é recusado")
    void arquivoAntigoELimites() {
        ConfigExportResponse exportado = exportService.exportar(origem.getId());
        Jogo destino = criarJogo();
        int antes = condicaoRepository.findByJogoIdOrderByOrdemExibicao(destino.getId()).size();
        exportService.importar(destino.getId(), comCondicoes(exportado, null));
        assertThat(condicaoRepository.findByJogoIdOrderByOrdemExibicao(destino.getId())).hasSize(antes);

        var fora = new ConfigExportResponse.CondicaoExport("Demais", null, "#000000", DuracaoCondicao.RODADAS, 500,
                false, false, null, 1, List.of());
        assertThatThrownBy(() -> exportService.importar(destino.getId(), comCondicoes(exportado, List.of(fora))))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    @DisplayName("Restaurada por arquivo sem o campo de efeitos fica com os que tinha")
    void restaurarSemEfeitosNoArquivo() {
        ConfigExportResponse exportado = exportService.exportar(origem.getId());
        var semEfeitos = new ConfigExportResponse.CondicaoExport(NOME, "Azar", "#112233", DuracaoCondicao.RODADAS, 4,
                true, true, 3, 1, null);
        condicaoService.deletar(maldito(origem).getId());
        sincronizar();

        exportService.importar(origem.getId(), comCondicoes(exportado, List.of(semEfeitos)));
        sincronizar();

        conferir(origem);
    }

    private void conferir(Jogo jogo) {
        CondicaoConfig copia = maldito(jogo);
        assertThat(copia.getDescricao()).isEqualTo("Azar");
        assertThat(copia.getCor()).isEqualTo("#112233");
        assertThat(copia.getDuracaoRodadas()).isEqualTo(4);
        assertThat(copia.getAcumula()).isTrue();
        assertThat(copia.getJogadorPodeAplicar()).isTrue();
        assertThat(copia.getDanoPorRodada()).isEqualTo(3);
        assertThat(copia.getEfeitos()).containsExactly(
                new EfeitoAlvo(AlvoEfeito.ATRIBUTO, vigor(jogo).getId(), -5),
                new EfeitoAlvo(AlvoEfeito.VIDA, null, -2));
    }

    private static ConfigImportRequest arquivo(ConfigExportResponse e) {
        return comCondicoes(e, e.condicoes());
    }

    private static ConfigImportRequest comCondicoes(ConfigExportResponse e,
                                                    List<ConfigExportResponse.CondicaoExport> condicoes) {
        return new ConfigImportRequest(e.atributos(), e.tiposAptidao(), e.aptidoes(), e.bonus(), e.classes(),
                e.dadosProspeccao(), e.generos(), e.indoles(), e.membrosCorpo(), e.niveis(), e.presencas(),
                e.racas(), e.vantagens(), e.categoriasVantagem(), e.pontosVantagem(), e.raridades(),
                e.tiposItem(), e.itens(), e.habilidades(), e.dificuldadesNpc(), e.regras(), e.moedas(), condicoes);
    }

    private Jogo criarJogo() {
        return jogoService.criarJogo(CriarJogoRequest.builder().nome("Cond " + UUID.randomUUID()).build());
    }

    private CondicaoConfig maldito(Jogo jogo) {
        return condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(c -> c.getNome().equals(NOME)).findFirst().orElseThrow();
    }

    private AtributoConfig vigor(Jogo jogo) {
        return atributoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(a -> "VIG".equals(a.getAbreviacao())).findFirst().orElseThrow();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
