package jpaoletti.jpm2.web.search;

/**
 * Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria searchers were removed and this class is just an alias of
 * {@link EnumJPASearcher}.
 *
 * @deprecated use {@link EnumJPASearcher}.
 */
@Deprecated
public class EnumSearcher extends EnumJPASearcher {
}
