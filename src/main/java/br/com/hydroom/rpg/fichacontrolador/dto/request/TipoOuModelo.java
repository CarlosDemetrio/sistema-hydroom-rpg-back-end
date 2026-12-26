package br.com.hydroom.rpg.fichacontrolador.dto.request;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Sem modelo, o tipo do companheiro é obrigatório. O erro sai no campo {@code tipo}. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = TipoOuModelo.Validador.class)
public @interface TipoOuModelo {

    String message() default "Informe o tipo do companheiro";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<TipoOuModelo, CriarCompanheiroRequest> {

        @Override
        public boolean isValid(CriarCompanheiroRequest pedido, ConstraintValidatorContext contexto) {
            if (pedido.modeloId() != null || pedido.tipo() != null && !pedido.tipo().isBlank()) {
                return true;
            }
            contexto.disableDefaultConstraintViolation();
            contexto.buildConstraintViolationWithTemplate(contexto.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("tipo").addConstraintViolation();
            return false;
        }
    }
}
