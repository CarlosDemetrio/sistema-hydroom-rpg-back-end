package br.com.hydroom.rpg.fichacontrolador.dto.response.configuracao;

import br.com.hydroom.rpg.fichacontrolador.model.ImagemDoCadastro;

/** Endereços da imagem de um cadastro. A chave do arquivo não sai. */
public record ImagemCadastroResponse(String url, String urlMiniatura) {

    /** @return nulo quando o cadastro não tem imagem */
    public static ImagemCadastroResponse de(String cadastro, Long id, ImagemDoCadastro imagem) {
        if (imagem == null || imagem.getChave() == null) {
            return null;
        }
        String chave = imagem.getChave();
        // O fim da chave muda a cada troca: o arquivo sai com cache longo
        String url = "/api/v1/configuracoes/" + cadastro + "/" + id + "/imagem/arquivo?v="
                + chave.substring(Math.max(0, chave.length() - 12));
        return new ImagemCadastroResponse(url, url + "&tamanho=miniatura");
    }
}
