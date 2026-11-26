package com.priyankatech.migration.fix;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.stream.Stream;

import com.priyankatech.migration.scan.Rules;

/**
 * Applies the one fully mechanical change: javax.* to jakarta.* for the Jakarta EE packages.
 * Runs as a dry run by default and reports every line it would change.
 */
public class JakartaImportFixer {

    public record LineChange(String file, int line, String before, String after) {
    }

    public record FixResult(boolean dryRun, int filesChanged, List<LineChange> changes) {
    }

    public FixResult fix(Path root, boolean dryRun) {
        List<LineChange> changes = new ArrayList<>();
        int filesChanged = 0;
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path p : paths.filter(f -> f.toString().endsWith(".java"))
                    .filter(f -> !f.toString().contains("/target/") && !f.toString().contains("\\target\\"))
                    .sorted().toList()) {
                List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
                List<String> updated = new ArrayList<>(lines.size());
                boolean changed = false;
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    String rewritten = rewrite(line);
                    if (!rewritten.equals(line)) {
                        changed = true;
                        changes.add(new LineChange(root.relativize(p).toString().replace('\\', '/'), i + 1,
                                line.strip(), rewritten.strip()));
                    }
                    updated.add(rewritten);
                }
                if (changed) {
                    filesChanged++;
                    if (!dryRun) {
                        Files.write(p, updated, StandardCharsets.UTF_8);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new FixResult(dryRun, filesChanged, changes);
    }

    static String rewrite(String line) {
        Matcher m = Rules.JAVAX_EE_IMPORT.matcher(line);
        if (!m.find()) {
            return line;
        }
        int javaxStart = line.indexOf("javax.", m.start());
        return line.substring(0, javaxStart) + "jakarta." + line.substring(javaxStart + "javax.".length());
    }
}
