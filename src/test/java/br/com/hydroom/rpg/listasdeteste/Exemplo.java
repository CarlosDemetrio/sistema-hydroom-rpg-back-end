package br.com.hydroom.rpg.listasdeteste;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.MapKeyEnumerated;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Table;

import java.util.Map;
import java.util.Set;

/** Fora do pacote do sistema: lá dentro a varredura do Spring criaria estas tabelas em todos os testes. */
public class Exemplo {

    public enum Cor { AZUL, VERDE, ROXO }

    @MappedSuperclass
    public static class Base {
        @Id
        Long id;
        @Enumerated(EnumType.STRING)
        @Column(name = "cor_herdada", length = 20)
        Cor corHerdada;
    }

    @Embeddable
    public static class Parte {
        @Enumerated(EnumType.STRING)
        @Column(name = "cor_embutida", length = 20)
        Cor corEmbutida;
    }

    @Entity(name = "Peca")
    @Table(name = "peca_teste")
    public static class Peca extends Base {
        @Enumerated(EnumType.STRING)
        @Column(length = 20)
        Cor cor;
        @Enumerated(EnumType.ORDINAL)
        Cor ordinal;
        Integer faixa;
        @Embedded
        Parte parte;
        @ElementCollection
        @CollectionTable(name = "peca_teste_cores")
        @Enumerated(EnumType.STRING)
        @Column(name = "cor_lista", length = 20)
        Set<Cor> cores;
        @ElementCollection
        @CollectionTable(name = "peca_teste_mapa")
        @MapKeyEnumerated(EnumType.STRING)
        @MapKeyColumn(name = "cor_chave", length = 20)
        @Column(name = "quantidade")
        Map<Cor, Integer> mapa;
    }
}
