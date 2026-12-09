package jpaoletti.jpm2.core.security;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Overrides User to make it specific.
 *
 * @author jpaoletti
 */
@Entity
@Table(name = "users")
public class JpmUser extends User {

}
