package ru.payday.navapi.index;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.indexing.*;
import com.intellij.util.io.DataExternalizer;
import com.intellij.util.io.EnumeratorStringDescriptor;
import com.intellij.util.io.KeyDescriptor;
import com.jetbrains.php.lang.psi.PhpFile;
import com.jetbrains.php.lang.psi.elements.MethodReference;
import org.jetbrains.annotations.NotNull;
import ru.payday.navapi.model.NavigationTarget;

import java.util.*;

/**
 * Index for PHP client calls to gRPC services.
 * Key: qualified method name (e.g., "MyService.MyMethod")
 * Value: NavigationTarget with client call location
 */
public class PhpClientCallsIndex extends FileBasedIndexExtension<String, NavigationTarget> {
    private static final Logger LOG = Logger.getInstance(PhpClientCallsIndex.class);
    public static final ID<String, NavigationTarget> NAME = ID.create("ru.payday.navapi.php.client");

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

            if (!(psiFile instanceof PhpFile)) {
                return result;
            }

            PhpFile phpFile = (PhpFile) psiFile;
            String filePath = fileContent.getFile().getPath();

            // Look for method calls on gRPC client objects
            Collection<MethodReference> methodCalls = PsiTreeUtil.findChildrenOfType(phpFile, MethodReference.class);
            for (MethodReference methodCall : methodCalls) {
                String methodName = methodCall.getName();
                if (methodName == null) {
                    continue;
                }

                // Get the object on which the method is called
                PsiElement classReference = methodCall.getClassReference();
                if (classReference != null) {
                    String className = classReference.getText();
                    // Check if it's a gRPC client (heuristic: ends with "Client")
                    if (className.endsWith("Client")) {
                        String serviceName = className.substring(0, className.length() - 6);
                        String qualifiedName = serviceName + "." + methodName;

                        result.put(qualifiedName, new NavigationTarget(
                                filePath,
                                methodCall.getTextOffset(),
                                "PHP",
                                serviceName + "." + methodName + " (client call)",
                                "client"
                        ));
                    }
                }
            }

            return result;
        };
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
        return 3;  // Incremented: added /gen/ filter
    }

    @NotNull
    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return file -> {
            // Only index .php files
            if (!file.getName().endsWith(".php")) {
                return false;
            }
            
            // Skip test files and common non-source directories
            String path = file.getPath();
            String name = file.getName();
            return !name.endsWith("Test.php") &&
                   !name.endsWith(".test.php") &&
                   !path.contains("/vendor/") &&
                   !path.contains("/node_modules/") &&
                   !path.contains("/.git/") &&
                   !path.contains("/build/") &&
                   !path.contains("/dist/") &&
                   !path.contains("/tests/") &&
                   !path.contains("/test/") &&
                   !path.contains("/gen/") &&
                   !path.contains("/generated/");
        };
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }
}
