package br.com.hydroom.rpg.fichacontrolador.config;

import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Ensaio nativo curto (workflow teste-nativo.yml): compilado sozinho para nativo, lê e regrava as
 * amostras de sessão. Se faltar registro, falha em um ou dois minutos, antes da compilação do sistema.
 */
public final class LerEGravarSessao {

    private LerEGravarSessao() {
    }

    public static void main(String[] args) throws Exception {
        int lidos = 0;
        int falhas = 0;
        try (DirectoryStream<Path> amostras = Files.newDirectoryStream(Path.of(args[0]), "*.ser")) {
            for (Path amostra : amostras) {
                try (ObjectInputStream entrada = new ObjectInputStream(Files.newInputStream(amostra));
                     ObjectOutputStream saida = new ObjectOutputStream(new ByteArrayOutputStream())) {
                    saida.writeObject(entrada.readObject());
                    lidos++;
                } catch (Throwable erro) {
                    falhas++;
                    System.out.println(amostra.getFileName() + ": " + erro);
                    // a pilha com as causas: sem ela, erro de inicialização de classe não diz nada
                    erro.printStackTrace(System.out);
                }
            }
        }
        System.out.println(lidos + " atributos lidos e regravados, " + falhas + " falhas");
        if (lidos == 0 || falhas > 0) {
            System.exit(1);
        }
    }
}
