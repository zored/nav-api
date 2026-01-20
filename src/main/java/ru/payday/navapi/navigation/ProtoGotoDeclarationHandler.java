package ru.payday.navapi.navigation;

import com.intellij.codeInsight.navigation.actions.GotoDeclarationHandler;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileManager;
import com.intellij.protobuf.lang.psi.*;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiManager;
import com.intellij.util.indexing.FileBasedIndex;
import org.jetbrains.annotations.Nullable;
import ru.payday.navapi.index.GoClientCallsIndex;
import ru.payday.navapi.index.GoServerImplementationsIndex;
import ru.payday.navapi.index.PhpClientCallsIndex;
import ru.payday.navapi.model.NavigationTarget;
import ru.payday.navapi.util.NavigationUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles "Go to Declaration" from proto files to implementations.
 */
public class ProtoGotoDeclarationHandler implements GotoDeclarationHandler {
    private static final Logger LOG = Logger.getInstance(ProtoGotoDeclarationHandler.class);
    
    @Nullable
    @Override
    public PsiElement[] getGotoDeclarationTargets(@Nullable PsiElement sourceElement, int offset, Editor editor) {
        if (sourceElement == null) {
            return null;
        }

        if (LOG.isDebugEnabled()) {
            LOG.debug("GotoDeclaration triggered at offset " + offset + 
                     ", element: " + sourceElement.getClass().getSimpleName() + 
                     ", text: '" + sourceElement.getText() + "'");
        }

        Project project = sourceElement.getProject();
        PsiElement parent = sourceElement.getParent();

        if (LOG.isDebugEnabled()) {
            LOG.debug("Parent element: " + (parent != null ? parent.getClass().getSimpleName() : "null"));
        }

        String qualifiedName = null;

        // Handle service method
        if (parent instanceof PbServiceMethod) {
            PbServiceMethod method = (PbServiceMethod) parent;
            PbServiceDefinition service = getParentService(method);
            if (service != null) {
                qualifiedName = getQualifiedName(service) + "." + method.getName();
                if (LOG.isDebugEnabled()) {
                    LOG.debug("Detected service method: " + qualifiedName);
                }
            }
        }
        // Handle service definition
        else if (parent instanceof PbServiceDefinition) {
            qualifiedName = getQualifiedName((PbServiceDefinition) parent);
            if (LOG.isDebugEnabled()) {
                LOG.debug("Detected service definition: " + qualifiedName);
            }
        }
        // Handle message type
        else if (parent instanceof PbMessageType) {
            qualifiedName = getQualifiedName((PbMessageType) parent);
            if (LOG.isDebugEnabled()) {
                LOG.debug("Detected message type: " + qualifiedName);
            }
        }
        // Handle field
        else if (parent instanceof PbField) {
            PbField field = (PbField) parent;
            PbMessageType message = getParentMessage(field);
            if (message != null) {
                qualifiedName = getQualifiedName(message) + "." + field.getName();
                if (LOG.isDebugEnabled()) {
                    LOG.debug("Detected field: " + qualifiedName);
                }
            }
        }

        if (qualifiedName == null) {
            if (LOG.isDebugEnabled()) {
                LOG.debug("Could not determine qualified name for element");
            }
            return null;
        }

        LOG.info("Searching for implementations of: " + qualifiedName);

        List<NavigationTarget> targets = new ArrayList<>();

        // Search in all indexes
        FileBasedIndex index = FileBasedIndex.getInstance();

        // Go server implementations
        List<NavigationTarget> goServerTargets = index.getValues(GoServerImplementationsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));
        LOG.info("Found " + goServerTargets.size() + " Go server implementations for " + qualifiedName);
        targets.addAll(goServerTargets);
        
        // If no results and qualified name has package prefix, try without package
        if (goServerTargets.isEmpty() && qualifiedName.contains(".")) {
            String[] parts = qualifiedName.split("\\.");
            if (parts.length >= 2) {
                // Try with just ServiceName.MethodName (last two parts)
                String simpleQualifiedName = parts[parts.length - 2] + "." + parts[parts.length - 1];
                if (!simpleQualifiedName.equals(qualifiedName)) {
                    LOG.info("Retrying with simple name: " + simpleQualifiedName);
                    List<NavigationTarget> fallbackTargets = index.getValues(GoServerImplementationsIndex.NAME, simpleQualifiedName,
                            com.intellij.psi.search.GlobalSearchScope.projectScope(project));
                    LOG.info("Found " + fallbackTargets.size() + " Go server implementations for " + simpleQualifiedName);
                    targets.addAll(fallbackTargets);
                }
            }
        }

        // Go client calls
        List<NavigationTarget> goClientTargets = index.getValues(GoClientCallsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));
        LOG.info("Found " + goClientTargets.size() + " Go client calls for " + qualifiedName);
        targets.addAll(goClientTargets);

        // PHP client calls
        List<NavigationTarget> phpTargets = index.getValues(PhpClientCallsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));
        LOG.info("Found " + phpTargets.size() + " PHP client calls for " + qualifiedName);
        targets.addAll(phpTargets);

        if (targets.isEmpty()) {
            LOG.warn("No implementations found for: " + qualifiedName);
            return null;
        }

        LOG.info("Total targets found: " + targets.size() + " for " + qualifiedName);

        // Convert NavigationTargets to PsiElements
        PsiElement[] psiElements = NavigationUtils.convertToPsiElements(project, targets);
        
        if (psiElements.length == 0) {
            LOG.warn("Failed to convert NavigationTargets to PsiElements for: " + qualifiedName);
        } else {
            LOG.info("Successfully converted " + psiElements.length + " targets to PsiElements");
        }
        
        return psiElements;
    }

    private PbServiceDefinition getParentService(PsiElement element) {
        PsiElement parent = element.getParent();
        while (parent != null) {
            if (parent instanceof PbServiceDefinition) {
                return (PbServiceDefinition) parent;
            }
            parent = parent.getParent();
        }
        return null;
    }

    private PbMessageType getParentMessage(PsiElement element) {
        PsiElement parent = element.getParent();
        while (parent != null) {
            if (parent instanceof PbMessageType) {
                return (PbMessageType) parent;
            }
            parent = parent.getParent();
        }
        return null;
    }

    private String getQualifiedName(PbServiceDefinition service) {
        PbFile protoFile = (PbFile) service.getContainingFile();
        String packageName = getPackageName(protoFile);
        String serviceName = service.getName();
        return packageName != null ? packageName + "." + serviceName : serviceName;
    }

    private String getQualifiedName(PbMessageType message) {
        PbFile protoFile = (PbFile) message.getContainingFile();
        String packageName = getPackageName(protoFile);
        String messageName = message.getName();
        return packageName != null ? packageName + "." + messageName : messageName;
    }

    private String getPackageName(PbFile protoFile) {
        PbPackageStatement packageStatement = protoFile.getPackageStatement();
        if (packageStatement != null && packageStatement.getPackageName() != null) {
            return packageStatement.getPackageName().getText();
        }
        return null;
    }
}
