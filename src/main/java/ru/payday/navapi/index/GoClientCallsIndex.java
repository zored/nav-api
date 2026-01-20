package ru.payday.navapi.index;

import com.goide.psi.*;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.indexing.*;
import com.intellij.util.io.DataExternalizer;
import com.intellij.util.io.EnumeratorStringDescriptor;
import com.intellij.util.io.KeyDescriptor;
import org.jetbrains.annotations.NotNull;
import ru.payday.navapi.model.NavigationTarget;

import java.util.*;

/**
 * Index for Go client calls to gRPC services.
 * Key: qualified method name (e.g., "MyService.MyMethod")
 * Value: NavigationTarget with client call location
 */
public class GoClientCallsIndex extends FileBasedIndexExtension<String, NavigationTarget> {
    private static final Logger LOG = Logger.getInstance(GoClientCallsIndex.class);
    public static final ID<String, NavigationTarget> NAME = ID.create("ru.payday.navapi.go.client");

    @NotNull
    @Override
    public ID<String, NavigationTarget> getName() {
        return NAME;
    }

    @NotNull
    @Override
    public DataIndexer<String, NavigationTarget, FileContent> getIndexer() {
        return fileContent -> {
            Map<String, NavigationTarget> result = new HashMap<>();
            PsiFile psiFile = fileContent.getPsiFile();

            if (!(psiFile instanceof GoFile)) {
                return result;
            }

            GoFile goFile = (GoFile) psiFile;
            String filePath = fileContent.getFile().getPath();

            // Look for client method calls (e.g., client.MyMethod(...))
            Collection<GoCallExpr> calls = PsiTreeUtil.findChildrenOfType(goFile, GoCallExpr.class);
            for (GoCallExpr call : calls) {
                PsiElement callExpression = call.getExpression();
                if (callExpression instanceof GoReferenceExpression) {
                    GoReferenceExpression ref = (GoReferenceExpression) callExpression;
                    String methodName = ref.getIdentifier().getText();

                    // Check if it's a method call on a client object
                    PsiElement qualifier = ref.getQualifier();
                    if (qualifier != null) {
                        String qualifierText = qualifier.getText();
                        // Try to infer service name from context
                        // This is a heuristic: if the qualifier contains "client" or "Client"
                        if (qualifierText.toLowerCase().contains("client")) {
                            // Try to extract service name from variable type
                            String serviceName = inferServiceNameFromContext(qualifier);
                            if (serviceName != null) {
                                String qualifiedName = serviceName + "." + methodName;
                                result.put(qualifiedName, new NavigationTarget(
                                        filePath,
                                        call.getTextOffset(),
                                        "Go",
                                        serviceName + "." + methodName + " (client call)",
                                        "client"
                                ));
                            }
                        }
                    }
                }
            }

            return result;
        };
    }

    private String inferServiceNameFromContext(PsiElement element) {
        // IMPORTANT: Do not use resolve() or getGoType() during indexing!
        // This would trigger queries to other indexes, which is forbidden.
        // Instead, use only syntactic text analysis.
        
        if (element instanceof GoReferenceExpression) {
            GoReferenceExpression ref = (GoReferenceExpression) element;
            String text = ref.getText();
            
            // Look for patterns like: userClient, userServiceClient, etc.
            // Extract service name from variable name heuristically
            String lowerText = text.toLowerCase();
            
            // Try to extract from variable name patterns:
            // userClient -> User
            // userServiceClient -> UserService
            if (lowerText.endsWith("client")) {
                String baseName = text.substring(0, text.length() - "client".length());
                if (lowerText.endsWith("serviceclient")) {
                    baseName = text.substring(0, text.length() - "serviceclient".length());
                }
                // Capitalize first letter to match service name convention
                if (!baseName.isEmpty()) {
                    return Character.toUpperCase(baseName.charAt(0)) + baseName.substring(1);
                }
            }
        }
        return null;
    }

    @NotNull
    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }

    @NotNull
    @Override
    public DataExternalizer<NavigationTarget> getValueExternalizer() {
        return new NavigationTargetExternalizer();
    }

    @Override
    public int getVersion() {
        return 3;  // Incremented: fixed resolve() issue and added /gen/ filter
    }

    @NotNull
    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return file -> {
            // Only index .go files
            if (!file.getName().endsWith(".go")) {
                return false;
            }
            
            // Skip test files and common non-source directories
            String path = file.getPath();
            String name = file.getName();
            return !name.endsWith("_test.go") &&
                   !path.contains("/vendor/") &&
                   !path.contains("/.git/") &&
                   !path.contains("/build/") &&
                   !path.contains("/dist/") &&
                   !path.contains("/testdata/") &&
                   !path.contains("/gen/") &&
                   !path.contains("/generated/");
        };
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }
}
