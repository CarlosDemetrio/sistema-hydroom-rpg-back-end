package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.request.PedidoDeDadiva;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.CondicaoConfig;
import br.com.hydroom.rpg.fichacontrolador.model.Dadiva;
import br.com.hydroom.rpg.fichacontrolador.model.HabilidadeConfig;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoItemEfeito;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.CondicaoConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.HabilidadeConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Locale;

import static br.com.hydroom.rpg.fichacontrolador.service.MesmoJogo.doJogo;

/** A conferência do que um item dá, a mesma no cadastro e no exemplar. */
@Component
@RequiredArgsConstructor
public class ConferenciaDeDadiva {

    public static final String REPETIDO = "Este item já dá isso.";

    private final VantagemConfigRepository vantagemRepository;
    private final CondicaoConfigRepository condicaoRepository;
    private final HabilidadeConfigRepository habilidadeRepository;

    /** Só para os tipos que emprestam; o alvo tem de ser do jogo. */
    public Dadiva montar(TipoItemEfeito tipo, PedidoDeDadiva pedido, Long jogoId) {
        return switch (tipo) {
            case DA_VANTAGEM -> daVantagem(pedido, jogoId);
            case DA_CONDICAO -> daCondicao(pedido, jogoId);
            case DA_HABILIDADE -> daHabilidade(pedido, jogoId);
            default -> throw new ValidationException("Escolha o que o item dá: vantagem, condição ou habilidade.");
        };
    }

    /** O id do cadastro, ou o nome em minúsculas da habilidade escrita só no item. */
    public static Object alvo(Dadiva dadiva) {
        if (dadiva.getVantagemAlvo() != null) {
            return dadiva.getVantagemAlvo().getId();
        }
        if (dadiva.getCondicaoAlvo() != null) {
            return dadiva.getCondicaoAlvo().getId();
        }
        if (dadiva.getHabilidadeAlvo() != null) {
            return dadiva.getHabilidadeAlvo().getId();
        }
        return dadiva.getHabilidadeNome() == null ? null : dadiva.getHabilidadeNome().toLowerCase(Locale.ROOT);
    }

    private Dadiva daVantagem(PedidoDeDadiva pedido, Long jogoId) {
        if (pedido.vantagemAlvoId() == null) {
            throw new ValidationException("Escolha a vantagem que o item dá.");
        }
        VantagemConfig vantagem = vantagemRepository.findById(pedido.vantagemAlvoId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("VantagemConfig", pedido.vantagemAlvoId()));
        if (vantagem.getTipoVantagem() == TipoVantagem.TITULO) {
            throw new ValidationException("Título não pode vir de item.");
        }
        Integer nivel = pedido.vantagemNivel();
        if (nivel == null || nivel < 1 || nivel > vantagem.getNivelMaximo()) {
            throw new ValidationException("O nível vai de 1 a " + vantagem.getNivelMaximo() + ".");
        }
        return Dadiva.builder().vantagemAlvo(vantagem).vantagemNivel(nivel).build();
    }

    private Dadiva daCondicao(PedidoDeDadiva pedido, Long jogoId) {
        if (pedido.condicaoAlvoId() == null) {
            throw new ValidationException("Escolha a condição que o item dá.");
        }
        CondicaoConfig condicao = condicaoRepository.findById(pedido.condicaoAlvoId())
            .filter(doJogo(jogoId))
            .orElseThrow(() -> new ResourceNotFoundException("CondicaoConfig", pedido.condicaoAlvoId()));
        return Dadiva.builder().condicaoAlvo(condicao).build();
    }

    /** Da lista do jogo, ou escrita só neste item: a segunda mora no item, não no cadastro. */
    private Dadiva daHabilidade(PedidoDeDadiva pedido, Long jogoId) {
        String nome = preenchido(pedido.habilidadeNome());
        if ((pedido.habilidadeAlvoId() == null) == (nome == null)) {
            throw new ValidationException("Escolha uma habilidade da lista ou escreva uma só deste item.");
        }
        if (pedido.habilidadeAlvoId() != null) {
            HabilidadeConfig habilidade = habilidadeRepository.findById(pedido.habilidadeAlvoId())
                .filter(doJogo(jogoId))
                .orElseThrow(() -> new ResourceNotFoundException("HabilidadeConfig", pedido.habilidadeAlvoId()));
            return Dadiva.builder().habilidadeAlvo(habilidade).build();
        }
        if (pedido.habilidadeCusto() != null && pedido.habilidadeCusto() < 0) {
            throw new ValidationException("O custo de essência não pode ser negativo.");
        }
        return Dadiva.builder().habilidadeNome(nome)
            .habilidadeDano(preenchido(pedido.habilidadeDano()))
            .habilidadeDescricao(preenchido(pedido.habilidadeDescricao()))
            .habilidadeCusto(pedido.habilidadeCusto())
            .build();
    }

    private static String preenchido(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }
}
