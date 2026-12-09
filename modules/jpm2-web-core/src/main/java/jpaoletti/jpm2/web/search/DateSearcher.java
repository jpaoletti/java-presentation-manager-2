package jpaoletti.jpm2.web.search;

import jpaoletti.jpm2.core.search.jpa.DateJPASearcher;

/**
 * Kept for compatibility with existing bean definitions: since 2.1.0 (Hibernate 7) the legacy
 * Hibernate Criteria searchers were removed and this class is just an alias of
 * {@link DateJPASearcher}.
 *
 * @deprecated use {@link DateJPASearcher}.
 */
@Deprecated
public class DateSearcher extends DateJPASearcher {

    /**
     * Legacy name of {@link #setDateFormat(String)}.
     *
     * @param format the date format
     */
    public void setFormat(String format) {
        setDateFormat(format);
    }
}
