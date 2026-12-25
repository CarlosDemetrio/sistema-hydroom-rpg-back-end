package br.com.hydroom.rpg.fichacontrolador.config;

import br.com.hydroom.rpg.fichacontrolador.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Impasse e trava esgotada no banco respondem 409")
class ChoqueDeTravaTest {

    @RestController
    static class Choque {
        @GetMapping("/choque/{tipo}")
        void chocar(@PathVariable String tipo) {
            if (tipo.equals("impasse")) {
                throw new CannotAcquireLockException("ERROR: deadlock detected");
            }
            throw new PessimisticLockingFailureException("canceling statement due to lock timeout");
        }
    }

    @Test
    void respondeConflitoSemDetalheDoBanco() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new Choque())
                .setControllerAdvice(new GlobalExceptionHandler()).build();
        for (String tipo : new String[]{"impasse", "esgotada"}) {
            mvc.perform(get("/choque/{t}", tipo)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("Outra mudança aconteceu ao mesmo tempo. Tente de novo."));
        }
    }
}
