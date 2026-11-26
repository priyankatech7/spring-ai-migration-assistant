package com.priyankatech.migration.api;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Resolves user-supplied paths inside a configured workspace folder and refuses anything
 * outside it, so the API cannot be used to read arbitrary files on the server.
 */
@Component
public class Workspace {

    private final Path root;

    public Workspace(@Value("${app.workspace-root:.}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public Path resolve(String relative) {
        Path resolved = root.resolve(relative == null ? "" : relative).normalize();
        if (!resolved.startsWith(root)) {
            throw new IllegalArgumentException("Path must stay inside the workspace: " + relative);
        }
        return resolved;
    }

    public String read(Path file) {
        if (!Files.isRegularFile(file)) {
            throw new IllegalArgumentException("File not found: " + root.relativize(file));
        }
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
