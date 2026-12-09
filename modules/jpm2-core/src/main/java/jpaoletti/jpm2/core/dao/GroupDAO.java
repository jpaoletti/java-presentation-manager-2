package jpaoletti.jpm2.core.dao;

/**
 * DAO for groups.
 *
 * <p>Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria implementation was removed and this class is just an alias of
 * {@link GroupJpaDAO}.</p>
 *
 * @deprecated use {@link GroupJpaDAO}.
 */
@Deprecated
public class GroupDAO extends GroupJpaDAO {
}
