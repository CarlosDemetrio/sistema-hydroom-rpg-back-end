package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.request.KitInicialRequest.ItemDoKit;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.ClasseEquipamentoInicialUpdateRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao.RacaEquipamentoInicialRequest;
import br.com.hydroom.rpg.fichacontrolador.dto.response.KitInicialResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.CampoForaDaRegraException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.ClasseEquipamentoInicialService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.RacaEquipamentoInicialService;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.UsoConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

import static br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit.CLASSE;
import static br.com.hydroom.rpg.fichacontrolador.model.enums.OrigemKit.RACA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("Kit inicial da classe e da raça")
class KitInicialIntegrationTest {

    @Autowired private FichaService fichaService;
    @Autowired private KitInicialFichaService kitService;
    @Autowired private FichaItemService itemService;
    @Autowired private JogoService jogoService;
    @Autowired private JogoDuplicacaoService duplicacaoService;
    @Autowired private ConfigExportImportService exportService;
    @Autowired private ClasseEquipamentoInicialService classeKitService;
    @Autowired private RacaEquipamentoInicialService racaKitService;
    @Autowired private UsoConfiguracaoService usoService;
    @Autowired private RegrasJogoService regrasService;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private ClassePersonagem cavaleiro;
    private ClassePersonagem bardo;
    private Raca gigante;
    private BonusConfig bba;
    private ItemConfig espada, escudo, lanca, capa, amuleto, anel, adaga;
    private Long linhaEspada, linhaEscudo, linhaLanca, linhaCapa, linhaAmuleto, linhaAnel, linhaAdaga;

    @BeforeEach
    void montar() {
        mestre = usuario("Mestre", "MESTRE");
        jogador = usuario("Jogador", "JOGADOR");
        autenticar(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Kit " + UUID.randomUUID()).build());
        entityManager.persist(JogoParticipante.builder().jogo(jogo).usuario(jogador)
                .role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());

        cavaleiro = classe("Cavaleiro", 90);
        bardo = classe("Bardo", 91);
        gigante = Raca.builder().jogo(jogo).nome("Gigante").ordemExibicao(90).build();
        entityManager.persist(gigante);
        bba = porNome(BonusConfig.class, "B.B.A");

        espada = item("Espada do kit", "Adaga", 1);
        efeito(espada, TipoItemEfeito.BONUS_DERIVADO, null, 2);
        escudo = item("Escudo do kit", "Escudo", 1);
        lanca = item("Lança do kit", "Lança", 1);
        capa = item("Capa do kit", "Amuleto", 1);
        amuleto = item("Amuleto do kit", "Amuleto", 1);
        anel = item("Anel do kit", "Anel", 1);
        adaga = item("Adaga do kit", "Adaga", 1);

        linhaEspada = daClasse(cavaleiro, espada, true, null, 1);
        linhaEscudo = daClasse(cavaleiro, escudo, false, 1, 1);
        linhaLanca = daClasse(cavaleiro, lanca, false, 1, 2);
        linhaCapa = daRaca(gigante, capa, true, null);
        linhaAmuleto = daRaca(gigante, amuleto, false, 1);
        linhaAnel = daRaca(gigante, anel, false, 1);
        linhaAdaga = daClasse(bardo, adaga, true, null, 1);
        sincronizar();
    }

    @Test
    @DisplayName("Criar ficha entrega os fixos da classe e da raça, desequipados e com origem")
    void criarEntregaOsFixos() {
        Long ficha = criar(cavaleiro, gigante, false);

        assertThat(itens(ficha)).extracting(FichaItem::getNome, FichaItem::getOrigemKit,
                        FichaItem::getKitEquipamentoId, FichaItem::isEquipado, FichaItem::getAdicionadoPor)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("Espada do kit", CLASSE, linhaEspada, false,
                                "Kit da classe Cavaleiro"),
                        org.assertj.core.groups.Tuple.tuple("Capa do kit", RACA, linhaCapa, false,
                                "Kit da raça Gigante"));
        KitInicialResponse kit = obter(ficha);
        assertThat(kit.temKit()).isTrue();
        assertThat(kit.editavel()).isTrue();
        assertThat(kit.pendencias()).extracting(KitInicialResponse.Pendencia::origem,
                KitInicialResponse.Pendencia::origemNome, KitInicialResponse.Pendencia::grupo)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(CLASSE, "Cavaleiro", 1),
                        org.assertj.core.groups.Tuple.tuple(RACA, "Gigante", 1));
        assertThat(kit.fixos()).hasSize(2).allSatisfy(i -> assertThat(i.fichaItemId()).isNotNull());
        assertThat(kit.grupos()).hasSize(2).first().satisfies(g -> {
            assertThat(g.escolhidoId()).isNull();
            assertThat(g.opcoes()).extracting(KitInicialResponse.Item::equipamentoId)
                    .containsExactly(linhaEscudo, linhaLanca);
        });
    }

    @Test
    @DisplayName("PUT repetido mantém os mesmos itens; trocar a escolha remove o outro")
    void escolhaRepetidaETrocada() {
        Long ficha = criar(cavaleiro, gigante, false);
        var escolha = escolhas(chave(CLASSE, linhaEscudo), chave(RACA, linhaAnel));

        salvar(ficha, escolha);
        List<Long> primeira = ids(ficha);
        salvar(ficha, escolha);

        assertThat(ids(ficha)).isEqualTo(primeira).hasSize(4);
        KitInicialResponse depois = salvar(ficha, escolhas(chave(CLASSE, linhaLanca), chave(RACA, linhaAnel)));
        assertThat(nomes(ficha)).containsExactlyInAnyOrder("Espada do kit", "Capa do kit", "Anel do kit",
                "Lança do kit");
        assertThat(itens(ficha)).filteredOn(i -> i.getNome().equals("Lança do kit"))
                .extracting(FichaItem::getQuantidade).containsExactly(2);
        assertThat(depois.pendencias()).isEmpty();
        assertThat(depois.grupos().getFirst().escolhidoId()).isEqualTo(linhaLanca);
    }

    @Test
    @DisplayName("Equipar item com bônus sobe o total na hora e desequipar volta")
    void equiparSomaOBonus() {
        Long ficha = criar(cavaleiro, null, false);
        int antes = totalBba(ficha);

        salvar(ficha, new KitInicialRequest(null, null, List.of(chave(CLASSE, linhaEspada))));
        assertThat(totalBba(ficha)).isEqualTo(antes + 2);
        salvar(ficha, new KitInicialRequest(null, null, null));
        assertThat(totalBba(ficha)).isEqualTo(antes + 2);

        salvar(ficha, new KitInicialRequest(null, null, List.of()));
        assertThat(totalBba(ficha)).isEqualTo(antes);
    }

    @Test
    @DisplayName("Trocar de classe no rascunho tira o kit antigo, com o bônus, e dá o novo; o do Mestre fica")
    void trocarDeClasse() {
        Long ficha = criar(cavaleiro, null, false);
        itemService.adicionarItem(ficha, new FichaItemAdicionarRequest(amuleto.getId(), 1, null, true),
                mestre.getId());
        salvar(ficha, new KitInicialRequest(null, List.of(chave(CLASSE, linhaEscudo)),
                List.of(chave(CLASSE, linhaEspada))));
        int equipado = totalBba(ficha);

        autenticar(mestre);
        fichaService.atualizar(ficha, new UpdateFichaRequest(
                null, null, bardo.getId(), null, null, null, null, null, null));
        sincronizar();

        assertThat(nomes(ficha)).containsExactlyInAnyOrder("Amuleto do kit", "Adaga do kit");
        assertThat(totalBba(ficha)).isEqualTo(equipado - 2);
    }

    @Test
    @DisplayName("Concluir sem escolher é recusado por grupo; escolhendo conclui, e de novo não cria item")
    void concluirExigeEscolha() {
        Long ficha = criar(cavaleiro, gigante, false);
        completarDados(ficha);

        assertThatThrownBy(() -> fichaService.completar(ficha))
                .isInstanceOfSatisfying(CampoForaDaRegraException.class, e -> assertThat(e.getErrors())
                        .containsEntry("kit.CLASSE.1", "Escolha um item do grupo 1 da classe Cavaleiro")
                        .containsEntry("kit.RACA.1", "Escolha um item do grupo 1 da raça Gigante")
                        .hasSize(2))
                .hasMessage("Falta escolher o kit inicial");
        sincronizar();

        salvar(ficha, escolhas(chave(CLASSE, linhaEscudo), chave(RACA, linhaAmuleto)));
        assertThat(fichaService.completar(ficha).getStatus()).isEqualTo(FichaStatus.ATIVA);
        sincronizar();
        List<Long> entregues = ids(ficha);
        fichaService.completar(ficha);
        sincronizar();
        assertThat(ids(ficha)).isEqualTo(entregues).hasSize(4);
    }

    @Test
    @DisplayName("Concluir junta num erro só o que falta na ficha e no kit, com a mensagem da ficha")
    void concluirJuntaFichaEKit() {
        Long ficha = criar(cavaleiro, gigante, false);

        assertThatThrownBy(() -> fichaService.completar(ficha))
                .isInstanceOfSatisfying(CampoForaDaRegraException.class, e -> assertThat(e.getErrors())
                        .containsOnlyKeys("genero", "indole", "presenca", "aparencia.altura", "aparencia.idade",
                                "aparencia.olhos", "aparencia.cabelo", "kit.CLASSE.1", "kit.RACA.1"))
                .hasMessage("Ficha incompleta: campos obrigatórios ausentes");
    }

    @Test
    @DisplayName("NPC conclui sem escolher; pular tira o kit e concluir não devolve")
    void npc() {
        Long semEscolha = criar(cavaleiro, gigante, true);
        completarDados(semEscolha);
        assertThat(fichaService.completar(semEscolha).getStatus()).isEqualTo(FichaStatus.ATIVA);

        Long ficha = criar(cavaleiro, gigante, true);
        assertThat(obter(ficha).podePular()).isTrue();
        KitInicialResponse pulado = salvar(ficha, new KitInicialRequest(true, null, null));
        assertThat(pulado.pulado()).isTrue();
        assertThat(pulado.temKit()).isTrue();
        assertThat(pulado.pendencias()).isEmpty();
        assertThat(nomes(ficha)).isEmpty();

        salvar(ficha, new KitInicialRequest(false, null, null));
        assertThat(nomes(ficha)).containsExactlyInAnyOrder("Espada do kit", "Capa do kit");

        salvar(ficha, new KitInicialRequest(true, null, null));
        completarDados(ficha);
        fichaService.completar(ficha);
        sincronizar();
        assertThat(nomes(ficha)).isEmpty();
    }

    @Test
    @DisplayName("Jogador não pula o kit")
    void jogadorNaoPula() {
        Long ficha = criar(cavaleiro, gigante, false);

        assertThatThrownBy(() -> kitService.salvar(ficha, new KitInicialRequest(true, null, null), jogador.getId()))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> kitService.salvar(ficha, new KitInicialRequest(true, null, null), mestre.getId()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    @DisplayName("Requisito não atendido entrega o item, recusa equipar e diz o motivo")
    void requisitos() {
        ClassePersonagem exigente = classe("Exigente", 92);
        AtributoConfig forca = porNome(AtributoConfig.class, "Força");
        AptidaoConfig aptidao = primeiro(AptidaoConfig.class);
        VantagemConfig vantagem = primeiro(VantagemConfig.class);
        Map<String, Long> linhas = new LinkedHashMap<>();
        Map<String, String> esperado = new LinkedHashMap<>();
        exigir(linhas, esperado, exigente, TipoRequisito.NIVEL, null, 3, "Precisa do nível 3");
        exigir(linhas, esperado, exigente, TipoRequisito.ATRIBUTO, "forca", 15, "Precisa de Força 15");
        exigir(linhas, esperado, exigente, TipoRequisito.BONUS, "b.b.a", 90,
                "Precisa de " + bba.getNome() + " 90");
        exigir(linhas, esperado, exigente, TipoRequisito.APTIDAO, aptidao.getNome(), 7,
                "Precisa de " + aptidao.getNome() + " 7");
        exigir(linhas, esperado, exigente, TipoRequisito.VANTAGEM, vantagem.getNome(), null,
                "Precisa de " + vantagem.getNome());
        exigir(linhas, esperado, exigente, TipoRequisito.CLASSE, "Bardo", null, "Precisa ser da classe Bardo");
        exigir(linhas, esperado, exigente, TipoRequisito.RACA, "Gigante", null, "Precisa ser da raça Gigante");
        exigir(linhas, esperado, exigente, TipoRequisito.ATRIBUTO, "Sorte Cósmica", 1,
                "Requisito não reconhecido: Sorte Cósmica. Fale com o Mestre.");
        ItemConfig avancado = item("Item de nível 2", "Adaga", 2);
        linhas.put("Item de nível 2", daClasse(exigente, avancado, true, null, 1));
        esperado.put("Item de nível 2", "Precisa do nível 2");

        ItemConfig proprio = item("Cinto que dá Força", "Amuleto", 1);
        efeito(proprio, TipoItemEfeito.BONUS_ATRIBUTO, forca, 20);
        requisito(proprio, TipoRequisito.ATRIBUTO, "FOR", 5);
        linhas.put(proprio.getNome(), daClasse(exigente, proprio, true, null, 1));
        esperado.put(proprio.getNome(), "Precisa de Força 5");

        ItemConfig pocao = item("Poção do kit", "Poção", 1);
        Long linhaPocao = daClasse(exigente, pocao, true, null, 1);
        ItemConfig alternativo = item("Manto de duas classes", "Amuleto", 1);
        requisito(alternativo, TipoRequisito.CLASSE, "Bardo", null);
        requisito(alternativo, TipoRequisito.CLASSE, "exigente", null);
        Long linhaAlternativo = daClasse(exigente, alternativo, true, null, 1);
        sincronizar();

        Long ficha = criar(exigente, null, false);
        List<ItemDoKit> todos = new ArrayList<>(linhas.values().stream().map(id -> chave(CLASSE, id)).toList());
        todos.add(chave(CLASSE, linhaPocao));
        todos.add(chave(CLASSE, linhaAlternativo));
        KitInicialResponse kit = salvar(ficha, new KitInicialRequest(null, null, todos));

        Map<String, KitInicialResponse.Item> porNome = kit.fixos().stream()
                .collect(Collectors.toMap(KitInicialResponse.Item::nome, i -> i));
        esperado.forEach((nome, motivo) -> {
            KitInicialResponse.Item i = porNome.get(nome);
            assertThat(i.fichaItemId()).as(nome).isNotNull();
            assertThat(i.podeEquipar()).as(nome).isFalse();
            assertThat(i.equipado()).as(nome).isFalse();
            assertThat(i.motivos()).as(nome).containsExactly(motivo);
        });
        assertThat(porNome.get("Poção do kit")).satisfies(p -> {
            assertThat(p.equipavel()).isFalse();
            assertThat(p.equipado()).isFalse();
        });
        assertThat(porNome.get("Manto de duas classes").equipado()).isTrue();
    }

    @Test
    @DisplayName("Ficha concluída não muda: PUT recusado e nenhum item novo ao atualizar ou concluir")
    void fichaAtiva() {
        Long ficha = criar(bardo, gigante, true);
        completarDados(ficha);
        fichaService.completar(ficha);
        sincronizar();
        daClasse(bardo, escudo, true, null, 1);
        sincronizar();
        List<Long> antes = ids(ficha);

        assertThatThrownBy(() -> salvar(ficha, new KitInicialRequest(null, List.of(), null)))
                .isInstanceOf(CampoForaDaRegraException.class);
        fichaService.atualizar(ficha, new UpdateFichaRequest(
                "Outro", null, null, null, null, null, null, null, null));
        fichaService.completar(ficha);
        sincronizar();

        assertThat(ids(ficha)).isEqualTo(antes);
        assertThat(obter(ficha).editavel()).isFalse();
    }

    @Test
    @DisplayName("Escolha fora do kit, duas no mesmo grupo ou equipado não entregue são recusados sem gravar")
    void pedidosInvalidos() {
        Long ficha = criar(cavaleiro, null, false);

        assertThatThrownBy(() -> salvar(ficha, escolhas(chave(CLASSE, linhaAdaga))))
                .isInstanceOf(CampoForaDaRegraException.class);
        assertThatThrownBy(() -> salvar(ficha, escolhas(chave(CLASSE, linhaEscudo), chave(CLASSE, linhaLanca))))
                .isInstanceOf(CampoForaDaRegraException.class);
        assertThatThrownBy(() -> salvar(ficha,
                new KitInicialRequest(null, null, List.of(chave(CLASSE, linhaEscudo)))))
                .isInstanceOf(CampoForaDaRegraException.class);
        assertThat(nomes(ficha)).containsExactly("Espada do kit");
    }

    @Test
    @DisplayName("Jogo sem kit para a classe: temKit=false e conclui como antes")
    void semKit() {
        ClassePersonagem eremita = classe("Eremita", 93);
        sincronizar();
        Long ficha = criar(eremita, null, false);

        assertThat(obter(ficha).temKit()).isFalse();
        assertThat(nomes(ficha)).isEmpty();
        completarDados(ficha);
        assertThat(fichaService.completar(ficha).getStatus()).isEqualTo(FichaStatus.ATIVA);
    }

    @Test
    @DisplayName("Jogador não vê nem muda o kit da ficha de outro nem de NPC")
    void acesso() {
        Long deOutro = criar(cavaleiro, null, false, mestre.getId());
        Long npc = criar(cavaleiro, null, true);

        for (Long ficha : List.of(deOutro, npc)) {
            assertThatThrownBy(() -> kitService.obter(ficha, jogador.getId()))
                    .isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> kitService.salvar(ficha, escolhas(chave(CLASSE, linhaEscudo)), jogador.getId()))
                    .isInstanceOf(ForbiddenException.class);
        }
    }

    @Test
    @DisplayName("Copiar a ficha leva a origem do kit e o pulado")
    void duplicarFicha() {
        Long ficha = criar(cavaleiro, null, false);
        salvar(ficha, escolhas(chave(CLASSE, linhaEscudo)));
        Long copia = fichaService.duplicar(ficha, "Cópia", false).getId();
        sincronizar();
        assertThat(itens(copia)).extracting(FichaItem::getKitEquipamentoId)
                .containsExactlyInAnyOrder(linhaEspada, linhaEscudo);
        assertThat(itens(copia)).extracting(FichaItem::getOrigemKit).containsOnly(CLASSE);

        Long npc = criar(cavaleiro, null, true);
        salvar(npc, new KitInicialRequest(true, null, null));
        Long copiaNpc = fichaService.duplicar(npc, "Cópia NPC", false).getId();
        sincronizar();
        assertThat(obter(copiaNpc).pulado()).isTrue();
    }

    @Test
    @DisplayName("Item do kit da raça está em uso; duplicar e exportar o jogo levam o kit da raça")
    void usoDuplicarExportar() {
        assertThatThrownBy(() -> usoService.exigirSemUso(entityManager.find(ItemConfig.class, capa.getId())))
                .isInstanceOf(ConflictException.class).hasMessageContaining("Gigante");
        assertThat(exportService.exportar(jogo.getId()).racas())
                .filteredOn(r -> r.nome().equals("Gigante")).singleElement()
                .satisfies(r -> assertThat(r.equipamentosIniciais()).hasSize(3));

        Long copia = duplicacaoService.duplicar(jogo.getId(), "Cópia " + UUID.randomUUID()).getId();
        sincronizar();
        Long racaCopia = entityManager.createQuery(
                        "select r.id from Raca r where r.jogo.id = :j and r.nome = 'Gigante'", Long.class)
                .setParameter("j", copia).getSingleResult();
        assertThat(racaKitService.listar(racaCopia)).hasSize(3)
                .allSatisfy(l -> assertThat(l.getItemConfig().getJogo().getId()).isEqualTo(copia));
    }

    @Test
    @DisplayName("Jogo novo nasce com os 12 kits e todos os nomes da tabela resolvem")
    void kitsPadrao() {
        Map<String, List<String>> esperado = new LinkedHashMap<>();
        kit(esperado, "Guerreiro", "Couro Batido", "Kit de Aventureiro",
                "1:Espada Longa", "1:Machado de Batalha", "1:Martelo de Guerra", "2:Escudo de Aço", "2:Lança");
        kit(esperado, "Arqueiro", "Arco Curto", "Flecha Comum (20)", "Gibão de Couro", "Kit de Aventureiro",
                "1:Adaga", "1:Espada Curta");
        kit(esperado, "Monge", "Poção de Cura Menor x2", "Kit de Aventureiro", "1:Cajado de Madeira", "1:Lança");
        kit(esperado, "Berserker", "Gibão de Couro", "Kit de Aventureiro",
                "1:Machado de Batalha", "1:Machadinha x2");
        kit(esperado, "Assassino", "Adaga x2", "Gibão de Couro", "Kit de Aventureiro",
                "1:Espada Curta", "1:Lança");
        kit(esperado, "Fauno (Herdeiro)", "Gibão de Couro", "Kit de Aventureiro", "1:Lança", "1:Espada Curta");
        kit(esperado, "Mago", "Cajado de Madeira", "Tomo Arcano", "Kit de Aventureiro",
                "1:Adaga", "1:Lanterna Bullseye");
        kit(esperado, "Feiticeiro", "Cajado de Madeira", "Kit de Aventureiro", "1:Tomo Arcano", "1:Adaga");
        kit(esperado, "Necromante", "Tomo Arcano", "Kit de Aventureiro", "1:Cajado de Madeira", "1:Adaga");
        kit(esperado, "Sacerdote", "Kit de Curandeiro", "Gibão de Couro",
                "1:Martelo de Guerra", "1:Cajado de Madeira");
        kit(esperado, "Ladrão", "Kit de Ladrão", "Gibão de Couro", "1:Adaga x2", "1:Espada Curta");
        kit(esperado, "Negociante", "Adaga", "Lanterna Bullseye", "Kit de Aventureiro",
                "1:Poção de Cura", "1:Lança");

        esperado.forEach((nome, linhas) -> {
            Long classeId = porNome(ClassePersonagem.class, nome).getId();
            assertThat(classeKitService.listar(classeId)).as(nome)
                    .extracting(l -> (l.isObrigatorio() ? "" : l.getGrupoEscolha() + ":")
                            + l.getItemConfig().getNome() + (l.getQuantidade() > 1 ? " x" + l.getQuantidade() : ""))
                    .containsExactlyInAnyOrderElementsOf(linhas);
        });
        assertThat(entityManager.createQuery(
                        "select count(r) from RacaEquipamentoInicial r where r.raca.jogo.id = :j and r.raca.id <> :g",
                        Long.class)
                .setParameter("j", jogo.getId()).setParameter("g", gigante.getId()).getSingleResult()).isZero();
    }

    @Test
    @DisplayName("Item quebrado não é equipado pelo kit, com motivo; com o desgaste desligado, é")
    void itemQuebrado() {
        Long ficha = criar(cavaleiro, null, false);
        int antes = totalBba(ficha);
        entityManager.createQuery("update FichaItem i set i.duracaoAtual = 0 where i.ficha.id = :id")
                .setParameter("id", ficha).executeUpdate();
        sincronizar();
        var pedido = new KitInicialRequest(null, null, List.of(chave(CLASSE, linhaEspada)));

        for (KitInicialResponse kit : List.of(salvar(ficha, pedido), obter(ficha))) {
            assertThat(kit.fixos().getFirst()).satisfies(i -> {
                assertThat(i.equipado()).isFalse();
                assertThat(i.podeEquipar()).isFalse();
                assertThat(i.motivos()).containsExactly("Item quebrado");
            });
        }
        assertThat(totalBba(ficha)).isEqualTo(antes);

        regrasService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.DURABILIDADE, false), null));
        sincronizar();
        assertThat(salvar(ficha, pedido).fixos().getFirst()).satisfies(i -> {
            assertThat(i.equipado()).isTrue();
            assertThat(i.motivos()).isEmpty();
        });
    }

    @Test
    @DisplayName("Fixo que o Mestre vira opção não toma o lugar da escolha do jogador")
    void fixoViraOpcao() {
        Long ficha = criar(cavaleiro, null, false);
        salvar(ficha, escolhas(chave(CLASSE, linhaLanca)));

        autenticar(mestre);
        classeKitService.atualizar(cavaleiro.getId(), linhaEspada,
                new ClasseEquipamentoInicialUpdateRequest(false, 1, null));
        sincronizar();

        assertThat(obter(ficha).grupos().getFirst().escolhidoId()).isEqualTo(linhaLanca);
        salvar(ficha, new KitInicialRequest(null, null, null));
        assertThat(nomes(ficha)).containsExactly("Lança do kit");
    }

    @Test
    @DisplayName("Cópia de ficha concluída é igual à original: não recebe nem cobra kit, nem a cópia dela")
    void copiaDeConcluida() {
        Long antiga = criar(cavaleiro, gigante, false);
        entityManager.createQuery("delete from FichaItem i where i.ficha.id = :id")
                .setParameter("id", antiga).executeUpdate();
        entityManager.find(Ficha.class, antiga).setStatus(FichaStatus.ATIVA);
        sincronizar();

        Long comKit = criar(cavaleiro, gigante, false);
        salvar(comKit, new KitInicialRequest(null,
                List.of(chave(CLASSE, linhaEscudo), chave(RACA, linhaAnel)), List.of(chave(CLASSE, linhaEspada))));
        completarDados(comKit);
        fichaService.completar(comKit);
        sincronizar();

        for (Long original : List.of(antiga, comKit)) {
            autenticar(mestre);
            Long copia = fichaService.duplicar(original, "Cópia " + original, false).getId();
            sincronizar();
            Long copiaDaCopia = fichaService.duplicar(copia, "Outra " + original, false).getId();
            sincronizar();
            for (Long ficha : List.of(copia, copiaDaCopia)) {
                assertThat(obter(ficha).temKit()).isFalse();
                autenticar(mestre);
                fichaService.atualizar(ficha, new UpdateFichaRequest(
                        "Renomeada " + ficha, null, null, null, null, null, null, null, null));
                sincronizar();
                completarDados(ficha);
                assertThat(fichaService.completar(ficha).getStatus()).isEqualTo(FichaStatus.ATIVA);
                sincronizar();
                assertThat(itens(ficha)).extracting(FichaItem::getNome, FichaItem::isEquipado)
                        .containsExactlyInAnyOrderElementsOf(itens(original).stream()
                                .map(i -> org.assertj.core.groups.Tuple.tuple(i.getNome(), i.isEquipado()))
                                .toList());
            }
        }
    }

    // ==================== apoio ====================

    private static void kit(Map<String, List<String>> mapa, String classe, String... linhas) {
        mapa.put(classe, List.of(linhas));
    }

    private Usuario usuario(String nome, String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(nome).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void autenticar(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), "n/a"));
    }

    private ClassePersonagem classe(String nome, int ordem) {
        ClassePersonagem c = ClassePersonagem.builder().jogo(jogo).nome(nome).ordemExibicao(ordem).build();
        entityManager.persist(c);
        return c;
    }

    private ItemConfig item(String nome, String tipo, int nivelMinimo) {
        ItemConfig i = ItemConfig.builder().jogo(jogo).nome(nome)
                .raridade(porNome(RaridadeItemConfig.class, "Comum"))
                .tipo(porNome(TipoItemConfig.class, tipo))
                .peso(BigDecimal.ONE).nivelMinimo(nivelMinimo).build();
        entityManager.persist(i);
        return i;
    }

    private void efeito(ItemConfig item, TipoItemEfeito tipo, AtributoConfig atributo, int valor) {
        ItemEfeito e = ItemEfeito.builder().itemConfig(item).tipoEfeito(tipo).atributoAlvo(atributo)
                .bonusAlvo(tipo == TipoItemEfeito.BONUS_DERIVADO ? bba : null).valorFixo(valor).build();
        entityManager.persist(e);
        item.getEfeitos().add(e);
    }

    private void requisito(ItemConfig item, TipoRequisito tipo, String alvo, Integer minimo) {
        ItemRequisito r = ItemRequisito.builder().itemConfig(item).tipo(tipo).alvo(alvo).valorMinimo(minimo).build();
        entityManager.persist(r);
        item.getRequisitos().add(r);
    }

    private void exigir(Map<String, Long> linhas, Map<String, String> esperado, ClassePersonagem classe,
                        TipoRequisito tipo, String alvo, Integer minimo, String motivo) {
        String nome = "Exige " + tipo + " " + linhas.size();
        ItemConfig item = item(nome, "Adaga", 1);
        requisito(item, tipo, alvo, minimo);
        linhas.put(nome, daClasse(classe, item, true, null, 1));
        esperado.put(nome, motivo);
    }

    private Long daClasse(ClassePersonagem classe, ItemConfig item, boolean fixo, Integer grupo, int quantidade) {
        return classeKitService.criar(classe.getId(),
                new ClasseEquipamentoInicialRequest(item.getId(), fixo, grupo, quantidade)).getId();
    }

    private Long daRaca(Raca raca, ItemConfig item, boolean fixo, Integer grupo) {
        return racaKitService.criar(raca.getId(),
                new RacaEquipamentoInicialRequest(item.getId(), fixo, grupo, 1)).getId();
    }

    private Long criar(ClassePersonagem classe, Raca raca, boolean npc) {
        return criar(classe, raca, npc, jogador.getId());
    }

    private Long criar(ClassePersonagem classe, Raca raca, boolean npc, Long dono) {
        autenticar(mestre);
        Long id = fichaService.criar(new CreateFichaRequest(jogo.getId(), "Personagem " + UUID.randomUUID(),
                npc ? null : dono, raca == null ? null : raca.getId(), classe.getId(),
                null, null, null, npc)).getId();
        sincronizar();
        return id;
    }

    private void completarDados(Long fichaId) {
        Ficha ficha = entityManager.find(Ficha.class, fichaId);
        if (ficha.getRaca() == null) {
            ficha.setRaca(primeiro(Raca.class));
        }
        ficha.setGenero(primeiro(GeneroConfig.class));
        ficha.setIndole(primeiro(IndoleConfig.class));
        ficha.setPresenca(primeiro(PresencaConfig.class));
        FichaDescricaoFisica d = entityManager.createQuery(
                        "select d from FichaDescricaoFisica d where d.ficha.id = :id", FichaDescricaoFisica.class)
                .setParameter("id", fichaId).getSingleResult();
        d.setAltura(170);
        d.setIdade(25);
        d.setDescricaoOlhos("castanhos");
        d.setDescricaoCabelos("preto");
        d.setForaDaRacaLiberado(true);
        sincronizar();
    }

    private KitInicialResponse obter(Long ficha) {
        KitInicialResponse r = kitService.obter(ficha, mestre.getId());
        sincronizar();
        return r;
    }

    private KitInicialResponse salvar(Long ficha, KitInicialRequest pedido) {
        autenticar(mestre);
        KitInicialResponse r = kitService.salvar(ficha, pedido, mestre.getId());
        sincronizar();
        return r;
    }

    private static KitInicialRequest escolhas(ItemDoKit... escolhas) {
        return new KitInicialRequest(null, List.of(escolhas), null);
    }

    private static ItemDoKit chave(OrigemKit origem, Long id) {
        return new ItemDoKit(origem, id);
    }

    private List<FichaItem> itens(Long ficha) {
        return entityManager.createQuery(
                        "select i from FichaItem i where i.ficha.id = :id order by i.id", FichaItem.class)
                .setParameter("id", ficha).getResultList();
    }

    private List<Long> ids(Long ficha) {
        return itens(ficha).stream().map(FichaItem::getId).toList();
    }

    private List<String> nomes(Long ficha) {
        return itens(ficha).stream().map(FichaItem::getNome).toList();
    }

    private int totalBba(Long ficha) {
        return entityManager.createQuery(
                        "select b.total from FichaBonus b where b.ficha.id = :f and b.bonusConfig.id = :b",
                        Integer.class)
                .setParameter("f", ficha).setParameter("b", bba.getId()).getSingleResult();
    }

    private <T> T porNome(Class<T> tipo, String nome) {
        return entityManager.createQuery("select e from " + tipo.getSimpleName()
                        + " e where e.jogo.id = :j and e.nome = :n", tipo)
                .setParameter("j", jogo.getId()).setParameter("n", nome).getSingleResult();
    }

    private <T> T primeiro(Class<T> tipo) {
        return entityManager.createQuery("select e from " + tipo.getSimpleName()
                        + " e where e.jogo.id = :j order by e.id", tipo)
                .setParameter("j", jogo.getId()).setMaxResults(1).getSingleResult();
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
