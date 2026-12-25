package br.com.hydroom.rpg.fichacontrolador.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * Remove a constraint legada uk_jogo_usuario e cria uk_jogo_usuario_role
 * (que inclui a coluna role), permitindo que um Mestre também seja inscrito
 * como Jogador no mesmo jogo (dual-role — S027-T8).
 *
 * <p>Roda apenas em perfis não-test. H2 (testes) usa ddl-auto=create-drop e
 * recria o schema a cada execução com a constraint correta já na @Table da entity.</p>
 */
@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class ConstraintMigrationRunner implements ApplicationRunner {

    private final DataSource dataSource;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (var conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {

            stmt.execute("""
                DO $$
                BEGIN
                    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_jogo_usuario') THEN
                        ALTER TABLE jogo_participantes DROP CONSTRAINT uk_jogo_usuario;
                    END IF;
                END $$;
            """);

            stmt.execute("""
                DO $$
                BEGIN
                    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_jogo_usuario_role') THEN
                        ALTER TABLE jogo_participantes ADD CONSTRAINT uk_jogo_usuario_role UNIQUE (jogo_id, usuario_id, role);
                    END IF;
                END $$;
            """);

            log.info("ConstraintMigrationRunner: uk_jogo_usuario_role verificada/criada com sucesso");
        } catch (Exception e) {
            log.warn("ConstraintMigrationRunner: falha ao migrar constraint — {}", e.getMessage());
        }

        // CHECKs que o banco já criado mantém e que barram a desvantagem e os valores negativos
        removerCheck("vantagem_config", "vantagem_config_tipo_vantagem_check");
        removerCheck("ficha_essencia", "ficha_essencia_vantagens_check");
        removerCheck("classe_aptidao_bonus", "classe_aptidao_bonus_bonus_check");
    }

    private void removerCheck(String tabela, String constraint) {
        try (var conn = dataSource.getConnection();
             var stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE " + tabela + " DROP CONSTRAINT IF EXISTS " + constraint);
        } catch (Exception e) {
            log.warn("ConstraintMigrationRunner: falha ao remover {} — {}", constraint, e.getMessage());
        }
    }
}
