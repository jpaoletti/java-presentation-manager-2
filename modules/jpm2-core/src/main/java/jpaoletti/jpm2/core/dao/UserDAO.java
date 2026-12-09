package jpaoletti.jpm2.core.dao;

/**
 * DAO for users.
 *
 * <p>Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria implementation was removed and this class is just an alias of
 * {@link UserJpaDAO}.</p>
 *
 * @deprecated use {@link UserJpaDAO}.
 */
@Deprecated
public class UserDAO extends UserJpaDAO {
}
