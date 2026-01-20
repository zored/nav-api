package ru.payday.navapi.navigation;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.util.indexing.FileBasedIndex;
import com.jetbrains.php.lang.psi.elements.MethodReference;
import org.jetbrains.annotations.Nullable;
import ru.payday.navapi.index.ProtoElementsIndex;
import ru.payday.navapi.model.ProtoElement;
import ru.payday.navapi.util.NavigationUtils;

import java.util.List;

/**
 * Handles "Go to Declaration" from PHP files back to proto definitions.
 */
public class PhpGotoDeclarationHandler implements GotoDeclarationHandler {
    @Nullable
    @Override
    public PsiElement[] getGotoDeclarationTargets(@Nullable PsiElement sourceElement, int offset, Editor editor) {
        if (sourceElement == null) {
            return null;
        }

        Project project = sourceElement.getProject();
        PsiElement parent = sourceElement.getParent();

        String qualifiedName = null;

        // Handle PHP method call
        if (parent instanceof MethodReference) {
            MethodReference methodCall = (MethodReference) parent;
            String methodName = methodCall.getName();
            if (methodName == null) {
                return null;
            }

            PsiElement classReference = methodCall.getClassReference();
            if (classReference != null) {
                String className = classReference.getText();
                if (className.endsWith("Client")) {
                    String serviceName = className.substring(0, className.length() - 6);
                    qualifiedName = serviceName + "." + methodName;
                }
            }
        }

        if (qualifiedName == null) {
            return null;
        }

        // Search in proto index
        FileBasedIndex index = FileBasedIndex.getInstance();
        List<ProtoElement> protoElements = index.getValues(ProtoElementsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));

        if (protoElements.isEmpty()) {
            return null;
        }

        // Convert ProtoElements to PsiElements
        return NavigationUtils.convertProtoElementsToPsiElements(project, protoElements);
    }
}
