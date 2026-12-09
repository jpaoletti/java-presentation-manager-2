package jpaoletti.jpm2.web.converter;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.servlet.http.HttpServletRequest;
import jpaoletti.jpm2.core.JPMContext;
import jpaoletti.jpm2.core.PresentationManager;
import jpaoletti.jpm2.core.converter.Converter;
import jpaoletti.jpm2.core.converter.ObjectEntityResolver;
import jpaoletti.jpm2.core.exception.ConfigurationException;
import jpaoletti.jpm2.core.exception.ConverterException;
import jpaoletti.jpm2.core.exception.FieldNotFoundException;
import jpaoletti.jpm2.core.exception.NotAuthorizedException;
import jpaoletti.jpm2.core.exception.OperationNotFoundException;
import jpaoletti.jpm2.core.model.ContextualEntity;
import jpaoletti.jpm2.core.model.Entity;
import jpaoletti.jpm2.core.model.Field;
import jpaoletti.jpm2.core.model.Operation;
import jpaoletti.jpm2.util.JPMUtils;
import jpaoletti.jpm2.web.ObjectConverterData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.util.HtmlUtils;

/**
 * Shows a link that uses the jSON show to get some extra info. Use only with
 * fields that use simple html converters (no pages)
 *
 * @author jpaoletti
 */
public class ShowObject extends Converter {

    private Entity entity;
    private ObjectEntityResolver entityResolver;
    private String entityContext;
    private String fields;
    private String operation;
    private String operationAuth;
    private String textField;
    private Integer cutOff;
    @Autowired
    private JPMContext context;

    @Autowired
    private HttpServletRequest request;

    @Override
    public Object visualize(ContextualEntity contextualEntity, Field field, Object object, String instanceId) throws ConverterException, ConfigurationException {
        final Object value = getValue(object, field);
        final Entity targetEntity = resolveEntity(value);
        if (request.getAttribute(SHOW_OBJECT_FIELD_VALUE) == null) {
            request.setAttribute(SHOW_OBJECT_FIELD_VALUE, new LinkedHashMap<String, String>());
        }
        final Map<String, String> values = (Map<String, String>) request.getAttribute(SHOW_OBJECT_FIELD_VALUE);
        final Serializable realInstanceID = object != null ? contextualEntity.getDao().getId(object) : null;

        final String res = "@page:show-object-converter.jsp"
                + "?entityId=" + targetEntity.getId()
                + "&fields=" + getFields()
                + (object != null ? "&objectId=" + realInstanceID : "");
        if (value == null) {
            return res;
        } else {
            try {
                final Serializable localId = targetEntity.getDao(getContext().getEntityContext()).getId(value);
                String operationLink = "";
                String operationTitle = "";
                String operationIcon = "";
                if (getOperation() != null && (getOperationAuth() == null || getAuthorizationService().userHasRole(getOperationAuth()))) {
                    try {
                        final Operation op = targetEntity.getOperation(getOperation(), getContext().getContext());
                        operationTitle = getMessage(op.getTitle(), getMessage(targetEntity.getTitle()));
                        operationIcon = op.getIcon();
                        final String entityId = targetEntity.getId() + ((getEntityContext() == null) ? "" : (PresentationManager.CONTEXT_SEPARATOR + getEntityContext()));
                        switch (op.getScope()) {
                            case ITEM:
                                operationLink = "jpm/" + entityId + "/" + localId + "/" + op.getPathId();
                                break;
                            default:
                                operationLink = "jpm/" + entityId + "/" + op.getPathId();
                                break;
                        }
                    } catch (NotAuthorizedException | OperationNotFoundException ex) {
                        //We don't care for now
                    }
                }
                final String finalValue = HtmlUtils.htmlEscape(getFinalValue(value, targetEntity));
                values.put(field.getId() + realInstanceID, finalValue);
                return res
                        // + "&value=" + finalValue
                        + "&instanceId=" + localId
                        + "&operationId=" + getOperation()
                        + "&operationLink=" + operationLink
                        + "&operationIcon=" + operationIcon
                        + "&operationTitle=" + operationTitle;
            } catch (ConfigurationException ex) {
                throw new ConverterException(ex.getMessage());
            }
        }
    }
    protected static final String SHOW_OBJECT_FIELD_VALUE = "show_object_field_value";

    public ObjectEntityResolver getEntityResolver() {
        return entityResolver;
    }

    public void setEntityResolver(ObjectEntityResolver entityResolver) {
        this.entityResolver = entityResolver;
    }

    protected Entity resolveEntity(Object value) {
        if (value == null || getEntityResolver() == null) {
            return getEntity();
        }
        final Entity resolved = getEntityResolver().resolve(value, getEntity());
        return resolved == null ? getEntity() : resolved;
    }

    public Entity getEntity() {
        return entity;
    }

    public void setEntity(Entity entity) {
        this.entity = entity;
    }

    public JPMContext getContext() {
        return context;
    }

    public void setContext(JPMContext context) {
        this.context = context;
    }

    public String getFields() {
        return fields;
    }

    public void setFields(String fields) {
        this.fields = fields;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getTextField() {
        return textField;
    }

    public void setTextField(String textField) {
        this.textField = textField;
    }

    protected String getFinalValue(Object value) throws FieldNotFoundException, ConfigurationException {
        return renderFinalValue(value, getEntity());
    }

    protected String getFinalValue(Object value, Entity targetEntity) throws FieldNotFoundException, ConfigurationException {
        return targetEntity == getEntity() ? getFinalValue(value) : renderFinalValue(value, targetEntity);
    }

    private String renderFinalValue(Object value, Entity targetEntity) throws FieldNotFoundException, ConfigurationException {
        String finalValue;
        if (getTextField() != null) {
            if (!getTextField().contains("{")) {
                final Field field = targetEntity.getFieldById(getTextField(), getContext().getEntityContext());
                return ObjectConverterData.toText(JPMUtils.get(value, field.getProperty()));
            } else {
                finalValue = ObjectConverterData.renderTextField(getTextField(), targetEntity, getContext().getEntityContext(), value);
            }
        } else {
            finalValue = ObjectConverterData.toText(value);
        }
        if (getCutOff() != null && finalValue.length() > getCutOff()) {
            finalValue = finalValue.substring(0, getCutOff()) + "...";
        }
        return finalValue;
    }

    public Integer getCutOff() {
        return cutOff;
    }

    public void setCutOff(Integer cutOff) {
        this.cutOff = cutOff;
    }

    public String getOperationAuth() {
        return operationAuth;
    }

    public void setOperationAuth(String operationAuth) {
        this.operationAuth = operationAuth;
    }

    public String getEntityContext() {
        return entityContext;
    }

    public void setEntityContext(String entityContext) {
        this.entityContext = entityContext;
    }
}
