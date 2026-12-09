package jpaoletti.jpm2.core;

import java.util.List;
import java.util.Map;
import jpaoletti.jpm2.core.message.Message;
import jpaoletti.jpm2.core.model.ContextualEntity;
import jpaoletti.jpm2.core.model.Entity;
import jpaoletti.jpm2.core.model.EntityContext;
import jpaoletti.jpm2.core.model.EntityInstance;
import jpaoletti.jpm2.core.model.Field;
import jpaoletti.jpm2.core.model.Operation;

/**
 * Context for jpm operations.
 *
 * @author jpaoletti
 */
public interface JPMContext {

    /**
     * Current entity.
     *
     * @return current entity
     */
    public Entity getEntity();

    public void setEntity(Entity entity);

    public void set(Entity entity, Operation operation);

    /**
     * Current operation.
     *
     * @return current operation
     */
    public Operation getOperation();

    public void setOperation(Operation operation);

    public EntityInstance getEntityInstance();

    public void setEntityInstance(EntityInstance instance);

    public void addFieldMsg(final Field field, Message message);

    public Map<String, List<Message>> getFieldMessages();

    public List<Message> getEntityMessages();

    public Message getGlobalMessage();

    public void setGlobalMessage(Message message);

    public void setEntityContext(String entityContext);

    public String getEntityContext();

    public ContextualEntity getContextualEntity();

    public EntityContext getContext();

    public String getOwnerId();

    public void setOwnerId(String ownerId);

    /**
     * Context of the owner entity as it came in the request path ({@code /jpm/owner!ctx/ownerId/weak!ctx2/...}).
     * It can differ from {@link #getEntityContext()}, which is the weak entity context.
     */
    public String getOwnerContext();

    public void setOwnerContext(String ownerContext);
}
