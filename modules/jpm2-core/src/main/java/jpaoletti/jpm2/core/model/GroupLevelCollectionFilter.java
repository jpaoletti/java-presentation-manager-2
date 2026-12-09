package jpaoletti.jpm2.core.model;

import jpaoletti.jpm2.core.dao.IDAOListConfiguration;
import jpaoletti.jpm2.core.dao.JPADAOListConfiguration;
import jpaoletti.jpm2.core.security.User;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Filter that restricts the list of available groups based on the current user's privilege level.
 * Only shows groups with level >= current user's level (equal or lower privilege).
 *
 * Hierarchy logic: 1 = maximum privilege, higher numbers = lower privilege.
 * A user with level 2 can only see/assign groups with level >= 2 (2, 3, 4, ...)
 *
 * @author jpaoletti
 */
public class GroupLevelCollectionFilter implements JPAListFilter {

    private static final String FILTER_ID = "groupLevelCollectionFilter";

    @Override
    public String getId() {
        return FILTER_ID;
    }

    @Override
    public void applyFilter(IDAOListConfiguration dlc, Entity entity, SessionEntityData sed, String currentId, String owner, String ownerId, String relatedValue) {
        try {
            // Get current authenticated user
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (!(principal instanceof User)) {
                // If not authenticated or not a User, show all groups (system operation)
                return;
            }
            final Integer currentUserLevel = ((User) principal).getMaxPrivilegeLevel();
            if (currentUserLevel == null) {
                return;
            }
            // Only show groups with level >= current user's level
            // (equal or lower privilege than current user)
            ((JPADAOListConfiguration) dlc).withPredicate((cb, root) -> cb.ge(root.get("level"), currentUserLevel));
        } catch (Exception e) {
            // If any error occurs, show all groups (fail-open for system operations)
        }
    }
}
