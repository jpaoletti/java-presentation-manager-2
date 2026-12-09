package jpaoletti.jpm2.core.search;

import jpaoletti.jpm2.core.search.jpa.StringInListJpaSearcher;

/**
 * Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria searchers were removed and this class is just an alias of
 * {@link StringInListJpaSearcher}.
 *
 * @deprecated use {@link StringInListJpaSearcher}.
 */
@Deprecated
public class StringInListSearcher extends StringInListJpaSearcher {
}
