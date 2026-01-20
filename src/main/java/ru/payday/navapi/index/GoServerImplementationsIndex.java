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
 * Index for Go server implementations of gRPC services.
 * Key: qualified method name (e.g., "MyService.MyMethod")
 * Value: NavigationTarget with implementation location
 */
public class GoServerImplementationsIndex extends FileBasedIndexExtension<String, NavigationTarget> {
    private static final Logger LOG = Logger.getInstance(GoServerImplementationsIndex.class);
    public static final ID<String, NavigationTarget> NAME = ID.create("ru.payday.navapi.go.server");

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

            if (LOG.isDebugEnabled()) {
                LOG.debug("Scanning Go file for server implementations: " + fileContent.getFileName());
            }
            
            // Build a map of struct names to their service interfaces
            // Pattern: var _ proto.ServiceNameServer = &structName{}
            Map<String, String> structToService = findInterfaceImplementations(goFile);
            if (LOG.isDebugEnabled() && !structToService.isEmpty()) {
                LOG.debug("Found interface checks in " + fileContent.getFileName() + ": " + structToService);
            }

            // Look for method receivers that implement gRPC server interfaces
            Collection<GoMethodDeclaration> methods = PsiTreeUtil.findChildrenOfType(goFile, GoMethodDeclaration.class);
            int foundMethods = 0;
            for (GoMethodDeclaration method : methods) {
                GoReceiver receiver = method.getReceiver();
                if (receiver != null) {
                    String methodName = method.getName();
                    if (methodName != null) {
                        // Try to extract service name from receiver type
                        String receiverType = getReceiverType(receiver);
                        if (receiverType != null) {
                            String serviceName = null;
                            
                            // Case 1: Check if struct implements interface via var _ check
                            if (structToService.containsKey(receiverType)) {
                                serviceName = structToService.get(receiverType);
                                if (LOG.isDebugEnabled()) {
                                    LOG.debug("Found service via interface check: " + receiverType + " -> " + serviceName);
                                }
                            }
                            // Case 2: Standard pattern - ends with "Server" (case-insensitive)
                            else if (receiverType.toLowerCase().endsWith("server")) {
                                if (receiverType.length() > 6) {
                                    serviceName = receiverType.substring(0, receiverType.length() - 6);
                                    // If just "server" or "Server", service name would be empty
                                    if (serviceName.isEmpty()) {
                                        serviceName = null;
                                    }
                                }
                            }
                            
                            // Case 2: Generic "server" struct - try to infer from method signature
                            if (serviceName == null && receiverType.equalsIgnoreCase("server")) {
                                // Check if method looks like a gRPC method (has context.Context as first param)
                                serviceName = inferServiceFromMethod(method, goFile);
                            }
                            
                            // If we still don't have a service name, skip this method
                            if (serviceName == null) {
                                continue;
                            }
                            
                            String qualifiedName = serviceName + "." + methodName;

                            result.put(qualifiedName, new NavigationTarget(
                                    filePath,
                                    method.getTextOffset(),
                                    "Go",
                                    serviceName + "." + methodName + " (server implementation)",
                                    "server"
                            ));
                            foundMethods++;
                            
                            if (LOG.isDebugEnabled()) {
                                LOG.debug("Found server method: " + qualifiedName + " in " + fileContent.getFileName());
                            }
                        }
                    }
                }
            }

            if (LOG.isDebugEnabled() && foundMethods > 0) {
                LOG.debug("Indexed " + foundMethods + " server methods from " + fileContent.getFileName());
            }

            return result;
        };
    }

    /**
     * Find interface implementation checks in the file.
     * Pattern: var _ proto.ServiceNameServer = &structName{}
     * Returns map of: structName -> ServiceName
     */
    private Map<String, String> findInterfaceImplementations(GoFile goFile) {
        Map<String, String> result = new HashMap<>();
        
        // Look for var declarations with interface checks
        // Pattern: var _ <package>.<ServiceName>Server = &<structName>{}
        Collection<GoVarDeclaration> varDecls = PsiTreeUtil.findChildrenOfType(goFile, GoVarDeclaration.class);
        
        for (GoVarDeclaration varDecl : varDecls) {
            String text = varDecl.getText();
            
            // Look for pattern: var _ xxx.YyyServer = &zzz{}
            // or: var _ YyyServer = &zzz{}
            if (text.contains("Server") && text.contains("&")) {
                String serviceName = extractServiceNameFromVarDecl(text);
                String structName = extractStructNameFromVarDecl(text);
                
                if (serviceName != null && structName != null) {
                    result.put(structName, serviceName);
                    if (LOG.isDebugEnabled()) {
                        LOG.debug("Interface check found: " + structName + " implements " + serviceName + "Server");
                    }
                }
            }
        }
        
        return result;
    }
    
    /**
     * Extract service name from var declaration.
     * Input: "var _ core_service.NotifyServiceServer = &server{}"
     * Output: "NotifyService"
     */
    private String extractServiceNameFromVarDecl(String text) {
        // Pattern: var _ [package.]ServiceNameServer = ...
        // We want to extract "ServiceName" from "ServiceNameServer"
        
        // Find the interface type (between "var _" and "=")
        int equalsPos = text.indexOf('=');
        if (equalsPos == -1) return null;
        
        String leftSide = text.substring(0, equalsPos).trim();
        
        // Remove "var _" prefix
        if (leftSide.startsWith("var _")) {
            leftSide = leftSide.substring(5).trim();
        } else if (leftSide.startsWith("var")) {
            leftSide = leftSide.substring(3).trim();
        }
        
        // Remove package prefix if present (e.g., "core_service.NotifyServiceServer" -> "NotifyServiceServer")
        int lastDot = leftSide.lastIndexOf('.');
        if (lastDot != -1) {
            leftSide = leftSide.substring(lastDot + 1);
        }
        
        // Remove "Server" suffix if present
        if (leftSide.endsWith("Server")) {
            return leftSide.substring(0, leftSide.length() - 6);
        }
        
        return null;
    }
    
    /**
     * Extract struct name from var declaration.
     * Input: "var _ core_service.NotifyServiceServer = &server{}"
     * Output: "server"
     */
    private String extractStructNameFromVarDecl(String text) {
        // Pattern: ... = &structName{}
        // Find the struct name after "&"
        
        int ampersandPos = text.indexOf('&');
        if (ampersandPos == -1) return null;
        
        String rightSide = text.substring(ampersandPos + 1).trim();
        
        // Extract struct name (everything before "{" or whitespace)
        int bracePos = rightSide.indexOf('{');
        if (bracePos != -1) {
            rightSide = rightSide.substring(0, bracePos).trim();
        }
        
        int spacePos = rightSide.indexOf(' ');
        if (spacePos != -1) {
            rightSide = rightSide.substring(0, spacePos).trim();
        }
        
        return rightSide.isEmpty() ? null : rightSide;
    }
    
    private String getReceiverType(GoReceiver receiver) {
        PsiElement type = receiver.getType();
        if (type != null) {
            String text = type.getText();
            // Remove pointer notation if present
            if (text.startsWith("*")) {
                text = text.substring(1);
            }
            return text;
        }
        return null;
    }
    
    /**
     * Try to infer service name from method signature or file context.
     * This handles generic "server" structs that don't follow naming conventions.
     */
    private String inferServiceFromMethod(GoMethodDeclaration method, GoFile goFile) {
        // For now, we can't reliably infer the service name from generic "server" structs
        // without analyzing the full codebase or proto files.
        // 
        // Possible future enhancements:
        // 1. Parse method parameter types (e.g., *core_service.CreateSettingsRequest)
        // 2. Look for proto imports
        // 3. Scan for interface embedding
        // 4. Check file/package naming patterns
        //
        // For now, return null to skip these methods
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
        return 4;  // Incremented: added interface implementation detection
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
