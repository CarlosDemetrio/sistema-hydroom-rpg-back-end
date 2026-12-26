package br.com.hydroom.rpg.fichacontrolador.dto.request.configuracao;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 0 (valores fixos) ou de 10 a 1000 (segue a tabela); nulo passa. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PercentualNpcAceito.Validador.class)
public @interface PercentualNpcAceito {

    String message() default "Use 0 para valores fixos ou de 10 a 1000 para seguir a tabela";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<PercentualNpcAceito, Integer> {
        @Override
        public boolean isValid(Integer valor, ConstraintValidatorContext contexto) {
            return valor == null || valor == 0 || valor >= 10 && valor <= 1000;
        }
    }
}
