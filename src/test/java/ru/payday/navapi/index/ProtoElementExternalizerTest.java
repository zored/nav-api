package ru.payday.navapi.index;

import org.junit.jupiter.api.Test;
import ru.payday.navapi.model.ProtoElement;

import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for ProtoElementExternalizer.
 */
class ProtoElementExternalizerTest {

    @Test
    void testSerializeDeserialize() throws IOException {
        ProtoElementExternalizer externalizer = new ProtoElementExternalizer();
        ProtoElement original = new ProtoElement(
                "test.api.GreeterService.SayHello",
                "/path/to/greeter.proto",
                100,
                ProtoElement.ProtoElementType.METHOD
        );

        // Serialize
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(baos);
        externalizer.save(out, original);
        out.close();

        // Deserialize
        ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
        DataInputStream in = new DataInputStream(bais);
        ProtoElement deserialized = externalizer.read(in);
        in.close();

        // Verify
        assertEquals(original.getQualifiedName(), deserialized.getQualifiedName());
        assertEquals(original.getFilePath(), deserialized.getFilePath());
        assertEquals(original.getOffset(), deserialized.getOffset());
        assertEquals(original.getType(), deserialized.getType());
    }

    @Test
    void testAllElementTypes() throws IOException {
        ProtoElementExternalizer externalizer = new ProtoElementExternalizer();

        for (ProtoElement.ProtoElementType type : ProtoElement.ProtoElementType.values()) {
            ProtoElement element = new ProtoElement("test.name", "/path/file", 50, type);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(baos);
            externalizer.save(out, element);
            out.close();

            ByteArrayInputStream bais = new ByteArrayInputStream(baos.toByteArray());
            DataInputStream in = new DataInputStream(bais);
            ProtoElement deserialized = externalizer.read(in);
            in.close();

            assertEquals(type, deserialized.getType());
        }
    }
}
