package br.com.hydroom.rpg.fichacontrolador.repository;

import br.com.hydroom.rpg.fichacontrolador.model.FichaMoedaMovimento;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoMovimentoMoeda;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FichaMoedaMovimentoRepository extends JpaRepository<FichaMoedaMovimento, Long> {

    List<FichaMoedaMovimento> findByMovimentoId(String movimentoId);

    List<FichaMoedaMovimento> findByFichaIdAndTipoOrderById(Long fichaId, TipoMovimentoMoeda tipo);

    Page<FichaMoedaMovimento> findByFichaIdOrderByCriadoEmDescIdDesc(Long fichaId, Pageable pageable);

    boolean existsByMoedaId(Long moedaId);
}
