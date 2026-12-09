package jpaoletti.jpm2.web.converter;

import jakarta.servlet.http.HttpSession;
import jpaoletti.jpm2.core.exception.ConverterException;
import jpaoletti.jpm2.core.exception.FieldNotFoundException;
import jpaoletti.jpm2.core.exception.IgnoreConvertionException;
import jpaoletti.jpm2.core.model.ContextualEntity;
import jpaoletti.jpm2.core.model.Field;
import jpaoletti.jpm2.util.JPMUtils;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * This file converter do not rely in a disk file but in a session attribute.
 *
 * @author jpaoletti
 */
public class EditFileInMemoryConverter extends BaseEditFileConverter {

    public static final byte[] CURRENT_FILE = new byte[0];

    @Autowired
    private HttpSession session;
    private String contentTypeField = null;
    private Long maxSize = null;
    /**
     * When the user keeps the current file ("@current:"), the converter returns
     * CURRENT_FILE by default so a context/service of the application can tell
     * the file wasn't changed (for files stored outside the entity). Set it to
     * true when the byte[] property is persisted: the current value is kept.
     */
    private boolean keepCurrentValue = false;

    @Override
    protected String getPage(ContextualEntity contextualEntity, Field field, Object object, String instanceId) {
        return "@page:file-converter.jsp?postAction=uploadFileInMemoryConverter&accept=" + getAccept() + "&";
    }

    @Override
    public Object build(ContextualEntity contextualEntity, Field field, Object object, Object newValue) throws ConverterException {
        if (newValue != null && newValue.equals("@current:")) {
            if (isKeepCurrentValue()) {
                throw new IgnoreConvertionException();
            }
            return CURRENT_FILE;
        }
        if (newValue == null || newValue.equals("")) {
            return null;
        }
        byte[] bFile = (byte[]) session.getAttribute(newValue.toString());

        if (bFile == null) {
            JPMUtils.getLogger().error("File not exists in file converter");
            throw new ConverterException("jpm.error.uploading.file");
        }
        try {
            if (maxSize != null) {
                if (bFile.length > maxSize) {
                    throw new ConverterException("jpm.error.uploading.file.tooLarge");
                }
            }
            if (getFilenameField() != null) {
                try {
                    final Field f = contextualEntity.getEntity().getFieldById(getFilenameField(), contextualEntity.getContext());
                    JPMUtils.set(object, f.getProperty(), session.getAttribute(newValue + "originalName"));
                    session.removeAttribute(newValue + "originalName");
                } catch (FieldNotFoundException ex) {
                    JPMUtils.getLogger().error("Filename field not exists");
                    throw new ConverterException("jpm.error.uploading.file");
                }
            }
            if (contentTypeField != null) {
                try {
                    final Field f = contextualEntity.getEntity().getFieldById(contentTypeField, contextualEntity.getContext());
                    JPMUtils.set(object, f.getProperty(), session.getAttribute(newValue + "originalContentType"));
                    session.removeAttribute(newValue + "originalContentType");
                } catch (FieldNotFoundException ex) {
                    JPMUtils.getLogger().error("Filename field not exists");
                    throw new ConverterException("jpm.error.uploading.file");
                }
            }
        } catch (ConverterException e) {
            throw e;
        } catch (Exception e) {
            JPMUtils.getLogger().error(e);
            throw new ConverterException("jpm.error.uploading.file");
        } finally {
            session.removeAttribute(newValue.toString());
        }
        return bFile;
    }

    public String getContentTypeField() {
        return contentTypeField;
    }

    public void setContentTypeField(String contentTypeField) {
        this.contentTypeField = contentTypeField;
    }

    public Long getMaxSize() {
        return maxSize;
    }

    public void setMaxSize(Long maxSize) {
        this.maxSize = maxSize;
    }


    public boolean isKeepCurrentValue() {
        return keepCurrentValue;
    }

    public void setKeepCurrentValue(boolean keepCurrentValue) {
        this.keepCurrentValue = keepCurrentValue;
    }
}
