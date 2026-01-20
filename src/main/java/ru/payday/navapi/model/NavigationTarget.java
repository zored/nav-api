package ru.payday.navapi.model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a navigation target with file path, offset, and language information.
 */
public class NavigationTarget implements Serializable {
    private final String filePath;
    private final int offset;
    private final String language;
    private final String displayText;
    private final String elementType; // e.g., "server", "client", "service", "method"

    public NavigationTarget(String filePath, int offset, String language, String displayText, String elementType) {
        this.filePath = filePath;
        this.offset = offset;
        this.language = language;
        this.displayText = displayText;
        this.elementType = elementType;
    }

    public String getFilePath() {
        return filePath;
    }

    public int getOffset() {
        return offset;
    }

    public String getLanguage() {
        return language;
    }

    public String getDisplayText() {
        return displayText;
    }

    public String getElementType() {
        return elementType;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NavigationTarget that = (NavigationTarget) o;
        return offset == that.offset &&
                Objects.equals(filePath, that.filePath) &&
                Objects.equals(language, that.language) &&
                Objects.equals(elementType, that.elementType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(filePath, offset, language, elementType);
    }

    @Override
    public String toString() {
        return String.format("%s [%s] - %s", displayText, language, filePath);
    }
}
