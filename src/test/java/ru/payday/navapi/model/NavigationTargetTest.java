package ru.payday.navapi.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for NavigationTarget model.
 */
class NavigationTargetTest {

    @Test
    void testConstructorAndGetters() {
        NavigationTarget target = new NavigationTarget(
                "/path/to/server.go",
                250,
                "Go",
                "GreeterService.SayHello (server)",
                "server"
        );

        assertEquals("/path/to/server.go", target.getFilePath());
        assertEquals(250, target.getOffset());
        assertEquals("Go", target.getLanguage());
        assertEquals("GreeterService.SayHello (server)", target.getDisplayText());
        assertEquals("server", target.getElementType());
    }

    @Test
    void testEqualsAndHashCode() {
        NavigationTarget target1 = new NavigationTarget(
                "/path/file.go",
                100,
                "Go",
                "Test",
                "server"
        );

        NavigationTarget target2 = new NavigationTarget(
                "/path/file.go",
                100,
                "Go",
                "Test",
                "server"
        );

        NavigationTarget target3 = new NavigationTarget(
                "/path/file.go",
                200,
                "Go",
                "Test",
                "client"
        );

        assertEquals(target1, target2);
        assertEquals(target1.hashCode(), target2.hashCode());
        assertNotEquals(target1, target3);
    }

    @Test
    void testToString() {
        NavigationTarget target = new NavigationTarget(
                "/path/to/client.php",
                150,
                "PHP",
                "Service.Method (client call)",
                "client"
        );

        String str = target.toString();
        assertTrue(str.contains("PHP"));
        assertTrue(str.contains("/path/to/client.php"));
        assertTrue(str.contains("Service.Method"));
    }

    @Test
    void testDifferentLanguages() {
        String[] languages = {"Go", "PHP", "Java", "Python"};

        for (String language : languages) {
            NavigationTarget target = new NavigationTarget(
                    "/path/file",
                    0,
                    language,
                    "Test",
                    "client"
            );
            assertEquals(language, target.getLanguage());
        }
    }

    @Test
    void testDifferentElementTypes() {
        String[] types = {"server", "client", "service", "method", "message", "field"};

        for (String type : types) {
            NavigationTarget target = new NavigationTarget(
                    "/path/file",
                    0,
                    "Go",
                    "Test",
                    type
            );
            assertEquals(type, target.getElementType());
        }
    }
}
