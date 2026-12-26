package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.*;
import br.com.hydroom.rpg.fichacontrolador.dto.response.FichaProspeccaoResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.*;
import br.com.hydroom.rpg.fichacontrolador.model.enums.*;
import br.com.hydroom.rpg.fichacontrolador.repository.*;
import br.com.hydroom.rpg.fichacontrolador.service.configuracao.DadoProspeccaoConfiguracaoService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
@ActiveProfiles("test")
@DisplayName("BE-94: prospecção ganha com o 20 e fim de sessão")
class ProspeccaoDaSessaoIntegrationTest {

    @Autowired private ProspeccaoService service;
    @Autowired private SessaoDoJogoService sessaoService;
    @Autowired private br.com.hydroom.rpg.fichacontrolador.controller.SessaoDoJogoController sessaoController;
    @Autowired private RegrasJogoService regrasJogoService;
    @Autowired private DadoProspeccaoConfiguracaoService dadoService;
    @Autowired private FichaService fichaService;
    @Autowired private JogoService jogoService;
    @Autowired private FichaRepository fichaRepository;
    @Autowired private FichaProspeccaoRepository linhaRepository;
    @Autowired private DadoProspeccaoConfigRepository dadoRepository;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private JogoParticipanteRepository participanteRepository;
    @Autowired private EntityManager entityManager;

    private Usuario mestre;
    private Usuario jogador;
    private Jogo jogo;
    private Long fichaId;

    @BeforeEach
    void setUp() {
        mestre = usuario("MESTRE");
        jogador = usuario("JOGADOR");
        autenticarComo(mestre);
        jogo = jogoService.criarJogo(CriarJogoRequest.builder().nome("Sessão " + UUID.randomUUID()).build());
        participanteRepository.save(JogoParticipante.builder()
                .jogo(jogo).usuario(jogador).role(RoleJogo.JOGADOR).status(StatusParticipante.APROVADO).build());
        fichaId = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Kael", jogador.getId(), null, null, null, null, null, false)).getId();
        ficha(2, 0);
    }

    @Test
    @DisplayName("A tabela do Kael, linha por linha: a quantidade do Mestre fica em 1")
    void kael() {
        service.conceder(fichaId, new ConcederProspeccaoRequest(dado(6), 1));
        sincronizar();
        confere(1, 0, 0);

        autenticarComo(jogador);
        vinte();
        vinte();
        confere(1, 2, 2);

        usar(6, null);
        confere(1, 1, 2);

        autenticarComo(mestre);
        var encerrada = encerrar();
        confere(1, 0, 0);

        sessaoService.desfazer(jogo.getId(), encerrada);
        sincronizar();
        confere(1, 1, 2);
    }

    @Test
    @DisplayName("d4 para no 4 mesmo depois de usar; a mesma chave não soma duas vezes")
    void maximoEChave() {
        ficha(1, 0);
        autenticarComo(jogador);
        service.ganharComVinte(fichaId, new GanharComVinteRequest("mesma"));
        service.ganharComVinte(fichaId, new GanharComVinteRequest("mesma"));
        sincronizar();
        assertThat(item(4).ganhasNaSessao()).isEqualTo(1);
        vinte();
        usar(4, null);
        usar(4, null);
        vinte();
        vinte();
        assertThatThrownBy(this::vinte).hasMessage("Você já ganhou as 4 desta sessão.");
        assertThat(item(4).maximoNaSessao()).isEqualTo(4);
    }

    @Test
    @DisplayName("Renascer no meio mantém os d4 e conta os d6 do zero; o dado da etapa entra sem linha")
    void renascerNoMeio() {
        ficha(1, 0);
        vinte();
        ficha(2, 0);
        assertThat(item(4).quantidade()).isEqualTo(1);
        assertThat(item(4).maximoNaSessao()).isNull();
        assertThat(item(6).ganhasNaSessao()).isZero();
        assertThat(item(6).maximoNaSessao()).isEqualTo(6);
    }

    @Test
    @DisplayName("Recusas do 20")
    void recusas() {
        ficha(0, 0);
        assertThatThrownBy(this::vinte).hasMessage("Só quem renasceu ganha prospecção com o 20.");
        ficha(1, 0);
        fichaRepository.findById(fichaId).orElseThrow().setStatus(FichaStatus.RASCUNHO);
        sincronizar();
        assertThatThrownBy(this::vinte).hasMessage("Este personagem ainda é rascunho.");
        fichaRepository.findById(fichaId).orElseThrow().setStatus(FichaStatus.MORTA);
        sincronizar();
        assertThatThrownBy(this::vinte).hasMessage("Esta ficha está encerrada.");
        ficha(1, 0);
        escada(new EscadaRequest(List.of(new EscadaRequest.Etapa(dado(4), 0)), null, null));
        assertThatThrownBy(this::vinte).hasMessage("Esta etapa não dá prospecção.");
        escada(new EscadaRequest(null, null, true, null, null, null, null));
        escada(new EscadaRequest(null, null, null, null, null, false, null));
        assertThatThrownBy(this::vinte).hasMessage("Neste jogo o 20 não dá prospecção.");
    }

    @Test
    @DisplayName("Reverter: volta na mesma sessão, não volta depois de encerrar, volta depois de desfazer")
    void reverter() {
        ficha(1, 0);
        vinte();
        var uso = usar(4, null);
        assertThat(uso.devolve()).isTrue();
        var encerrada = encerrar();
        assertThat(service.listarUsos(fichaId).get(0).devolve()).isFalse();
        service.reverter(fichaId, uso.usoId());
        sincronizar();
        assertThat(item(4).quantidade()).isZero();
        sessaoService.desfazer(jogo.getId(), encerrada);
        sincronizar();
        assertThat(item(4).quantidade()).isEqualTo(1);
    }

    @Test
    @DisplayName("Uso do dado do Mestre reverte como antes; sem saldo recusa")
    void usoDoMestre() {
        service.conceder(fichaId, new ConcederProspeccaoRequest(dado(6), 1));
        sincronizar();
        var uso = usar(6, null);
        assertThat(item(6).quantidade()).isZero();
        assertThatThrownBy(() -> usar(6, null)).isInstanceOf(ValidationException.class);
        service.reverter(fichaId, uso.usoId());
        sincronizar();
        assertThat(item(6).quantidade()).isEqualTo(1);
    }

    @Test
    @DisplayName("Anular erro: só quem ascendeu, com o dado da etapa")
    void anularErro() {
        ficha(5, 0);
        vinte();
        assertThatThrownBy(() -> usar(12, true)).hasMessage("Só quem ascendeu anula um erro crítico.");
        ficha(5, 1);
        assertThatThrownBy(() -> usar(10, true)).hasMessage("Para anular o erro, use o d12.");
        assertThat(usar(12, true).anulaErro()).isTrue();
        assertThatThrownBy(() -> usar(12, true)).isInstanceOf(ValidationException.class);
    }

    @Test
    @DisplayName("Renascimento desligado: anular erro recusa, o uso comum segue")
    void anularComParteDesligada() {
        ficha(5, 1);
        service.conceder(fichaId, new ConcederProspeccaoRequest(dado(12), 2));
        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        sincronizar();

        assertThatThrownBy(() -> usar(12, true)).hasMessage(ParteDoJogo.RENASCIMENTO.getRecusa());
        assertThat(usar(12, null).anulaErro()).isFalse();
        assertThat(item(12).quantidade()).isEqualTo(1);
    }

    @Test
    @DisplayName("Dado apagado depois de gasto: listas, confirmar e reverter continuam, com o nome")
    void dadoApagadoDepoisDeGasto() {
        service.conceder(fichaId, new ConcederProspeccaoRequest(dado(8), 2));
        sincronizar();
        var confirmado = usar(8, null);
        var pendente = usar(8, null);
        Long d8 = dado(8);
        String nome = confirmado.dadoNome();
        dadoService.deletar(d8);
        sincronizar();

        assertThat(service.listarUsos(fichaId)).hasSize(2)
                .allMatch(u -> u.dadoNome().equals(nome) && u.dadoProspeccaoConfigId().equals(d8));
        assertThat(service.listarPendentesJogo(jogo.getId())).extracting(u -> u.dadoNome()).containsExactly(nome, nome);
        assertThat(service.listar(fichaId)).noneMatch(p -> p.dadoProspeccaoConfigId().equals(d8));
        sincronizar();
        assertThat(service.confirmar(fichaId, confirmado.usoId()).dadoNome()).isEqualTo(nome);
        sincronizar();
        assertThat(service.reverter(fichaId, pendente.usoId()).dadoNome()).isEqualTo(nome);
    }

    @Test
    @DisplayName("Dado apagado antes do uso: não se usa nem se concede, e a lista abre")
    void dadoApagadoAntesDoUso() {
        Long d8 = dado(8);
        dadoService.deletar(d8);
        sincronizar();

        assertThatThrownBy(() -> service.usar(fichaId, new UsarProspeccaoRequest(d8)))
                .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> service.conceder(fichaId, new ConcederProspeccaoRequest(d8, 1)))
                .isInstanceOf(br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException.class);
        assertThat(service.listarUsos(fichaId)).isEmpty();
    }

    @Test
    @DisplayName("Desfazer um ganho: usado recusa, sessão acabada recusa, repetido responde igual")
    void desfazerGanho() {
        ficha(1, 0);
        vinte();
        Long ganho = service.listarGanhos(fichaId).get(0).id();
        var uso = usar(4, null);
        assertThatThrownBy(() -> service.desfazerGanho(fichaId, ganho))
                .hasMessage("Esse dado já foi usado. O Mestre precisa devolver o uso antes.");
        service.reverter(fichaId, uso.usoId());
        sincronizar();
        service.desfazerGanho(fichaId, ganho);
        service.desfazerGanho(fichaId, ganho);
        sincronizar();
        assertThat(item(4).ganhasNaSessao()).isZero();
        assertThat(service.listarGanhos(fichaId)).singleElement().matches(g -> g.desfeito());

        vinte();
        Long outro = service.listarGanhos(fichaId).get(0).id();
        encerrar();
        assertThatThrownBy(() -> service.desfazerGanho(fichaId, outro)).hasMessage("Essa sessão já acabou.");
    }

    @Test
    @DisplayName("Encerrar duas vezes com o mesmo atual grava um; ganhar e desfazer soma os dois")
    void encerrarEDesfazer() {
        ficha(1, 0);
        vinte();
        var antes = sessaoService.buscar(jogo.getId());
        assertThat(antes.sobras()).singleElement().matches(s -> s.quantidade() == 1 && s.nome().equals("Kael"));
        Long primeira = encerrar();
        var repetida = sessaoService.encerrar(jogo.getId(), antes.atual());
        assertThat(repetida.ultima().id()).isEqualTo(primeira);
        vinte();
        sessaoService.desfazer(jogo.getId(), primeira);
        sessaoService.desfazer(jogo.getId(), primeira);
        sincronizar();
        assertThat(item(4).quantidade()).isEqualTo(2);
        assertThat(item(4).ganhasNaSessao()).isEqualTo(2);

        Long segunda = encerrar();
        encerrar();
        assertThatThrownBy(() -> sessaoService.desfazer(jogo.getId(), segunda))
                .hasMessage("Só dá para desfazer a última sessão encerrada.");
    }

    @Test
    @DisplayName("Sem perder no fim, o dado fica e as ganhas zeram; religar não ressuscita o perdido")
    void perdeNoFim() {
        ficha(1, 0);
        vinte();
        encerrar();
        escada(new EscadaRequest(null, null, null, null, null, null, false));
        assertThat(item(4).quantidade()).isZero();
        vinte();
        encerrar();
        assertThat(item(4).quantidade()).isEqualTo(1);
        assertThat(item(4).ganhasNaSessao()).isZero();
    }

    @Test
    @DisplayName("Só o Mestre mexe na sessão")
    void soOMestre() {
        autenticarComo(jogador);
        assertThatThrownBy(() -> sessaoController.buscar(jogo.getId())).isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> sessaoController.desfazer(jogo.getId(), 1L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    @DisplayName("Parte desligada zera tudo; dado com saldo não se apaga e conta no efeito")
    void partesEDado() {
        ficha(1, 0);
        vinte();
        assertThatThrownBy(() -> dadoService.deletar(dado(4))).isInstanceOf(ConflictException.class);
        assertThat(regrasJogoService.efeito(jogo.getId(), ParteDoJogo.PROSPECCAO).personagens()).isEqualTo(1);

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, false), null));
        sincronizar();
        assertThat(service.listar(fichaId)).allMatch(p -> p.daSessao() == 0);
        assertThatThrownBy(this::vinte).isInstanceOf(BusinessException.class);

        regrasJogoService.atualizar(jogo.getId(), new AtualizarRegrasJogoRequest(
                Map.of(ParteDoJogo.RENASCIMENTO, true), null));
        sincronizar();
        usar(4, null);
        dadoService.deletar(dado(4));
    }

    @Test
    @DisplayName("d12 vai até 12; máximo gravado 2 vale")
    void outrosMaximos() {
        ficha(5, 0);
        for (int i = 0; i < 12; i++) {
            vinte();
        }
        assertThatThrownBy(this::vinte).hasMessage("Você já ganhou as 12 desta sessão.");
        ficha(1, 0);
        escada(new EscadaRequest(List.of(new EscadaRequest.Etapa(dado(4), 2)), null, null));
        vinte();
        vinte();
        assertThatThrownBy(this::vinte).hasMessage("Você já ganhou as 2 desta sessão.");
    }

    @Test
    @DisplayName("NPC: só o Mestre ganha")
    void npc() {
        Long npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Guarda", null, null, null, null, null, null, true)).getId();
        Ficha ficha = fichaRepository.findById(npc).orElseThrow();
        ficha.setRenascimentos(1);
        ficha.setStatus(FichaStatus.ATIVA);
        sincronizar();
        service.ganharComVinte(npc, new GanharComVinteRequest("npc-1"));
        autenticarComo(jogador);
        assertThatThrownBy(() -> service.ganharComVinte(npc, new GanharComVinteRequest("npc-2")))
                .isInstanceOf(br.com.hydroom.rpg.fichacontrolador.exception.ForbiddenException.class);
        assertThatThrownBy(() -> service.ganharComVinte(fichaId, new GanharComVinteRequest("npc-1")))
                .hasMessage("Essa chave já foi usada em outra ficha.");
    }

    @Test
    @DisplayName("temRenascido: só personagem ativo que não é NPC nem companheiro")
    void temRenascido() {
        ficha(0, 0);
        assertThat(sessaoService.buscar(jogo.getId()).temRenascido()).isFalse();

        Long npc = fichaService.criar(new CreateFichaRequest(
                jogo.getId(), "Guarda", null, null, null, null, null, null, true)).getId();
        Ficha outra = fichaRepository.findById(npc).orElseThrow();
        outra.setRenascimentos(1);
        outra.setStatus(FichaStatus.ATIVA);
        sincronizar();
        assertThat(sessaoService.buscar(jogo.getId()).temRenascido()).isFalse();

        ficha(1, 0);
        fichaRepository.findById(fichaId).orElseThrow().setStatus(FichaStatus.MORTA);
        sincronizar();
        assertThat(sessaoService.buscar(jogo.getId()).temRenascido()).isFalse();

        ficha(1, 0);
        assertThat(sessaoService.buscar(jogo.getId()).temRenascido()).isTrue();

        fichaRepository.findById(fichaId).orElseThrow().setDonoFichaId(npc);
        sincronizar();
        assertThat(sessaoService.buscar(jogo.getId()).temRenascido()).isFalse();
    }

    @Test
    @DisplayName("O GET da sessão faz o mesmo número de consultas com 1 e com 10 fichas")
    void consultasDaSessao() {
        ficha(1, 0);
        vinte();
        long comUma = consultasDoGet();
        for (int i = 0; i < 9; i++) {
            Long id = fichaService.criar(new CreateFichaRequest(
                    jogo.getId(), "Outro " + i, null, null, null, null, null, null, false)).getId();
            Ficha ficha = fichaRepository.findById(id).orElseThrow();
            ficha.setRenascimentos(1);
            ficha.setStatus(FichaStatus.ATIVA);
            sincronizar();
            service.ganharComVinte(id, new GanharComVinteRequest(UUID.randomUUID().toString()));
        }
        assertThat(consultasDoGet()).isEqualTo(comUma);
        assertThat(sessaoService.buscar(jogo.getId()).sobras()).hasSize(10);
    }

    private long consultasDoGet() {
        sincronizar();
        var estatisticas = entityManager.getEntityManagerFactory()
                .unwrap(org.hibernate.SessionFactory.class).getStatistics();
        estatisticas.setStatisticsEnabled(true);
        estatisticas.clear();
        sessaoService.buscar(jogo.getId());
        long total = estatisticas.getPrepareStatementCount();
        estatisticas.setStatisticsEnabled(false);
        return total;
    }

    private void confere(int doMestre, int daSessao, int ganhas) {
        var d6 = item(6);
        assertThat(d6.quantidade()).isEqualTo(doMestre + daSessao);
        assertThat(d6.daSessao()).isEqualTo(daSessao);
        assertThat(d6.ganhasNaSessao()).isEqualTo(ganhas);
        assertThat(d6.maximoNaSessao()).isEqualTo(6);
        assertThat(linhaRepository.findByFichaIdAndDadoProspeccaoConfigId(fichaId, dado(6)).orElseThrow()
                .getQuantidade()).isEqualTo(doMestre);
    }

    private FichaProspeccaoResponse item(int faces) {
        Long dado = dado(faces);
        return service.listar(fichaId).stream()
                .filter(p -> p.dadoProspeccaoConfigId().equals(dado)).findFirst().orElseThrow();
    }

    private void vinte() {
        service.ganharComVinte(fichaId, new GanharComVinteRequest(UUID.randomUUID().toString()));
        sincronizar();
    }

    private br.com.hydroom.rpg.fichacontrolador.dto.response.ProspeccaoUsoResponse usar(int faces, Boolean anula) {
        var uso = service.usar(fichaId, new UsarProspeccaoRequest(dado(faces), anula));
        sincronizar();
        return uso;
    }

    private Long encerrar() {
        var resposta = sessaoService.encerrar(jogo.getId(), sessaoService.buscar(jogo.getId()).atual());
        sincronizar();
        return resposta.ultima().id();
    }

    private void escada(EscadaRequest request) {
        regrasJogoService.salvarEscada(jogo.getId(), request);
        sincronizar();
    }

    private void ficha(int renascimentos, int ascensoes) {
        Ficha ficha = fichaRepository.findById(fichaId).orElseThrow();
        ficha.setRenascimentos(renascimentos);
        ficha.setAscensoes(ascensoes);
        ficha.setStatus(FichaStatus.ATIVA);
        sincronizar();
    }

    private Long dado(int faces) {
        return dadoRepository.findByJogoIdOrderByOrdemExibicao(jogo.getId()).stream()
                .filter(d -> d.getNumeroFaces() == faces).findFirst().map(DadoProspeccaoConfig::getId)
                .orElse(-1L);
    }

    private Usuario usuario(String role) {
        String id = UUID.randomUUID().toString();
        return usuarioRepository.save(Usuario.builder()
                .nome(role).email(id + "@test.com").provider("google").providerId(id).role(role).build());
    }

    private void autenticarComo(Usuario usuario) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario.getEmail(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRole()))));
    }

    private void sincronizar() {
        entityManager.flush();
        entityManager.clear();
    }
}
