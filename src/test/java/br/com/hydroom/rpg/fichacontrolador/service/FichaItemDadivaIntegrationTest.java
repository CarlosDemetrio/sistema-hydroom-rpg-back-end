package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.FichaController;
import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ConfigImportRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemEfeitoService;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaItemResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemConfiguracaoService;
import jakarta.persistence.EntityManager;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("O Mestre dá vantagem, condição ou habilidade a um exemplar")
class FichaItemDadivaIntegrationTest {

    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itens;
    @Autowired private FichaItemDadivaService dadivas;
    @Autowired private FichaItemEfeitoService efeitosProprios;
    @Autowired private FichaItemDetalhes detalhes;
    @Autowired private PassarEGastarItemService passar;
    @Autowired private FichaController controller;
    @Autowired private RegrasJogoService regras;
    @Autowired private FichaCondicaoService condicoes;
    @Autowired private FichaHabilidadeService habilidades;
    @Autowired private VantagemConfiguracaoService vantagemCadastro;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private CondicaoConfigRepository condicaoRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private TipoItemConfigRepository tipoRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private ItemEfeitoService efeitosDoCatalogo;
    @Autowired private HabilidadeConfigRepository habilidadeRepository;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private ConfigExportImportService exportacao;
    @Autowired private JogoRepository jogoRepository;
    @Autowired private ObjectMapper json;

    private Usuario mestre;
    private Jogo jogo;
    private Long fichaId;
    private Long catalogo;
    private VantagemConfig forca;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder().nome("Mestre").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        autenticar(mestre, "ROLE_MESTRE");
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Dádivas " + id).build());
        forca = vantagemRepository.save(VantagemConfig.builder().jogo(jogo).nome("Força de teste")
                .nivelMaximo(3).formulaCusto("2").tipoVantagem(TipoVantagem.VANTAGEM).build());
        catalogo = itemRepository.save(ItemConfig.builder()
                .jogo(jogo).nome("Anel comum")
                .raridade(raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .tipo(tipoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .peso(BigDecimal.ONE).ordemExibicao(1).build()).getId();
        fichaId = novaFicha("Herói");
        sincronizar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Só aquele exemplar empresta; o mesmo item em outra ficha, não; editar e retirar valem")
    void soEsteExemplar() {
        Long outra = novaFicha("Outro");
        Long meu = equipado(fichaId, catalogo);
        equipado(outra, catalogo);

        FichaItemResponse.Dadiva dada = dadivas.criar(fichaId, meu, daVantagem(forca, 1));
        sincronizar();

        assertThat(dada.texto()).isEqualTo("Dá a vantagem Força de teste, nível 1");
        assertThat(dada.vantagemAlvoId()).isEqualTo(forca.getId());
        assertThat(unica(fichaId).pelosItens()).containsExactly("Anel comum");
        assertThat(lista(outra)).isEmpty();
        assertThat(resposta(meu).dadivas()).containsExactly(dada);

        dadivas.atualizar(fichaId, meu, dada.id(), daVantagem(forca, 3));
        sincronizar();
        assertThat(unica(fichaId).nivelAtual()).isEqualTo(3);

        dadivas.retirar(fichaId, meu, dada.id());
        sincronizar();
        assertThat(lista(fichaId)).isEmpty();
        assertThat(resposta(meu).dadivas()).isEmpty();
    }

    @Test
    @DisplayName("Passar inteiro, passar parte da pilha e duplicar a ficha levam")
    void copiasLevam() {
        Long outra = novaFicha("Outro");
        Long inteiro = equipado(fichaId, catalogo);
        dadivas.criar(fichaId, inteiro, daVantagem(forca, 2));
        itens.desequiparItem(fichaId, inteiro, mestre.getId());
        sincronizar();

        passar.transferir(fichaId, inteiro, outra, 1, mestre.getId());
        sincronizar();
        assertThat(resposta(inteiro).dadivas()).hasSize(1);

        Long pilha = itens.adicionarItem(fichaId,
                new FichaItemAdicionarRequest(catalogo, 3, null, false), mestre.getId()).getId();
        sincronizar();
        dadivas.criar(fichaId, pilha, daVantagem(forca, 2));
        sincronizar();
        passar.transferir(fichaId, pilha, outra, 1, mestre.getId());
        sincronizar();
        assertThat(itens.listarItens(outra, mestre.getId()))
                .allSatisfy(i -> assertThat(i.getDadivas()).hasSize(1)).hasSize(2);
        assertThat(resposta(pilha).dadivas()).hasSize(1);

        itens.equiparItem(outra, inteiro, mestre.getId());
        sincronizar();
        Long copia = fichaService.duplicar(outra, "Cópia", false).getId();
        sincronizar();
        assertThat(unica(copia).pelosItens()).containsExactly("Anel comum");
    }

    @Test
    @DisplayName("Item próprio da ficha também recebe: condição e habilidade escrita")
    void itemProprio() {
        CondicaoConfig caido = condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        Long amuleto = itens.adicionarItemCustomizado(fichaId, new FichaItemCustomizadoRequest("Amuleto",
                raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst().getId(),
                BigDecimal.ONE, 1, null), mestre.getId()).getId();
        itens.equiparItem(fichaId, amuleto, mestre.getId());
        sincronizar();

        dadivas.criar(fichaId, amuleto, pedido(TipoItemEfeito.DA_CONDICAO, null, null, caido.getId(), null, null));
        dadivas.criar(fichaId, amuleto, pedido(TipoItemEfeito.DA_HABILIDADE, null, null, null, "Punho", 2));
        sincronizar();

        assertThat(condicoes.listar(fichaId)).singleElement()
                .satisfies(c -> assertThat(c.pelosItens()).containsExactly("Amuleto"));
        assertThat(habilidades.listar(fichaId)).singleElement().satisfies(h -> {
            assertThat(h.getId()).isNegative();
            assertThat(h.getNome()).isEqualTo("Punho");
            assertThat(h.getCustoEssencia()).isEqualTo(2);
        });
    }

    @Test
    @DisplayName("Jogador não dá, não muda e não retira")
    void soOMestre() {
        Long meu = equipado(fichaId, catalogo);
        Long dada = dadivas.criar(fichaId, meu, daVantagem(forca, 1)).id();
        Usuario jogador = usuarioRepository.save(Usuario.builder().nome("Jogador")
                .email(UUID.randomUUID() + "@test.com").provider("google")
                .providerId(UUID.randomUUID().toString()).role("JOGADOR").build());
        participanteRepository.save(JogoParticipante.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        entityManager.find(Ficha.class, fichaId).setJogadorId(jogador.getId());
        sincronizar();
        autenticar(jogador, "ROLE_JOGADOR");

        for (Runnable acao : List.<Runnable>of(() -> dadivas.criar(fichaId, meu, daVantagem(forca, 2)),
                () -> dadivas.atualizar(fichaId, meu, dada, daVantagem(forca, 2)),
                () -> dadivas.retirar(fichaId, meu, dada))) {
            assertThatThrownBy(acao::run).isInstanceOf(ForbiddenException.class);
        }
    }

    @Test
    @DisplayName("Mesmas recusas do cadastro, sem repetir o alvo, e o limite soma com os efeitos próprios")
    void recusas() {
        Long meu = equipado(fichaId, catalogo);
        dadivas.criar(fichaId, meu, daVantagem(forca, 1));

        recusa(meu, daVantagem(forca, 2), "Este item já dá isso.");
        recusa(meu, daVantagem(forca, 9), "O nível vai de 1 a 3.");
        recusa(meu, pedido(TipoItemEfeito.BONUS_VIDA, null, null, null, null, null),
                "Escolha o que o item dá: vantagem, condição ou habilidade.");

        for (int i = 0; i < 19; i++) {
            efeitosProprios.criar(fichaId, meu, new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, 1, "Efeito " + i));
        }
        String limite = "Cada item tem no máximo 20 efeitos.";
        assertThatThrownBy(() -> efeitosProprios.criar(fichaId, meu,
                new FichaItemEfeitoRequest(AlvoEfeito.VIDA, null, 1, "A mais")))
                .isInstanceOf(BusinessException.class).hasMessage(limite);
        assertThatThrownBy(() -> dadivas.criar(fichaId, meu, pedido(TipoItemEfeito.DA_HABILIDADE, null, null, null,
                "Punho", 0))).isInstanceOf(BusinessException.class).hasMessage(limite);
    }

    @Test
    @DisplayName("Parte desligada: não nasce nova, a que existe se edita e nada é emprestado")
    void parteDesligada() {
        Long meu = equipado(fichaId, catalogo);
        Long dada = dadivas.criar(fichaId, meu, daVantagem(forca, 1)).id();
        sincronizar();
        regras.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.ITENS_QUE_DAO, false), null));
        sincronizar();

        assertThat(lista(fichaId)).isEmpty();
        assertThatThrownBy(() -> dadivas.criar(fichaId, meu, daVantagem(forca, 1)))
                .hasMessageContaining("desligados");
        assertThat(dadivas.atualizar(fichaId, meu, dada, daVantagem(forca, 2)).vantagemNivel()).isEqualTo(2);
    }

    @Test
    @DisplayName("Apagar do cadastro a vantagem que um exemplar dá é recusado, dizendo a ficha")
    void emUso() {
        dadivas.criar(fichaId, equipado(fichaId, catalogo), daVantagem(forca, 1));
        sincronizar();

        assertThatThrownBy(() -> vantagemCadastro.deletar(forca.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Herói");
    }

    @Test
    @DisplayName("Copiar o jogo, exportar e importar levam os três tipos e a marca; arquivo antigo entra")
    void copiarExportarEImportar() throws Exception {
        VantagemConfig marcada = entityManager.find(VantagemConfig.class, forca.getId());
        marcada.setSoDeItem(true);
        CondicaoConfig condicao = condicaoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        HabilidadeConfig daLista = habilidadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        efeitosDoCatalogo.adicionarEfeito(catalogo, efeito(TipoItemEfeito.DA_VANTAGEM, forca.getId(), 2,
                null, null, null));
        efeitosDoCatalogo.adicionarEfeito(catalogo, efeito(TipoItemEfeito.DA_CONDICAO, null, null,
                condicao.getId(), null, null));
        efeitosDoCatalogo.adicionarEfeito(catalogo, efeito(TipoItemEfeito.DA_HABILIDADE, null, null,
                null, daLista.getId(), null));
        efeitosDoCatalogo.adicionarEfeito(catalogo, efeito(TipoItemEfeito.DA_HABILIDADE, null, null,
                null, null, "Punho"));
        sincronizar();
        List<String> esperado = textos(jogo.getId());
        assertThat(esperado).hasSize(4).allSatisfy(t -> assertThat(t).startsWith("Dá a "));

        Jogo copia = duplicacao.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());
        sincronizar();
        conferirCopia(copia.getId(), esperado);

        String arquivo = json.writeValueAsString(exportacao.exportar(jogo.getId()));
        Long vazio = jogoVazio();
        exportacao.importar(vazio, json.readValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        conferirCopia(vazio, esperado);

        ObjectNode antigo = (ObjectNode) json.readTree(arquivo);
        antigo.withArray("vantagens").forEach(v -> ((ObjectNode) v).remove("soDeItem"));
        antigo.withArray("itens").forEach(i -> ((ObjectNode) i).withArray("efeitos").forEach(e -> ((ObjectNode) e)
                .remove(List.of("vantagemNome", "vantagemNivel", "condicaoNome", "habilidadeNome",
                        "habilidadePropria"))));
        Long outro = jogoVazio();
        exportacao.importar(outro, json.treeToValue(antigo, ConfigImportRequest.class));
        sincronizar();
        // Sem os campos novos não há o que dar: o efeito fica de fora e a importação segue
        assertThat(textos(outro)).isEmpty();
        assertThat(vantagemRepository.findByJogoIdOrderByOrdemExibicao(outro))
                .noneMatch(v -> Boolean.TRUE.equals(v.getSoDeItem()));
    }

    // ===== apoio =====

    @Test
    @DisplayName("Virar Título é recusado enquanto um exemplar der a vantagem")
    void tituloRecusado() {
        dadivas.criar(fichaId, equipado(fichaId, catalogo), daVantagem(forca, 1));
        sincronizar();
        VantagemConfig mudada = vantagemRepository.findById(forca.getId()).orElseThrow();
        entityManager.detach(mudada);
        mudada.setTipoVantagem(TipoVantagem.TITULO);

        assertThatThrownBy(() -> vantagemCadastro.atualizar(forca.getId(), mudada))
                .hasMessage("'Força de teste' é dada por um item: tire do item antes de mudar para Título");
    }

    @Test
    @DisplayName("Cópia feita pelo jogador não leva o que só o Mestre entrega; a do Mestre leva tudo")
    void duplicarNaoMultiplica() {
        VantagemConfig insolitus = vantagem("Segredo", TipoVantagem.INSOLITUS, null);
        VantagemConfig marcada = vantagem("Marca", TipoVantagem.VANTAGEM, true);
        Long anel = itemRepository.save(ItemConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome("Anel raro de teste")
                .raridade(raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .tipo(tipoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .peso(BigDecimal.ONE).ordemExibicao(2).build()).getId();
        sincronizar();
        efeitosDoCatalogo.adicionarEfeito(anel, efeito(TipoItemEfeito.DA_VANTAGEM, insolitus.getId(), 1,
                null, null, null));
        sincronizar();
        equipado(fichaId, anel);
        Long comum = equipado(fichaId, catalogo);
        dadivas.criar(fichaId, comum, daVantagem(insolitus, 1));
        dadivas.criar(fichaId, comum, daVantagem(marcada, 1));
        dadivas.criar(fichaId, comum, daVantagem(forca, 1));
        sincronizar();

        Long doMestre = fichaService.duplicar(fichaId, "Cópia do Mestre", false).getId();
        sincronizar();
        assertThat(itens.listarItens(doMestre, mestre.getId())).hasSize(2);
        assertThat(lista(doMestre)).hasSize(3);

        Usuario jogador = jogadorDaFicha();
        Long doJogador = fichaService.duplicar(fichaId, "Cópia do jogador", true).getId();
        sincronizar();

        assertThat(itens.listarItens(doJogador, jogador.getId())).singleElement()
                .satisfies(i -> assertThat(i.getNome()).isEqualTo("Anel comum"));
        assertThat(lista(doJogador)).extracting(FichaVantagemResponse::vantagemConfigId)
                .containsExactly(forca.getId());
        // O original não muda
        assertThat(itens.listarItens(fichaId, jogador.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Ficha excluída não impede a vantagem de virar Título")
    void tituloComNpcExcluido() {
        Long npc = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Figurante", null, null, null, null,
                null, null, true)).getId();
        sincronizar();
        dadivas.criar(npc, equipado(npc, catalogo), daVantagem(forca, 1));
        sincronizar();
        fichaService.deletar(npc);
        sincronizar();

        VantagemConfig mudada = vantagemRepository.findById(forca.getId()).orElseThrow();
        entityManager.detach(mudada);
        mudada.setTipoVantagem(TipoVantagem.TITULO);
        vantagemCadastro.atualizar(forca.getId(), mudada);
        sincronizar();

        assertThat(vantagemRepository.findById(forca.getId()).orElseThrow().getTipoVantagem())
                .isEqualTo(TipoVantagem.TITULO);
    }

    @Test
    @DisplayName("Importar põe o nível na faixa e deixa de fora o Título")
    void importarForaDaFaixa() throws Exception {
        efeitosDoCatalogo.adicionarEfeito(catalogo, efeito(TipoItemEfeito.DA_VANTAGEM, forca.getId(), 2,
                null, null, null));
        sincronizar();
        ObjectNode arquivo = (ObjectNode) json.readTree(json.writeValueAsString(exportacao.exportar(jogo.getId())));

        assertThat(importadoComNivel(arquivo, 999)).containsExactly("Dá a vantagem Força de teste, nível 3");
        assertThat(importadoComNivel(arquivo, -3)).containsExactly("Dá a vantagem Força de teste, nível 1");
        assertThat(importadoComNivel(arquivo, null)).containsExactly("Dá a vantagem Força de teste, nível 1");

        arquivo.withArray("vantagens").forEach(v -> {
            if (v.path("nome").asString().equals("Força de teste")) {
                ((ObjectNode) v).put("tipoVantagem", "TITULO");
            }
        });
        assertThat(importadoComNivel(arquivo, 1)).isEmpty();
    }

    private List<String> importadoComNivel(ObjectNode arquivo, Integer nivel) throws Exception {
        arquivo.withArray("itens").forEach(i -> ((ObjectNode) i).withArray("efeitos").forEach(e -> {
            if (e.path("tipoEfeito").asString().equals("DA_VANTAGEM")) {
                ((ObjectNode) e).put("vantagemNivel", nivel);
            }
        }));
        Long vazio = jogoVazio();
        exportacao.importar(vazio, json.treeToValue(arquivo, ConfigImportRequest.class));
        sincronizar();
        return textos(vazio);
    }

    private VantagemConfig vantagem(String nome, TipoVantagem tipo, Boolean soDeItem) {
        return vantagemRepository.save(VantagemConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome(nome)
                .nivelMaximo(1).formulaCusto("2").tipoVantagem(tipo).soDeItem(soDeItem).build());
    }

    private Usuario jogadorDaFicha() {
        Usuario jogador = usuarioRepository.save(Usuario.builder().nome("Jogador")
                .email(UUID.randomUUID() + "@test.com").provider("google")
                .providerId(UUID.randomUUID().toString()).role("JOGADOR").build());
        participanteRepository.save(JogoParticipante.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        entityManager.find(Ficha.class, fichaId).setJogadorId(jogador.getId());
        sincronizar();
        autenticar(jogador, "ROLE_JOGADOR");
        return jogador;
    }

    private void conferirCopia(Long jogoId, List<String> esperado) {
        assertThat(textos(jogoId)).containsExactlyInAnyOrderElementsOf(esperado);
        assertThat(vantagemRepository.findByJogoIdOrderByOrdemExibicao(jogoId))
                .filteredOn(v -> v.getNome().equals("Força de teste"))
                .singleElement().satisfies(v -> assertThat(v.getSoDeItem()).isTrue());
    }

    private List<String> textos(Long jogoId) {
        return itemRepository.findByJogoIdOrderByOrdemExibicao(jogoId).stream()
                .filter(i -> i.getNome().equals("Anel comum"))
                .findFirst().orElseThrow().getEfeitos().stream()
                .map(TextoEfeitoItem::descrever)
                .toList();
    }

    private Long jogoVazio() {
        Jogo vazio = jogoRepository.save(Jogo.builder().nome("Vazio " + UUID.randomUUID()).jogoAtivo(false).build());
        participanteRepository.save(JogoParticipante.builder().jogo(vazio)
                .usuario(entityManager.getReference(Usuario.class, mestre.getId()))
                .role(RoleJogo.MESTRE).status(StatusParticipante.APROVADO).build());
        sincronizar();
        return vazio.getId();
    }

    private static ItemEfeitoRequest efeito(TipoItemEfeito tipo, Long vantagemId, Integer nivel, Long condicaoId,
                                            Long habilidadeId, String propria) {
        return new ItemEfeitoRequest(tipo, null, null, null, null, null, null, null, null, null, null,
                vantagemId, nivel, condicaoId, habilidadeId, propria, propria == null ? null : "2D8", null,
                propria == null ? null : 3);
    }

    private void autenticar(Usuario usuario, String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, List.of(new SimpleGrantedAuthority(role))));
    }

    private void recusa(Long itemId, FichaItemDadivaRequest pedido, String mensagem) {
        assertThatThrownBy(() -> dadivas.criar(fichaId, itemId, pedido))
                .isInstanceOf(ValidationException.class).hasMessage(mensagem);
    }

    private static FichaItemDadivaRequest daVantagem(VantagemConfig vantagem, Integer nivel) {
        return pedido(TipoItemEfeito.DA_VANTAGEM, vantagem.getId(), nivel, null, null, null);
    }

    private static FichaItemDadivaRequest pedido(TipoItemEfeito tipo, Long vantagemId, Integer nivel,
                                                 Long condicaoId, String habilidade, Integer custo) {
        return new FichaItemDadivaRequest(tipo, vantagemId, nivel, condicaoId, null, habilidade, null, null, custo);
    }

    private Long novaFicha(String nome) {
        return fichaService.criar(new CreateFichaRequest(jogo.getId(), nome, null, null, null, null, null, null,
                false)).getId();
    }

    private Long equipado(Long ficha, Long itemConfigId) {
        Long naFicha = itens.adicionarItem(ficha,
                new FichaItemAdicionarRequest(itemConfigId, 1, null, false), mestre.getId()).getId();
        itens.equiparItem(ficha, naFicha, mestre.getId());
        sincronizar();
        return naFicha;
    }

    private FichaItemResponse resposta(Long itemNaFicha) {
        return detalhes.responder(entityManager.find(FichaItem.class, itemNaFicha));
    }

    private List<FichaVantagemResponse> lista(Long ficha) {
        return controller.listarVantagens(ficha).getBody();
    }

    private FichaVantagemResponse unica(Long ficha) {
        assertThat(lista(ficha)).hasSize(1);
        return lista(ficha).getFirst();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
