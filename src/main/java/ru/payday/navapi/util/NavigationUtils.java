package ru.payday.navapi.util;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.openapi.vfs.VirtualFileManager;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiFile;
import com.intellij.psi.PsiManager;
import ru.payday.navapi.model.NavigationTarget;
import ru.payday.navapi.model.ProtoElement;

import java.util.ArrayList;
import java.util.List;

/**
 * Utility methods for navigation.
 */
public class NavigationUtils {
    private static final Logger LOG = Logger.getInstance(NavigationUtils.class);

    /**
     * Convert NavigationTargets to PsiElements for navigation.
     */
    public static PsiElement[] convertToPsiElements(Project project, List<NavigationTarget> targets) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("Converting " + targets.size() + " NavigationTargets to PsiElements");
        }
        
        List<PsiElement> elements = new ArrayList<>();
        PsiManager psiManager = PsiManager.getInstance(project);
        VirtualFileManager fileManager = VirtualFileManager.getInstance();

        for (NavigationTarget target : targets) {
            String fileUrl = "file://" + target.getFilePath();
            VirtualFile file = fileManager.findFileByUrl(fileUrl);
            
            if (file == null) {
                LOG.warn("Could not find file: " + target.getFilePath());
                continue;
            }
            
            PsiFile psiFile = psiManager.findFile(file);
            if (psiFile == null) {
                LOG.warn("Could not get PSI file for: " + target.getFilePath());
                continue;
            }
            
            PsiElement element = psiFile.findElementAt(target.getOffset());
            if (element == null) {
                LOG.warn("Could not find element at offset " + target.getOffset() + " in " + target.getFilePath());
                continue;
            }
            
            elements.add(element);
            if (LOG.isDebugEnabled()) {
                LOG.debug("Added navigation target: " + target.getDisplayText() + " at " + target.getFilePath() + ":" + target.getOffset());
            }
        }

        if (elements.size() < targets.size()) {
            LOG.warn("Converted only " + elements.size() + " of " + targets.size() + " targets to PsiElements");
        }

        return elements.toArray(new PsiElement[0]);
    }

    /**
     * Convert ProtoElements to PsiElements for navigation.
     */
    public static PsiElement[] convertProtoElementsToPsiElements(Project project, List<ProtoElement> protoElements) {
        if (LOG.isDebugEnabled()) {
            LOG.debug("Converting " + protoElements.size() + " ProtoElements to PsiElements");
        }
        
        List<PsiElement> elements = new ArrayList<>();
        PsiManager psiManager = PsiManager.getInstance(project);
        VirtualFileManager fileManager = VirtualFileManager.getInstance();

        for (ProtoElement protoElement : protoElements) {
            String fileUrl = "file://" + protoElement.getFilePath();
            VirtualFile file = fileManager.findFileByUrl(fileUrl);
            
            if (file == null) {
                LOG.warn("Could not find proto file: " + protoElement.getFilePath());
                continue;
            }
            
            PsiFile psiFile = psiManager.findFile(file);
            if (psiFile == null) {
                LOG.warn("Could not get PSI file for proto: " + protoElement.getFilePath());
                continue;
            }
            
            PsiElement element = psiFile.findElementAt(protoElement.getOffset());
            if (element == null) {
                LOG.warn("Could not find proto element at offset " + protoElement.getOffset() + " in " + protoElement.getFilePath());
                continue;
            }
            
            elements.add(element);
            if (LOG.isDebugEnabled()) {
                LOG.debug("Added proto element: " + protoElement.getQualifiedName() + " at " + protoElement.getFilePath());
            }
        }

        return elements.toArray(new PsiElement[0]);
    }
}
