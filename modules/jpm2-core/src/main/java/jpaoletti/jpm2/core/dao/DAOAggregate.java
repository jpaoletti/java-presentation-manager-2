package jpaoletti.jpm2.core.dao;

/**
 * An aggregate column of {@link JPADAO#listAggregated}: a function applied over a (possibly
 * nested, "a.b") property.
 *
 * @author jpaoletti
 */
public class DAOAggregate {

    public enum Function {
        AVG, SUM, MIN, MAX
    }

    private final String property;
    private final Function function;

    public DAOAggregate(String property, Function function) {
        this.property = property;
        this.function = function;
    }

    public String getProperty() {
        return property;
    }

    public Function getFunction() {
        return function;
    }
}
