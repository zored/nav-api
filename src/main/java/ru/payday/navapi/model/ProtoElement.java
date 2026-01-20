package ru.payday.navapi.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a Protocol Buffer element (service, method, message, field).
 */
public class ProtoElement implements Serializable {
    private final String qualifiedName;
    private final String filePath;
    private final int offset;
    private final ProtoElementType type;

    public enum ProtoElementType {
        SERVICE, METHOD, MESSAGE, FIELD
    }

    public ProtoElement(String qualifiedName, String filePath, int offset, ProtoElementType type) {
        this.qualifiedName = qualifiedName;
        this.filePath = filePath;
        this.offset = offset;
        this.type = type;
    }

    public String getQualifiedName() {
        return qualifiedName;
    }

    public String getFilePath() {
        return filePath;
    }

    public int getOffset() {
        return offset;
    }

    public ProtoElementType getType() {
        return type;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ProtoElement that = (ProtoElement) o;
        return offset == that.offset &&
                Objects.equals(qualifiedName, that.qualifiedName) &&
                Objects.equals(filePath, that.filePath) &&
                type == that.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(qualifiedName, filePath, offset, type);
    }

    @Override
    public String toString() {
        return String.format("%s (%s) at %s:%d", qualifiedName, type, filePath, offset);
    }
}
