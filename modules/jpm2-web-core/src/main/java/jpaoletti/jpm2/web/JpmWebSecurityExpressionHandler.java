package jpaoletti.jpm2.web;

import org.springframework.security.access.expression.AbstractSecurityExpressionHandler;
import org.springframework.security.access.expression.SecurityExpressionOperations;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.FilterInvocation;
import org.springframework.security.web.access.expression.WebSecurityExpressionRoot;

/**
 * Expression handler for the JSP {@code <sec:authorize access="...">} tags.
 *
 * <p>Since Spring Security 6 the &lt;http&gt; namespace authorizes with an AuthorizationManager
 * and no longer registers a {@code SecurityExpressionHandler<FilterInvocation>}, which the
 * authorize tag needs; and Spring Security 7 moved its former implementation
 * (DefaultWebSecurityExpressionHandler) to the legacy spring-security-access module. This handler
 * fills that gap without the legacy module. Roles have no prefix: hasRole('X') checks the
 * authority "X", as in the rest of JPM.</p>
 *
 * @author jpaoletti
 */
public class JpmWebSecurityExpressionHandler extends AbstractSecurityExpressionHandler<FilterInvocation> {

    private final AuthenticationTrustResolverImpl trustResolver = new AuthenticationTrustResolverImpl();

    @Override
    protected SecurityExpressionOperations createSecurityExpressionRoot(Authentication authentication, FilterInvocation fi) {
        final WebSecurityExpressionRoot root = new WebSecurityExpressionRoot(authentication, fi);
        root.setDefaultRolePrefix("");
        root.setTrustResolver(trustResolver);
        root.setPermissionEvaluator(getPermissionEvaluator());
        return root;
    }
}
