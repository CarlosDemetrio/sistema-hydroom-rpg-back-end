package br.com.hydroom.rpg.fichacontrolador.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

/** E-mails de administrador definidos na configuração (app.admin.seed-emails). */
@Component
public class AdminSeeds {

    private final List<String> emails;

    public AdminSeeds(@Value("${app.admin.seed-emails:}") String seedEmails) {
        this.emails = Arrays.stream(seedEmails.split(","))
                .map(String::trim)
                .filter(email -> !email.isBlank())
                .toList();
    }

    public List<String> emails() {
        return emails;
    }

    public boolean contem(String email) {
        return email != null && emails.stream().anyMatch(seed -> seed.equalsIgnoreCase(email.trim()));
    }
}
