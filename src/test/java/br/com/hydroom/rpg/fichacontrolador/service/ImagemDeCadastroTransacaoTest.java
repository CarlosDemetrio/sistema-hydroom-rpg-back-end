package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.model.ImagemDoCadastro;
import br.com.hydroom.rpg.fichacontrolador.model.ItemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Jogo;
import br.com.hydroom.rpg.fichacontrolador.model.Raca;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.repository.ConfiguracaoRacaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.ItemConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemConfigService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaConfiguracaoService;
import br.com.hydroom.rpg.fichacontrolador.service.imagens.ArmazenamentoImagens;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** Sem transação em volta do teste: o commit e o rollback são de verdade. */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties =
        "spring.datasource.url=jdbc:h2:mem:cadastro-tx;DB_CLOSE_DELAY=-1;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@DisplayName("Imagem de cadastro: arquivo e banco andam juntos")
class ImagemDeCadastroTransacaoTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 1};

    @Autowired private ImagemDeCadastroService service;
    @Autowired private RacaConfiguracaoService racaService;
    @Autowired private ItemConfigService itemService;
    @Autowired private ConfiguracaoRacaRepository racas;
    @Autowired private ItemConfigRepository itens;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacao;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService fichaItemService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private PlatformTransactionManager transacoes;
    @MockitoBean private ArmazenamentoImagens armazenamento;

    private Jogo jogo;
    private Long mestreId;
    private Raca raca;
    private ItemConfig item;

    @BeforeEach
    void cenario() {
        String id = UUID.randomUUID().toString();
        Usuario mestre = usuarioRepository.save(Usuario.builder()
                .nome("Mestre").email(id + "@test.com").provider("google").providerId(id).role("MESTRE").build());
        mestreId = mestre.getId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(mestre.getEmail(), "n/a", List.of()));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Cadastros " + id).build());
        raca = racas.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        // Item novo: os do jogo padrão estão no kit das classes e não podem ser excluídos
        ItemConfig modelo = itens.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        item = itemService.criar(ItemConfig.builder().jogo(jogo).nome("Lanterna de teste").raridade(modelo.getRaridade())
                .tipo(modelo.getTipo()).peso(modelo.getPeso()).nivelMinimo(1).build());
    }

    @AfterEach
    void sair() {
        SecurityContextHolder.clearContext();
    }

    private <T extends br.com.hydroom.rpg.fichacontrolador.model.BaseEntity
            & br.com.hydroom.rpg.fichacontrolador.model.ComImagem> ImagemDoCadastro por(Class<T> tipo, Long id) {
        var arquivo = new MockMultipartFile("arquivo", "a.png", "image/png", PNG);
        return service.por(tipo, id, arquivo, arquivo);
    }

    private void apagou(ImagemDoCadastro imagem) {
        verify(armazenamento).apagar(imagem.getChave());
        verify(armazenamento).apagar(imagem.getChaveMiniatura());
    }

    private ImagemDoCadastro daRaca(Long id) {
        return racas.findById(id).orElseThrow().getImagem();
    }

    /** A edição abre a transação e carrega o registro; a outra confirma no meio; a edição confirma depois. */
    private void comEdicaoAberta(Runnable edicao, Runnable outra) {
        var novaTransacao = new TransactionTemplate(transacoes);
        novaTransacao.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            edicao.run();
            novaTransacao.executeWithoutResult(e -> outra.run());
        });
    }

    private Raca edicaoDaRaca() {
        return Raca.builder().jogo(jogo).nome("Editada").ordemExibicao(raca.getOrdemExibicao()).build();
    }

    private ItemConfig edicaoDoItem() {
        return ItemConfig.builder().jogo(jogo).nome("Editado").raridade(item.getRaridade()).tipo(item.getTipo())
                .peso(item.getPeso()).nivelMinimo(1).ordemExibicao(item.getOrdemExibicao()).build();
    }

    @Test
    @DisplayName("Editar a raça não devolve a chave que a troca apagou")
    void edicaoDaRacaDuranteTroca() {
        por(Raca.class, raca.getId());
        ImagemDoCadastro[] nova = new ImagemDoCadastro[1];

        comEdicaoAberta(() -> racaService.atualizar(raca.getId(), edicaoDaRaca()),
                () -> nova[0] = por(Raca.class, raca.getId()));

        assertThat(daRaca(raca.getId())).isEqualTo(nova[0]);
        assertThat(racas.findById(raca.getId()).orElseThrow().getNome()).isEqualTo("Editada");
    }

    @Test
    @DisplayName("Editar a raça não devolve a chave que foi tirada")
    void edicaoDaRacaDuranteTirar() {
        por(Raca.class, raca.getId());

        comEdicaoAberta(() -> racaService.atualizar(raca.getId(), edicaoDaRaca()),
                () -> service.tirar(Raca.class, raca.getId()));

        assertThat(daRaca(raca.getId())).isNull();
        assertThat(racas.findById(raca.getId()).orElseThrow().getNome()).isEqualTo("Editada");
    }

    @Test
    @DisplayName("Editar o item não devolve a chave que a troca apagou")
    void edicaoDoItemDuranteTroca() {
        por(ItemConfig.class, item.getId());
        ImagemDoCadastro[] nova = new ImagemDoCadastro[1];

        comEdicaoAberta(() -> itemService.atualizar(item.getId(), edicaoDoItem()),
                () -> nova[0] = por(ItemConfig.class, item.getId()));

        ItemConfig salvo = itens.findById(item.getId()).orElseThrow();
        assertThat(salvo.getImagem()).isEqualTo(nova[0]);
        assertThat(salvo.getNome()).isEqualTo("Editado");
    }

    @Test
    @DisplayName("Editar o item não devolve a chave que foi tirada")
    void edicaoDoItemDuranteTirar() {
        por(ItemConfig.class, item.getId());

        comEdicaoAberta(() -> itemService.atualizar(item.getId(), edicaoDoItem()),
                () -> service.tirar(ItemConfig.class, item.getId()));

        ItemConfig salvo = itens.findById(item.getId()).orElseThrow();
        assertThat(salvo.getImagem()).isNull();
        assertThat(salvo.getNome()).isEqualTo("Editado");
    }

    @Test
    @DisplayName("Trocar apaga o antigo só depois do commit; desfeito, apaga o novo e mantém o antigo")
    void trocar() {
        ImagemDoCadastro antiga = por(Raca.class, raca.getId());
        ImagemDoCadastro[] nova = new ImagemDoCadastro[1];

        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            nova[0] = por(Raca.class, raca.getId());
            verify(armazenamento, never()).apagar(anyString());
            estado.setRollbackOnly();
        });
        apagou(nova[0]);
        verify(armazenamento, never()).apagar(antiga.getChave());
        assertThat(daRaca(raca.getId())).isEqualTo(antiga);

        new TransactionTemplate(transacoes).executeWithoutResult(estado -> {
            por(Raca.class, raca.getId());
            verify(armazenamento, never()).apagar(antiga.getChave());
        });
        apagou(antiga);
    }

    @Test
    @DisplayName("A cópia do jogo divide o arquivo: só some quando ninguém mais usa")
    void duplicado() {
        ImagemDoCadastro daRaca = por(Raca.class, raca.getId());
        ImagemDoCadastro doItem = por(ItemConfig.class, item.getId());

        Jogo copia = duplicacao.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID());

        Raca racaCopia = racas.findByJogoIdOrderByOrdemExibicao(copia.getId()).stream()
                .filter(r -> r.getNome().equals(raca.getNome())).findFirst().orElseThrow();
        ItemConfig itemCopia = itens.findByJogoIdOrderByOrdemExibicao(copia.getId()).stream()
                .filter(i -> i.getNome().equals(item.getNome())).findFirst().orElseThrow();
        assertThat(racaCopia.getImagem()).isEqualTo(daRaca);
        assertThat(itemCopia.getImagem()).isEqualTo(doItem);

        service.tirar(Raca.class, raca.getId());
        por(ItemConfig.class, item.getId());
        itemService.deletar(item.getId());
        verify(armazenamento, never()).apagar(daRaca.getChave());
        verify(armazenamento, never()).apagar(doItem.getChave());

        service.tirar(Raca.class, racaCopia.getId());
        service.tirar(ItemConfig.class, itemCopia.getId());
        apagou(daRaca);
        apagou(doItem);
    }

    @Test
    @DisplayName("Excluir e recriar com o mesmo nome volta sem imagem")
    void excluirERecriar() {
        Raca nova = racaService.criar(Raca.builder().jogo(jogo).nome("Passageira").build());
        ImagemDoCadastro daNova = por(Raca.class, nova.getId());
        racaService.deletar(nova.getId());
        apagou(daNova);
        Raca recriada = racaService.criar(Raca.builder().jogo(jogo).nome("Passageira").build());
        assertThat(recriada.getId()).isEqualTo(nova.getId());
        assertThat(daRaca(recriada.getId())).isNull();

        ImagemDoCadastro doItem = por(ItemConfig.class, item.getId());
        ItemConfig igual = ItemConfig.builder().jogo(jogo).nome(item.getNome()).raridade(item.getRaridade())
                .tipo(item.getTipo()).peso(item.getPeso()).nivelMinimo(1).build();
        itemService.deletar(item.getId());
        apagou(doItem);
        ItemConfig recriado = itemService.criar(igual);
        assertThat(recriado.getId()).isEqualTo(item.getId());
        assertThat(itens.findById(recriado.getId()).orElseThrow().getImagem()).isNull();
    }

    @Test
    @DisplayName("Exclusão recusada por uso mantém a imagem")
    void exclusaoRecusada() {
        ImagemDoCadastro daRaca = por(Raca.class, raca.getId());
        ImagemDoCadastro doItem = por(ItemConfig.class, item.getId());
        var ficha = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Goblin", null, raca.getId(), null,
                null, null, null, true));
        fichaItemService.adicionarItem(ficha.getId(),
                new br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest(item.getId(), 1, null, true),
                mestreId);

        assertThatThrownBy(() -> racaService.deletar(raca.getId())).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> itemService.deletar(item.getId())).isInstanceOf(ConflictException.class);

        verify(armazenamento, never()).apagar(anyString());
        assertThat(daRaca(raca.getId())).isEqualTo(daRaca);
        assertThat(itens.findById(item.getId()).orElseThrow().getImagem()).isEqualTo(doItem);
    }
}
