package ru.payday.navapi.index;

import com.intellij.openapi.diagnostic.Logger;
import com.intellij.protobuf.lang.psi.*;
import com.intellij.psi.PsiFile;
import com.intellij.psi.util.PsiTreeUtil;
import com.intellij.util.indexing.*;
import com.intellij.util.io.DataExternalizer;
import com.intellij.util.io.EnumeratorStringDescriptor;
import com.intellij.util.io.KeyDescriptor;
import org.jetbrains.annotations.NotNull;
import ru.payday.navapi.model.ProtoElement;

import java.util.*;

/**
 * Index for Protocol Buffer services, methods, messages, and fields.
 * Key: qualified name (e.g., "MyService.MyMethod", "MyMessage.MyField")
 * Value: ProtoElement with location information
 */
public class ProtoElementsIndex extends FileBasedIndexExtension<String, ProtoElement> {
    private static final Logger LOG = Logger.getInstance(ProtoElementsIndex.class);
    public static final ID<String, ProtoElement> NAME = ID.create("ru.payday.navapi.proto.elements");

    @NotNull
    @Override
    public ID<String, ProtoElement> getName() {
        return NAME;
    }

    @NotNull
    @Override
    public DataIndexer<String, ProtoElement, FileContent> getIndexer() {
        return fileContent -> {
            Map<String, ProtoElement> result = new HashMap<>();
            PsiFile psiFile = fileContent.getPsiFile();

            if (!(psiFile instanceof PbFile)) {
                return result;
            }

            PbFile protoFile = (PbFile) psiFile;
            String filePath = fileContent.getFile().getPath();
            
            if (LOG.isDebugEnabled()) {
                LOG.debug("Indexing proto file: " + fileContent.getFileName());
            }

            // Index services and methods
            Collection<PbServiceDefinition> services = PsiTreeUtil.findChildrenOfType(protoFile, PbServiceDefinition.class);
            for (PbServiceDefinition service : services) {
                String serviceName = service.getName();
                if (serviceName != null) {
                    String qualifiedServiceName = getQualifiedName(protoFile, serviceName);
                    result.put(qualifiedServiceName, new ProtoElement(
                            qualifiedServiceName,
                            filePath,
                            service.getTextOffset(),
                            ProtoElement.ProtoElementType.SERVICE
                    ));

                    // Index methods within the service
                    Collection<PbServiceMethod> methods = PsiTreeUtil.findChildrenOfType(service, PbServiceMethod.class);
                    for (PbServiceMethod method : methods) {
                        String methodName = method.getName();
                        if (methodName != null) {
                            String qualifiedMethodName = qualifiedServiceName + "." + methodName;
                            result.put(qualifiedMethodName, new ProtoElement(
                                    qualifiedMethodName,
                                    filePath,
                                    method.getTextOffset(),
                                    ProtoElement.ProtoElementType.METHOD
                            ));
                        }
                    }
                }
            }

            // Index messages and fields
            Collection<PbMessageType> messages = PsiTreeUtil.findChildrenOfType(protoFile, PbMessageType.class);
            for (PbMessageType message : messages) {
                String messageName = message.getName();
                if (messageName != null) {
                    String qualifiedMessageName = getQualifiedName(protoFile, messageName);
                    result.put(qualifiedMessageName, new ProtoElement(
                            qualifiedMessageName,
                            filePath,
                            message.getTextOffset(),
                            ProtoElement.ProtoElementType.MESSAGE
                    ));

                    // Index fields within the message
                    Collection<PbField> fields = PsiTreeUtil.findChildrenOfType(message, PbField.class);
                    for (PbField field : fields) {
                        String fieldName = field.getName();
                        if (fieldName != null) {
                            String qualifiedFieldName = qualifiedMessageName + "." + fieldName;
                            result.put(qualifiedFieldName, new ProtoElement(
                                    qualifiedFieldName,
                                    filePath,
                                    field.getTextOffset(),
                                    ProtoElement.ProtoElementType.FIELD
                            ));
                        }
                    }
                }
            }

            if (LOG.isDebugEnabled()) {
                LOG.debug("Indexed " + result.size() + " proto elements from " + fileContent.getFileName());
            }
            
            return result;
        };
    }

    private String getQualifiedName(PbFile protoFile, String name) {
        PbPackageName packageStatement = PsiTreeUtil.findChildOfType(protoFile, PbPackageName.class);
        if (packageStatement != null && packageStatement.getText() != null) {
            return packageStatement.getText() + "." + name;
        }
        return name;
    }

    @NotNull
    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }

    @NotNull
    @Override
    public DataExternalizer<ProtoElement> getValueExternalizer() {
        return new ProtoElementExternalizer();
    }

    @Override
    public int getVersion() {
        return 3;  // Incremented: added /gen/ filter
    }

    @NotNull
    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return file -> {
            // Only index .proto files
            if (!file.getName().endsWith(".proto")) {
                return false;
            }
            
            // Skip files in common non-source directories
            String path = file.getPath();
            return !path.contains("/node_modules/") &&
                   !path.contains("/vendor/") &&
                   !path.contains("/.git/") &&
                   !path.contains("/build/") &&
                   !path.contains("/dist/") &&
                   !path.contains("/gen/") &&
                   !path.contains("/generated/");
        };
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }
}
