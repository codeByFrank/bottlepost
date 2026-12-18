package com.codebyfrank.bottlepost;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs V1, adds a bottle like production has it, then runs V2: the creator must become a member
 * and the bottle must get an invite code. Uses its own schema, so the other tests are not affected.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MembersMigrationTest {

    private static final String SCHEMA = "members_migration_test";

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void v2_makesEveryCreatorAMemberAndGivesEveryBottleAnInviteCode() {
        jdbcTemplate.execute("DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
        flyway("1").migrate();
        jdbcTemplate.update("INSERT INTO " + SCHEMA + ".app_user VALUES "
                + "('00000000-0000-0000-0000-000000000001', '1001', 'Mira Example', now())");
        jdbcTemplate.update("INSERT INTO " + SCHEMA + ".bottle VALUES "
                + "('00000000-0000-0000-0000-00000000000b', 'Old bottle', '00000000-0000-0000-0000-000000000001', now())");

        flyway("2").migrate();

        List<Map<String, Object>> members = jdbcTemplate.queryForList(
                "SELECT bottle_id::text AS bottle, user_id::text AS member FROM " + SCHEMA + ".bottle_member");
        assertThat(members).containsExactly(Map.of(
                "bottle", "00000000-0000-0000-0000-00000000000b",
                "member", "00000000-0000-0000-0000-000000000001"));
        String code = jdbcTemplate.queryForObject("SELECT code FROM " + SCHEMA + ".invitation", String.class);
        assertThat(code).hasSize(32).matches("[0-9a-f]+");

        jdbcTemplate.execute("DROP SCHEMA " + SCHEMA + " CASCADE");
    }

    private Flyway flyway(String target) {
        return Flyway.configure()
                .dataSource(dataSource)
                .schemas(SCHEMA)
                .locations("classpath:db/migration")
                .target(target)
                .load();
    }
}
