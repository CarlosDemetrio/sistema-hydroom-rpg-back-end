package br.com.hydroom.rpg.fichacontrolador.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Onde está o arquivo da imagem de um cadastro. Cópias do jogo dividem as mesmas chaves. */
@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImagemDoCadastro {

    @Column(name = "imagem_chave", length = 512)
    private String chave;

    @Column(name = "imagem_chave_miniatura", length = 512)
    private String chaveMiniatura;
}
