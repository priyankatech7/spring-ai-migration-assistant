package com.priyankatech.migration.scan;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.priyankatech.migration.scan.Finding.Severity;

/**
 * A migration check. Line rules test each line of a file on its own; whole-file rules match
 * across lines (for example a version element that follows an artifactId in a pom).
 */
public record MigrationRule(String id, String title, Severity severity, Predicate<String> fileFilter,
                            Pattern pattern, boolean wholeFile, String message, String fix, boolean autoFixable) {

    public static MigrationRule line(String id, String title, Severity severity, Predicate<String> files,
                                     Pattern pattern, String message, String fix, boolean autoFixable) {
        return new MigrationRule(id, title, severity, files, pattern, false, message, fix, autoFixable);
    }

    public static MigrationRule wholeFile(String id, String title, Severity severity, Predicate<String> files,
                                          Pattern pattern, String message, String fix) {
        return new MigrationRule(id, title, severity, files, pattern, true, message, fix, false);
    }

    public List<Finding> check(String relativePath, List<String> lines) {
        if (!fileFilter.test(relativePath)) {
            return List.of();
        }
        return wholeFile ? checkWholeFile(relativePath, lines) : checkLines(relativePath, lines);
    }

    private List<Finding> checkLines(String relativePath, List<String> lines) {
        List<Finding> findings = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (pattern.matcher(lines.get(i)).find()) {
                findings.add(finding(relativePath, i + 1, lines.get(i)));
            }
        }
        return findings;
    }

    private List<Finding> checkWholeFile(String relativePath, List<String> lines) {
        String text = String.join("\n", lines);
        List<Finding> findings = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            int lineNo = 1 + (int) text.substring(0, m.start()).chars().filter(c -> c == '\n').count();
            findings.add(finding(relativePath, lineNo, lines.get(lineNo - 1)));
        }
        return findings;
    }

    private Finding finding(String file, int line, String text) {
        return new Finding(file, line, id, severity, text.strip(), message, fix, autoFixable);
    }

    static Predicate<String> endsWith(String... suffixes) {
        return path -> {
            for (String s : suffixes) {
                if (path.endsWith(s)) {
                    return true;
                }
            }
            return false;
        };
    }
}
