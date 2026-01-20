package ru.payday.navapi.markers;

import com.intellij.codeInsight.daemon.LineMarkerInfo;
import com.intellij.codeInsight.daemon.LineMarkerProvider;
import com.intellij.codeInsight.navigation.NavigationGutterIconBuilder;
import com.intellij.icons.AllIcons;
import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.protobuf.lang.psi.*;
import com.intellij.psi.PsiElement;
import com.intellij.util.indexing.FileBasedIndex;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.payday.navapi.index.GoClientCallsIndex;
import ru.payday.navapi.index.GoServerImplementationsIndex;
import ru.payday.navapi.index.PhpClientCallsIndex;
import ru.payday.navapi.model.NavigationTarget;
import ru.payday.navapi.util.NavigationUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * Provides gutter icons in proto files for navigation to implementations.
 */
public class ProtoLineMarkerProvider implements LineMarkerProvider {
    private static final Logger LOG = Logger.getInstance(ProtoLineMarkerProvider.class);
    
    @Nullable
    @Override
    public LineMarkerInfo<?> getLineMarkerInfo(@NotNull PsiElement element) {
        if (!(element instanceof PbServiceMethod || element instanceof PbServiceDefinition)) {
            return null;
        }

        if (LOG.isDebugEnabled()) {
            LOG.debug("Checking line marker for: " + element.getClass().getSimpleName() + 
                     " text: '" + element.getText().substring(0, Math.min(50, element.getText().length())) + "'");
        }

        Project project = element.getProject();
        String qualifiedName = null;

        if (element instanceof PbServiceMethod) {
            PbServiceMethod method = (PbServiceMethod) element;
            PbServiceDefinition service = getParentService(method);
            if (service != null && method.getName() != null) {
                qualifiedName = getQualifiedName(service) + "." + method.getName();
                if (LOG.isDebugEnabled()) {
                    LOG.debug("Line marker for method: " + qualifiedName);
                }
            }
        } else if (element instanceof PbServiceDefinition) {
            qualifiedName = getQualifiedName((PbServiceDefinition) element);
            if (LOG.isDebugEnabled()) {
                LOG.debug("Line marker for service: " + qualifiedName);
            }
        }

        if (qualifiedName == null) {
            if (LOG.isDebugEnabled()) {
                LOG.debug("Could not determine qualified name for line marker");
            }
            return null;
        }

        List<NavigationTarget> targets = new ArrayList<>();
        FileBasedIndex index = FileBasedIndex.getInstance();

        // Collect all implementations
        List<NavigationTarget> goServerTargets = index.getValues(GoServerImplementationsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));
        targets.addAll(goServerTargets);
        
        // If no results and qualified name has package prefix, try without package
        if (goServerTargets.isEmpty() && qualifiedName.contains(".")) {
            String[] parts = qualifiedName.split("\\.");
            if (parts.length >= 2) {
                // Try with just ServiceName.MethodName (last two parts)
                String simpleQualifiedName = parts[parts.length - 2] + "." + parts[parts.length - 1];
                if (!simpleQualifiedName.equals(qualifiedName)) {
                    if (LOG.isDebugEnabled()) {
                        LOG.debug("Retrying line marker with simple name: " + simpleQualifiedName);
                    }
                    List<NavigationTarget> fallbackTargets = index.getValues(GoServerImplementationsIndex.NAME, simpleQualifiedName,
                            com.intellij.psi.search.GlobalSearchScope.projectScope(project));
                    targets.addAll(fallbackTargets);
                    goServerTargets.addAll(fallbackTargets);
                }
            }
        }
        
        List<NavigationTarget> goClientTargets = index.getValues(GoClientCallsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));
        targets.addAll(goClientTargets);
        
        List<NavigationTarget> phpTargets = index.getValues(PhpClientCallsIndex.NAME, qualifiedName,
                com.intellij.psi.search.GlobalSearchScope.projectScope(project));
        targets.addAll(phpTargets);

        if (LOG.isDebugEnabled()) {
            LOG.debug("Line marker targets for " + qualifiedName + ": " + 
                     goServerTargets.size() + " Go server, " + 
                     goClientTargets.size() + " Go client, " + 
                     phpTargets.size() + " PHP");
        }

        if (targets.isEmpty()) {
            if (LOG.isDebugEnabled()) {
                LOG.debug("No targets for line marker: " + qualifiedName);
            }
            return null;
        }

        PsiElement[] psiTargets = NavigationUtils.convertToPsiElements(project, targets);
        if (psiTargets.length == 0) {
            LOG.warn("Failed to convert targets to PsiElements for line marker: " + qualifiedName);
            return null;
        }

        PsiElement identifier = getIdentifier(element);
        if (identifier == null) {
            LOG.warn("No identifier found for line marker element");
            return null;
        }

        LOG.info("Created line marker for " + qualifiedName + " with " + psiTargets.length + " targets");

        return NavigationGutterIconBuilder
                .create(AllIcons.Gutter.ImplementingMethod)
                .setTargets(psiTargets)
                .setTooltipText("Navigate to implementations")
                .createLineMarkerInfo(identifier);
    }

    private PsiElement getIdentifier(PsiElement element) {
        if (element instanceof PbServiceMethod) {
            return ((PbServiceMethod) element).getNameIdentifier();
        } else if (element instanceof PbServiceDefinition) {
            return ((PbServiceDefinition) element).getNameIdentifier();
        }
        return null;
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

    private String getQualifiedName(PbServiceDefinition service) {
        PbFile protoFile = (PbFile) service.getContainingFile();
        String packageName = getPackageName(protoFile);
        String serviceName = service.getName();
        return packageName != null ? packageName + "." + serviceName : serviceName;
    }

    private String getPackageName(PbFile protoFile) {
        PbPackageStatement packageStatement = protoFile.getPackageStatement();
        if (packageStatement != null && packageStatement.getPackageName() != null) {
            return packageStatement.getPackageName().getText();
        }
        return null;
    }
}
