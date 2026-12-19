package com.drissman;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Règles de l'architecture hexagonale, vérifiées sur les sources :
 * le cœur métier ne dépend que des ports, jamais des adaptateurs Kernel.
 */
class ArchitectureRulesTest {

    private static final Path MAIN = Path.of("src/main/java/com/drissman");

    @Test
    void servicesDependOnlyOnPorts_notOnKernelAdapters() throws IOException {
        assertNoImport("service", "import com.drissman.kernel.");
    }

    @Test
    void portsAndEntitiesStayFreeOfAdapters() throws IOException {
        assertNoImport("domain", "import com.drissman.kernel.");
        assertNoImport("domain", "import com.drissman.adapter.");
        assertNoImport("domain", "import org.springframework.web.");
    }

    private static void assertNoImport(String pkg, String forbidden) throws IOException {
        try (Stream<Path> files = Files.walk(MAIN.resolve(pkg))) {
            List<String> offenders = files
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> read(p).contains(forbidden))
                    .map(p -> MAIN.relativize(p).toString())
                    .toList();
            assertTrue(offenders.isEmpty(),
                    "« " + forbidden.trim() + " » interdit dans " + pkg + "/ : " + offenders);
        }
    }

    private static String read(Path p) {
        try {
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
