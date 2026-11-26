package com.priyankatech.migration.api;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.priyankatech.migration.ai.MigrationAssistant;
import com.priyankatech.migration.fix.JakartaImportFixer;
import com.priyankatech.migration.scan.MigrationScanner;
import com.priyankatech.migration.scan.Rules;

@WebMvcTest(MigrationController.class)
@Import({Workspace.class, MigrationControllerTest.Beans.class})
@TestPropertySource(properties = "app.workspace-root=.")
class MigrationControllerTest {

    @TestConfiguration
    static class Beans {
        @Bean
        MigrationScanner migrationScanner() {
            return new MigrationScanner(Rules.defaults());
        }

        @Bean
        JakartaImportFixer jakartaImportFixer() {
            return new JakartaImportFixer();
        }
    }

    @Autowired MockMvc mvc;

    @MockitoBean MigrationAssistant assistant;

    @Test
    void scanReturnsReport() throws Exception {
        mvc.perform(post("/api/scan").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"project\":\"sample-legacy-app\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.filesScanned").value(9))
                .andExpect(jsonPath("$.byRule.JAKARTA_NAMESPACE").value(9));
    }

    @Test
    void fixDefaultsToDryRun() throws Exception {
        mvc.perform(post("/api/fix").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"project\":\"sample-legacy-app\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dryRun").value(true))
                .andExpect(jsonPath("$.filesChanged").value(3));
    }

    @Test
    void suggestPassesScannerFindingsToTheAssistant() throws Exception {
        when(assistant.suggestMigration(eq("src/main/java/com/example/bank/SecurityConfig.java"), anyString(), anyList()))
                .thenReturn("## Summary\n- use SecurityFilterChain");

        mvc.perform(post("/api/suggest").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"project\":\"sample-legacy-app\",\"file\":\"src/main/java/com/example/bank/SecurityConfig.java\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.markdown").value("## Summary\n- use SecurityFilterChain"));
    }

    @Test
    void refusesPathsOutsideTheWorkspace() throws Exception {
        mvc.perform(post("/api/scan").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"project\":\"../../etc\"}"))
                .andExpect(status().isBadRequest());
    }
}
