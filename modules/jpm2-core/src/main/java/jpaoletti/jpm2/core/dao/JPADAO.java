package jpaoletti.jpm2.core.dao;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.function.BiFunction;
import jpaoletti.jpm2.core.idtransformer.IdTransformer;
import jpaoletti.jpm2.core.service.AuthorizationService;
import jpaoletti.jpm2.util.JPMUtils;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.jodah.typetools.TypeResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

/**
 * https://thorben-janssen.com/migration-criteria-api/
 *
 * @author jpaoletti
 * @param <T>
 * @param <ID>
 */
public abstract class JPADAO<T, ID extends Serializable> implements DAO<T, ID> {

    private static final org.apache.logging.log4j.Logger LOG = JPMUtils.getLogger(JPMUtils.DAO);

    @Autowired
    @Qualifier("sessionFactory")
    private SessionFactory sessionFactory;

    @Autowired
    private AuthorizationService authorizationService;

    private Class<T> persistentClass;
    protected Class<ID> idClass;
    private IdTransformer<ID> transformer;

    public JPADAO() {
        Class<?>[] typeArguments = TypeResolver.resolveRawArguments(JPADAO.class, getClass());
        if (typeArguments != null && typeArguments.length >= 2) {
            this.persistentClass = (Class<T>) typeArguments[0];
            this.idClass = (Class<ID>) typeArguments[1];
        }
    }

    @Override
    public T get(String id) {
        LOG.debug("get IN class={} id={}", getPersistentClass().getSimpleName(), id);
        if (id == null) {
            return null;
        }
        if (id.getClass().equals(idClass)) {
            final T result = (T) getSession().find(getPersistentClass(), id);
            LOG.debug("get OUT class={} id={} found={}", getPersistentClass().getSimpleName(), id, result != null);
            return result;
        } else {
            final Serializable transformedId;
            try {
                transformedId = (Serializable) getTransformer().transform(id);
            } catch (Exception e) {
                JPMUtils.getLogger().warn("Invalid ID transformation for class=" + getPersistentClass().getSimpleName() + " id=" + id, e);
                return null;
            }
            try {
                final T result = (T) getSession().find(getPersistentClass(), transformedId);
                LOG.debug("get OUT class={} id={} (transformed) found={}", getPersistentClass().getSimpleName(), id, result != null);
                return result;
            } catch (Exception e) {
                JPMUtils.getLogger().warn("Could not get class=" + getPersistentClass().getSimpleName() + " id=" + id, e);
                return null;
            }
        }
    }

    @Override
    public T find(IDAOListConfiguration configuration) {
        final IDAOListConfiguration effectiveConfiguration = configuration != null ? configuration : build();
        Integer max = effectiveConfiguration.getMax();
        effectiveConfiguration.setMax(1);
        final List<T> list = list(effectiveConfiguration);
        effectiveConfiguration.setMax(max);
        if (list.isEmpty()) {
            return null;
        }
        return list.get(0);
    }

    /**
     * Updates the instance. A managed instance needs nothing (its changes are
     * flushed with the transaction); a detached one is merged, since Hibernate
     * 7 no longer reattaches detached instances. Note that merge copies the
     * state into the managed instance: the given object stays detached.
     */
    @Override
    public void update(final Object object) {
        LOG.debug("update class={}", getPersistentClass().getSimpleName());
        final Session session = getSession();
        if (!session.contains(object)) {
            session.merge(object);
        }
    }

    @Override
    public void save(Object object) {
        LOG.debug("save class={}", getPersistentClass().getSimpleName());
        getSession().persist(object);
    }

    @Override
    public void delete(Object object) {
        LOG.debug("delete class={}", getPersistentClass().getSimpleName());
        final Session session = getSession();
        session.remove(session.contains(object) ? object : session.merge(object));
    }

    /**
     * Deletes all.
     */
    public void deleteAll() {
        getSession().createQuery("DELETE FROM " + getPersistentClass().getName()).executeUpdate();
    }

    @Override
    public JPADAOListConfiguration build() {
        final EntityManager em = getEntityManager();
        final JPADAOListConfiguration res = new JPADAOListConfiguration(em);
        return res;
    }

    @Override
    public Long count(IDAOListConfiguration configuration) {
        final JPADAOListConfiguration cfg = (JPADAOListConfiguration) configuration;
        final EntityManager em = cfg.getEntityManager();
        final CriteriaBuilder cb = cfg.getCriteriaBuilder();

        final CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        final Root<T> root = cq.from(getPersistentClass());

        // Apply aliases/joins
        for (JPADAOListConfiguration.JPAAlias alias : cfg.getAliases()) {
            root.join(alias.getProperty(), alias.getJoinType()).alias(alias.getAlias());
        }

        // Apply predicates
        if (!cfg.getPredicates().isEmpty()) {
            List<Predicate> predicateList = new ArrayList<>();
            for (BiFunction<CriteriaBuilder, jakarta.persistence.criteria.Root, Predicate> predicateFunc : cfg.getPredicates()) {
                Predicate p = predicateFunc.apply(cb, root);
                if (p != null) {
                    predicateList.add(p);
                }
            }
            if (!predicateList.isEmpty()) {
                cq.where(cb.and(predicateList.toArray(new Predicate[0])));
            }
        }

        // countDistinct: si algun predicado JOINea una coleccion (ej. filtro por tag),
        // count(root) duplicaria; countDistinct cuenta entidades unicas (consistente
        // con el distinct(true) que usa la query de lista).
        cq.select(cb.countDistinct(root));

        final Long total = em.createQuery(cq).getSingleResult();
        LOG.debug("count class={} total={}", getPersistentClass().getSimpleName(), total);
        return total;
    }

    @Override
    public List<T> list(IDAOListConfiguration configuration) {
        final IDAOListConfiguration effectiveConfiguration = configuration != null ? configuration : build();
        final JPADAOListConfiguration cfg = (JPADAOListConfiguration) effectiveConfiguration;
        final TypedQuery<T> query = buildQuery(cfg);

        if (effectiveConfiguration.getMax() != null) {
            query.setMaxResults(effectiveConfiguration.getMax());
        }
        if (effectiveConfiguration.getFrom() != null) {
            query.setFirstResult(effectiveConfiguration.getFrom());
        }

        final List<T> result = query.getResultList();
        if (LOG.isDebugEnabled()) {
            LOG.debug("list class={} from={} max={} size={}", getPersistentClass().getSimpleName(),
                    effectiveConfiguration.getFrom(), effectiveConfiguration.getMax(), result.size());
        }
        return result;
    }

    /**
     * Builds a typed query from the configuration applying all predicates,
     * aliases, orders, and projections
     *
     * @param cfg JPA DAO list configuration
     * @return TypedQuery ready to execute
     */
    protected TypedQuery<T> buildQuery(JPADAOListConfiguration cfg) {
        final EntityManager em = cfg.getEntityManager();
        final CriteriaBuilder cb = cfg.getCriteriaBuilder();
        final CriteriaQuery<T> cq = cb.createQuery(getPersistentClass());
        final Root<T> root = cq.from(getPersistentClass());

        // Apply aliases/joins
        for (JPADAOListConfiguration.JPAAlias alias : cfg.getAliases()) {
            root.join(alias.getProperty(), alias.getJoinType()).alias(alias.getAlias());
        }

        // Apply predicates (restrictions)
        if (!cfg.getPredicates().isEmpty()) {
            List<Predicate> predicateList = new ArrayList<>();
            for (BiFunction<CriteriaBuilder, jakarta.persistence.criteria.Root, Predicate> predicateFunc : cfg.getPredicates()) {
                Predicate p = predicateFunc.apply(cb, root);
                if (p != null) {
                    predicateList.add(p);
                }
            }
            if (!predicateList.isEmpty()) {
                cq.where(cb.and(predicateList.toArray(new Predicate[0])));
            }
        }

        // Apply orders
        if (!cfg.getOrders().isEmpty()) {
            List<jakarta.persistence.criteria.Order> orders = new ArrayList<>();
            for (DAOOrder order : cfg.getOrders()) {
                // navegar propiedad (posiblemente anidada "a.b") encadenando get();
                // root.get("a.b") con punto genera SQL malformado ("order by . asc").
                jakarta.persistence.criteria.Path<?> p = root;
                for (String part : order.getOrder().split("[.]")) {
                    p = p.get(part);
                }
                orders.add(order.isAsc() ? cb.asc(p) : cb.desc(p));
            }
            cq.orderBy(orders);
        }

        // Apply projections if specified
        if (!cfg.getProperties().isEmpty()) {
            List<jakarta.persistence.criteria.Selection<?>> selections = new ArrayList<>();
            for (Map.Entry<String, String> entry : cfg.getProperties().entrySet()) {
                selections.add(root.get(entry.getKey()).alias(entry.getValue()));
            }
            cq.multiselect(selections);
        } else {
            // Select distinct root entity to avoid duplicates from joins
            cq.select(root).distinct(true);
        }

        return em.createQuery(cq);
    }

    /**
     * Aggregated query (used by reports): selects the group properties, the
     * aggregates and the row count, grouped by the group properties, applying
     * the aliases and predicates of the configuration. Each row is an Object[]
     * in that order.
     *
     * @param configuration restrictions, from and max
     * @param groups properties to group by (may be nested: "a.b")
     * @param aggregates aggregate columns
     * @return the rows
     */
    public List<Object[]> listAggregated(IDAOListConfiguration configuration, List<String> groups, List<DAOAggregate> aggregates) {
        final JPADAOListConfiguration cfg = (JPADAOListConfiguration) (configuration != null ? configuration : build());
        final CriteriaBuilder cb = cfg.getCriteriaBuilder();
        final CriteriaQuery<Object[]> cq = cb.createQuery(Object[].class);
        final Root<T> root = cq.from(getPersistentClass());
        for (JPADAOListConfiguration.JPAAlias alias : cfg.getAliases()) {
            root.join(alias.getProperty(), alias.getJoinType()).alias(alias.getAlias());
        }
        final List<Predicate> predicateList = new ArrayList<>();
        for (BiFunction<CriteriaBuilder, Root, Predicate> predicateFunc : cfg.getPredicates()) {
            final Predicate p = predicateFunc.apply(cb, root);
            if (p != null) {
                predicateList.add(p);
            }
        }
        final Predicate restriction = aggregatedRestriction(cb, cq, root);
        if (restriction != null) {
            predicateList.add(restriction);
        }
        if (!predicateList.isEmpty()) {
            cq.where(cb.and(predicateList.toArray(new Predicate[0])));
        }
        final List<jakarta.persistence.criteria.Selection<?>> selections = new ArrayList<>();
        final List<jakarta.persistence.criteria.Expression<?>> groupBy = new ArrayList<>();
        for (String group : groups) {
            final jakarta.persistence.criteria.Path<?> path = path(root, group);
            selections.add(path);
            groupBy.add(path);
        }
        for (DAOAggregate aggregate : aggregates) {
            final jakarta.persistence.criteria.Expression path = path(root, aggregate.getProperty());
            switch (aggregate.getFunction()) {
                case AVG:
                    selections.add(cb.avg(path));
                    break;
                case SUM:
                    selections.add(cb.sum(path));
                    break;
                case MIN:
                    selections.add(cb.least(path));
                    break;
                case MAX:
                    selections.add(cb.greatest(path));
                    break;
            }
        }
        selections.add(cb.count(root));
        cq.multiselect(selections);
        if (!groupBy.isEmpty()) {
            cq.groupBy(groupBy);
        }
        final TypedQuery<Object[]> query = cfg.getEntityManager().createQuery(cq);
        if (cfg.getMax() != null) {
            query.setMaxResults(cfg.getMax());
        }
        if (cfg.getFrom() != null) {
            query.setFirstResult(cfg.getFrom());
        }
        return query.getResultList();
    }

    /**
     * Extra restriction for {@link #listAggregated}, for DAOs that restrict the
     * visible rows without using the configuration predicates.
     *
     * @param cb criteria builder
     * @param cq the query
     * @param root the root
     * @return the predicate or null
     */
    protected Predicate aggregatedRestriction(CriteriaBuilder cb, CriteriaQuery<?> cq, Root<T> root) {
        return null;
    }

    /**
     * Navigates a possibly nested property ("a.b") with chained get():
     * root.get("a.b") is not valid.
     */
    protected static jakarta.persistence.criteria.Path<?> path(Root<?> root, String property) {
        jakarta.persistence.criteria.Path<?> p = root;
        for (String part : property.split("[.]")) {
            p = p.get(part);
        }
        return p;
    }

    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    public void setSessionFactory(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    public AuthorizationService getAuthorizationService() {
        return authorizationService;
    }

    public void setAuthorizationService(AuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    public Class<T> getPersistentClass() {
        return persistentClass;
    }

    public void setPersistentClass(Class<T> persistentClass) {
        this.persistentClass = persistentClass;
    }

    public Class<ID> getIdClass() {
        return idClass;
    }

    public void setIdClass(Class<ID> idClass) {
        this.idClass = idClass;
    }

    public IdTransformer<ID> getTransformer() {
        return transformer;
    }

    public void setTransformer(IdTransformer<ID> transformer) {
        this.transformer = transformer;
    }

    public Session getSession() {
        return sessionFactory.getCurrentSession();
    }

    public EntityManager getEntityManager() {
        return getSession().unwrap(EntityManager.class);
    }

    @Override
    public void detach(Object object) {
        getSession().evict(object);
    }

}
