package br.com.hydroom.rpg.fichacontrolador.repository;

import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import br.com.hydroom.rpg.fichacontrolador.model.FichaAnotacao;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoAnotacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FichaAnotacaoRepository extends JpaRepository<FichaAnotacao, Long> {

    List<FichaAnotacao> findByFichaIdOrderByCreatedAtDesc(Long fichaId);

    List<FichaAnotacao> findByFichaIdAndTipoAnotacaoOrderByCreatedAtDesc(Long fichaId, TipoAnotacao tipo);

    List<FichaAnotacao> findByFichaIdAndVisivelParaJogadorTrueOrderByCreatedAtDesc(Long fichaId);

    List<FichaAnotacao> findByFichaIdAndPastaPaiIdOrderByCreatedAtDesc(Long fichaId, Long pastaPaiId);

    List<FichaAnotacao> findByPastaPaiId(Long pastaPaiId);

    /** Uma linha pesquisável: só os campos usados pela busca. */
    record TextoDaFicha(Long fichaId, String fichaNome, boolean npc, Long donoFichaId, Long anotacaoId,
                        String titulo, String texto, String pasta, LocalDateTime atualizadaEm) {
    }

    @Query("""
            select new br.com.hydroom.rpg.fichacontrolador.repository.FichaAnotacaoRepository$TextoDaFicha(
                f.id, f.nome, f.isNpc, f.donoFichaId, a.id, a.titulo, a.conteudo, p.nome, a.updatedAt)
            from FichaAnotacao a join a.ficha f left join a.pastaPai p
            where f.jogo.id = :jogoId and f.deletedAt is null and a.deletedAt is null""")
    List<TextoDaFicha> anotacoesDoJogo(Long jogoId);

    @Query("""
            select new br.com.hydroom.rpg.fichacontrolador.repository.FichaAnotacaoRepository$TextoDaFicha(
                f.id, f.nome, f.isNpc, f.donoFichaId, cast(null as long), cast(null as string), f.descricao,
                cast(null as string), f.updatedAt)
            from Ficha f
            where f.jogo.id = :jogoId and f.deletedAt is null and f.descricao is not null
                and f.descricao <> ''""")
    List<TextoDaFicha> descricoesDoJogo(Long jogoId);
}
