package com.priyankatech.migration.scan;

/**
 * One upgrade issue found in the scanned code.
 *
 * @param file       path relative to the scanned project root
 * @param line       1-based line number
 * @param ruleId     id of the rule that matched
 * @param severity   BLOCKER (will not compile or start on the target versions), MAJOR or INFO
 * @param snippet    the offending line, trimmed
 * @param message    what is wrong
 * @param fix        what to change it to
 * @param autoFixable whether {@code /api/fix} can apply this change safely
 */
public record Finding(String file, int line, String ruleId, Severity severity,
                      String snippet, String message, String fix, boolean autoFixable) {

    public enum Severity { BLOCKER, MAJOR, INFO }
}
