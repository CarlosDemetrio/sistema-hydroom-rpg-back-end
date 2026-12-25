package br.com.hydroom.rpg.fichacontrolador.service.imagens;

import br.com.hydroom.rpg.fichacontrolador.exception.ExternalServiceException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.util.function.Consumer;

/** Mantém o armazenamento de acordo com o que o banco de fato gravou. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ArquivosNaTransacao {

    private final ArmazenamentoImagens armazenamento;

    /** Guarda o arquivo e o apaga se o registro não chegar a ser gravado. */
    public void guardarAteConfirmar(String chave, ArquivoDeImagem arquivo) {
        // Antes de guardar: se a resposta se perder, o R2 pode ter gravado. Apagar o que não existe não faz mal
        aoEncerrarATransacao(confirmada -> {
            if (!confirmada) {
                apagarArquivo(chave);
            }
        });
        armazenamento.guardar(chave, arquivo.conteudo());
    }

    private void aoEncerrarATransacao(Consumer<Boolean> acao) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int situacao) {
                // Resultado desconhecido não apaga: um arquivo a mais custa menos que um a menos
                if (situacao != STATUS_UNKNOWN) {
                    acao.accept(situacao == STATUS_COMMITTED);
                }
            }
        });
    }

    public void apagarArquivo(String chave) {
        if (chave == null) {
            return;
        }
        try {
            armazenamento.apagar(chave);
        } catch (Exception e) {
            log.error("Falha ao apagar o arquivo {}: {}. Soft delete local prossegue.", chave, e.getMessage());
        }
    }

    /** Só depois do commit: se a transação voltar atrás, o registro continua e o arquivo também. */
    public void apagarAoConfirmar(String... chaves) {
        aoEncerrarATransacao(confirmada -> {
            if (confirmada) {
                for (String chave : chaves) {
                    apagarArquivo(chave);
                }
            }
        });
    }

    /** Abre em fluxo a chave guardada. */
    public ImagemAberta abrir(String chave, Long id) {
        var aberto = armazenamento.abrir(chave)
                .orElseThrow(() -> new ResourceNotFoundException("Imagem não encontrada: " + id));

        // Espia o começo para saber o tipo e volta, sem carregar a imagem inteira
        var fluxo = new BufferedInputStream(aberto.fluxo());
        try {
            fluxo.mark(16);
            String tipo = ArquivoDeImagem.tipoDe(fluxo.readNBytes(16));
            fluxo.reset();
            return new ImagemAberta(fluxo, aberto.tamanho(),
                    tipo != null ? tipo : "application/octet-stream");
        } catch (IOException | RuntimeException e) {
            try {
                fluxo.close();
            } catch (IOException aoFechar) {
                e.addSuppressed(aoFechar);
            }
            log.error("Falha ao ler o arquivo {}", chave, e);
            throw new ExternalServiceException(ArmazenamentoImagens.FALHA_AO_ABRIR);
        }
    }
}
