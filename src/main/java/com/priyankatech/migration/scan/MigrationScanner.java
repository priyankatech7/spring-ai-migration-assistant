package com.priyankatech.migration.scan;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.priyankatech.migration.scan.Finding.Severity;

/** Walks a project directory and applies every {@link MigrationRule} to each source and build file. */
public class MigrationScanner {

    private static final Set<String> SKIPPED_DIRS = Set.of("target", "build", ".git", ".idea", "node_modules", ".gradle");
    private static final long MAX_FILE_BYTES = 1_000_000;

    private final List<MigrationRule> rules;

    public MigrationScanner(List<MigrationRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public ScanReport scan(Path root) {
        if (!Files.isDirectory(root)) {
            throw new IllegalArgumentException("Not a directory: " + root);
        }
        List<Finding> findings = new ArrayList<>();
        int[] filesScanned = {0};
        try (Stream<Path> paths = Files.walk(root)) {
            paths.filter(Files::isRegularFile)
                    .filter(p -> !isInSkippedDir(root, p))
                    .filter(MigrationScanner::isSmallEnough)
                    .sorted()
                    .forEach(p -> {
                        String rel = root.relativize(p).toString().replace('\\', '/');
                        List<String> lines = readLines(p);
                        if (lines == null) {
                            return;
                        }
                        filesScanned[0]++;
                        for (MigrationRule rule : rules) {
                            findings.addAll(rule.check(rel, lines));
                        }
                    });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        findings.sort(Comparator.comparing(Finding::severity).thenComparing(Finding::file).thenComparingInt(Finding::line));
        return ScanReport.of(filesScanned[0], findings);
    }

    private static boolean isInSkippedDir(Path root, Path file) {
        for (Path part : root.relativize(file)) {
            if (SKIPPED_DIRS.contains(part.toString())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSmallEnough(Path p) {
        try {
            return Files.size(p) <= MAX_FILE_BYTES;
        } catch (IOException e) {
            return false;
        }
    }

    private static List<String> readLines(Path p) {
        try {
            return Files.readAllLines(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null; // binary or unreadable file: skip
        }
    }

    /** Scan result with totals that are handy for a migration estimate. */
    public record ScanReport(int filesScanned, int totalFindings, Map<Severity, Long> bySeverity,
                             Map<String, Long> byRule, List<Finding> findings) {

        static ScanReport of(int filesScanned, List<Finding> findings) {
            Map<Severity, Long> bySeverity = new EnumMap<>(Severity.class);
            Map<String, Long> byRule = new TreeMap<>();
            for (Finding f : findings) {
                bySeverity.merge(f.severity(), 1L, Long::sum);
                byRule.merge(f.ruleId(), 1L, Long::sum);
            }
            return new ScanReport(filesScanned, findings.size(), bySeverity, byRule, List.copyOf(findings));
        }

        public List<Finding> forFile(String file) {
            return findings.stream().filter(f -> f.file().equals(file)).toList();
        }
    }
}
