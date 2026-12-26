package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.model.Ficha;
import br.com.hydroom.rpg.fichacontrolador.model.FichaEssencia;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVida;
import br.com.hydroom.rpg.fichacontrolador.model.FichaVidaMembro;
import br.com.hydroom.rpg.fichacontrolador.model.FotoDoRenascimento;
import br.com.hydroom.rpg.fichacontrolador.model.enums.FichaStatus;
import br.com.hydroom.rpg.fichacontrolador.model.enums.ParteDoJogo;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaAcaoSessaoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaEssenciaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaMembroRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaVidaRepository;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Eventos;
import br.com.hydroom.rpg.fichacontrolador.service.eventos.Parte;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

/**
 * Subir de nível enche vida, essência e membros, e os pontos do nível distribuídos depois entram
 * também no atual. Quem chama já travou a ficha.
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
@RequiredArgsConstructor
public class RecuperacaoDoNivel {

    private final FichaVidaRepository vidaRepository;
    private final FichaEssenciaRepository essenciaRepository;
    private final FichaVidaMembroRepository membroRepository;
    private final FichaAcaoSessaoRepository acaoRepository;
    private final PartesDoJogoService partesDoJogoService;
    private final Eventos eventos;

    /**
     * Chamado depois do recálculo de uma mudança de XP, já com os máximos novos. Descer não enche nem
     * esvazia: só deixa de somar os pontos distribuídos.
     *
     * @return se a ficha saiu cheia
     */
    public boolean aposMudarDeNivel(Ficha ficha, int nivelAnterior) {
        int nivel = Objects.requireNonNullElse(ficha.getNivel(), 1);
        if (nivel == nivelAnterior) {
            return false;
        }
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElse(null);
        FichaEssencia essencia = essenciaRepository.findByFichaId(ficha.getId()).orElse(null);
        if (vida == null || essencia == null) {
            return false;
        }
        if (nivel < nivelAnterior) {
            fechar(vida, essencia);
            return false;
        }
        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        if (!partes.subirNivelRecupera() || encerrada(ficha)) {
            return false;
        }
        encherTudo(ficha, vida, essencia, partes);
        // Uma subida em cima de outra mantém o que já foi somado
        vida.setGanhoNivel(Objects.requireNonNullElse(vida.getGanhoNivel(), 0));
        vida.setDevidoNivel(0);
        essencia.setGanhoNivel(Objects.requireNonNullElse(essencia.getGanhoNivel(), 0));
        essencia.setDevidoNivel(0);
        vidaRepository.save(vida);
        essenciaRepository.save(essencia);
        eventos.ficha(ficha, Parte.ESTADO, "recuperou vida e essência ao subir de nível");
        return true;
    }

    /**
     * Depois do recálculo de quem renasceu: enche como ao subir de nível, com a conta dos pontos
     * começando do zero. Com a regra desligada, o atual só respeita o máximo novo.
     *
     * @return se a ficha saiu cheia
     */
    public boolean aoRenascer(Ficha ficha) {
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        FichaEssencia essencia = essenciaRepository.findByFichaId(ficha.getId()).orElseThrow();
        PartesDoJogo partes = partesDoJogoService.doJogo(ficha.getJogo().getId());
        boolean enche = partes.subirNivelRecupera();
        if (enche) {
            encherTudo(ficha, vida, essencia, partes);
            vida.setGanhoNivel(0);
            vida.setDevidoNivel(0);
            essencia.setGanhoNivel(0);
            essencia.setDevidoNivel(0);
            eventos.ficha(ficha, Parte.ESTADO, null);
        } else {
            fechar(vida, essencia);
        }
        vidaRepository.save(vida);
        essenciaRepository.save(essencia);
        return enche;
    }

    /**
     * Nada enche; os pontos distribuídos no ciclo desfeito deixam de contar.
     *
     * @param voltar os atuais de antes do ato; nulo deixa os de agora
     */
    public void aoDesfazerRenascimento(Ficha ficha, FotoDoRenascimento.Atual voltar) {
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        FichaEssencia essencia = essenciaRepository.findByFichaId(ficha.getId()).orElseThrow();
        fechar(vida, essencia);
        if (voltar != null) {
            vida.setVidaAtual(Math.min(voltar.vida(), vida.tetoOuTotal()));
            essencia.setEssenciaAtual(Math.min(voltar.essencia(), essencia.tetoOuTotal()));
            eventos.ficha(ficha, Parte.ESTADO, null);
        }
        vidaRepository.save(vida);
        essenciaRepository.save(essencia);
    }

    /** Os pontos já distribuídos deixam de somar no atual; a vida e a essência ficam como estão. */
    public void fecharConta(Ficha ficha) {
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElse(null);
        FichaEssencia essencia = essenciaRepository.findByFichaId(ficha.getId()).orElse(null);
        if (vida != null && essencia != null) {
            fechar(vida, essencia);
            vidaRepository.save(vida);
            essenciaRepository.save(essencia);
        }
    }

    /** Como estão gravados: a penalidade temporária só corta na leitura. */
    public FotoDoRenascimento.Atual atuais(Ficha ficha) {
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElseThrow();
        FichaEssencia essencia = essenciaRepository.findByFichaId(ficha.getId()).orElseThrow();
        return new FotoDoRenascimento.Atual(Objects.requireNonNullElse(vida.getVidaAtual(), vida.tetoOuTotal()),
                Objects.requireNonNullElse(essencia.getEssenciaAtual(), essencia.tetoOuTotal()));
    }

    private void encherTudo(Ficha ficha, FichaVida vida, FichaEssencia essencia, PartesDoJogo partes) {
        List<FichaVidaMembro> membros = membroRepository.findByFichaId(ficha.getId());
        // Como no restaurar: o que veio antes não se desfaz por cima da vida cheia. Item fica de fora.
        acaoRepository.findByFichaIdAndRestauradaIsNull(ficha.getId()).stream()
                .filter(a -> a.vidaGravada() != 0 || a.essenciaGravada() != 0 || a.getMembroId() != null
                        || a.getMembrosCurados() != null)
                .forEach(a -> a.setRestaurada(true));
        // As condições continuam: só o descanso as encerra
        FichaVidaService.encher(vida, partes.ligada(ParteDoJogo.ESSENCIA) ? essencia : null, membros);
        membroRepository.saveAll(membros);
    }

    /**
     * Envolve o recálculo de quem gasta (ou devolve) pontos: o que o máximo ganhar entra no atual, e
     * o que desfizer sai na mesma medida.
     */
    public void acompanhar(Ficha ficha, Runnable recalculo) {
        FichaVida vida = vidaRepository.findByFichaId(ficha.getId()).orElse(null);
        FichaEssencia essencia = essenciaRepository.findByFichaId(ficha.getId()).orElse(null);
        // Com a regra desligada, mexer nos pontos fecha a janela: religar não devolve o que saiu
        if (vida != null && essencia != null
                && !partesDoJogoService.doJogo(ficha.getJogo().getId()).subirNivelRecupera()) {
            // Em rascunho o devido é o dano que não coube no máximo: quem cuida dele é o recálculo
            if (ficha.getStatus() == FichaStatus.RASCUNHO) {
                vida.setGanhoNivel(null);
                essencia.setGanhoNivel(null);
            } else {
                fechar(vida, essencia);
            }
        }
        // Rascunho o recálculo já acompanha
        if (vida == null || essencia == null || vida.getGanhoNivel() == null
                || ficha.getStatus() == FichaStatus.RASCUNHO || encerrada(ficha)) {
            recalculo.run();
            return;
        }
        // Antes do recálculo, que corta o atual no máximo novo
        Saldo daVida = Saldo.de(vida.getVidaAtual(), vida.tetoOuTotal(),
                vida.getGanhoNivel(), vida.getDevidoNivel());
        Saldo daEssencia = Saldo.de(essencia.getEssenciaAtual(), essencia.tetoOuTotal(),
                essencia.getGanhoNivel(), essencia.getDevidoNivel());

        recalculo.run();

        Saldo novaVida = daVida.comTeto(vida.tetoOuTotal());
        vida.setVidaAtual(novaVida.atual());
        vida.setGanhoNivel(novaVida.ganho());
        vida.setDevidoNivel(novaVida.devido());
        Saldo novaEssencia = daEssencia.comTeto(essencia.tetoOuTotal());
        essencia.setEssenciaAtual(novaEssencia.atual());
        essencia.setGanhoNivel(novaEssencia.ganho());
        essencia.setDevidoNivel(novaEssencia.devido());
        vidaRepository.save(vida);
        essenciaRepository.save(essencia);
    }

    /** Só leitura: se os próximos pontos distribuídos entram inteiros no atual. */
    static boolean pontosSomam(Ficha ficha, FichaVida vida, FichaEssencia essencia, PartesDoJogo partes) {
        return partes.subirNivelRecupera() && !encerrada(ficha) && ficha.getStatus() != FichaStatus.RASCUNHO
                && vida.getGanhoNivel() != null && semDivida(vida.getDevidoNivel())
                && (!partes.ligada(ParteDoJogo.ESSENCIA) || semDivida(essencia.getDevidoNivel()));
    }

    private static boolean semDivida(Integer devido) {
        return devido == null || devido == 0;
    }

    /** Os pontos distribuídos deixam de somar no atual. */
    private static void fechar(FichaVida vida, FichaEssencia essencia) {
        vida.setGanhoNivel(null);
        vida.setDevidoNivel(null);
        essencia.setGanhoNivel(null);
        essencia.setDevidoNivel(null);
    }

    /**
     * {@code ganho} é o que os pontos puseram no atual e sai se forem desfeitos; {@code devido} é o que
     * o máximo perdeu sem sair do atual, e é pago antes de voltar a somar.
     */
    private record Saldo(int atual, int teto, int ganho, int devido) {

        /** Lê as colunas, que podem vir nulas. */
        static Saldo de(Integer atual, int teto, Integer ganho, Integer devido) {
            return new Saldo(Objects.requireNonNullElse(atual, teto), teto,
                    Objects.requireNonNullElse(ganho, 0), Objects.requireNonNullElse(devido, 0));
        }

        Saldo comTeto(int novo) {
            int mudou = novo - teto;
            int valor = atual;
            int somado = ganho;
            int falta = devido;
            if (mudou > 0) {
                int paga = Math.min(falta, mudou);
                falta -= paga;
                valor += mudou - paga;
                somado += mudou - paga;
            } else if (mudou < 0) {
                int desfaz = Math.min(-mudou, somado);
                int sai = Math.min(desfaz, Math.max(0, valor));
                valor -= sai;
                somado -= desfaz;
                falta += -mudou - (atual - Math.min(valor, novo));
            }
            return new Saldo(Math.min(valor, novo), novo, somado, falta);
        }
    }

    private static boolean encerrada(Ficha ficha) {
        return ficha.getStatus() == FichaStatus.MORTA || ficha.getStatus() == FichaStatus.ABANDONADA;
    }
}
