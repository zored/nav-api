package ru.payday.navapi.index;

import com.intellij.util.io.DataExternalizer;
import org.jetbrains.annotations.NotNull;
import ru.payday.navapi.model.ProtoElement;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * Serializer/deserializer for ProtoElement.
 */
public class ProtoElementExternalizer implements DataExternalizer<ProtoElement> {
    @Override
    public void save(@NotNull DataOutput out, ProtoElement value) throws IOException {
        out.writeUTF(value.getQualifiedName());
        out.writeUTF(value.getFilePath());
        out.writeInt(value.getOffset());
        out.writeInt(value.getType().ordinal());
    }

    @Override
    public ProtoElement read(@NotNull DataInput in) throws IOException {
        String qualifiedName = in.readUTF();
        String filePath = in.readUTF();
        int offset = in.readInt();
        ProtoElement.ProtoElementType type = ProtoElement.ProtoElementType.values()[in.readInt()];
        return new ProtoElement(qualifiedName, filePath, offset, type);
    }
}
