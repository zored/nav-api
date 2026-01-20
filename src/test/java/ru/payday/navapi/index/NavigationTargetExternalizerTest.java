package ru.payday.navapi.index;

import org.junit.jupiter.api.Test;
import ru.payday.navapi.model.NavigationTarget;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for NavigationTargetExternalizer.
 */
class NavigationTargetExternalizerTest {

    @Test
    void testSerializeDeserialize() throws IOException {
        NavigationTargetExternalizer externalizer = new NavigationTargetExternalizer();
        NavigationTarget original = new NavigationTarget(
                "/path/to/server.go",
                200,
                "Go",
                "GreeterService.SayHello (server implementation)",
                "server"
        );

        // Serialize
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(baos);
        externalizer.save(out, original);
        out.close();

        // Deserialize
        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        DataInputStream in = new DataInputStream(bais);
        NavigationTarget deserialized = externalizer.read(in);
        in.close();

        // Verify
        assertEquals(original.getFilePath(), deserialized.getFilePath());
        assertEquals(original.getOffset(), deserialized.getOffset());
        assertEquals(original.getLanguage(), deserialized.getLanguage());
        assertEquals(original.getDisplayText(), deserialized.getDisplayText());
        assertEquals(original.getElementType(), deserialized.getElementType());
    }

    @Test
    void testMultipleLanguages() throws IOException {
        NavigationTargetExternalizer externalizer = new NavigationTargetExternalizer();
        String[] languages = {"Go", "PHP", "Java"};

        for (String language : languages) {
            NavigationTarget target = new NavigationTarget(
                    "/path/file",
                    100,
                    language,
                    "Test",
                    "client"
            );

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(baos);
            externalizer.save(out, target);
            out.close();

            ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
            DataInputStream in = new DataInputStream(bais);
            NavigationTarget deserialized = externalizer.read(in);
            in.close();

            assertEquals(language, deserialized.getLanguage());
        }
    }
}
