package jpaoletti.jpm2.core.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jpaoletti.jpm2.core.dao.IDAOListConfiguration;
import jpaoletti.jpm2.core.message.Message;
import jpaoletti.jpm2.core.search.ISearchResult;

/**
 * List search criteria: the search results built by the field searchers.
 *
 * @author jpaoletti
 */
public class SearchCriteria implements Serializable {

    private final List<SearchCriteriaField> definitions; //Individual criterias
    private final List<ISearchResult> searchResults;

    public SearchCriteria() {
        this.definitions = new ArrayList<>();
        this.searchResults = new ArrayList<>();
    }

    public void clear() {
        getDefinitions().clear();
        getSearchResults().clear();
    }

    /**
     * Do not add definitions directly.
     *
     * @return
     */
    public List<SearchCriteriaField> getDefinitions() {
        return definitions;
    }

    /**
     * Adds a search result.
     *
     * @param fieldId the field ID
     * @param searchResult the search result
     */
    public void addSearchResult(String fieldId, ISearchResult searchResult) {
        addSearchResult(UUID.randomUUID().toString(), fieldId, searchResult);
    }

    public void addSearchResult(String definitionId, String fieldId, ISearchResult searchResult) {
        getDefinitions().add(new SearchCriteriaField(definitionId, fieldId, searchResult));
        getSearchResults().add(searchResult);
    }

    public void removeDefinition(String fieldId) {
        int i = 0;
        Integer toRemove = null;
        for (SearchCriteriaField definition : getDefinitions()) {
            if (definition.getFieldId().equalsIgnoreCase(fieldId)) {
                toRemove = i;
                break;
            }
            i++;
        }
        if (toRemove != null) {
            removeDefinition(toRemove);
        }
    }

    public void removeDefinitionById(String definitionId) {
        int i = 0;
        Integer toRemove = null;
        for (SearchCriteriaField definition : getDefinitions()) {
            if (definitionId != null && definitionId.equals(definition.getId())) {
                toRemove = i;
                break;
            }
            i++;
        }
        if (toRemove != null) {
            removeDefinition(toRemove);
        }
    }

    public void removeDefinition(Integer i) {
        try {
            getDefinitions().remove(i.intValue());
        } catch (Exception e) {
            //just in case
        }
        //Rebuilds the search results
        getSearchResults().clear();
        for (SearchCriteriaField d : getDefinitions()) {
            if (d.getSearchResult() != null) {
                getSearchResults().add(d.getSearchResult());
            }
        }
    }

    /**
     * Gets the list of search results
     *
     * @return the search results
     */
    public List<ISearchResult> getSearchResults() {
        return searchResults;
    }

    /**
     * Applies all search results to the given configuration.
     *
     * @param configuration the DAO list configuration
     */
    public void applyTo(IDAOListConfiguration configuration) {
        for (ISearchResult searchResult : getSearchResults()) {
            searchResult.applyTo(configuration);
        }
    }

    /**
     * Checks if there are any search results
     *
     * @return true if there are search results
     */
    public boolean hasSearchResults() {
        return !searchResults.isEmpty();
    }

    public static class SearchCriteriaField {

        private String id;
        private String fieldId;
        private ISearchResult searchResult;

        public SearchCriteriaField(String fieldId, ISearchResult searchResult) {
            this(UUID.randomUUID().toString(), fieldId, searchResult);
        }

        public SearchCriteriaField(String id, String fieldId, ISearchResult searchResult) {
            this.id = id;
            this.fieldId = fieldId;
            this.searchResult = searchResult;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public Message getDescription() {
            return searchResult != null ? searchResult.getDescription() : null;
        }

        public String getFieldId() {
            return fieldId;
        }

        public void setFieldId(String fieldId) {
            this.fieldId = fieldId;
        }

        public ISearchResult getSearchResult() {
            return searchResult;
        }

        public void setSearchResult(ISearchResult searchResult) {
            this.searchResult = searchResult;
        }
    }
}
