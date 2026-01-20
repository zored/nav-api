package ru.payday.navapi.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for ProtoElement model.
 */
class ProtoElementTest {

    @Test
    void testConstructorAndGetters() {
        ProtoElement element = new ProtoElement(
                "test.api.GreeterService.SayHello",
                "/path/to/greeter.proto",
                150,
                ProtoElement.ProtoElementType.METHOD
        );

        assertEquals("test.api.GreeterService.SayHello", element.getQualifiedName());
        assertEquals("/path/to/greeter.proto", element.getFilePath());
        assertEquals(150, element.getOffset());
        assertEquals(ProtoElement.ProtoElementType.METHOD, element.getType());
    }

    @Test
    void testEqualsAndHashCode() {
        ProtoElement element1 = new ProtoElement(
                "test.Service.Method",
                "/path/file.proto",
                100,
                ProtoElement.ProtoElementType.METHOD
        );

        ProtoElement element2 = new ProtoElement(
                "test.Service.Method",
                "/path/file.proto",
                100,
                ProtoElement.ProtoElementType.METHOD
        );

        ProtoElement element3 = new ProtoElement(
                "test.Service.OtherMethod",
                "/path/file.proto",
                200,
                ProtoElement.ProtoElementType.METHOD
        );

        assertEquals(element1, element2);
        assertEquals(element1.hashCode(), element2.hashCode());
        assertNotEquals(element1, element3);
        assertNotEquals(element1.hashCode(), element3.hashCode());
    }

    @Test
    void testToString() {
        ProtoElement element = new ProtoElement(
                "test.Service",
                "/path/file.proto",
                50,
                ProtoElement.ProtoElementType.SERVICE
        );

        String str = element.toString();
        assertTrue(str.contains("test.Service"));
        assertTrue(str.contains("SERVICE"));
        assertTrue(str.contains("/path/file.proto"));
    }

    @Test
    void testAllElementTypes() {
        for (ProtoElement.ProtoElementType type : ProtoElement.ProtoElementType.values()) {
            ProtoElement element = new ProtoElement(
                    "test.Element",
                    "/path/file.proto",
                    0,
                    type
            );
            assertEquals(type, element.getType());
        }
    }
}
