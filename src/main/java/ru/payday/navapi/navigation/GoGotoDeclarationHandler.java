package ru.payday.navapi.navigation;

import com.goide.psi.*;
import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.psi.PsiElement;
import com.intellij.util.indexing.FileBasedIndex;
import org.jetbrains.annotations.Nullable;
import ru.payday.navapi.index.ProtoElementsIndex;
import ru.payday.navapi.model.ProtoElement;
import ru.payday.navapi.util.NavigationUtils;

import java.util.List;

/**
 * Handles "Go to Declaration" from Go files back to proto definitions.
 */
public class GoGotoDeclarationHandler implements GotoDeclarationHandler {
    @Nullable
    @Override
    public PsiElement[] getGotoDeclarationTargets(@Nullable PsiElement sourceElement, int offset, Editor editor) {
        if (sourceElement == null) {
            return null;
        }

        Project project = sourceElement.getProject();
        PsiElement parent = sourceElement.getParent();

        String qualifiedName = null;

        // Handle Go method declaration (server implementation)
        if (parent instanceof GoMethodDeclaration) {
            GoMethodDeclaration method = (GoMethodDeclaration) parent;
            GoReceiver receiver = method.getReceiver();
            if (receiver != null) {
                String receiverType = getReceiverType(receiver);
                String methodName = method.getName();
                if (receiverType != null && receiverType.endsWith("Server") && methodName != null) {
                    String serviceName = receiverType.substring(0, receiverType.length() - 6);
                    qualifiedName = serviceName + "." + methodName;
                }
            }
        }
        // Handle Go method call (client call)
        else if (parent instanceof GoCallExpr) {
            GoCallExpr call = (GoCallExpr) parent;
            PsiElement callExpression = call.getExpression();
            if (callExpression instanceof GoReferenceExpression) {
                GoReferenceExpression ref = (GoReferenceExpression) callExpression;
                String methodName = ref.getIdentifier().getText();
                PsiElement qualifier = ref.getQualifier();
                if (qualifier != null) {
                    String serviceName = inferServiceNameFromContext(qualifier);
                    if (serviceName != null) {
                        qualifiedName = serviceName + "." + methodName;
                    }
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

    private String inferServiceNameFromContext(PsiElement element) {
        if (element instanceof GoReferenceExpression) {
            GoReferenceExpression ref = (GoReferenceExpression) element;
            PsiElement resolved = ref.resolve();
            if (resolved instanceof GoVarDefinition) {
                GoVarDefinition varDef = (GoVarDefinition) resolved;
                GoType type = varDef.getGoType(null);
                if (type != null) {
                    String typeName = type.getText();
                    if (typeName.endsWith("Client")) {
                        return typeName.substring(0, typeName.length() - 6);
                    }
                }
            }
        }
        return null;
    }
}
