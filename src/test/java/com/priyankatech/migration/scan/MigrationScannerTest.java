package com.priyankatech.migration.scan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.priyankatech.migration.scan.Finding.Severity;
import com.priyankatech.migration.scan.MigrationScanner.ScanReport;

class MigrationScannerTest {

    private final MigrationScanner scanner = new MigrationScanner(Rules.defaults());

    @Test
    void findsEveryKnownIssueInTheSampleLegacyApp() {
        ScanReport report = scanner.scan(Path.of("sample-legacy-app"));

        assertThat(report.filesScanned()).isEqualTo(9);
        assertThat(report.byRule())
                .containsEntry("JAKARTA_NAMESPACE", 9L)
                .containsEntry("SECURITY_ADAPTER", 1L)
                .containsEntry("SECURITY_MATCHERS", 3L)
                .containsEntry("BOOT_2_PARENT", 1L)
                .containsEntry("JAVA_VERSION", 1L)
                .containsEntry("JUNIT_4", 3L)
                .containsEntry("SPRING_FACTORIES", 1L)
                .containsEntry("RENAMED_PROPERTY", 2L)
                .containsEntry("LEGACY_DATE", 2L)
                .containsEntry("FIELD_INJECTION", 2L);
        assertThat(report.bySeverity()).containsEntry(Severity.BLOCKER, 16L);
        // Blockers are listed first.
        assertThat(report.findings().get(0).severity()).isEqualTo(Severity.BLOCKER);
    }

    @Test
    void doesNotFlagJdkJavaxPackagesOrDependencyVersions(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("Crypto.java"), """
                import javax.crypto.Cipher;
                import javax.sql.DataSource;
                import jakarta.persistence.Entity;
                """);
        Files.writeString(dir.resolve("pom.xml"), """
                <parent>
                  <artifactId>spring-boot-starter-parent</artifactId>
                  <version>3.5.0</version>
                </parent>
                <dependency>
                  <artifactId>commons-io</artifactId>
                  <version>2.16.1</version>
                </dependency>
                <properties><java.version>21</java.version></properties>
                """);

        assertThat(scanner.scan(dir).totalFindings()).isZero();
    }

    @Test
    void reportsBootParentOnTheLineOfTheArtifactId(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("pom.xml"), """
                <project>
                  <parent>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-starter-parent</artifactId>
                    <version>2.7.18</version>
                  </parent>
                </project>
                """);

        assertThat(scanner.scan(dir).findings())
                .singleElement()
                .satisfies(f -> {
                    assertThat(f.ruleId()).isEqualTo("BOOT_2_PARENT");
                    assertThat(f.line()).isEqualTo(4);
                });
    }

    @Test
    void skipsBuildOutputFolders(@TempDir Path dir) throws IOException {
        Path target = Files.createDirectories(dir.resolve("target/classes"));
        Files.writeString(target.resolve("Old.java"), "import javax.persistence.Entity;");

        assertThat(scanner.scan(dir).filesScanned()).isZero();
    }

    @Test
    void rejectsMissingDirectory() {
        assertThatThrownBy(() -> scanner.scan(Path.of("does-not-exist")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
