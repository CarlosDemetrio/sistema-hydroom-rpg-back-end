package br.com.hydroom.rpg.fichacontrolador.model;

/** Cadastro que o Mestre pode ilustrar. */
public interface ComImagem {

    Long getId();

    Jogo getJogo();

    ImagemDoCadastro getImagem();

    void setImagem(ImagemDoCadastro imagem);
}
