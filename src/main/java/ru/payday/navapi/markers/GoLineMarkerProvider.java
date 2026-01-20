package ru.payday.navapi.markers;

import com.goide.psi.*;
import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.LineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.util.indexing.FileBasedIndex;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.payday.navapi.index.ProtoElementsIndex;
import ru.payday.navapi.model.ProtoElement;
import ru.payday.navapi.util.NavigationUtils;

import java.util.List;

/**
 * Provides gutter icons in Go files for navigation back to proto definitions.
 */
public class GoLineMarkerProvider implements LineMarkerProvider {
    @Nullable
    @Override
    public LineMarkerInfo<?> getLineMarkerInfo(@NotNull PsiElement element) {
        if (!(element instanceof GoMethodDeclaration)) {
            return null;
        }

        GoMethodDeclaration method = (GoMethodDeclaration) element;
        GoReceiver receiver = method.getReceiver();
        if (receiver == null) {
            return null;
        }

        String receiverType = getReceiverType(receiver);
        String methodName = method.getName();

        if (receiverType == null || methodName == null || !receiverType.endsWith("Server")) {
            return null;
        }

        String serviceName = receiverType.substring(0, receiverType.length() - 6);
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

        PsiElement identifier = method.getIdentifier();
        if (identifier == null) {
            return null;
        }

        return NavigationGutterIconBuilder
                .create(AllIcons.Gutter.ImplementedMethod)
                .setTargets(psiTargets)
                .setTooltipText("Navigate to proto definition")
                .createLineMarkerInfo(identifier);
    }

    private String getReceiverType(GoReceiver receiver) {
        PsiElement type = receiver.getType();
        if (type != null) {
            String text = type.getText();
            if (text.startsWith("*")) {
                text = text.substring(1);
            }
            return text;
        }
        return null;
    }
}
