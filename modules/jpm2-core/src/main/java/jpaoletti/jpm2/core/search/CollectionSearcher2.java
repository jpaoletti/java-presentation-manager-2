package jpaoletti.jpm2.core.search;

/**
 * Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria searchers were removed and this class is just an alias of
 * {@link CollectionSearcher2JPA}.
 *
 * @deprecated use {@link CollectionSearcher2JPA}.
 */
@Deprecated
public class CollectionSearcher2 extends CollectionSearcher2JPA {
}
