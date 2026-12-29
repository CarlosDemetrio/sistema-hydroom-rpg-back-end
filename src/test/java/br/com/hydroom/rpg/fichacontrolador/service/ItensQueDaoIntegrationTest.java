package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.controller.FichaController;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AtualizarRegrasJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CreateFichaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarCompanheiroRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.CriarJogoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemAdicionarRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ItemEfeitoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaVantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ItemEfeitoService;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AcoesSessaoRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.AvancarRodadaRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaCondicaoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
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

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Itens que dão vantagem, condição ou habilidade")
class ItensQueDaoIntegrationTest {

    @Autowired private JogoService jogoService;
    @Autowired private FichaService fichaService;
    @Autowired private FichaItemService itens;
    @Autowired private PassarEGastarItemService passar;
    @Autowired private ItemEfeitoService efeitos;
    @Autowired private FichaVantagemService vantagens;
    @Autowired private FichaController controller;
    @Autowired private FichaResumoService resumos;
    @Autowired private RegrasJogoService regras;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private BonusConfigRepository bonusRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private FichaBonusRepository fichaBonusRepository;
    @Autowired private RaridadeItemConfigRepository raridadeRepository;
    @Autowired private TipoItemConfigRepository tipoRepository;
    @Autowired private ItemConfigRepository itemRepository;
    @Autowired private FichaCondicaoService condicoes;
    @Autowired private FichaHabilidadeService habilidades;
    @Autowired private FichaVidaService vida;
    @Autowired private AvaliadorRequisitosItem requisitos;
    @Autowired private CondicaoConfigRepository condicaoRepository;
    @Autowired private HabilidadeConfigRepository habilidadeRepository;
    @Autowired private FichaItemRepository fichaItemRepository;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemConfiguracaoService vantagemCadastro;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.CondicaoConfiguracaoService condicaoCadastro;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.HabilidadeConfigService habilidadeCadastro;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.service.configuracao.VantagemEfeitoService vantagemEfeitos;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.mapper.configuracao.KitConfigMapper kitMapper;
    @Autowired private KitConfigRepository kitRepository;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.controller.FichaHabilidadeController habilidadeController;
    @Autowired private EntityManager entityManager;

    private Usuario mestre;
    private Jogo jogo;
    private Long fichaId;
    private BonusConfig bba;
    private VantagemConfig forca;

    @BeforeEach
    void montar() {
        String id = UUID.randomUUID().toString();
        mestre = usuarioRepository.save(Usuario.builder().nome("Mestre").email(id + "@test.com")
                .provider("google").providerId(id).role("MESTRE").build());
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                mestre.getEmail(), null, List.of(new SimpleGrantedAuthority("ROLE_MESTRE"))));
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Itens que dão " + id).build());
        bba = bonusRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst();
        forca = vantagem("Força de teste", TipoVantagem.VANTAGEM, 5);
        fichaId = novaFicha("Herói", false);
        sincronizar();
    }

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Equipar empresta a vantagem, soma o bônus e nada é gravado; tirar volta tudo")
    void equiparEmprestaETirarVolta() {
        int antes = totalDoBonus(fichaId);
        int pontos = pontos();
        Long anel = item("Anel de teste", daVantagem(forca, 2));

        equipar(fichaId, anel);

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
        FichaVantagemResponse linha = unica(fichaId);
        assertThat(linha.id()).isEqualTo(-forca.getId());
        assertThat(linha.pelosItens()).containsExactly("Anel de teste");
        assertThat(linha.nivelAtual()).isEqualTo(2);
        assertThat(linha.nivelComprado()).isNull();
        assertThat(linha.custoPago()).isZero();
        assertThat(linha.custoProximoNivel()).isNull();
        assertThat(linha.origem()).isNull();
        assertThat(linha.concedidaPor()).isNull();
        assertThat(resumos.getResumoComOrigens(fichaId).origens().toString()).contains("Força de teste · Anel de teste");
        assertThat(pontos()).isEqualTo(pontos);
        assertThat(linhasGravadas()).isZero();

        desequipar(fichaId, anel);

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);
        assertThat(lista(fichaId)).isEmpty();
        assertThat(pontos()).isEqualTo(pontos);
    }

    @Test
    @DisplayName("Comprada em nível menor vale o do item sem gravar; ao tirar volta ao comprado")
    void elevadaNaoEGravada() {
        int antes = totalDoBonus(fichaId);
        comprada(1, 7);
        Long anel = item("Anel de teste", daVantagem(forca, 3));
        int pontos = pontos();

        equipar(fichaId, anel);
        fichaService.recalcularFicha(fichaId);
        sincronizar();

        FichaVantagemResponse linha = unica(fichaId);
        sincronizar();
        assertThat(linha.id()).isPositive();
        assertThat(linha.nivelAtual()).isEqualTo(3);
        assertThat(linha.nivelComprado()).isEqualTo(1);
        assertThat(linha.custoPago()).isEqualTo(7);
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 3);
        assertThat(nivelGravado()).isEqualTo(1);
        assertThat(pontos()).isEqualTo(pontos);

        desequipar(fichaId, anel);

        assertThat(unica(fichaId)).satisfies(l -> {
            assertThat(l.nivelAtual()).isEqualTo(1);
            assertThat(l.custoPago()).isEqualTo(7);
            assertThat(l.pelosItens()).isEmpty();
        });
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 1);
    }

    @Test
    @DisplayName("Comprada em nível maior que o do item continua como está")
    void compradaMaiorFica() {
        comprada(4, 8);
        equipar(fichaId, item("Anel de teste", daVantagem(forca, 2)));

        assertThat(unica(fichaId)).satisfies(l -> {
            assertThat(l.nivelAtual()).isEqualTo(4);
            assertThat(l.nivelComprado()).isEqualTo(4);
            assertThat(l.pelosItens()).isEmpty();
        });
    }

    @Test
    @DisplayName("Dois itens: uma vez, no maior nível, com os dois nomes; o máximo que baixou vale")
    void doisItens() {
        int antes = totalDoBonus(fichaId);
        Long anel = item("Anel", daVantagem(forca, 2));
        Long botas = item("Botas", daVantagem(forca, 4));
        equipar(fichaId, anel);
        equipar(fichaId, botas);

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 4);
        assertThat(unica(fichaId).pelosItens()).containsExactly("Anel", "Botas");

        VantagemConfig config = entityManager.find(VantagemConfig.class, forca.getId());
        config.setNivelMaximo(3);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        assertThat(unica(fichaId).nivelAtual()).isEqualTo(3);

        desequipar(fichaId, botas);
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
        assertThat(unica(fichaId).pelosItens()).containsExactly("Anel");
    }

    @Test
    @DisplayName("O que vem do item não se sobe, não se baixa e não se revoga")
    void semBotoesPelaFicha() {
        equipar(fichaId, item("Anel", daVantagem(forca, 2)));
        Long emprestada = -forca.getId();

        for (Runnable acao : List.<Runnable>of(() -> vantagens.aumentarNivel(fichaId, emprestada),
                () -> vantagens.baixarNivel(fichaId, emprestada),
                () -> vantagens.revogarVantagem(fichaId, emprestada))) {
            assertThatThrownBy(acao::run).isInstanceOf(ValidationException.class)
                    .hasMessage("Isso vem do item. Desequipe para tirar.");
        }
    }

    @Test
    @DisplayName("Item apagado, passado ou quebrado deixa de emprestar; sem desgaste, o quebrado vale")
    void somemComOItem() {
        int antes = totalDoBonus(fichaId);
        Long outra = novaFicha("Outro", false);
        Long passado = item("Passado", daVantagem(forca, 2));
        Long passadoNaFicha = equipar(fichaId, passado);
        passar.transferir(fichaId, passadoNaFicha, outra, 1, mestre.getId());
        sincronizar();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);
        assertThat(lista(fichaId)).isEmpty();

        Long apagado = equipar(fichaId, item("Apagado", daVantagem(forca, 2)));
        itens.removerItem(fichaId, apagado, mestre.getId());
        sincronizar();
        assertThat(lista(fichaId)).isEmpty();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);

        Long quebrado = equipar(fichaId, item("Quebrado", daVantagem(forca, 2)));
        entityManager.find(FichaItem.class, quebrado).setDuracaoAtual(0);
        fichaService.recalcularFicha(fichaId);
        sincronizar();
        assertThat(lista(fichaId)).isEmpty();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);

        desligar(ParteDoJogo.DURABILIDADE);
        assertThat(lista(fichaId)).hasSize(1);
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
    }

    @Test
    @DisplayName("Parte desligada cala o emprestado e recusa efeito novo; religar devolve")
    void parteDesligada() {
        int antes = totalDoBonus(fichaId);
        Long anel = item("Anel", daVantagem(forca, 2));
        equipar(fichaId, anel);
        assertThat(regras.efeito(jogo.getId(), ParteDoJogo.ITENS_QUE_DAO).personagens()).isEqualTo(1);

        desligar(ParteDoJogo.ITENS_QUE_DAO);

        assertThat(lista(fichaId)).isEmpty();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);
        VantagemConfig outra = vantagem("Outra", TipoVantagem.VANTAGEM, 5);
        assertThatThrownBy(() -> efeitos.adicionarEfeito(anel, daVantagem(outra, 1)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Itens que dão vantagem, condição ou habilidade estão desligados neste jogo.");
        Long efeito = efeitos.listarEfeitos(anel).getFirst().getId();
        efeitos.atualizarEfeito(anel, efeito, daVantagem(forca, 3));

        regras.atualizar(jogo.getId(),
                new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.ITENS_QUE_DAO, true), null));
        sincronizar();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 3);
    }

    @Test
    @DisplayName("NPC e companheiro recebem vantagem e habilidade como o personagem")
    void npcECompanheiro() {
        Long npc = novaFicha("Goblin", true);
        entityManager.find(Ficha.class, fichaId).setStatus(FichaStatus.ATIVA);
        sincronizar();
        Long companheiro = fichaService.criarCompanheiro(fichaId,
                new CriarCompanheiroRequest("Lobo", "Animal", null, null)).getId();
        sincronizar();
        Long anel = item("Anel", daVantagem(forca, 2));
        Long luva = item("Luva", new ItemEfeitoRequest(TipoItemEfeito.DA_HABILIDADE, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, "Punho", null, null, null));

        for (Long ficha : List.of(npc, companheiro)) {
            int antes = totalDoBonus(ficha);
            equipar(ficha, anel);
            equipar(ficha, luva);

            assertThat(totalDoBonus(ficha)).isEqualTo(antes + 2);
            assertThat(unica(ficha).pelosItens()).containsExactly("Anel");
            assertThat(habilidades.listar(ficha)).extracting(FichaHabilidade::nomeVigente).containsExactly("Punho");
        }
    }

    @Test
    @DisplayName("Gasto até acabar, o item deixa de emprestar")
    void gastoAteAcabar() {
        Long pocao = item("Poção", daVantagem(forca, 1));
        entityManager.find(ItemConfig.class, pocao).setTipo(tipoRepository
                .findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(t -> t.getCategoria() == CategoriaItem.CONSUMIVEL).findFirst().orElseThrow());
        sincronizar();
        entityManager.find(Ficha.class, fichaId).setStatus(FichaStatus.ATIVA);
        sincronizar();
        Long naFicha = equipar(fichaId, pocao);
        assertThat(lista(fichaId)).hasSize(1);

        passar.gastar(fichaId, naFicha, 1, UUID.randomUUID().toString(), mestre.getId());
        sincronizar();

        assertThat(lista(fichaId)).isEmpty();
    }

    @Test
    @DisplayName("Cadastro do efeito: alvo do jogo, nível na faixa, sem título e sem repetir")
    void cadastroDaVantagem() {
        Long anel = item("Anel", daVantagem(forca, 2));
        VantagemConfig titulo = vantagem("Título de teste", TipoVantagem.TITULO, 1);

        recusa(anel, daVantagem(null, 1), "Escolha a vantagem que o item dá.");
        recusa(anel, daVantagem(forca, 6), "O nível vai de 1 a 5.");
        recusa(anel, daVantagem(forca, null), "O nível vai de 1 a 5.");
        recusa(anel, daVantagem(titulo, 1), "Título não pode vir de item.");
        recusa(anel, daVantagem(forca, 1), "Este item já dá isso.");
        recusa(anel, da(TipoItemEfeito.DA_CONDICAO, null, null, null, null, null),
                "Escolha a condição que o item dá.");
        recusa(anel, da(TipoItemEfeito.DA_HABILIDADE, null, null, null, null, null),
                "Escolha uma habilidade da lista ou escreva uma só deste item.");
        recusa(anel, da(TipoItemEfeito.DA_HABILIDADE, null, null, null, "Punho", -1),
                "O custo de essência não pode ser negativo.");

        Jogo outro = jogoService.criarJogo(CriarJogoRequest.builder().nome("Outro " + UUID.randomUUID()).build());
        VantagemConfig deOutro = vantagemRepository.save(VantagemConfig.builder().jogo(outro).nome("De fora")
                .nivelMaximo(3).formulaCusto("2").build());
        assertThatThrownBy(() -> efeitos.adicionarEfeito(anel, daVantagem(deOutro, 1)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Habilidade escrita só no item: texto pronto, sem as partes vazias, e trocar de tipo limpa")
    void habilidadeSoDoItem() {
        Long luva = item("Luva", new ItemEfeitoRequest(TipoItemEfeito.DA_HABILIDADE, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, "Punho de Pedra", "2D8", null, 3));
        ItemEfeito efeito = efeitos.listarEfeitos(luva).getFirst();
        assertThat(TextoEfeitoItem.descrever(efeito))
                .isEqualTo("Dá a habilidade Punho de Pedra: 2D8, 3 de essência");

        efeitos.atualizarEfeito(luva, efeito.getId(), daVantagem(forca, 2));
        sincronizar();
        ItemEfeito trocado = efeitos.listarEfeitos(luva).getFirst();
        assertThat(trocado.dadivaOuVazia().getHabilidadeNome()).isNull();
        assertThat(TextoEfeitoItem.descrever(trocado)).isEqualTo("Dá a vantagem Força de teste, nível 2");
    }

    @Test
    @DisplayName("Condição entra uma vez, mesmo posta à mão, e não sai no descanso nem na rodada")
    void condicao() {
        entityManager.find(Ficha.class, fichaId).setStatus(FichaStatus.ATIVA);
        sincronizar();
        CondicaoConfig furia = condicao("Fúria de teste", 4);
        int antes = totalDoBonus(fichaId);
        Long anel = item("Anel", daCondicao(furia));
        equipar(fichaId, anel);

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 3);
        assertThat(condicoes.listar(fichaId)).singleElement().satisfies(c -> {
            assertThat(c.id()).isEqualTo(-furia.getId());
            assertThat(c.pelosItens()).containsExactly("Anel");
            assertThat(c.podeRemover()).isFalse();
            assertThat(c.rodadasRestantes()).isNull();
        });
        assertThat(condicoes.ativas(jogo.getId())).singleElement()
                .satisfies(a -> assertThat(a.condicoes()).hasSize(1));
        assertThatThrownBy(() -> condicoes.retirar(fichaId, -furia.getId()))
                .isInstanceOf(ValidationException.class).hasMessage("Isso vem do item. Desequipe para tirar.");

        condicoes.aplicar(fichaId, new br.com.hydroom.rpg.fichacontrolador.dto.request.AplicarCondicaoRequest(
                furia.getId(), null, null));
        sincronizar();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 3);
        FichaCondicaoResponse posta = condicoes.listar(fichaId).getFirst();
        assertThat(condicoes.listar(fichaId)).hasSize(1);
        assertThat(posta.id()).isPositive();
        assertThat(posta.pelosItens()).containsExactly("Anel");

        condicoes.retirar(fichaId, posta.id());
        sincronizar();
        assertThat(condicoes.listar(fichaId)).singleElement()
                .satisfies(c -> assertThat(c.id()).isNegative());

        assertThat(condicoes.avancarRodada(jogo.getId(), new AvancarRodadaRequest("rodada-1234", List.of(fichaId)))
                .getFirst().avisos()).containsExactly("Fúria de teste: 4 de dano");
        vida.aplicarAcoes(fichaId, List.of(acao(AcoesSessaoRequest.TipoAcaoSessao.RESTAURAR, null)));
        sincronizar();
        assertThat(condicoes.listar(fichaId)).hasSize(1);
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 3);

        desequipar(fichaId, anel);
        assertThat(condicoes.listar(fichaId)).isEmpty();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Habilidade da lista e só do item aparecem, gastam essência e são recusadas sem o item")
    void habilidade() {
        HabilidadeConfig salto = habilidadeRepository.save(HabilidadeConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .nome("Salto de teste").custoEssencia(2).build());
        Long botas = item("Botas", new ItemEfeitoRequest(TipoItemEfeito.DA_HABILIDADE, null, null, null, null, null,
                null, null, null, null, null, null, null, null, salto.getId(), null, null, null, null));
        Long luva = item("Luva", new ItemEfeitoRequest(TipoItemEfeito.DA_HABILIDADE, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, "Punho de Pedra", "2D8", null, 1));
        equipar(fichaId, botas);
        equipar(fichaId, luva);
        fichaService.recalcularFicha(fichaId);
        sincronizar();

        List<FichaHabilidade> lista = habilidades.listar(fichaId);
        assertThat(lista).extracting(FichaHabilidade::nomeVigente)
                .containsExactlyInAnyOrder("Salto de teste", "Punho de Pedra");
        assertThat(lista).allSatisfy(h -> assertThat(h.getId()).isNegative());
        assertThat(vida.getEstadoCombate(fichaId).habilidades()).hasSize(2);
        Long punho = lista.stream().filter(h -> h.nomeVigente().equals("Punho de Pedra")).findFirst()
                .orElseThrow().getId();
        assertThatThrownBy(() -> habilidades.remover(fichaId, punho))
                .isInstanceOf(ValidationException.class);

        int tinha = vida.getEstadoCombate(fichaId).essenciaAtual();
        vida.aplicarAcoes(fichaId, List.of(acao(AcoesSessaoRequest.TipoAcaoSessao.HABILIDADE, punho)));
        sincronizar();
        assertThat(vida.getEstadoCombate(fichaId).essenciaAtual()).isEqualTo(tinha - 1);

        desequipar(fichaId, luva);
        assertThat(vida.aplicarAcoes(fichaId, List.of(acao(AcoesSessaoRequest.TipoAcaoSessao.HABILIDADE, punho))).toString())
                .contains("Essa habilidade não está mais na ficha.");
        assertThat(habilidades.listar(fichaId)).hasSize(1);

        desligar(ParteDoJogo.HABILIDADES);
        assertThat(habilidades.listar(fichaId)).isEmpty();
    }

    @Test
    @DisplayName("O emprestado não cumpre requisito, nem do próprio item que o empresta")
    void naoCumpreRequisito() {
        int antes = totalDoBonus(fichaId);
        Long anel = item("Anel", daVantagem(forca, 2));
        // Equipado antes de ganhar os requisitos: a ficha não os cumpriria
        equipar(fichaId, anel);
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
        ItemConfig exigente = entityManager.find(ItemConfig.class, anel);
        entityManager.persist(ItemRequisito.builder().itemConfig(exigente).tipo(TipoRequisito.BONUS)
                .alvo(bba.getNome()).valorMinimo(antes + 1).build());
        entityManager.persist(ItemRequisito.builder().itemConfig(exigente).tipo(TipoRequisito.VANTAGEM)
                .alvo(forca.getNome()).valorMinimo(1).build());
        sincronizar();

        Ficha ficha = entityManager.find(Ficha.class, fichaId);
        List<FichaItem> naFicha = fichaItemRepository.findByFichaId(fichaId);
        ItemConfig config = entityManager.find(ItemConfig.class, anel);
        assertThat(requisitos.situacao(ficha, naFicha).motivos(config)).hasSize(2);
        // Sem descontar, o bônus emprestado cumpre; a vantagem emprestada nunca
        assertThat(requisitos.situacao(ficha, List.of()).motivos(config)).hasSize(1);
    }

    @Test
    @DisplayName("Vantagem só por item: fora da loja do jogador; o Mestre dá e sobe de graça")
    void soPorItem() {
        Usuario jogador = usuarioRepository.save(Usuario.builder().nome("Jogador")
                .email(UUID.randomUUID() + "@test.com").provider("google").providerId(UUID.randomUUID().toString())
                .role("JOGADOR").build());
        participanteRepository.save(JogoParticipante.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        entityManager.find(VantagemConfig.class, forca.getId()).setSoDeItem(true);
        entityManager.find(Ficha.class, fichaId).setJogadorId(jogador.getId());
        sincronizar();

        autenticar(jogador, "ROLE_JOGADOR");
        assertThat(vantagens.listarDisponiveis(fichaId)).noneMatch(v -> v.vantagemConfigId().equals(forca.getId()));
        assertThatThrownBy(() -> vantagens.comprar(fichaId, forca.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Esta vantagem só vem de um item ou do Mestre.");

        autenticar(mestre, "ROLE_MESTRE");
        assertThat(vantagens.listarDisponiveis(fichaId)).anyMatch(v -> v.vantagemConfigId().equals(forca.getId()));
        int pontos = pontos();
        FichaVantagem dada = vantagens.comprar(fichaId, forca.getId());
        sincronizar();
        assertThat(dada.getCustoPago()).isZero();
        assertThat(dada.getOrigem()).isEqualTo(OrigemVantagem.MESTRE);
        vantagens.aumentarNivel(fichaId, dada.getId());
        sincronizar();
        assertThat(unica(fichaId).nivelAtual()).isEqualTo(2);
        assertThat(unica(fichaId).custoPago()).isZero();
        assertThat(pontos()).isEqualTo(pontos);

        autenticar(jogador, "ROLE_JOGADOR");
        assertThatThrownBy(() -> vantagens.aumentarNivel(fichaId, dada.getId()))
                .hasMessage("Esta vantagem só vem de um item ou do Mestre.");
    }

    @Test
    @DisplayName("Apagar do cadastro o que um item dá é recusado, dizendo o item")
    void emUso() {
        CondicaoConfig furia = condicao("Fúria de teste", null);
        HabilidadeConfig salto = habilidadeRepository.save(HabilidadeConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome("Salto de teste").build());
        item("Anel", daVantagem(forca, 1));
        item("Elmo", daCondicao(furia));
        item("Botas", new ItemEfeitoRequest(TipoItemEfeito.DA_HABILIDADE, null, null, null, null, null,
                null, null, null, null, null, null, null, null, salto.getId(), null, null, null, null));

        assertThatThrownBy(() -> vantagemCadastro.deletar(forca.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("item (como efeito) (Anel)");
        assertThatThrownBy(() -> condicaoCadastro.deletar(furia.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("item (como efeito) (Elmo)");
        assertThatThrownBy(() -> habilidadeCadastro.deletar(salto.getId()))
                .isInstanceOf(ConflictException.class).hasMessageContaining("item (como efeito) (Botas)");
    }

    @Test
    @DisplayName("Mudar o efeito da vantagem no cadastro alcança quem só a tem por item")
    void mudarOCadastroRecalcula() {
        int antes = totalDoBonus(fichaId);
        equipar(fichaId, item("Anel", daVantagem(forca, 2)));
        Long efeito = entityManager.find(VantagemConfig.class, forca.getId()).getEfeitos().getFirst().getId();
        sincronizar();

        vantagemEfeitos.deletar(efeito, forca.getId(), jogo.getId());
        sincronizar();

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Mudar o nível máximo no cadastro recalcula quem tem a vantagem pelo item")
    void maximoNoCadastroRecalcula() {
        int antes = totalDoBonus(fichaId);
        equipar(fichaId, item("Anel", daVantagem(forca, 4)));
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 4);

        mudarVantagem(v -> v.setNivelMaximo(2));

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
    }

    @Test
    @DisplayName("Mudar o tipo recalcula; virar Título é recusado enquanto um item der a vantagem")
    void tipoNoCadastro() {
        item("Anel", daVantagem(forca, 2));

        assertThatThrownBy(() -> mudarVantagem(v -> v.setTipoVantagem(TipoVantagem.TITULO)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("'Força de teste' é dada por um item: tire do item antes de mudar para Título");

        int antes = totalDoBonus(fichaId);
        equipar(fichaId, item("Botas", daVantagem(forca, 2)));
        // Total velho de propósito: só um recálculo o acerta
        entityManager.createQuery("update FichaBonus b set b.total = 999 where b.ficha.id = :f")
                .setParameter("f", fichaId).executeUpdate();
        sincronizar();

        mudarVantagem(v -> v.setTipoVantagem(TipoVantagem.INSOLITUS));

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
    }

    @Test
    @DisplayName("Comprar, subir e baixar com o item equipado respondem o que vale, sem gravar o do item")
    void respostaDeUmaSo() {
        equipar(fichaId, item("ItemElev", daVantagem(forca, 3)));

        var comprou = controller.comprarVantagem(fichaId,
                new br.com.hydroom.rpg.fichacontrolador.dto.request.ComprarVantagemRequest(forca.getId())).getBody();
        sincronizar();
        assertThat(comprou.nivelAtual()).isEqualTo(3);
        assertThat(comprou.nivelComprado()).isEqualTo(1);
        assertThat(comprou.pelosItens()).containsExactly("ItemElev");

        var subiu = controller.aumentarNivelVantagem(fichaId, comprou.id()).getBody();
        sincronizar();
        assertThat(subiu.nivelAtual()).isEqualTo(3);
        assertThat(subiu.nivelComprado()).isEqualTo(2);
        assertThat(nivelGravado()).isEqualTo(2);

        var baixou = controller.baixarNivelVantagem(fichaId, comprou.id()).getBody();
        sincronizar();
        assertThat(baixou.nivelAtual()).isEqualTo(3);
        assertThat(baixou.nivelComprado()).isEqualTo(1);
        assertThat(nivelGravado()).isEqualTo(1);
    }

    @Test
    @DisplayName("Jogador não pega sozinho item nem kit que dê Insólitus ou vantagem só por item")
    void soOMestreEntrega() {
        Usuario jogador = jogadorDaFicha();
        VantagemConfig soDeItem = vantagem("Só de item", TipoVantagem.VANTAGEM, 3);
        entityManager.find(VantagemConfig.class, soDeItem.getId()).setSoDeItem(true);
        List<Long> segredos = List.of(
                item("Anel secreto", daVantagem(vantagem("Segredo", TipoVantagem.INSOLITUS, 1), 1)),
                item("Anel raro", daVantagem(soDeItem, 1)));
        Long comum = item("Anel comum", daVantagem(forca, 1));
        Long kitSecreto = kit("Kit secreto", segredos.getFirst(), comum);
        Long kitComum = kit("Kit comum", comum);

        assertThat(kitMapper.toResponse(kitRepository.findById(kitSecreto).orElseThrow()).jogadorPodeAbrir())
                .isFalse();
        assertThat(kitMapper.toResponse(kitRepository.findById(kitComum).orElseThrow()).jogadorPodeAbrir())
                .isTrue();

        // À vista do jogador: escondidos, respondem como o que não existe
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, true, null));
        autenticar(jogador, "ROLE_JOGADOR");
        for (Long segredo : segredos) {
            assertThatThrownBy(() -> itens.adicionarItem(fichaId,
                    new FichaItemAdicionarRequest(segredo, 1, null, false), jogador.getId()))
                    .isInstanceOf(ForbiddenException.class).hasMessage("Só o Mestre entrega este item.");
        }
        assertThatThrownBy(() -> itens.adicionarKit(fichaId, kitSecreto, jogador.getId()))
                .isInstanceOf(ForbiddenException.class).hasMessage("Só o Mestre pode entregar este kit.");
        assertThat(fichaItemRepository.findByFichaId(fichaId)).isEmpty();
        itens.adicionarItem(fichaId, new FichaItemAdicionarRequest(comum, 1, null, false), jogador.getId());

        autenticar(mestre, "ROLE_MESTRE");
        itens.adicionarItem(fichaId, new FichaItemAdicionarRequest(segredos.getFirst(), 1, null, false),
                mestre.getId());
        itens.adicionarKit(fichaId, kitSecreto, mestre.getId());
    }

    @Test
    @DisplayName("Habilidades em lote devolvem também as dos itens")
    void loteTrazAsDosItens() {
        equipar(fichaId, item("Anel", da(TipoItemEfeito.DA_HABILIDADE, null, null, null, "Golpe do anel", 1)));

        var depois = habilidades.porEmLote(fichaId,
                new br.com.hydroom.rpg.fichacontrolador.dto.request.HabilidadesEmLoteRequest(
                        List.of(), List.of(), false));

        assertThat(depois).extracting(FichaHabilidade::getNome).containsExactly("Golpe do anel");
    }

    @Test
    @DisplayName("Pôr uma habilidade que o item já dá responde com o nome do item")
    void umaSoDizOItem() {
        HabilidadeConfig salto = habilidadeRepository.save(HabilidadeConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome("Salto de teste").build());
        equipar(fichaId, item("Botas", new ItemEfeitoRequest(TipoItemEfeito.DA_HABILIDADE, null, null, null, null,
                null, null, null, null, null, null, null, null, null, salto.getId(), null, null, null, null)));

        var posta = habilidadeController.adicionar(fichaId,
                new br.com.hydroom.rpg.fichacontrolador.dto.request.FichaHabilidadeRequest(
                        salto.getId(), null, null, null, null)).getBody();

        assertThat(posta.pelosItens()).containsExactly("Botas");
    }

    @Test
    @DisplayName("Consertar item equipado devolve o que ele empresta")
    void consertarRecalcula() {
        int antes = totalDoBonus(fichaId);
        Long anel = item("Anel", daVantagem(forca, 2));
        entityManager.find(ItemConfig.class, anel).setDuracaoPadrao(5);
        sincronizar();
        desligar(ParteDoJogo.DURABILIDADE);
        Long naFicha = equipar(fichaId, anel);
        entityManager.find(FichaItem.class, naFicha).setDuracaoAtual(0);
        sincronizar();
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(Map.of(ParteDoJogo.DURABILIDADE, true), null));
        sincronizar();
        assertThat(totalDoBonus(fichaId)).isEqualTo(antes);

        itens.decrementarDurabilidade(fichaId, naFicha,
                new br.com.hydroom.rpg.fichacontrolador.dto.request.FichaItemDuracaoRequest(0, true), mestre.getId());
        sincronizar();

        assertThat(totalDoBonus(fichaId)).isEqualTo(antes + 2);
    }

    // ===== apoio =====

    private void mudarVantagem(java.util.function.Consumer<VantagemConfig> mudanca) {
        VantagemConfig config = vantagemCadastro.buscarPorId(forca.getId());
        mudanca.accept(config);
        vantagemCadastro.atualizar(forca.getId(), config);
        sincronizar();
    }

    private Usuario jogadorDaFicha() {
        Usuario jogador = usuarioRepository.save(Usuario.builder().nome("Jogador")
                .email(UUID.randomUUID() + "@test.com").provider("google").providerId(UUID.randomUUID().toString())
                .role("JOGADOR").build());
        participanteRepository.save(JogoParticipante.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        entityManager.find(Ficha.class, fichaId).setJogadorId(jogador.getId());
        sincronizar();
        return jogador;
    }

    private Long kit(String nome, Long... itemIds) {
        KitConfig kit = KitConfig.builder().jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome(nome)
                .pecas(new java.util.ArrayList<>()).build();
        for (int i = 0; i < itemIds.length; i++) {
            kit.getPecas().add(KitItem.builder().kit(kit)
                    .itemConfig(entityManager.getReference(ItemConfig.class, itemIds[i]))
                    .quantidade(1).ordem(i + 1).build());
        }
        Long id = kitRepository.save(kit).getId();
        sincronizar();
        return id;
    }

    private void autenticar(Usuario usuario, String role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                usuario.getEmail(), null, List.of(new SimpleGrantedAuthority(role))));
    }

    private CondicaoConfig condicao(String nome, Integer dano) {
        CondicaoConfig condicao = condicaoRepository.save(CondicaoConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId())).nome(nome).cor("#333333")
                .duracaoTipo(DuracaoCondicao.ATE_RETIRAR).danoPorRodada(dano)
                .efeitos(new java.util.ArrayList<>(List.of(new EfeitoAlvo(AlvoEfeito.BONUS, bba.getId(), 3))))
                .build());
        sincronizar();
        return condicao;
    }

    private static ItemEfeitoRequest daCondicao(CondicaoConfig condicao) {
        return da(TipoItemEfeito.DA_CONDICAO, null, null, condicao.getId(), null, null);
    }

    private static AcoesSessaoRequest.AcaoSessaoRequest acao(AcoesSessaoRequest.TipoAcaoSessao tipo, Long habilidadeId) {
        return new AcoesSessaoRequest.AcaoSessaoRequest(UUID.randomUUID().toString(), tipo, null, null, null, null,
                habilidadeId);
    }

    private void recusa(Long itemId, ItemEfeitoRequest pedido, String mensagem) {
        assertThatThrownBy(() -> efeitos.adicionarEfeito(itemId, pedido))
                .isInstanceOf(ValidationException.class).hasMessage(mensagem);
    }

    private static ItemEfeitoRequest daVantagem(VantagemConfig vantagem, Integer nivel) {
        return da(TipoItemEfeito.DA_VANTAGEM, vantagem == null ? null : vantagem.getId(), nivel, null, null, null);
    }

    private static ItemEfeitoRequest da(TipoItemEfeito tipo, Long vantagemId, Integer nivel, Long condicaoId,
                                        String habilidade, Integer custo) {
        return new ItemEfeitoRequest(tipo, null, null, null, null, null, null, null, null, null, null,
                vantagemId, nivel, condicaoId, null, habilidade, null, null, custo);
    }

    private VantagemConfig vantagem(String nome, TipoVantagem tipo, int maximo) {
        VantagemConfig config = vantagemRepository.save(VantagemConfig.builder().jogo(jogo).nome(nome)
                .nivelMaximo(maximo).formulaCusto("2").tipoVantagem(tipo).build());
        VantagemEfeito efeito = VantagemEfeito.builder().vantagemConfig(config).tipoEfeito(TipoEfeito.BONUS_DERIVADO)
                .bonusAlvo(bba).valorPorNivel(BigDecimal.ONE).build();
        entityManager.persist(efeito);
        config.getEfeitos().add(efeito);
        return config;
    }

    private Long novaFicha(String nome, boolean npc) {
        return fichaService.criar(new CreateFichaRequest(jogo.getId(), nome, null, null, null, null, null, null,
                npc)).getId();
    }

    private Long item(String nome, ItemEfeitoRequest efeito) {
        ItemConfig item = itemRepository.save(ItemConfig.builder()
                .jogo(entityManager.getReference(Jogo.class, jogo.getId()))
                .nome(nome)
                .raridade(raridadeRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .tipo(tipoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).getFirst())
                .peso(BigDecimal.ONE)
                .ordemExibicao(1)
                .build());
        efeitos.adicionarEfeito(item.getId(), efeito);
        sincronizar();
        return item.getId();
    }

    /** Devolve o id do item na ficha. */
    private Long equipar(Long ficha, Long itemConfigId) {
        Long naFicha = itens.adicionarItem(ficha,
                new FichaItemAdicionarRequest(itemConfigId, 1, null, false), mestre.getId()).getId();
        itens.equiparItem(ficha, naFicha, mestre.getId());
        sincronizar();
        return naFicha;
    }

    private void desequipar(Long ficha, Long itemConfigId) {
        Long naFicha = itens.listarItens(ficha, mestre.getId()).stream()
                .filter(i -> i.getItemConfig().getId().equals(itemConfigId)).findFirst().orElseThrow().getId();
        itens.desequiparItem(ficha, naFicha, mestre.getId());
        sincronizar();
    }

    private void comprada(int nivel, int custo) {
        fichaVantagemRepository.save(FichaVantagem.builder()
                .ficha(entityManager.getReference(Ficha.class, fichaId))
                .vantagemConfig(entityManager.getReference(VantagemConfig.class, forca.getId()))
                .nivelAtual(nivel).custoPago(custo).build());
        sincronizar();
        fichaService.recalcularFicha(fichaId);
        sincronizar();
    }

    private List<FichaVantagemResponse> lista(Long ficha) {
        return controller.listarVantagens(ficha).getBody();
    }

    private FichaVantagemResponse unica(Long ficha) {
        List<FichaVantagemResponse> lista = lista(ficha);
        assertThat(lista).hasSize(1);
        return lista.getFirst();
    }

    private int totalDoBonus(Long ficha) {
        return fichaBonusRepository.findByFichaIdWithConfig(ficha).stream()
                .filter(b -> b.getBonusConfig().getId().equals(bba.getId()))
                .findFirst().orElseThrow().getTotal();
    }

    private int pontos() {
        return resumos.getResumo(fichaId).pontosVantagemDisponiveis();
    }

    private long linhasGravadas() {
        return ((Number) entityManager.createNativeQuery("select count(*) from ficha_vantagens where ficha_id = :f")
                .setParameter("f", fichaId).getSingleResult()).longValue();
    }

    private int nivelGravado() {
        return ((Number) entityManager.createNativeQuery("select nivel_atual from ficha_vantagens where ficha_id = :f")
                .setParameter("f", fichaId).getSingleResult()).intValue();
    }

    private void desligar(ParteDoJogo parte) {
        regras.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(Map.of(parte, false), null));
        sincronizar();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
