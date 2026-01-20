package ru.payday.navapi.markers;

import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.LineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.util.indexing.FileBasedIndex;
import com.jetbrains.php.lang.psi.elements.MethodReference;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.payday.navapi.index.ProtoElementsIndex;
import ru.payday.navapi.model.ProtoElement;
import ru.payday.navapi.util.NavigationUtils;

import java.util.List;

/**
 * Provides gutter icons in PHP files for navigation back to proto definitions.
 */
public class PhpLineMarkerProvider implements LineMarkerProvider {
    @Nullable
    @Override
    public LineMarkerInfo<?> getLineMarkerInfo(@NotNull PsiElement element) {
        if (!(element instanceof MethodReference)) {
            return null;
        }

        MethodReference methodCall = (MethodReference) element;
        String methodName = methodCall.getName();
        if (methodName == null) {
            return null;
        }

        PsiElement classReference = methodCall.getClassReference();
        if (classReference == null) {
            return null;
        }

        String className = classReference.getText();
        if (!className.endsWith("Client")) {
            return null;
        }

        String serviceName = className.substring(0, className.length() - 6);
        String qualifiedName = serviceName + "." + methodName;

        Project project = element.getProject();
        FileBasedIndex index = FileBasedIndex.getInstance();

        List<ProtoElement> protoElements = index.getValues(ProtoElementsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));

        if (protoElements.isEmpty()) {
            return null;
        }

        PsiElement[] psiTargets = NavigationUtils.convertProtoElementsToPsiElements(project, protoElements);
        if (psiTargets.length == 0) {
            return null;
        }

        return NavigationGutterIconBuilder
                .create(AllIcons.Gutter.ImplementedMethod)
                .setTargets(psiTargets)
                .setTooltipText("Navigate to proto definition")
                .createLineMarkerInfo(element);
    }
}
