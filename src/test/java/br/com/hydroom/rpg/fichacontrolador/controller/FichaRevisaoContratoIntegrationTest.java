package br.com.hydroom.rpg.fichacontrolador.controller;

import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Revisão do BE-2: a ficha não pode parar de salvar")
class FichaRevisaoContratoIntegrationTest extends ContratoMvcTestBase {

    @Autowired private ConfiguracaoNivelRepository nivelRepository;
    @Autowired private ClassePontosConfigRepository classePontosRepository;
    @Autowired private FichaVantagemRepository fichaVantagemRepository;
    @Autowired private ConfiguracaoRacaRepository racaRepository;
    @Autowired private VantagemConfigRepository vantagemRepository;
    @Autowired private VantagemPreRequisitoRepository preRequisitoRepository;
    @Autowired private ConfiguracaoClasseRepository classeRepository;
    @Autowired private ClasseVantagemPreDefinidaRepository classeVantagemRepository;

    // ==================== PRÉ-REQUISITO ====================

    @Test
    @DisplayName("Quem comprou só um dos requisitos alternativos continua salvando a ficha")
    void requisitoAlternativoNaoTravaOSalvar() throws Exception {
        VantagemConfig a = vantagem("Requisito A");
        VantagemConfig b = vantagem("Requisito B");
        VantagemConfig alvo = vantagem("Alvo");
        exigir(alvo, a);
        exigir(alvo, b);
        Long ficha = criarFicha("");

        comprar(ficha, b).andExpect(status().isCreated());
        comprar(ficha, alvo).andExpect(status().isCreated());

        renomear(ficha).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Depois de o Mestre revogar o requisito a ficha salva, mas não sobe de nível sem ele")
    void revogarRequisitoNaoTravaOSalvar() throws Exception {
        VantagemConfig requisito = vantagem("Requisito");
        VantagemConfig alvo = vantagem("Alvo");
        exigir(alvo, requisito);
        Long ficha = criarFicha("");
        Long comprada = idDe(comprar(ficha, requisito));
        Long dependente = idDe(comprar(ficha, alvo));

        como(mestre, delete("/api/v1/fichas/{f}/vantagens/{v}", ficha, comprada)).andExpect(status().isNoContent());

        renomear(ficha).andExpect(status().isOk());
        como(jogador, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, dependente))
                .andExpect(status().isBadRequest());
        como(jogador, get("/api/v1/fichas/{f}/vantagens/disponiveis", ficha))
                .andExpect(jsonPath("$[?(@.vantagemConfigId == %d)].podeComprar".formatted(alvo.getId()))
                        .value(false));

        comprar(ficha, requisito).andExpect(status().isCreated()).andExpect(jsonPath("$.nivelAtual").value(1));
        como(jogador, put("/api/v1/fichas/{f}/vantagens/{v}", ficha, dependente)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("Vantagem pré-definida da classe com requisito não trava o salvar")
    void preDefinidaComRequisitoNaoTravaOSalvar() throws Exception {
        VantagemConfig alvo = vantagem("Alvo da Classe");
        exigir(alvo, vantagem("Requisito não concedido"));
        ClassePersonagem classe = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Classe Predefinida").ordemExibicao(90).build());
        classeVantagemRepository.save(ClasseVantagemPreDefinida.builder()
                .classePersonagem(classe).vantagemConfig(alvo).nivel(1).build());
        Long ficha = criarFicha(",\"classeId\":" + classe.getId());

        renomear(ficha).andExpect(status().isOk());
    }

    // ==================== APTIDÃO EXCLUÍDA ====================

    @Test
    @DisplayName("Excluir uma aptidão devolve os pontos ao saldo e a distribuição continua funcionando")
    void aptidaoExcluidaDevolveOsPontos() throws Exception {
        NivelConfig nivelUm = nivelRepository.findByJogoIdAndNivel(jogo.getId(), 1).orElseThrow();
        nivelUm.setPontosAptidao(3);
        nivelRepository.save(nivelUm);
        Long ficha = criarFicha("");
        var lista = como(jogador, get("/api/v1/fichas/{f}/aptidoes", ficha));
        Long some = ((Number) ler(lista, "$[0].aptidaoConfigId")).longValue();
        Long fica = ((Number) ler(lista, "$[1].aptidaoConfigId")).longValue();
        distribuirAptidao(ficha, some, 3).andExpect(status().isOk());

        como(mestre, delete("/api/v1/configuracoes/aptidoes/{a}", some)).andExpect(status().isNoContent());

        como(jogador, get("/api/v1/fichas/{f}/resumo", ficha))
                .andExpect(jsonPath("$.pontosAptidaoDisponiveis").value(3));
        distribuirAptidao(ficha, fica, 3).andExpect(status().isOk());
        renomear(ficha).andExpect(status().isOk());
    }

    // ==================== RAÇA OU CLASSE EXCLUÍDA ====================

    @Test
    @DisplayName("Ficha com raça excluída compra e sobe vantagem sem erro, e a exclusiva de outra é recusada")
    void racaExcluidaNaoDerrubaACompra() throws Exception {
        Raca excluida = racaRepository.save(Raca.builder().jogo(jogo).nome("Raça Passageira").ordemExibicao(90).build());
        Raca outra = racaRepository.save(Raca.builder().jogo(jogo).nome("Raça Que Fica").ordemExibicao(91).build());
        VantagemConfig livre = vantagem("Livre");
        VantagemConfig exclusiva = vantagem("Exclusiva");
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(exclusiva).tipo(TipoPreRequisito.RACA).raca(outra).build());
        Long comRaca = criarFicha(",\"racaId\":" + excluida.getId());
        como(mestre, delete("/api/v1/configuracoes/racas/{r}", excluida.getId())).andExpect(status().isNoContent());

        comprar(comRaca, exclusiva).andExpect(status().isBadRequest());
        Long comprada = idDe(comprar(comRaca, livre).andExpect(status().isCreated()));
        como(jogador, put("/api/v1/fichas/{f}/vantagens/{v}", comRaca, comprada)).andExpect(status().isOk());
    }

    // ==================== SALDO AO CONCLUIR E AO TROCAR ====================

    @Test
    @DisplayName("Concluir com vantagem acima do saldo é recusado dizendo quanto falta")
    void concluirConfereSaldoDeVantagem() throws Exception {
        var generos = como(mestre, get("/api/v1/configuracoes/generos").param("jogoId", jogo.getId().toString()));
        var indoles = como(mestre, get("/api/v1/configuracoes/indoles").param("jogoId", jogo.getId().toString()));
        var presencas = como(mestre, get("/api/v1/configuracoes/presencas").param("jogoId", jogo.getId().toString()));
        Raca raca = racaRepository.save(Raca.builder().jogo(jogo).nome("Raça Livre").ordemExibicao(92).build());
        ClassePersonagem classe = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Classe Livre").ordemExibicao(92).build());
        Long ficha = criarFicha(",\"racaId\":%d,\"classeId\":%d,\"generoId\":%s,\"indoleId\":%s,\"presencaId\":%s"
                .formatted(raca.getId(), classe.getId(), ler(generos, "$[0].id"), ler(indoles, "$[0].id"),
                        ler(presencas, "$[0].id")));
        Long comprada = idDe(comprar(ficha, vantagem("Cara")));
        int saldo = saldoDeVantagem(ficha);
        FichaVantagem registro = fichaVantagemRepository.findById(comprada).orElseThrow();
        registro.setCustoPago(saldo + 3);
        fichaVantagemRepository.save(registro);

        como(jogador, put("/api/v1/fichas/{f}/completar", ficha))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(
                        "Faltam 3 pontos de vantagem: remova ou troque alguma"));
    }

    @Test
    @DisplayName("Trocar de classe com pontos de atributo a mais diz quantos tirar")
    void trocarDeClasseDizQuantosPontosTirar() throws Exception {
        NivelConfig nivelUm = nivelRepository.findByJogoIdAndNivel(jogo.getId(), 1).orElseThrow();
        nivelUm.setPontosAtributo(3);
        nivelRepository.save(nivelUm);
        ClassePersonagem comPontos = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Classe Com Pontos").ordemExibicao(93).build());
        ClassePersonagem semPontos = classeRepository.save(ClassePersonagem.builder()
                .jogo(jogo).nome("Classe Sem Pontos").ordemExibicao(94).build());
        classePontosRepository.save(ClassePontosConfig.builder()
                .classePersonagem(comPontos).nivel(1).pontosAtributo(2).pontosVantagem(0).build());
        Long ficha = criarFicha(",\"classeId\":" + comPontos.getId());
        var atributos = como(jogador, get("/api/v1/fichas/{f}/atributos", ficha));
        como(jogador, put("/api/v1/fichas/{f}/atributos", ficha)
                .content("[{\"atributoConfigId\":%s,\"base\":5}]".formatted(ler(atributos, "$[0].atributoConfigId").toString())))
                .andExpect(status().isOk());

        como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"classeId\":%d}".formatted(semPontos.getId())))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(
                        "Pontos de atributo excedidos: distribuídos 5, disponíveis 3. Retire 2."));
    }

    // ==================== APOIO ====================

    private VantagemConfig vantagem(String nome) {
        return vantagemRepository.save(VantagemConfig.builder()
                .jogo(jogo).nome(nome).sigla(null).formulaCusto("0").nivelMaximo(3)
                .tipoVantagem(TipoVantagem.VANTAGEM).ordemExibicao(90).build());
    }

    private void exigir(VantagemConfig alvo, VantagemConfig requisito) {
        preRequisitoRepository.save(VantagemPreRequisito.builder()
                .vantagem(alvo).tipo(TipoPreRequisito.VANTAGEM).requisito(requisito).nivelMinimo(1).build());
    }

    private Long criarFicha(String extra) throws Exception {
        if (participanteRepository.findByJogoIdAndUsuarioId(jogo.getId(), jogador.getId()).isEmpty()) {
            participar(jogo, jogador, RoleJogo.JOGADOR, StatusParticipante.APROVADO);
        }
        return idDe(como(jogador, post("/api/v1/jogos/{j}/fichas", jogo.getId())
                .content("{\"jogoId\":%d,\"nome\":\"Heroi\"%s}".formatted(jogo.getId(), extra)))
                .andExpect(status().isCreated()));
    }

    private org.springframework.test.web.servlet.ResultActions comprar(Long ficha, VantagemConfig config)
            throws Exception {
        return como(jogador, post("/api/v1/fichas/{f}/vantagens", ficha)
                .content("{\"vantagemConfigId\":%d}".formatted(config.getId())));
    }

    private org.springframework.test.web.servlet.ResultActions renomear(Long ficha) throws Exception {
        return como(jogador, put("/api/v1/fichas/{f}", ficha).content("{\"nome\":\"Renomeado\"}"));
    }

    private org.springframework.test.web.servlet.ResultActions distribuirAptidao(Long ficha, Long aptidao, int base)
            throws Exception {
        return como(jogador, put("/api/v1/fichas/{f}/aptidoes", ficha)
                .content("[{\"aptidaoConfigId\":%d,\"base\":%d}]".formatted(aptidao, base)));
    }

    private int saldoDeVantagem(Long ficha) throws Exception {
        return ((Number) ler(como(jogador, get("/api/v1/fichas/{f}/resumo", ficha)),
                "$.pontosVantagemDisponiveis")).intValue()
                + fichaVantagemRepository.findByFichaIdWithConfig(ficha).stream()
                        .mapToInt(FichaVantagem::getCustoPago).sum();
    }

    private Long idDe(org.springframework.test.web.servlet.ResultActions resultado) throws Exception {
        return ((Number) ler(resultado, "$.id")).longValue();
    }
}
