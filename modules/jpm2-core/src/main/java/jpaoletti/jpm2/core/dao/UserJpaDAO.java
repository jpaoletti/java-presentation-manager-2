package jpaoletti.jpm2.core.dao;

import java.util.Collection;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Selection;
import jakarta.persistence.criteria.Subquery;
import jpaoletti.jpm2.core.security.Group;
import jpaoletti.jpm2.core.security.JpmUser;
import jpaoletti.jpm2.core.security.PrivilegeLevelGuard;
import jpaoletti.jpm2.core.security.User;
import jpaoletti.jpm2.util.JPMUtils;

/**
 *
 * @author jpaoletti
 */
public class UserJpaDAO extends JPADAO<JpmUser, String> implements InstanceAccessGuard {

    @Override
    public String getId(Object object) {
        return ((JpmUser) object).getUsername();
    }

    @Override
    public boolean canAccess(Object instance) {
        return PrivilegeLevelGuard.canAccess(instance);
    }

    @Override
    public Long count(IDAOListConfiguration configuration) {
        final JPADAOListConfiguration cfg = configuration instanceof JPADAOListConfiguration
                ? (JPADAOListConfiguration) configuration
                : build();
        final CriteriaBuilder cb = cfg.getCriteriaBuilder();
        final CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        final Root<JpmUser> root = cq.from(getPersistentClass());

        Predicate basePredicate = buildConfigurationPredicate(cfg, cb, root);
        Predicate securityPredicate = buildCurrentUserPredicate(cb, cq, root);

        if (basePredicate != null && securityPredicate != null) {
            cq.where(cb.and(basePredicate, securityPredicate));
        } else if (basePredicate != null) {
            cq.where(basePredicate);
        } else if (securityPredicate != null) {
            cq.where(securityPredicate);
        }

        cq.select(cb.countDistinct(root));
        return cfg.getEntityManager().createQuery(cq).getSingleResult();
    }

    @Override
    protected TypedQuery<JpmUser> buildQuery(JPADAOListConfiguration cfg) {
        final CriteriaBuilder cb = cfg.getCriteriaBuilder();
        final CriteriaQuery<JpmUser> cq = cb.createQuery(getPersistentClass());
        final Root<JpmUser> root = cq.from(getPersistentClass());

        Predicate basePredicate = buildConfigurationPredicate(cfg, cb, root);
        Predicate securityPredicate = buildCurrentUserPredicate(cb, cq, root);

        if (basePredicate != null && securityPredicate != null) {
            cq.where(cb.and(basePredicate, securityPredicate));
        } else if (basePredicate != null) {
            cq.where(basePredicate);
        } else if (securityPredicate != null) {
            cq.where(securityPredicate);
        }

        applyOrdersAndProjection(cfg, cb, cq, root);
        return cfg.getEntityManager().createQuery(cq);
    }

    @Override
    protected Predicate aggregatedRestriction(CriteriaBuilder cb, CriteriaQuery<?> cq, Root<JpmUser> root) {
        return buildCurrentUserPredicate(cb, cq, root);
    }

    protected Predicate buildConfigurationPredicate(JPADAOListConfiguration cfg, CriteriaBuilder cb, Root<JpmUser> root) {
        for (JPADAOListConfiguration.JPAAlias alias : cfg.getAliases()) {
            root.join(alias.getProperty(), alias.getJoinType()).alias(alias.getAlias());
        }

        if (cfg.getPredicates().isEmpty()) {
            return null;
        }

        return cb.and(cfg.getPredicates().stream()
                .map(predicate -> predicate.apply(cb, root))
                .filter(predicate -> predicate != null)
                .toArray(Predicate[]::new));
    }

    protected void applyOrdersAndProjection(JPADAOListConfiguration cfg, CriteriaBuilder cb, CriteriaQuery<JpmUser> cq, Root<JpmUser> root) {
        if (!cfg.getOrders().isEmpty()) {
            cq.orderBy(cfg.getOrders().stream()
                    .map(order -> order.isAsc() ? cb.asc(root.get(order.getOrder())) : cb.desc(root.get(order.getOrder())))
                    .toList());
        }

        if (!cfg.getProperties().isEmpty()) {
            java.util.List<Selection<?>> selections = new java.util.ArrayList<>();
            cfg.getProperties().forEach((key, value) -> selections.add(root.get(key).alias(value)));
            cq.multiselect(selections);
        } else {
            cq.select(root).distinct(true);
        }
    }

    protected Predicate buildCurrentUserPredicate(CriteriaBuilder cb, CriteriaQuery<?> cq, Root<JpmUser> root) {
        final User currentUser = PrivilegeLevelGuard.getCurrentUser();
        if (currentUser == null) {
            // Not authenticated or not a User: system operation, no filter
            return null;
        }
        try {
            Integer currentUserLevel = currentUser.getMaxPrivilegeLevel();
            Subquery<String> subquery = cq.subquery(String.class);
            Root<JpmUser> subRoot = subquery.from(JpmUser.class);
            Join<JpmUser, Group> groups = subRoot.join("groups");
            subquery.select(subRoot.get("username"));
            subquery.where(cb.equal(subRoot.get("username"), root.get("username")));
            subquery.groupBy(subRoot.get("username"));
            subquery.having(cb.ge(cb.min(groups.get("level").as(Integer.class)), currentUserLevel));
            // A user without groups has the lowest privilege (see User.getMaxPrivilegeLevel)
            // and must be listed; the inner join above never matches them.
            return cb.or(cb.isEmpty(root.<Collection<Group>>get("groups")), cb.exists(subquery));
        } catch (Exception e) {
            // The level of an authenticated user could not be computed: show nothing
            JPMUtils.getLogger().warn("Error applying user level filter", e);
            return cb.disjunction();
        }
    }
}
