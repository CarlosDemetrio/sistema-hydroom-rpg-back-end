package br.com.hydroom.rpg.fichacontrolador.service.ia;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** Uma vez por dia, apaga o que as IAs deixaram para trás. O registro é aberto: sem isto, só cresceria. */
@Slf4j
@Configuration
@EnableScheduling
@RequiredArgsConstructor
public class LimpezaDasAutorizacoes {

    private static final int DIAS_SEM_CONEXAO = 7;

    private final JdbcTemplate jdbc;

    @Scheduled(cron = "0 30 4 * * *")
    @Transactional
    public void limpar() {
        OffsetDateTime agora = OffsetDateTime.now();
        LocalDateTime local = LocalDateTime.now();
        // Autorizada, mas a IA nunca buscou o token: ocuparia uma das vagas da pessoa por um mês
        jdbc.update("""
                UPDATE conexoes_ia SET revogada_em = ? WHERE revogada_em IS NULL AND autorizacao_id IN (
                    SELECT id FROM oauth2_authorization WHERE access_token_value IS NULL AND criada_em < ?)
                """, local, agora.minusDays(1));
        // Pedidos que ninguém concluiu e tokens de conexão vencida ou revogada
        int autorizacoes = jdbc.update("""
                DELETE FROM oauth2_authorization WHERE criada_em < ? AND NOT EXISTS (
                    SELECT 1 FROM conexoes_ia c WHERE c.autorizacao_id = oauth2_authorization.id
                      AND c.revogada_em IS NULL AND c.expira_em > ?)
                """, agora.minusDays(1), local);
        int clientes = jdbc.update("""
                DELETE FROM oauth2_registered_client WHERE client_id_issued_at < ? AND NOT EXISTS (
                    SELECT 1 FROM conexoes_ia c WHERE c.cliente_id = oauth2_registered_client.client_id
                      AND COALESCE(c.revogada_em, c.expira_em) > ?)
                  AND NOT EXISTS (SELECT 1 FROM oauth2_authorization a
                      WHERE a.registered_client_id = oauth2_registered_client.id)
                """, agora.minusDays(DIAS_SEM_CONEXAO), local.minusDays(DIAS_SEM_CONEXAO));
        // Mais velhas que a validade de uma renovação: reapresentá-las já não daria em nada
        jdbc.update("DELETE FROM oauth2_renovacao_trocada WHERE trocada_em < ?",
                agora.minusDays(AutorizacoesIa.DIAS_DA_RENOVACAO));
        if (autorizacoes + clientes > 0) {
            log.info("Limpeza das IAs: {} autorizações e {} registros sem uso", autorizacoes, clientes);
        }
    }
}
