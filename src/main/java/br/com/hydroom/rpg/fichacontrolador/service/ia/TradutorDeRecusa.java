package br.com.hydroom.rpg.fichacontrolador.service.ia;

import br.com.hydroom.rpg.fichacontrolador.constants.ValidationMessages;
import br.com.hydroom.rpg.fichacontrolador.exception.BusinessException;
import br.com.hydroom.rpg.fichacontrolador.exception.ConflictException;
import br.com.hydroom.rpg.fichacontrolador.exception.DadosInvalidosException;
import br.com.hydroom.rpg.fichacontrolador.exception.ResourceNotFoundException;
import br.com.hydroom.rpg.fichacontrolador.exception.ValidationException;
import br.com.hydroom.rpg.fichacontrolador.model.ia.AcaoIa;
import br.com.hydroom.rpg.fichacontrolador.model.ia.TipoCadastroIa;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Locale;

/**
 * Transforma a recusa de um serviço em recusa de operação. Só passa a mensagem que é nossa: a do banco
 * ou de biblioteca vira texto geral, e o que não é recusa (trava, defeito) volta como veio.
 */
final class TradutorDeRecusa {

    private static final String CORRIJA = "Corrija e proponha de novo";

    private TradutorDeRecusa() {
    }

    static RuntimeException traduzir(AcaoIa acao, TipoCadastroIa tipo, RuntimeException recusa) {
        if (recusa instanceof CampoRecusadoException) {
            return recusa;
        }
        if (acao == AcaoIa.EXCLUIR && ehNossa(recusa)) {
            return new CampoRecusadoException(null, recusa.getMessage(),
                    "Tire os usos antes, na mesma proposta, ou desista de excluir");
        }
        return noCampo(campoCitado(recusa, tipo), recusa);
    }

    static RuntimeException noCampo(String campo, RuntimeException recusa) {
        if (recusa instanceof CampoRecusadoException) {
            return recusa;
        }
        if (ehNossa(recusa)) {
            return new CampoRecusadoException(campo, recusa.getMessage(), CORRIJA);
        }
        if (recusa instanceof ConstraintViolationException entidade && !entidade.getConstraintViolations().isEmpty()) {
            var primeira = entidade.getConstraintViolations().iterator().next();
            return new CampoRecusadoException(campo != null ? campo : primeira.getPropertyPath().toString(),
                    primeira.getMessage(), CORRIJA);
        }
        if (recusa instanceof DataIntegrityViolationException) {
            return new CampoRecusadoException(campo, ValidationMessages.Erro.INTEGRIDADE_DADOS,
                    "Confira nomes e siglas repetidos e o tamanho dos valores");
        }
        return recusa;
    }

    private static boolean ehNossa(RuntimeException recusa) {
        return recusa.getMessage() != null && (recusa instanceof BusinessException
                || recusa instanceof ConflictException
                || recusa instanceof ValidationException
                || recusa instanceof ResourceNotFoundException
                || recusa instanceof DadosInvalidosException);
    }

    /** Os serviços dizem o campo só na frase. Sem certeza, nulo: a mensagem já explica. */
    private static String campoCitado(RuntimeException recusa, TipoCadastroIa tipo) {
        if (recusa instanceof ValidationException comCampos && !comCampos.getErrors().isEmpty()) {
            return comCampos.getErrors().keySet().iterator().next();
        }
        String frase = recusa.getMessage() == null ? "" : recusa.getMessage().toLowerCase(Locale.ROOT);
        if (tipo.getCampoSigla() != null && (frase.contains("sigla") || frase.contains("abreviação"))) {
            return tipo.getCampoSigla();
        }
        if (frase.contains("fórmula")) {
            return switch (tipo) {
                case ATRIBUTO -> "formulaImpeto";
                case BONUS -> "formulaBase";
                case VANTAGEM -> "formulaCusto";
                default -> null;
            };
        }
        if (frase.contains("com o nome")) {
            return "nome";
        }
        return frase.contains("valor mínimo") ? "valorMinimo" : null;
    }
}
