package com.workpulse.shift;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class ShiftAssignmentMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldInstallActiveShiftAssignmentOverlapConstraint() {
        Integer constraintCount = jdbcTemplate.queryForObject(
                """
                select count(*)
                from pg_constraint
                where conname = 'ex_shift_assignment_no_active_overlap'
                  and contype = 'x'
                """,
                Integer.class
        );

        String constraintDefinition = jdbcTemplate.queryForObject(
                """
                select pg_get_constraintdef(oid)
                from pg_constraint
                where conname = 'ex_shift_assignment_no_active_overlap'
                """,
                String.class
        );

        assertThat(constraintCount).isEqualTo(1);
        assertThat(constraintDefinition)
                .contains("organization_id WITH =")
                .contains("employee_id WITH =")
                .contains("tsrange")
                .contains("&&")
                .contains("WHERE (active = true)");
    }
}
