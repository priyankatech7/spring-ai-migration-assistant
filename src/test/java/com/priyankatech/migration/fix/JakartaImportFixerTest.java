package com.priyankatech.migration.fix;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.priyankatech.migration.fix.JakartaImportFixer.FixResult;

class JakartaImportFixerTest {

    private static final String SOURCE = """
            package demo;

            import javax.persistence.Entity;
            import static javax.persistence.CascadeType.ALL;
            import javax.annotation.PostConstruct;
            import javax.crypto.Cipher;
            import javax.sql.DataSource;

            @Entity
            class Account {
            }
            """;

    private final JakartaImportFixer fixer = new JakartaImportFixer();

    @Test
    void dryRunReportsChangesWithoutTouchingFiles(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("Account.java");
        Files.writeString(file, SOURCE);

        FixResult result = fixer.fix(dir, true);

        assertThat(result.dryRun()).isTrue();
        assertThat(result.filesChanged()).isEqualTo(1);
        assertThat(result.changes()).extracting(JakartaImportFixer.LineChange::after).containsExactly(
                "import jakarta.persistence.Entity;",
                "import static jakarta.persistence.CascadeType.ALL;",
                "import jakarta.annotation.PostConstruct;");
        assertThat(Files.readString(file)).isEqualTo(SOURCE);
    }

    @Test
    void applyRewritesOnlyJakartaEePackages(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("Account.java");
        Files.writeString(file, SOURCE);

        fixer.fix(dir, false);

        String updated = Files.readString(file);
        assertThat(updated)
                .contains("import jakarta.persistence.Entity;")
                .contains("import javax.crypto.Cipher;")
                .contains("import javax.sql.DataSource;")
                .doesNotContain("javax.persistence");
    }

    @Test
    void secondRunFindsNothingToChange(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("Account.java"), SOURCE);
        fixer.fix(dir, false);

        assertThat(fixer.fix(dir, true).changes()).isEmpty();
    }
}
