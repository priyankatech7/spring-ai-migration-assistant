package com.priyankatech.migration.api;

import java.nio.file.Path;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.priyankatech.migration.ai.MigrationAssistant;
import com.priyankatech.migration.fix.JakartaImportFixer;
import com.priyankatech.migration.fix.JakartaImportFixer.FixResult;
import com.priyankatech.migration.scan.MigrationScanner;
import com.priyankatech.migration.scan.MigrationScanner.ScanReport;

@RestController
@RequestMapping("/api")
public class MigrationController {

    private final MigrationScanner scanner;
    private final JakartaImportFixer fixer;
    private final MigrationAssistant assistant;
    private final Workspace workspace;

    public MigrationController(MigrationScanner scanner, JakartaImportFixer fixer,
                               MigrationAssistant assistant, Workspace workspace) {
        this.scanner = scanner;
        this.fixer = fixer;
        this.assistant = assistant;
        this.workspace = workspace;
    }

    public record ScanRequest(@NotBlank String project) {
    }

    public record FixRequest(@NotBlank String project, boolean apply) {
    }

    public record SuggestRequest(@NotBlank String project, @NotBlank String file) {
    }

    public record TestRequest(@NotBlank @Size(max = 100_000) String source) {
    }

    public record AiAnswer(String markdown) {
    }

    /** Rule-based scan. Fast, deterministic, no AI involved. */
    @PostMapping("/scan")
    public ScanReport scan(@Valid @RequestBody ScanRequest req) {
        return scanner.scan(workspace.resolve(req.project()));
    }

    /** javax -> jakarta rewrite. Dry run unless "apply": true. */
    @PostMapping("/fix")
    public FixResult fix(@Valid @RequestBody FixRequest req) {
        return fixer.fix(workspace.resolve(req.project()), !req.apply());
    }

    /** AI-suggested migration of one file, grounded in the scanner findings and the knowledge base. */
    @PostMapping("/suggest")
    public AiAnswer suggest(@Valid @RequestBody SuggestRequest req) {
        Path projectRoot = workspace.resolve(req.project());
        Path file = workspace.resolve(req.project() + "/" + req.file());
        ScanReport report = scanner.scan(projectRoot);
        String relative = projectRoot.relativize(file).toString().replace('\\', '/');
        return new AiAnswer(assistant.suggestMigration(relative, workspace.read(file), report.forFile(relative)));
    }

    /** AI-generated JUnit 5 + Mockito tests for a class. */
    @PostMapping("/generate-tests")
    public AiAnswer generateTests(@Valid @RequestBody TestRequest req) {
        return new AiAnswer(assistant.generateTests(req.source()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail badRequest(IllegalArgumentException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }
}
