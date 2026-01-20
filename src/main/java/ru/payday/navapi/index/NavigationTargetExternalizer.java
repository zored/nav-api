package ru.payday.navapi.index;

import com.intellij.util.io.DataExternalizer;
import org.jetbrains.annotations.NotNull;
import ru.payday.navapi.model.NavigationTarget;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * Serializer/deserializer for NavigationTarget.
 */
public class NavigationTargetExternalizer implements DataExternalizer<NavigationTarget> {
    @Override
    public void save(@NotNull DataOutput out, NavigationTarget value) throws IOException {
        out.writeUTF(value.getFilePath());
        out.writeInt(value.getOffset());
        out.writeUTF(value.getLanguage());
        out.writeUTF(value.getDisplayText());
        out.writeUTF(value.getElementType());
    }

    @Override
    public NavigationTarget read(@NotNull DataInput in) throws IOException {
        String filePath = in.readUTF();
        int offset = in.readInt();
        String language = in.readUTF();
        String displayText = in.readUTF();
        String elementType = in.readUTF();
        return new NavigationTarget(filePath, offset, language, displayText, elementType);
    }
}
