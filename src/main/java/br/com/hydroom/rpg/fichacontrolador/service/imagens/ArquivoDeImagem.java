package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import br.com.hydroom.rpg.fichacontrolador.exception.DadosInvalidosException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;

/**
 * Imagem conferida. O tipo vem dos primeiros bytes, nunca do que o aparelho declarou:
 * o arquivo sai pelo nosso domínio.
 */
public record ArquivoDeImagem(byte[] conteudo, String tipo) {

    private static final long TAMANHO_MAXIMO_BYTES = 10L * 1024 * 1024;

    public static ArquivoDeImagem de(MultipartFile arquivo) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new DadosInvalidosException("Arquivo de imagem é obrigatório");
        }
        if (arquivo.getSize() > TAMANHO_MAXIMO_BYTES) {
            throw new DadosInvalidosException("Arquivo excede o tamanho máximo de 10 MB");
        }
        byte[] conteudo;
        try {
            conteudo = arquivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        String tipo = tipoDe(conteudo);
        if (tipo == null) {
            throw new DadosInvalidosException(
                    "Tipo de arquivo não permitido. Tipos aceitos: JPEG, PNG, WebP, GIF");
        }
        return new ArquivoDeImagem(conteudo, tipo);
    }

    /** @return o tipo da imagem, ou null se não for JPEG, PNG, WebP nem GIF */
    public static String tipoDe(byte[] c) {
        if (comecaCom(c, 0, 0xFF, 0xD8, 0xFF)) return "image/jpeg";
        if (comecaCom(c, 0, 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n')) return "image/png";
        if (comecaCom(c, 0, 'G', 'I', 'F', '8')) return "image/gif";
        if (comecaCom(c, 0, 'R', 'I', 'F', 'F') && comecaCom(c, 8, 'W', 'E', 'B', 'P')) return "image/webp";
        return null;
    }

    private static boolean comecaCom(byte[] conteudo, int posicao, int... esperado) {
        if (conteudo.length < posicao + esperado.length) return false;
        byte[] bytes = new byte[esperado.length];
        for (int i = 0; i < esperado.length; i++) bytes[i] = (byte) esperado[i];
        return Arrays.equals(conteudo, posicao, posicao + bytes.length, bytes, 0, bytes.length);
    }
}
