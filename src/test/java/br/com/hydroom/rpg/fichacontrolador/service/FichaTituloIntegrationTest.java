package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.FichaController;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.TituloResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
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
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Títulos da ficha")
class FichaTituloIntegrationTest {

    @Autowired private FichaTituloService titulos;
    @Autowired private FichaVantagemService vantagens;
    @Autowired private FichaService fichaService;
    @Autowired private FichaController fichaController;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService jogoDuplicacaoService;
    @Autowired private ConfigExportImportService exportImport;
    @Autowired private VantagemConfiguracaoService configService;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private CategoriaVantagemRepository categoriaRepository;
    @Autowired private FichaBonusRepository bonusRepository;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ClasseVantagemPreDefinidaRepository classeVantagemRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Usuario outro;
    private Jogo jogo;
    private Long ficha;

    @BeforeEach
    void setUp() {
        mestre = usuario("mestre");
        jogador = usuario("jogador");
        outro = usuario("outro");
        como(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Títulos " + UUID.randomUUID()).build());
        for (Usuario u : List.of(jogador, outro)) {
            participanteRepository.save(JogoParticipante.builder().jogo(jogo).usuario(u)
                    .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        }
        ficha = novaFicha("Dravok", jogador);
        sincronizar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Mestre dá o cadastrado: não gasta ponto, o efeito entra e ele passa a aparecer")
    void mestreDaCadastrado() {
        int antes = bonus("B.B.A");
        int saldo = saldo();

        FichaVantagem dado = dar("TMDR");

        assertThat(dado.getCustoPago()).isZero();
        assertThat(dado.getOrigem()).isEqualTo(OrigemVantagem.MESTRE);
        assertThat(saldo()).isEqualTo(saldo);
        assertThat(bonus("B.B.A")).isEqualTo(antes + 1);
        assertThat(titulos.listar(ficha)).containsExactly(new TituloResponse(TipoTitulo.CADASTRADO, dado.getId(),
                "o Matador de Dragões", config("TMDR").getDescricao(), true));
        assertThat(titulo()).isEqualTo("o Matador de Dragões");

        // O segundo não troca a escolha
        dar("TAND");
        assertThat(titulo()).isEqualTo("o Matador de Dragões");
    }

    @Test
    @DisplayName("Jogador não dá título a si mesmo, nem vê título para comprar")
    void jogadorNaoDa() {
        como(jogador);
        assertThatThrownBy(() -> vantagens.comprar(ficha, config("TAND").getId()))
                .isInstanceOf(BusinessException.class).hasMessage("Só o Mestre dá títulos");

        List<Long> idsTitulos = List.of(config("TMDR").getId(), config("TAND").getId(), config("TPER").getId());
        assertThat(vantagens.listarDisponiveis(ficha)).extracting("vantagemConfigId")
                .doesNotContainAnyElementsOf(idsTitulos);
        como(mestre);
        assertThat(vantagens.listarDisponiveis(ficha)).extracting("vantagemConfigId")
                .doesNotContainAnyElementsOf(idsTitulos);
    }

    @Test
    @DisplayName("Título negativo baixa o número, retirar devolve e o nome deixa de aparecer")
    void negativoERetirar() {
        int antes = bonus("Reflexo");

        FichaVantagem dado = dar("TPER");
        assertThat(bonus("Reflexo")).isEqualTo(antes - 1);

        vantagens.revogarVantagem(ficha, dado.getId());
        sincronizar();
        assertThat(bonus("Reflexo")).isEqualTo(antes);
        assertThat(titulo()).isNull();
    }

    @Test
    @DisplayName("Retirado o que aparecia, não aparece nenhum, mesmo que o Mestre o devolva")
    void retirarExibido() {
        FichaVantagem primeiro = dar("TMDR");
        dar("TAND");

        vantagens.revogarVantagem(ficha, primeiro.getId());
        sincronizar();
        assertThat(titulo()).isNull();

        dar("TMDR");
        assertThat(titulo()).isNull();
        assertThat(titulos.listar(ficha)).hasSize(2).noneMatch(TituloResponse::exibido);
    }

    @Test
    @DisplayName("Avulso é só daquele personagem, criado só pelo Mestre e sem entrar na configuração")
    void avulso() {
        int configs = vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).size();
        como(jogador);
        assertThatThrownBy(() -> titulos.criar(ficha, "o Rei", null)).isInstanceOf(ForbiddenException.class);
        como(mestre);

        TituloResponse novo = titulos.criar(ficha, "o Sem Sombra", "Perdeu a sombra num acordo");
        sincronizar();

        assertThat(novo.exibido()).isTrue();
        assertThat(titulo()).isEqualTo("o Sem Sombra");
        assertThat(titulos.listar(novaFicha("Outra", outro))).isEmpty();
        assertThat(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId())).hasSize(configs);

        como(jogador);
        assertThatThrownBy(() -> titulos.excluir(ficha, novo.id())).isInstanceOf(ForbiddenException.class);
        como(mestre);
        titulos.excluir(ficha, novo.id());
        sincronizar();
        assertThat(titulos.listar(ficha)).isEmpty();
        assertThat(titulo()).isNull();
    }

    @Test
    @DisplayName("O dono troca e tira o exibido; título de outra ficha e ficha alheia são recusados")
    void escolher() {
        FichaVantagem cadastrado = dar("TMDR");
        TituloResponse avulso = titulos.criar(ficha, "o Sem Sombra", null);
        Long alheia = novaFicha("Outra", outro);
        TituloResponse deOutra = titulos.criar(alheia, "o Alheio", null);
        sincronizar();

        como(jogador);
        titulos.exibir(ficha, TipoTitulo.AVULSO, avulso.id());
        sincronizar();
        assertThat(titulo()).isEqualTo("o Sem Sombra");
        assertThat(titulos.listar(ficha)).extracting(TituloResponse::tipo, TituloResponse::exibido)
                .containsExactlyInAnyOrder(tuple(TipoTitulo.CADASTRADO, false), tuple(TipoTitulo.AVULSO, true));

        titulos.exibir(ficha, TipoTitulo.CADASTRADO, cadastrado.getId());
        sincronizar();
        assertThat(titulo()).isEqualTo("o Matador de Dragões");

        titulos.exibir(ficha, null, null);
        sincronizar();
        assertThat(titulo()).isNull();

        assertThatThrownBy(() -> titulos.exibir(ficha, TipoTitulo.AVULSO, deOutra.id()))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> titulos.exibir(ficha, TipoTitulo.AVULSO, null))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> titulos.exibir(alheia, null, null)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> titulos.listar(alheia)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("O título vem no GET da ficha, nas listas, no resumo e nos NPCs")
    void tituloNasRespostas() {
        dar("TMDR");
        Long npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Velho", null, null, null, null, null, null, true)).getId();
        titulos.criar(npc, "o Andarilho Cego", null);
        fichaService.atualizarVisivelGlobalmente(npc, true);
        sincronizar();

        assertThat(fichaController.buscarPorId(ficha).getBody().titulo()).isEqualTo("o Matador de Dragões");
        assertThat(fichaController.getResumo(ficha).getBody().titulo()).isEqualTo("o Matador de Dragões");
        assertThat(fichaController.listarNpcs(jogo.getId()).getBody())
                .extracting(FichaResponse::titulo).containsExactly("o Andarilho Cego");
        assertThat(fichaController.listar(jogo.getId(), null, null, null, null).getBody())
                .extracting(FichaResponse::nome, FichaResponse::titulo)
                // A lista do Mestre não traz NPC; ele vem na própria rota
                .containsExactly(tuple("Dravok", "o Matador de Dragões"));

        como(jogador);
        assertThat(fichaController.listarMinhas(jogo.getId()).getBody())
                .extracting(FichaResponse::titulo).containsExactly("o Matador de Dragões");
        // Sem acesso aos números do NPC, o nome continua vindo com o título
        assertThat(fichaController.listar(jogo.getId(), null, null, null, null).getBody())
                .filteredOn(FichaResponse::isNpc)
                .extracting(FichaResponse::titulo, FichaResponse::jogadorTemAcessoStats)
                .containsExactly(tuple("o Andarilho Cego", false));
    }

    @Test
    @DisplayName("Título que a classe dá também passa a aparecer quando é o primeiro")
    void daClasse() {
        ClassePersonagem classe = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Peregrino").build());
        classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).nivel(1).vantagemConfig(config("TAND")).build());
        sincronizar();

        ficha = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Errante", jogador.getId(), null, classe.getId(), null, null, null, false)).getId();
        sincronizar();

        assertThat(titulo()).isEqualTo("o Andarilho");
    }

    @Test
    @DisplayName("Ficha duplicada leva os títulos e a escolha")
    void duplicar() {
        dar("TMDR");
        TituloResponse avulso = titulos.criar(ficha, "o Sem Sombra", null);
        for (TituloResponse escolhido : titulos.listar(ficha)) {
            titulos.exibir(ficha, escolhido.tipo(), escolhido.id());
            sincronizar();
            String nome = titulo();

            Long copia = fichaService.duplicar(ficha, "Cópia " + escolhido.tipo(), true).getId();
            sincronizar();

            assertThat(titulos.listar(copia)).extracting(TituloResponse::nome, TituloResponse::exibido)
                    .containsExactlyInAnyOrder(tuple("o Matador de Dragões", "o Matador de Dragões".equals(nome)),
                            tuple("o Sem Sombra", "o Sem Sombra".equals(nome)));
            assertThat(titulos.listar(copia)).extracting(TituloResponse::id).doesNotContain(avulso.id());
        }
    }

    @Test
    @DisplayName("Configuração de título não tem custo, tem um nível e não muda de tipo estando em ficha")
    void configuracao() {
        VantagemConfig criado = configService.criar(VantagemConfig.builder()
                .jogo(jogo).nome("o Teimoso").sigla("TTEI").tipoVantagem(TipoVantagem.TITULO)
                .nivelMaximo(5).formulaCusto("nivel * 3").permiteEscolhaJogador(true).pontosDevolvidos(4).build());

        assertThat(criado.getFormulaCusto()).isEqualTo("0");
        assertThat(criado.getNivelMaximo()).isEqualTo(1);
        assertThat(criado.getPermiteEscolhaJogador()).isFalse();
        assertThat(criado.getPontosDevolvidos()).isZero();

        vantagens.comprar(ficha, criado.getId());
        sincronizar();
        VantagemConfig mudanca = VantagemConfig.builder().nome("o Teimoso").sigla("TTEI").nivelMaximo(1)
                .formulaCusto("2").tipoVantagem(TipoVantagem.VANTAGEM).build();
        assertThatThrownBy(() -> configService.atualizar(criado.getId(), mudanca))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("Jogo novo traz os três títulos, e duplicar e importar jogo mantêm o tipo")
    void jogoNovoCopiaEImportacao() {
        var esperado = List.of(tuple("TMDR", "o Matador de Dragões", "0", 1),
                tuple("TAND", "o Andarilho", "0", 1), tuple("TPER", "o Perjuro", "0", 1));
        assertThat(titulosDe(jogo.getId())).containsExactlyElementsOf(esperado);
        assertThat(categoriaRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()))
                .extracting(CategoriaVantagem::getNome, CategoriaVantagem::getCor)
                .contains(tuple("Título", "#d4af37"));

        Jogo copia = jogoDuplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());
        sincronizar();
        assertThat(titulosDe(copia.getId())).containsExactlyElementsOf(esperado);

        Jogo destino = jogoRepository.save(Jogo.builder().nome("Destino " + UUID.randomUUID()).jogoAtivo(false).build());
        participanteRepository.save(JogoParticipante.builder().jogo(destino).usuario(mestre)
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());
        String arquivo = objectMapper.writeValueAsString(exportImport.exportar(jogo.getId()));
        exportImport.importar(destino.getId(), objectMapper.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        assertThat(titulosDe(destino.getId())).containsExactlyElementsOf(esperado);
    }

    // ==================== APOIO ====================

    private List<org.assertj.core.groups.Tuple> titulosDe(Long jogoId) {
        return vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(v -> v.getTipoVantagem() == TipoVantagem.TITULO)
                .map(v -> tuple(v.getSigla(), v.getNome(), v.getFormulaCusto(), v.getNivelMaximo()))
                .toList();
    }

    private FichaVantagem dar(String sigla) {
        FichaVantagem dado = vantagens.comprar(ficha, config(sigla).getId());
        sincronizar();
        return dado;
    }

    private VantagemConfig config(String sigla) {
        return vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(v -> sigla.equals(v.getSigla())).findFirst().orElseThrow();
    }

    private Long novaFicha(String nome, Usuario dono) {
        return fichaService.criar(new CreateFichaRequest(
                jogo.getId(), nome, dono.getId(), null, null, null, null, null, false)).getId();
    }

    private int bonus(String nome) {
        return bonusRepository.findByFichaIdWithConfig(ficha).stream()
                .filter(b -> nome.equals(b.getBonusConfig().getNome()) || nome.equals(b.getBonusConfig().getSigla()))
                .findFirst().orElseThrow().getTotal();
    }

    private int saldo() {
        return fichaController.getResumo(ficha).getBody().pontosVantagemDisponiveis();
    }

    private String titulo() {
        return fichaController.buscarPorId(ficha).getBody().titulo();
    }

    private Usuario usuario(String papel) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(papel).email(papel + id + "@test.com").provider("google").providerId(id).build());
    }

    private void como(Usuario usuario) {
        String papel = usuario == mestre ? "ROLE_MESTRE" : "ROLE_JOGADOR";
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), "n/a", List.of(new SimpleGrantedAuthority(papel))));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
