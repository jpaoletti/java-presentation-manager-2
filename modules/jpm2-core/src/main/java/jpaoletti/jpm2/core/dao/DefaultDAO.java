package jpaoletti.jpm2.core.dao;

/**
 * DAO for the generic DAO configured by class name.
 *
 * <p>Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria implementation was removed and this class is just an alias of
 * {@link DefaultJPADAO}.</p>
 *
 * @deprecated use {@link DefaultJPADAO}.
 */
@Deprecated
public class DefaultDAO extends DefaultJPADAO {
}
