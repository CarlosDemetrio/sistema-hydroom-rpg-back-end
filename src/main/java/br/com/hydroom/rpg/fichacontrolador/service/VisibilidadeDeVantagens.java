package br.com.hydroom.rpg.fichacontrolador.service;

import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemPreRequisitoResponse;
import br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao.VantagemResponse;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.model.VantagemConfig;
import br.com.hydroom.rpg.fichacontrolador.model.enums.TipoVantagem;
import br.com.hydroom.rpg.fichacontrolador.repository.VantagemConfigRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Quais vantagens do jogo a pessoa pode ver. Mestre do jogo e ADMIN veem todas. Jogador vê as que
 * não são Insólitus e os Insólitus que uma ficha dele já tem: os outros são segredo.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class VisibilidadeDeVantagens {

    /** O que entra no lugar do nome de um Insólitus que a pessoa não conhece. */
    public static final String SO_O_MESTRE_CONCEDE = "Uma vantagem que só o Mestre concede.";

    private final AuthorizationService authorizationService;
    private final VantagemConfigRepository vantagemRepository;

    /**
     * O que a pessoa pode ver. {@code visiveis} traz nome e sigla normalizados das vantagens que ela
     * vê, para o que cita a vantagem só por texto.
     */
    public record Visao(Set<Long> ids, Set<String> visiveis, BooleanSupplier veTudo) {

        public boolean ve(Long vantagemId) {
            return !ids.contains(vantagemId);
        }

        /**
         * O texto pode ter ficado para trás numa renomeação: quem não é Mestre só lê o que casa com
         * uma vantagem que vê hoje.
         */
        public boolean veNomeada(String nomeOuSigla) {
            return visiveis.contains(AvaliadorRequisitosItem.normalizar(nomeOuSigla)) || veTudo.getAsBoolean();
        }

        /** Tira o pré-requisito que aponta uma vantagem escondida. */
        public VantagemResponse resposta(VantagemResponse r) {
            if (ids.isEmpty()) {
                return r;
            }
            return new VantagemResponse(r.id(), r.jogoId(), r.nome(), r.sigla(), r.descricao(),
                    r.categoriaVantagemId(), r.categoriaNome(), r.tipoVantagem(), r.nivelMaximo(), r.formulaCusto(),
                    r.descricaoEfeito(), r.ordemExibicao(), preRequisitos(r.preRequisitos()), r.efeitos(),
                    r.dataCriacao(), r.dataUltimaAtualizacao(),
                    r.permiteEscolhaJogador(), r.pontosDevolvidos(),
                    r.soDeItem());
        }

        public List<VantagemPreRequisitoResponse> preRequisitos(List<VantagemPreRequisitoResponse> todos) {
            return todos.stream().filter(pr -> pr.requisitoId() == null || ve(pr.requisitoId())).toList();
        }
    }

    /** O que qualquer jogador do jogo vê, sem contar o que as fichas dele receberam. */
    public static boolean abertaAoJogador(VantagemConfig vantagem) {
        return vantagem.getTipoVantagem() != TipoVantagem.INSOLITUS;
    }

    /** Uma ida ao banco, igual para todos os perfis. */
    public Visao noJogo(Long jogoId) {
        Set<Long> ids = new HashSet<>();
        Set<String> visiveis = new HashSet<>();
        for (Object[] linha : vantagemRepository.findVisibilidade(
                jogoId, authorizationService.currentEmail(), authorizationService.isAdmin())) {
            if (((Number) linha[3]).intValue() == 1) {
                ids.add(((Number) linha[0]).longValue());
            } else if (((Number) linha[4]).intValue() == 0) {
                visiveis.add(AvaliadorRequisitosItem.normalizar((String) linha[1]));
                if (linha[2] != null) {
                    visiveis.add(AvaliadorRequisitosItem.normalizar((String) linha[2]));
                }
            }
        }
        return new Visao(ids, visiveis, () -> authorizationService.isMestreNoJogo(jogoId));
    }

    /**
     * Os segredos da pessoa: os Insólitus do jogo que ela pode ver, em ordem crescente. Não serve
     * para o Mestre, que vê todos.
     */
    public List<Long> segredos(Long jogoId) {
        return vantagemRepository.findVisibilidade(
                        jogoId, authorizationService.currentEmail(), authorizationService.isAdmin()).stream()
                .filter(l -> ((Number) l[3]).intValue() == 0 && ((Number) l[4]).intValue() == 0
                        && ((Number) l[5]).intValue() == 1)
                .map(l -> ((Number) l[0]).longValue())
                .sorted()
                .toList();
    }

    /** Lida só se precisar, e uma vez. */
    public Supplier<Visao> adiada(Long jogoId) {
        Visao[] lida = new Visao[1];
        return () -> lida[0] != null ? lida[0] : (lida[0] = noJogo(jogoId));
    }

    /** A visão do jogo da vantagem; a escondida responde como a que não existe. */
    public Visao daVantagem(Long vantagemId) {
        VantagemConfig vantagem = vantagemRepository.findById(vantagemId)
                .orElseThrow(() -> naoEncontrada(vantagemId));
        Visao visao = noJogo(vantagem.getJogo().getId());
        if (!visao.ve(vantagemId)) {
            throw naoEncontrada(vantagemId);
        }
        return visao;
    }

    private static ResourceNotFoundException naoEncontrada(Long id) {
        return new ResourceNotFoundException("VantagemConfig", id);
    }
}
