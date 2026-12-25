package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.repository.MoedaConfigRepository;
import br.com.hydroom.rpg.fichacontrolador.model.FichaMoeda;
import br.com.hydroom.rpg.fichacontrolador.model.FichaMoedaMovimento;
import br.com.hydroom.rpg.fichacontrolador.model.Usuario;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaMoedaMovimentoRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.FichaMoedaRepository;
import br.com.hydroom.rpg.fichacontrolador.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * O único que escreve saldo e extrato. Quem chama já travou a ficha e conferiu que o saldo não fica
 * negativo. Não depende de outros serviços, porque o kit inicial também o usa.
 */
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class CarteiraLancamentos {

    private final FichaMoedaRepository saldoRepository;
    private final FichaMoedaMovimentoRepository movimentoRepository;
    private final UsuarioRepository usuarioRepository;
    private final MoedaConfigRepository moedaRepository;

    /** Saldo por moeda; moeda que a ficha nunca teve não aparece. */
    public Map<Long, Long> saldos(Long fichaId) {
        return saldoRepository.findByFichaId(fichaId).stream()
                .collect(Collectors.toMap(FichaMoeda::getMoedaId, FichaMoeda::getQuantidade));
    }

    /** Por moeda, quanto do saldo ainda é dinheiro inicial. */
    public Map<Long, Long> iniciaisRestantes(Long fichaId) {
        return saldoRepository.findByFichaId(fichaId).stream()
                .collect(Collectors.toMap(FichaMoeda::getMoedaId, FichaMoeda::getInicialRestante));
    }

    /**
     * Quem vai lançar em mais de uma moeda trava todas antes, em ordem de id, e só depois lê os
     * valores delas.
     */
    public void travar(Collection<Long> moedaIds) {
        moedaRepository.travarParaLancar(moedaIds);
    }

    public void lancar(Long fichaId, Long moedaId, long delta, TipoMovimentoMoeda tipo, String movimentoId,
                       String motivo, String autor) {
        // Moeda excluída enquanto o pedido esperava não recebe nada
        if (moedaRepository.travarParaLancar(List.of(moedaId)).isEmpty()) {
            throw new ResourceNotFoundException("Moeda", moedaId);
        }
        FichaMoeda saldo = saldoRepository.findByFichaIdAndMoedaId(fichaId, moedaId)
                .orElseGet(() -> FichaMoeda.builder().fichaId(fichaId).moedaId(moedaId).build());
        saldo.setQuantidade(saldo.getQuantidade() + delta);
        // O que sai gasta primeiro o dinheiro inicial; o ganho não vira inicial
        long inicial = saldo.getInicialRestante() + (tipo == TipoMovimentoMoeda.INICIAL || delta < 0 ? delta : 0);
        saldo.setInicialRestante(Math.clamp(inicial, 0, saldo.getQuantidade()));
        saldoRepository.save(saldo);
        movimentoRepository.save(FichaMoedaMovimento.builder()
                .movimentoId(movimentoId).fichaId(fichaId).moedaId(moedaId)
                .delta(delta).saldoDepois(saldo.getQuantidade()).tipo(tipo).motivo(motivo).autor(autor)
                .criadoEm(LocalDateTime.now())
                .build());
    }

    /** O nome de quem está pedindo, como vai para o extrato. */
    public String autor() {
        Authentication autenticado = SecurityContextHolder.getContext().getAuthentication();
        String nome = autenticado == null ? null
                : usuarioRepository.findByEmail(autenticado.getName()).map(Usuario::getNome).orElse(null);
        if (nome == null) {
            return "Sistema";
        }
        return nome.substring(0, Math.min(nome.length(), 100));
    }

    /** Na cópia de ficha: os saldos e o dinheiro inicial já recebido, para o kit não dar de novo. */
    public void copiar(Long origemId, Long copiaId) {
        saldoRepository.saveAll(saldoRepository.findByFichaId(origemId).stream()
                .map(s -> FichaMoeda.builder().fichaId(copiaId).moedaId(s.getMoedaId())
                        .quantidade(s.getQuantidade()).inicialRestante(s.getInicialRestante()).build())
                .toList());
        Map<String, String> novos = new HashMap<>();
        List<FichaMoedaMovimento> iniciais =
                movimentoRepository.findByFichaIdAndTipoOrderById(origemId, TipoMovimentoMoeda.INICIAL);
        movimentoRepository.saveAll(iniciais.stream()
                .map(m -> FichaMoedaMovimento.builder()
                        .movimentoId(novos.computeIfAbsent(m.getMovimentoId(), k -> UUID.randomUUID().toString()))
                        .fichaId(copiaId).moedaId(m.getMoedaId()).delta(m.getDelta())
                        .saldoDepois(m.getSaldoDepois()).tipo(m.getTipo()).motivo(m.getMotivo())
                        .autor(m.getAutor()).criadoEm(m.getCriadoEm())
                        .build())
                .toList());
    }
}
