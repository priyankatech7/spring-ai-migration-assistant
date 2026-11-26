package com.priyankatech.migration.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * Loads the migration guides in src/main/resources/knowledge into the vector store, so the
 * model answers from curated guidance (RAG) rather than from memory alone. Loading is lazy:
 * embeddings are only created on the first AI request, so the app and its tests start without an API key.
 */
@Component
public class KnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBase.class);
    private static final String LOCATION = "classpath:knowledge/*.md";

    private final VectorStore vectorStore;
    private volatile boolean loaded;

    public KnowledgeBase(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public void ensureLoaded() {
        if (loaded) {
            return;
        }
        synchronized (this) {
            if (loaded) {
                return;
            }
            List<Document> chunks = new TokenTextSplitter().apply(readGuides());
            vectorStore.add(chunks);
            loaded = true;
            log.info("Knowledge base loaded: {} chunks", chunks.size());
        }
    }

    static List<Document> readGuides() {
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver().getResources(LOCATION);
            List<Document> docs = new ArrayList<>();
            for (Resource r : resources) {
                String text = r.getContentAsString(StandardCharsets.UTF_8);
                docs.add(new Document(text, Map.of("source", String.valueOf(r.getFilename()))));
            }
            return docs;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
