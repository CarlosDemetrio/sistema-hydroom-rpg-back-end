package br.com.hydroom.rpg.fichacontrolador.model;

/**
 * Condições de {@code @SQLRestriction} para efeitos e requisitos: quem aponta para atributo, aptidão ou bônus
 * excluído não é carregado, e o registro continua no banco. Sem isso, ler o alvo derruba a resposta com 500.
 * O nome da coluna do alvo muda entre as tabelas, por isso cada condição é montada em duas partes.
 */
final class AlvoAtivo {

    static final String ATRIBUTO = "not exists (select 1 from atributo_config x where x.deleted_at is not null and x.id = ";
    static final String APTIDAO = "not exists (select 1 from aptidao_config x where x.deleted_at is not null and x.id = ";
    static final String BONUS = "not exists (select 1 from bonus_config x where x.deleted_at is not null and x.id = ";
    static final String VANTAGEM = "not exists (select 1 from vantagem_config x where x.deleted_at is not null and x.id = ";
    static final String CONDICAO = "not exists (select 1 from condicoes_config x where x.deleted_at is not null and x.id = ";
    static final String HABILIDADE = "not exists (select 1 from habilidade_config x where x.deleted_at is not null and x.id = ";

    private AlvoAtivo() {
    }
}
