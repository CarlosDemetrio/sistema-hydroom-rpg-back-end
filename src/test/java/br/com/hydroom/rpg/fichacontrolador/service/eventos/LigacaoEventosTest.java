package br.com.hydroom.rpg.fichacontrolador.service.eventos;

import java.util.List;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@DisplayName("Eventos ligados aos services: ficha, participantes e jogo")
class LigacaoEventosTest extends LigacaoTestBase {

    @org.springframework.beans.factory.annotation.Autowired
    private br.com.hydroom.rpg.fichacontrolador.service.KitInicialFichaService kitService;

    private static final String SO_OS_DOIS = " [dono, mestre] ";
    private static final String SO_MESTRE = " [mestre] ";
    private static final String TODOS = " [dono, mestre, outro]";

    private Long novaFicha(Usuario quem) throws Exception {
        return id(quem, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Aria\",\"jogadorId\":%d}".formatted(jogo.getId(), dono.getId())));
    }

    private Long novoNpc() throws Exception {
        return id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId()).content("{\"nome\":\"Vulto Secreto\"}"));
    }

    @Test
    @DisplayName("NPC: pôr, trocar ou tirar o avatar avisa quem o vê, sem texto; a galeria, só o Mestre")
    void avatarDoNpc() throws Exception {
        Long npc = id(mestre, post("/api/v1/jogos/{j}/npcs", jogo.getId()).content(
                "{\"jogoId\":%d,\"nome\":\"Vilão\",\"visivelGlobalmente\":true,\"racaId\":%d,\"classeId\":%d,\"generoId\":%d,\"indoleId\":%d,\"presencaId\":%d}"
                        .formatted(jogo.getId(), umId("racas"), jdbc.queryForObject(
                                "select id from classes_personagem where jogo_id = ? and nome = 'Warlock'",
                                Long.class, jogo.getId()), umId("generos_config"),
                                umId("indoles_config"), umId("presencas_config"))));
        String soMestre = "ficha/imagens [mestre] O Mestre mudou as imagens";
        String quemVe = "ficha/imagens [dono, outro]";

        Long rosto = novaImagem(npc, "AVATAR");
        assertThat(enviados()).containsExactly(soMestre, quemVe);

        pedir(mestre, put("/api/v1/fichas/{f}/imagens/{i}", npc, rosto).content("{\"titulo\":\"Retrato\"}"));
        assertThat(enviados()).containsExactly(soMestre);

        novaImagem(npc, "AVATAR");
        assertThat(enviados()).containsExactly(soMestre, quemVe);

        // Quem vê o NPC vê a galeria dele
        Long galeria = novaImagem(npc, "GALERIA");
        assertThat(enviados()).containsExactly(soMestre, quemVe);

        // Enviada já só para o Mestre, o jogador não fica sabendo
        id(mestre, multipart("/api/v1/fichas/{f}/imagens", npc)
                .file(new org.springframework.mock.web.MockMultipartFile("arquivo", "b.png", "image/png",
                        new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0}))
                .param("tipoImagem", "GALERIA").param("soDoMestre", "true"));
        assertThat(enviados()).containsExactly(soMestre);

        String url = "/api/v1/fichas/{f}/imagens/{i}";
        // Esconder avisa, para sair da tela de quem via; depois disso nada dela avisa o jogador
        pedir(mestre, put(url, npc, galeria).content("{\"soDoMestre\":true}"));
        assertThat(enviados()).containsExactly(soMestre, quemVe);
        pedir(mestre, put(url, npc, galeria).content("{\"ordemExibicao\":7}"));
        assertThat(enviados()).containsExactly(soMestre);
        pedir(mestre, delete(url, npc, galeria));
        assertThat(enviados()).containsExactly(soMestre);

        Long ultimo = novaImagem(npc, "AVATAR");
        pedir(mestre, delete("/api/v1/fichas/{f}/imagens/{i}", npc, ultimo));
        assertThat(enviados()).containsExactly(soMestre, quemVe);
    }

    private Long novaImagem(Long ficha, String tipo) throws Exception {
        return id(mestre, multipart("/api/v1/fichas/{f}/imagens", ficha)
                .file(new org.springframework.mock.web.MockMultipartFile("arquivo", "a.png", "image/png",
                        new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0}))
                .param("tipoImagem", tipo));
    }

    private Long vantagem(String nome, String tipo) throws Exception {
        return id(mestre, post("/api/v1/configuracoes/vantagens").content(
                "{\"jogoId\":%d,\"nome\":\"%s\",\"formulaCusto\":\"0\",\"nivelMaximo\":3,\"tipoVantagem\":\"%s\"}"
                        .formatted(jogo.getId(), nome, tipo)));
    }

    @Test
    @DisplayName("ficha: dados, atributos, aptidões, conclusão e XP chegam ao Mestre e ao dono")
    void parteFicha() throws Exception {
        Long ficha = novaFicha(mestre);

        pedir(dono, put("/api/v1/fichas/{f}", ficha).content("{\"nome\":\"Aria II\"}"));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O jogador mudou a ficha");

        pedir(dono, put("/api/v1/fichas/{f}/atributos", ficha)
                .content("[{\"atributoConfigId\":%d,\"base\":1}]".formatted(umId("atributo_config"))));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O jogador mudou os atributos");

        pedir(mestre, put("/api/v1/fichas/{f}/aptidoes", ficha)
                .content("[{\"aptidaoConfigId\":%d,\"base\":0}]".formatted(umId("aptidao_config"))));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O Mestre mudou as aptidões");

        pedir(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":10}"));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O Mestre deu 10 de XP");

        jdbc.update("update fichas set raca_id=?, classe_id=?, genero_id=?, indole_id=?, presenca_id=? where id=?",
                umId("racas"), umId("classes_personagem"), umId("generos_config"), umId("indoles_config"),
                umId("presencas_config"), ficha);
        pedir(dono, put("/api/v1/fichas/{f}/aparencia", ficha).content(
                "{\"altura\":170,\"idade\":25,\"olhos\":\"castanhos\",\"cabelo\":\"preto\"}"));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O jogador mudou a aparência");

        jdbc.update("update ficha_descricao_fisica set fora_da_raca_liberado=true where ficha_id=?", ficha);
        br.com.hydroom.rpg.fichacontrolador.service.KitDeTeste.escolher(kitService, ficha, mestre.getId());
        pedir(dono, put("/api/v1/fichas/{f}/completar", ficha));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O jogador concluiu a ficha");
        // repetir não muda nada, então não avisa ninguém
        pedir(dono, put("/api/v1/fichas/{f}/completar", ficha));
        assertThat(enviados()).isEmpty();
    }

    @Test
    @DisplayName("habilidades: pôr, mudar, usar e tirar avisam o Mestre e o dono")
    void habilidades() throws Exception {
        Long ficha = novaFicha(mestre);
        jdbc.update("update ficha_essencia set total=10, essencia_atual=10 where ficha_id=?", ficha);
        String url = "/api/v1/fichas/{f}/habilidades";

        Long habilidade = id(dono, post(url, ficha).content("{\"nome\":\"Giro\",\"custoEssencia\":3}"));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O jogador pôs a habilidade Giro");

        pedir(mestre, put(url + "/{id}", ficha, habilidade).content("{\"nome\":\"Corte\",\"custoEssencia\":3}"));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O Mestre mudou a habilidade Corte");

        pedir(dono, post("/api/v1/fichas/{f}/sessao/acoes", ficha).content(
                "{\"acoes\":[{\"id\":\"%s\",\"tipo\":\"HABILIDADE\",\"habilidadeId\":%d}]}"
                        .formatted(UUID.randomUUID(), habilidade)));
        assertThat(enviados()).containsExactly("ficha/estado" + SO_OS_DOIS + "O jogador gastou 3 de essência");

        pedir(dono, delete(url + "/{id}", ficha, habilidade));
        assertThat(enviados()).containsExactly("ficha/ficha" + SO_OS_DOIS + "O jogador tirou a habilidade Corte");
    }

    @Test
    @DisplayName("estado: dano, cura, essência, ações da sessão e restauração dizem o que houve")
    void parteEstado() throws Exception {
        Long ficha = novaFicha(mestre);
        jdbc.update("update ficha_vida set vida_total=30, vida_atual=30 where ficha_id=?", ficha);
        jdbc.update("update ficha_essencia set total=10, essencia_atual=10 where ficha_id=?", ficha);

        pedir(mestre, put("/api/v1/fichas/{f}/vida", ficha).content("{\"vidaAtual\":25}"));
        assertThat(enviados()).containsExactly("ficha/estado" + SO_OS_DOIS + "O Mestre deu 5 de dano");

        pedir(dono, put("/api/v1/fichas/{f}/vida", ficha).content("{\"essenciaAtual\":8}"));
        assertThat(enviados()).containsExactly("ficha/estado" + SO_OS_DOIS + "O jogador gastou 2 de essência");

        String acao = UUID.randomUUID().toString();
        String lote = "{\"acoes\":[{\"id\":\"%s\",\"tipo\":\"VIDA\",\"valor\":3}]}".formatted(acao);
        pedir(mestre, post("/api/v1/fichas/{f}/sessao/acoes", ficha).content(lote));
        assertThat(enviados()).containsExactly("ficha/estado" + SO_OS_DOIS + "O Mestre curou 3 de vida");
        // o mesmo lote de novo não muda nada
        pedir(mestre, post("/api/v1/fichas/{f}/sessao/acoes", ficha).content(lote));
        assertThat(enviados()).isEmpty();

        pedir(mestre, post("/api/v1/fichas/{f}/resetar-estado", ficha));
        assertThat(enviados()).containsExactly("ficha/estado" + SO_OS_DOIS + "O Mestre restaurou vida e essência");
    }

    @Test
    @DisplayName("subir de nível avisa a mesa que a ficha recuperou")
    void parteSubidaDeNivel() throws Exception {
        Long ficha = novaFicha(mestre);
        jdbc.update("UPDATE fichas SET status = 'ATIVA' WHERE id = ?", ficha);
        enviados();

        pedir(mestre, put("/api/v1/fichas/{f}/xp", ficha).content("{\"xp\":3000}"));

        assertThat(enviados()).containsExactlyInAnyOrder(
                "ficha/estado" + SO_OS_DOIS + "O Mestre recuperou vida e essência ao subir de nível",
                "ficha/ficha" + SO_OS_DOIS + "O Mestre deu 3000 de XP");
    }

    @Test
    @DisplayName("vantagens: comprar, subir, conceder e revogar")
    void parteVantagens() throws Exception {
        Long ficha = novaFicha(mestre);
        Long comum = vantagem("Passo Leve", "VANTAGEM");
        Long insolitus = vantagem("Olhar Frio", "INSOLITUS");

        Long comprada = id(dono, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(comum)));
        assertThat(enviados())
                .containsExactly("ficha/vantagens" + SO_OS_DOIS + "O jogador comprou a vantagem Passo Leve");

        pedir(dono, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, comprada));
        assertThat(enviados())
                .containsExactly("ficha/vantagens" + SO_OS_DOIS + "O jogador subiu Passo Leve para o nível 2");

        pedir(mestre, post("/api/v1/fichas/{f}/vantagens/insolitus/{v}", ficha, insolitus));
        assertThat(enviados())
                .containsExactly("ficha/vantagens" + SO_OS_DOIS + "O Mestre concedeu Olhar Frio");

        pedir(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", ficha, comprada));
        assertThat(enviados())
                .containsExactly("ficha/vantagens" + SO_OS_DOIS + "O Mestre retirou Passo Leve");
    }

    @Test
    @DisplayName("título cadastrado em NPC visível: dar e retirar avisa também quem o vê")
    void tituloDoNpc() throws Exception {
        Long npc = novoNpc();
        pedir(mestre, patch("/api/v1/fichas/{f}/visibilidade/global", npc)
                .content("{\"visivelGlobalmente\":true}"));
        Long titulo = vantagem("Guardião", "TITULO");

        Long dado = id(mestre, post("/api/v1/fichas/{f}/vantagens", npc)
                .content("{\"vantagemConfigId\":%d}".formatted(titulo)));
        assertThat(enviados()).contains("ficha/ficha [dono, outro]");

        pedir(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", npc, dado));
        assertThat(enviados()).contains("ficha/ficha [dono, outro]");
    }

    @Test
    @DisplayName("vantagem da classe que o Mestre retirou não volta pela cópia da ficha")
    void retiradaNaoVoltaNaCopia() throws Exception {
        Long daClasse = vantagem("Faro", "VANTAGEM");
        Long classe = id(mestre, post("/api/v1/configuracoes/classes")
                .content("{\"jogoId\":%d,\"nome\":\"Farejador\"}".formatted(jogo.getId())));
        Long outraClasse = id(mestre, post("/api/v1/configuracoes/classes")
                .content("{\"jogoId\":%d,\"nome\":\"Escriba\"}".formatted(jogo.getId())));
        pedir(mestre, post("/api/v1/configuracoes/classes/{c}/vantagens-predefinidas", classe)
                .content("{\"nivel\":1,\"vantagemConfigId\":%d}".formatted(daClasse)));
        Long ficha = id(mestre, post("/api/v1/jogos/{j}/fichas", jogo.getId()).content(
                "{\"jogoId\":%d,\"nome\":\"Aria\",\"jogadorId\":%d,\"classeId\":%d}"
                        .formatted(jogo.getId(), dono.getId(), classe)));
        Number dada = com.jayway.jsonpath.JsonPath.read(
                pedir(mestre, get("/api/v1/fichas/{f}/vantagens", ficha)), "$[0].id");
        pedir(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", ficha, dada.longValue()));

        Number copia = com.jayway.jsonpath.JsonPath.read(pedir(dono, post("/api/v1/fichas/{f}/duplicar", ficha)
                .content("{\"novoNome\":\"Cópia\",\"manterJogador\":true}")), "$.fichaId");
        for (Long nova : new Long[]{outraClasse, classe}) {
            pedir(mestre, put("/api/v1/fichas/{f}", copia.longValue()).content("{\"classeId\":%d}".formatted(nova)));
        }

        List<Object> naCopia = com.jayway.jsonpath.JsonPath.read(
                pedir(mestre, get("/api/v1/fichas/{f}/vantagens", copia.longValue())), "$");
        assertThat(naCopia).isEmpty();
    }

    @Test
    @DisplayName("itens: adicionar, equipar, desequipar, durabilidade e remover")
    void parteItens() throws Exception {
        Long ficha = novaFicha(mestre);
        Long item = id(mestre, post("/api/v1/fichas/{f}/itens/customizado", ficha)
                .content("{\"nome\":\"Corda\",\"raridadeId\":%d,\"peso\":1}".formatted(umId("raridade_item_configs"))));
        assertThat(enviados()).containsExactly("ficha/itens" + SO_OS_DOIS + "O Mestre adicionou Corda");

        Long doCatalogo = id(mestre, post("/api/v1/fichas/{f}/itens", ficha)
                .content("{\"itemConfigId\":%d,\"forcarAdicao\":true}".formatted(umId("item_configs"))));
        assertThat(enviados()).singleElement().asString().startsWith("ficha/itens" + SO_OS_DOIS + "O Mestre adicionou ");

        pedir(dono, patch("/api/v1/fichas/{f}/itens/{i}/equipar", ficha, item));
        assertThat(enviados()).containsExactly("ficha/itens" + SO_OS_DOIS + "O jogador equipou Corda");

        pedir(dono, patch("/api/v1/fichas/{f}/itens/{i}/desequipar", ficha, item));
        assertThat(enviados()).containsExactly("ficha/itens" + SO_OS_DOIS + "O jogador desequipou Corda");

        pedir(mestre, post("/api/v1/fichas/{f}/itens/{i}/durabilidade", ficha, item).content("{\"decremento\":1,\"restaurar\":true}"));
        assertThat(enviados())
                .containsExactly("ficha/itens" + SO_OS_DOIS + "O Mestre mudou a durabilidade de Corda");

        pedir(mestre, delete("/api/v1/fichas/{f}/itens/{i}", ficha, item));
        assertThat(enviados()).containsExactly("ficha/itens" + SO_OS_DOIS + "O Mestre removeu Corda");
        assertThat(doCatalogo).isNotNull();
    }

    @Test
    @DisplayName("prospecção: conceder, usar, confirmar, reverter e ajustar")
    void parteProspeccao() throws Exception {
        Long ficha = novaFicha(mestre);
        Long dado = umId("dado_prospeccao_config");

        pedir(mestre, post("/api/v1/fichas/{f}/prospeccao/conceder", ficha)
                .content("{\"dadoProspeccaoConfigId\":%d,\"quantidade\":3}".formatted(dado)));
        assertThat(enviados())
                .containsExactly("ficha/prospeccao" + SO_OS_DOIS + "O Mestre deu 3 dados de prospecção");

        Long uso = idDoUso(ficha, dado);
        assertThat(enviados())
                .containsExactly("ficha/prospeccao" + SO_OS_DOIS + "O jogador usou um dado de prospecção");
        pedir(mestre, patch("/api/v1/fichas/{f}/prospeccao/usos/{u}/confirmar", ficha, uso));
        assertThat(enviados()).containsExactly(
                "ficha/prospeccao" + SO_OS_DOIS + "O Mestre confirmou o uso de um dado de prospecção");

        uso = idDoUso(ficha, dado);
        pedir(mestre, patch("/api/v1/fichas/{f}/prospeccao/usos/{u}/reverter", ficha, uso));
        assertThat(enviados()).containsExactly(
                "ficha/prospeccao" + SO_OS_DOIS + "O Mestre desfez o uso de um dado de prospecção");

        pedir(mestre, put("/api/v1/fichas/{f}/prospeccao", ficha)
                .content("{\"dadoProspeccaoConfigId\":%d,\"quantidade\":1}".formatted(dado)));
        assertThat(enviados())
                .containsExactly("ficha/prospeccao" + SO_OS_DOIS + "O Mestre mudou os dados de prospecção");
    }

    private Long idDoUso(Long ficha, Long dado) throws Exception {
        String corpo = pedir(dono, post("/api/v1/fichas/{f}/prospeccao/usar", ficha)
                .content("{\"dadoProspeccaoConfigId\":%d}".formatted(dado)));
        return ((Number) com.jayway.jsonpath.JsonPath.read(corpo, "$.usoId")).longValue();
    }

    @Test
    @DisplayName("anotações: o dono só é avisado do que ele pode (ou podia) ver, e sem título")
    void parteAnotacoes() throws Exception {
        Long ficha = novaFicha(mestre);
        String aviso = "O Mestre mexeu nas anotações";

        Long secreta = id(mestre, post("/api/v1/fichas/{f}/anotacoes", ficha)
                .content("{\"titulo\":\"Traição\",\"conteudo\":\"segredo\",\"tipoAnotacao\":\"MESTRE\"}"));
        assertThat(enviados()).containsExactly("ficha/anotacoes" + SO_MESTRE + aviso);

        pedir(mestre, put("/api/v1/fichas/{f}/anotacoes/{a}", ficha, secreta)
                .content("{\"visivelParaJogador\":true}"));
        assertThat(enviados()).containsExactly("ficha/anotacoes" + SO_OS_DOIS + aviso);

        // deixou de ver: precisa saber, para a anotação sair da tela
        pedir(mestre, put("/api/v1/fichas/{f}/anotacoes/{a}", ficha, secreta)
                .content("{\"visivelParaJogador\":false}"));
        assertThat(enviados()).containsExactly("ficha/anotacoes" + SO_OS_DOIS + aviso);

        pedir(mestre, delete("/api/v1/fichas/{f}/anotacoes/{a}", ficha, secreta));
        assertThat(enviados()).containsExactly("ficha/anotacoes" + SO_MESTRE + aviso);

        // "para todos" sem "para o jogador" não aparece na lista dele, então ele não é avisado
        pedir(mestre, post("/api/v1/fichas/{f}/anotacoes", ficha).content(
                "{\"titulo\":\"Boato\",\"conteudo\":\"c\",\"tipoAnotacao\":\"MESTRE\",\"visivelParaTodos\":true}"));
        assertThat(enviados()).containsExactly("ficha/anotacoes" + SO_MESTRE + aviso);
        assertThat(pedir(dono, get("/api/v1/fichas/{f}/anotacoes", ficha))).isEqualTo("[]");

        Long pasta = id(dono, post("/api/v1/fichas/{f}/anotacao-pastas", ficha).content("{\"nome\":\"Diário\"}"));
        String doJogador = "ficha/anotacoes" + SO_OS_DOIS + "O jogador mexeu nas anotações";
        assertThat(enviados()).containsExactly(doJogador);
        pedir(dono, put("/api/v1/fichas/{f}/anotacao-pastas/{p}", ficha, pasta).content("{\"nome\":\"Notas\"}"));
        assertThat(enviados()).containsExactly(doJogador);
        pedir(dono, delete("/api/v1/fichas/{f}/anotacao-pastas/{p}", ficha, pasta));
        assertThat(enviados()).containsExactly(doJogador);
    }

    @Test
    @DisplayName("imagens: adicionar, editar e apagar")
    void parteImagens() throws Exception {
        Long ficha = novaFicha(mestre);
        String aviso = "ficha/imagens" + SO_OS_DOIS + "O jogador mudou as imagens";

        Long imagem = id(dono, multipart("/api/v1/fichas/{f}/imagens", ficha)
                .file(new MockMultipartFile("arquivo", "a.png", "image/png",
                        new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}))
                .param("tipoImagem", "GALERIA"));
        assertThat(enviados()).containsExactly(aviso);
        pedir(dono, put("/api/v1/fichas/{f}/imagens/{i}", ficha, imagem).content("{\"titulo\":\"Retrato\"}"));
        assertThat(enviados()).containsExactly(aviso);
        pedir(dono, delete("/api/v1/fichas/{f}/imagens/{i}", ficha, imagem));
        assertThat(enviados()).containsExactly(aviso);
    }

    @Test
    @DisplayName("fichas: a lista muda ao criar, duplicar, excluir, mudar a situação e a visibilidade")
    void listaDeFichas() throws Exception {
        Long ficha = novaFicha(mestre);
        assertThat(enviados()).containsExactly("fichas" + SO_OS_DOIS + "O Mestre criou uma ficha");

        pedir(mestre, post("/api/v1/fichas/{f}/duplicar", ficha)
                .content("{\"novoNome\":\"Cópia\",\"manterJogador\":true}"));
        assertThat(enviados()).containsExactly("fichas" + SO_OS_DOIS + "O Mestre duplicou uma ficha");

        jdbc.update("update fichas set status='ATIVA' where id=?", ficha);
        pedir(mestre, put("/api/v1/fichas/{f}/status", ficha).content("{\"status\":\"MORTA\"}"));
        assertThat(enviados()).containsExactly("fichas" + SO_OS_DOIS + "O Mestre marcou uma ficha como morta");

        Long npc = novoNpc();
        assertThat(enviados()).containsExactly("fichas" + SO_MESTRE + "O Mestre criou uma ficha");

        String todosRecarregam = "fichas" + TODOS;
        pedir(mestre, post("/api/v1/fichas/{f}/visibilidade", npc)
                .content("{\"jogadoresIds\":[%d]}".formatted(dono.getId())));
        assertThat(enviados()).containsExactly(todosRecarregam);
        pedir(mestre, delete("/api/v1/fichas/{f}/visibilidade/{j}", npc, dono.getId()));
        assertThat(enviados()).containsExactly(todosRecarregam);
        pedir(mestre, patch("/api/v1/fichas/{f}/visibilidade/global", npc)
                .content("{\"visivelGlobalmente\":true}"));
        assertThat(enviados()).containsExactly(todosRecarregam);

        // NPC visível: o jogador fica sabendo que algo mudou, sem o texto
        pedir(mestre, delete("/api/v1/fichas/{f}", npc));
        assertThat(enviados())
                .containsExactly("fichas" + SO_MESTRE + "O Mestre excluiu uma ficha", "fichas [dono, outro]");
    }

    @Test
    @DisplayName("participantes: cada passo avisa o Mestre e a pessoa afetada")
    void participantes() throws Exception {
        Usuario novato = usuario("novato", "JOGADOR");
        String base = "/api/v1/jogos/{j}/participantes";
        String quem = "participantes [mestre, novato] ";

        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"entradaComAprovacao\":true}"));
        enviados();

        Long p = id(novato, post(base + "/solicitar", jogo.getId()));
        assertThat(enviados()).containsExactly(quem + "O jogador pediu para entrar no jogo");
        pedir(novato, delete(base + "/minha-solicitacao", jogo.getId()));
        assertThat(enviados()).containsExactly(quem + "O jogador cancelou o pedido de entrada");

        pedir(novato, post(base + "/solicitar", jogo.getId()));
        pedir(mestre, put(base + "/{p}/rejeitar", jogo.getId(), p));
        assertThat(enviados()).containsExactly(quem + "O Mestre recusou um pedido de entrada");

        pedir(novato, post(base + "/solicitar", jogo.getId()));
        pedir(mestre, put(base + "/{p}/aprovar", jogo.getId(), p));
        assertThat(enviados()).containsExactly(quem + "O Mestre aprovou um jogador");
        pedir(mestre, put(base + "/{p}/banir", jogo.getId(), p));
        assertThat(enviados()).containsExactly(quem + "O Mestre baniu um jogador");
        pedir(mestre, put(base + "/{p}/desbanir", jogo.getId(), p));
        assertThat(enviados()).containsExactly(quem + "O Mestre desbaniu um jogador");
        pedir(mestre, delete(base + "/{p}", jogo.getId(), p));
        assertThat(enviados()).containsExactly(quem + "O Mestre removeu um jogador");

        pedir(mestre, put("/api/v1/jogos/{j}/regras", jogo.getId()).content("{\"entradaComAprovacao\":false}"));
        enviados();
        pedir(novato, post(base + "/solicitar", jogo.getId()));
        assertThat(enviados()).containsExactly(quem + "O jogador entrou no jogo");

        // só o Mestre tem os dois papéis no próprio jogo
        pedir(mestre, post(base + "/entrar-como-jogador", jogo.getId()));
        assertThat(enviados())
                .containsExactly("participantes [mestre] O Mestre entrou também como jogador");
        pedir(mestre, delete(base + "/sair-como-jogador", jogo.getId()));
        assertThat(enviados()).containsExactly("participantes [mestre] O Mestre saiu do papel de jogador");
    }

    @Test
    @DisplayName("jogo: editar, ativar e excluir avisam todos os aprovados")
    void jogo() throws Exception {
        pedir(mestre, put("/api/v1/jogos/{j}", jogo.getId()).content("{\"nome\":\"Novo nome\"}"));
        assertThat(enviados()).containsExactly("jogo" + TODOS + " O Mestre mudou os dados do jogo");
        pedir(mestre, post("/api/v1/jogos/{j}/ativar", jogo.getId()));
        assertThat(enviados()).containsExactly("jogo" + TODOS + " O Mestre ativou o jogo");
        pedir(mestre, delete("/api/v1/jogos/{j}", jogo.getId()));
        assertThat(enviados()).containsExactly("jogo" + TODOS + " O Mestre excluiu o jogo");
    }
}
