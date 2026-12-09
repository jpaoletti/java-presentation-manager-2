# Migrating an application from JPM2 2.0.x to 2.1.x

This guide is written to be followed step by step by an AI coding agent (or a person) migrating
**one consumer application** of JPM2. Every step says what to search for, what to change and how
to verify it. Do the steps in order; build after each phase.

## 0. What 2.1 is

| | 2.0.x (last `javax` line) | 2.1.x |
|---|---|---|
| Java | 11+ | **21+** (JPM is compiled with `--release 21`) |
| Jakarta EE | — (`javax.*`) | **11** (`jakarta.*`) |
| Servlet container | Tomcat 9 | **Tomcat 11+** (or Jetty 12.1+) |
| Spring Framework | 5.3 | **7.0** (7.0.11) |
| Spring Security | 5.8 | **7.1** (7.1.3) |
| Hibernate ORM | 5.6 (`org.hibernate`) | **7.4** (`org.hibernate.orm`, 7.4.17.Final) |
| Persistence API | JPA 2.2 | Jakarta Persistence 3.2 |
| JSTL | 1.1.2 | Jakarta Tags 3.0 |

There is no 3.0 and no "JPM3": the whole migration lives in the 2.1.x line. 2.0.x stays as a
maintenance branch (`2.0.x`) for apps that have not migrated yet.

### Rules for the agent

- **Never** set `hibernate.hbm2ddl.auto` (`update`, `create`, ...). Schema changes go through the
  JPM DDL migrator / the app's `database.sql`. Hibernate 7 `update` now runs `ALTER ... MODIFY
  COLUMN` on existing columns whose type or length differs from the mapping, and failures are
  swallowed silently. If the app has it, remove it (value empty or property absent).
- Do **not** add `org.springframework.security:spring-security-access` (the legacy Spring Security
  module). Everything JPM needs is in the standard modules.
- Do **not** keep any `org.hibernate.criterion.*` / `org.hibernate.Criteria` code: Hibernate 7
  removed that API. Port it to the JPA Criteria API (section 6).
- Do not change the database schema as part of the migration. No column changes are required.
- Build with `-parameters` (section 2). Without it some controllers fail **at runtime**, not at
  compile time.

## 1. Inventory (run first, keep the output)

Run from the application root and keep the counts: they are the work list.

```bash
# javax packages that must become jakarta (JDK packages like javax.crypto / javax.xml / javax.net stay)
grep -rlE 'javax\.(persistence|servlet|transaction|annotation|validation|inject|websocket|el)\b' --include=*.java --include=*.jsp --include=*.tag --include=*.xml src | wc -l
# Legacy Hibernate Criteria (must be rewritten)
grep -rlE 'org\.hibernate\.(Criteria|criterion)|HibernateCriteriaDAO|DAOListConfiguration\b|FilteredDAO\b|DescribedCriterion|implements (ListFilter|RelatedListFilter)\b|implements Searcher\b' --include=*.java src
# Session methods removed in Hibernate 7
grep -rnE '\b[a-zA-Z]*[sS]ession(\(\))?\.(save|update|saveOrUpdate|delete|load)\(' --include=*.java src
grep -rnE 'createSQLQuery|setResultTransformer|@(Where|Proxy|LazyCollection|Loader|Target)\b' --include=*.java src
# Hibernate @Type(type = "yes_no") and id generation
grep -rlE '@Type\(type' --include=*.java src | wc -l
grep -rhoE 'GenerationType\.[A-Z]+' --include=*.java src | sort | uniq -c
# Spring 5 classes removed in 7
grep -rnE 'orm\.hibernate5|CommonsMultipartResolver|HandlerInterceptorAdapter|WebMvcConfigurerAdapter|global-method-security|Jsr250MethodSecurityMetadataSource|DefaultWebSecurityExpressionHandler' --include=*.java --include=*.xml src
# Schema auto-generation (must disappear)
grep -rn 'hbm2ddl' --include=*.xml --include=*.properties src
```

## 2. Maven (`pom.xml`)

1. JPM version: `<jpm.version>2.1.0</jpm.version>` (or the property the app uses for
   `ar.com.jpaoletti:jpm2-core` / `jpm2-web-bs5` / `jpm2-web-bs3` / `jpm2-web-bs4`).
2. BOMs, if the app imports them:
   ```xml
   <dependency><groupId>org.springframework</groupId><artifactId>spring-framework-bom</artifactId><version>7.0.11</version><type>pom</type><scope>import</scope></dependency>
   <dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-bom</artifactId><version>7.1.3</version><type>pom</type><scope>import</scope></dependency>
   ```
3. Hibernate: `org.hibernate:hibernate-core` becomes `org.hibernate.orm:hibernate-core` 7.4.17.Final.
   **Remove** `org.hibernate:hibernate-entitymanager` (it no longer exists). Usually the app does not
   need to declare Hibernate at all: it comes with `jpm2-core`.
4. Remove `javax.*` artifacts and their old implementations: `javax.servlet:servlet-api`,
   `javax.servlet:javax.servlet-api`, `org.glassfish:javax.servlet`, `javax.servlet:jstl`,
   `taglibs:standard`, `javax.transaction:jta`, `javax.persistence:*`, `commons-fileupload`.
   If the app really needs the APIs to compile, use (scope `provided` for the servlet API):
   `jakarta.servlet:jakarta.servlet-api:6.1.0`, `jakarta.annotation:jakarta.annotation-api:3.0.0`,
   `jakarta.transaction:jakarta.transaction-api:2.0.1`.
5. JAXB, if declared: `jakarta.xml.bind:jakarta.xml.bind-api` **4.0.x** and
   `org.glassfish.jaxb:jaxb-runtime` **4.0.x** (3.0.0 is Jakarta EE 9).
6. Compiler: Java 21 and `-parameters` (JPM 2.1 jars are Java 21 bytecode, so the app and the server JVM must be 21+):
   ```xml
   <plugin>
       <groupId>org.apache.maven.plugins</groupId>
       <artifactId>maven-compiler-plugin</artifactId>
       <version>3.13.0</version>
       <configuration>
           <release>21</release>
           <!-- Spring 6.1+ resolves @RequestParam/@PathVariable names only from -parameters -->
           <parameters>true</parameters>
       </configuration>
   </plugin>
   ```
   Replace `maven.compiler.source/target 11` with `maven.compiler.release 21` (or the plugin
   config above).
7. If the app depends on another library built against JPM 2.0 (for example
   `jpaoletti-generics`), that library needs its own 2.1-compatible release **first**.

**Verify:** after packaging, the WAR must not contain container APIs or old stacks:
```bash
unzip -l target/*.war | grep -E 'WEB-INF/lib/.*(servlet-api|el-api|jsp-api|javax\.persistence|hibernate-core-5|spring-core-5|jstl-1|standard-1|commons-fileupload)'   # expect no output
```

## 3. `javax` → `jakarta`

```bash
files=$(grep -rlE '\bjavax\.(persistence|servlet|transaction|annotation|validation|inject|websocket|el)\b' --include=*.java --include=*.jsp --include=*.tag --include=*.xml src)
sed -i -E 's/\bjavax\.(persistence|servlet|transaction|annotation|validation|inject|websocket|el)\b/jakarta.\1/g' $files
```

- This also fixes JSP request attributes: `javax.servlet.forward.request_uri` →
  `jakarta.servlet.forward.request_uri` (Servlet 6 names).
- Leave JDK packages alone: `javax.crypto`, `javax.xml.*`, `javax.net`, `javax.sql`, `javax.naming`,
  `javax.imageio`, `javax.swing`, `javax.script`, `javax.management`, ...
- `javax.transaction.Transactional` → prefer Spring's
  `org.springframework.transaction.annotation.Transactional`.
- JSP taglib URIs (`http://java.sun.com/jsp/jstl/core`, `.../fmt`, `.../functions`) **do not need
  changes**: Jakarta Tags 3.0 still accepts them.

## 4. Entities

### 4.1 Boolean Y/N columns
`@Type(type = "yes_no")` no longer compiles. Replace it with a converter (the column stays
`char(1)` with `Y`/`N`, no data change):

```java
import jakarta.persistence.Convert;
import org.hibernate.type.YesNoConverter;

@Convert(converter = YesNoConverter.class)
private Boolean enabled;
```

```bash
files=$(grep -rlE '@Type\(type = "yes_no"\)' --include=*.java src)
sed -i 's/@Type(type = "yes_no")/@Convert(converter = YesNoConverter.class)/' $files
# then in each file: add `import jakarta.persistence.Convert;` and `import org.hibernate.type.YesNoConverter;`
# and remove `import org.hibernate.annotations.Type;` if no other @Type remains
```
Other `@Type(type = "...")` values need an individual port (`@JdbcTypeCode`, a converter, ...).

### 4.2 Id generation
With 2.0 configs (`hibernate.id.new_generator_mappings=false`) `GenerationType.AUTO` meant
auto_increment. In Hibernate 7 `AUTO` on MySQL uses sequence tables (`<entity>_SEQ`), which do not
exist: inserts fail or produce colliding ids. Use `IDENTITY` (same behavior as today):

```bash
sed -i 's/GenerationType\.AUTO/GenerationType.IDENTITY/g' $(grep -rl 'GenerationType\.AUTO' --include=*.java src)
```
Leave `GenerationType.TABLE` / `SEQUENCE` / `IDENTITY` as they are.

### 4.3 Other Hibernate 7 changes in entities
- `@Where(clause=...)` → `@SQLRestriction("...")`.
- `@Proxy`, `@LazyCollection`, `@Loader`, `@Target` were removed: port case by case.
- `char`/`Character` attributes map to `varchar(1)` (only matters for schema validation).

### 4.4 `@Cascade` (Hibernate) → JPA `cascade`
`org.hibernate.annotations.Cascade` / `CascadeType` are deprecated for removal (compile warning
*"has been deprecated and marked for removal"*). Use the `cascade` attribute of the JPA relationship
annotation instead.

- Most code has both, and the Hibernate one is redundant: `@OneToMany(..., cascade =
  CascadeType.ALL)` + `@Cascade(org.hibernate.annotations.CascadeType.ALL)`. **Delete the
  `@Cascade` line** (and its import when unused).
- When the relationship has no JPA `cascade` (or a narrower one), move it there:

| Hibernate `CascadeType` | JPA |
|---|---|
| `ALL` | `cascade = CascadeType.ALL` |
| `SAVE_UPDATE` | `cascade = {CascadeType.PERSIST, CascadeType.MERGE}` |
| `PERSIST` / `MERGE` / `REFRESH` / `DETACH` | the same JPA value |
| `REMOVE` / `DELETE` | `CascadeType.REMOVE` |
| `DELETE_ORPHAN` | `orphanRemoval = true` |
| `LOCK` / `REPLICATE` | no JPA equivalent: drop it (not used by the persist / merge / remove flows) |

JPA `ALL` = `PERSIST, MERGE, REMOVE, REFRESH, DETACH`, so `@Cascade({ALL, DETACH})` next to a JPA
`ALL` is redundant too. Rule for an agent: for every `@Cascade`, check the relationship annotation
of the same field; if its JPA `cascade` already covers the Hibernate types (per the table), delete
the `@Cascade`; otherwise add the missing JPA types to `cascade` and then delete it.

## 5. Session API (Hibernate 7)

| Hibernate 5 | Hibernate 7 |
|---|---|
| `session.save(o)` | `session.persist(o)` |
| `session.update(o)` | nothing if `session.contains(o)`; otherwise `session.merge(o)` (**returns the managed copy**; `o` stays detached) |
| `session.saveOrUpdate(o)` | `persist` for new instances, `merge` for detached ones |
| `session.delete(o)` | `session.remove(session.contains(o) ? o : session.merge(o))` |
| `session.get(C.class, id)` (deprecated for removal) | `session.find(C.class, id)` (same: entity or `null`) |
| `session.load(C.class, id)` | `session.getReference(C.class, id)` |
| `session.createSQLQuery(sql)` | `session.createNativeQuery(sql)` / `createNativeQuery(sql, Result.class)` |
| `query.setResultTransformer(...)` | typed queries, `createNativeQuery(sql, Tuple.class)` or `setTupleTransformer` |
| `session.setFlushMode(FlushMode.X)` | `session.setHibernateFlushMode(FlushMode.X)` |
| `createQuery(hql)` (raw) | `createQuery(hql, Result.class)` |

JPM DAOs already do this: application code that calls `dao.save(o)`, `dao.update(o)` and
`dao.delete(o)` keeps working unchanged (`JPADAO` implements them with `persist` / `merge` /
`remove`).

HQL is parsed more strictly by Hibernate 7: run every custom query at least once (compare an
entity with `.id` explicitly, no implicit joins in odd places, typed parameters, etc.).

## 6. DAOs, searchers and list filters (Hibernate Criteria removed)

### 6.1 What was removed from JPM and what replaces it

| Removed in 2.1 | Use instead |
|---|---|
| `HibernateCriteriaDAO<T, ID>` | `JPADAO<T, ID>` |
| `DAOListConfiguration` | `JPADAOListConfiguration` (`dao.build()`) |
| `FilteredDAO` (`addRestrictions(Criteria, cfg)`) | `FilteredJpaDAO` (`addRestrictions(JPADAOListConfiguration)`) |
| `Searcher` + `Searcher.DescribedCriterion` | `ISearcher` + `JPASearchResult` |
| `SearcherHelper` | `jpaoletti.jpm2.core.search.jpa.JPASearcherHelper` |
| `SearcherAdapter`, `HibernateSearchResult` | — |
| `ListFilter` (`Criterion getListFilter(...)`) | `JPAListFilter` (`applyFilter(...)`) |
| `SearchCriteria.addDefinition/getCriterion/getAliases` | `SearchCriteria.addSearchResult` / `applyTo(cfg)` |
| `ListSort.getOrder()` returned `org.hibernate.criterion.Order` | returns `DAOOrder` |
| `Field.hasHibernateSearcher()/getHibernateSearcher()` | `hasJPASearcher()` / `getJPASearcher()` |

`RelatedListFilter` no longer extends `ListFilter`: a filter that receives the related value now
implements `JPAListFilter` (which gets `relatedValue` as a parameter) and, optionally,
`RelatedListFilter`.

### 6.2 Kept as deprecated aliases (no XML change needed)
These class names still exist and are now JPA implementations, so bean definitions that reference
them keep working:

- DAOs: `DefaultDAO` (= `DefaultJPADAO`), `UserDAO` (= `UserJpaDAO`), `GroupDAO` (= `GroupJpaDAO`),
  `AuthorityDAO` (= `AuthorityJpaDAO`), `EntityReportUserSaveDAO`, `UserVisibleColumnDAO`.
- Searchers: `StringSearcher`, `IntegerSearcher`, `LongSearcher`, `BigDecimalSearcher`,
  `BoolSearcher`, `StringInListSearcher`, `CollectionSearcher`, `CollectionSearcher2`,
  `CollectionSearcher3` (core) and `DateSearcher` (its `format` property still works),
  `EnumSearcher`, `NestedEnumSearcher`, `ObjectSearcher` (web).
- The bean ids `jpm-searcher-string`, `jpm-searcher-int`, `jpm-searcher-long`, `jpm-searcher-bool`
  keep working.

What breaks is **custom Java code that extends or implements the old API**: custom DAOs that extend
`HibernateCriteriaDAO` / `FilteredDAO` / `DefaultDAO` and override `getBaseCriteria`, custom
searchers that return `DescribedCriterion`, and custom `ListFilter`s. Those must be rewritten.

### 6.3 Criteria → JPA cheat sheet
`path(root, "a.b")` below is `JPASearcherHelper.path(root, property)` (navigates nested properties).

| Hibernate Criteria | JPA (`(cb, root) -> ...`) |
|---|---|
| `Restrictions.eq(p, v)` | `cb.equal(path(root, p), v)` |
| `Restrictions.ne(p, v)` | `cb.notEqual(path(root, p), v)` |
| `Restrictions.ilike(p, v, MatchMode.ANYWHERE)` | `cb.like(cb.lower(path(root, p)), "%" + v.toLowerCase() + "%")` |
| `Restrictions.isNull(p)` / `isNotNull(p)` | `cb.isNull(path(root, p))` / `cb.isNotNull(...)` |
| `Restrictions.in(p, values)` | `path(root, p).in(values)` |
| `Restrictions.gt/ge/lt/le(p, v)` | `cb.greaterThan/greaterThanOrEqualTo/lessThan/lessThanOrEqualTo(path(root, p), v)` (numbers: `cb.gt/ge/lt/le`) |
| `Restrictions.and/or/not(...)`, `disjunction()` | `cb.and(...)`, `cb.or(...)`, `cb.not(...)` |
| `c.createAlias("a", "a")` | `cfg.withAlias("a", "a")` or `withAlias("a", "a", JoinType.LEFT)` |
| `c.add(criterion)` | `cfg.withPredicate((cb, root) -> predicate)` |
| `Order.asc(p)` / `Order.desc(p)` | `cfg.withOrder(new DAOOrder(p, true / false))` |
| `Projections.rowCount()` | `dao.count(cfg)` |
| `Projections.groupProperty/sum/avg/min/max` | `dao.listAggregated(cfg, groups, List.of(new DAOAggregate(p, DAOAggregate.Function.SUM)))` |
| `new DAOListConfiguration(Restrictions.eq("x", v))` | `dao.build().withPredicate((cb, root) -> cb.equal(root.get("x"), v))` |

### 6.4 Examples

Custom filtered DAO:
```java
// 2.0
public class ActiveDAO extends FilteredDAO {
    @Override
    public void addRestrictions(Criteria c, IDAOListConfiguration configuration) {
        c.add(Restrictions.eq("active", true));
    }
}
// 2.1
public class ActiveDAO extends FilteredJpaDAO {
    @Override
    public void addRestrictions(JPADAOListConfiguration configuration) {
        configuration.withPredicate((cb, root) -> cb.equal(root.get("active"), true));
    }
}
```

Custom searcher:
```java
// 2.1
public class CodeSearcher implements ISearcher {
    @Override
    public String visualization(Entity entity, Field field) {
        return "@page:string-searcher.jsp";
    }
    @Override
    public ISearchResult build(Entity entity, Field field, Map<String, String[]> parameters) {
        final String value = parameters.get("value")[0];
        final String property = JPASearcherHelper.getSearchProperty(field);
        final JPASearchResult result = new JPASearchResult(
                MessageFactory.info("jpm.searcher.stringSearcher.eq", value),
                (cb, root) -> cb.equal(JPASearcherHelper.path(root, property), value));
        return JPASearcherHelper.addAliases(result, field); // joins for nested properties
    }
}
```

List filter:
```java
// 2.0: public class MyFilter implements ListFilter { Criterion getListFilter(DAOListConfiguration dlc, ...) }
// 2.1
public class MyFilter implements JPAListFilter {
    @Override
    public String getId() { return "myFilter"; }
    @Override
    public void applyFilter(IDAOListConfiguration dlc, Entity entity, SessionEntityData sed,
            String currentId, String owner, String ownerId, String relatedValue) {
        ((JPADAOListConfiguration) dlc).withPredicate((cb, root) -> cb.equal(root.get("type"), relatedValue));
    }
}
```

Reports (`EntityReport`) now require the entity DAO to be a `JPADAO` (any of the classes above).
DAOs that restrict visible rows must apply the same restriction in `listAggregated` (override it,
like `FilteredJpaDAO` and `GroupJpaDAO` do, or override `aggregatedRestriction`).

## 7. Spring / web configuration (`WEB-INF/*.xml`)

The app usually overrides the overlay files `web.xml`, `spring-hibernate.xml`,
`spring-security.xml` and `jpm-servlet-custom.xml`: apply these changes to **the app's copies**.
Compare with the 2.1 versions in `modules/jpm2-web-bs5/src/main/webapp/WEB-INF/`.

### 7.1 `spring-hibernate.xml`
```xml
<!-- org.springframework.orm.hibernate5.* no longer exists in Spring 7 -->
<bean id="sessionFactory" class="org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean"> ... </bean>
<bean id="transactionManager" class="org.springframework.orm.jpa.hibernate.HibernateTransactionManager"> ... </bean>
```
- Remove `<prop key="hibernate.id.new_generator_mappings">` (it no longer exists).
- Remove any `hibernate.hbm2ddl.auto`.
- Dialect: `org.hibernate.dialect.MySQLDialect` (version-specific dialects like `MySQL5InnoDBDialect`
  were removed). Tested with MySQL 8.0.
- Java code: `org.springframework.orm.hibernate5.SessionHolder` →
  `org.springframework.orm.jpa.hibernate.SessionHolder` (same usage).

### 7.2 `web.xml`
```xml
<web-app version="6.1" xmlns="https://jakarta.ee/xml/ns/jakartaee"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="https://jakarta.ee/xml/ns/jakartaee https://jakarta.ee/xml/ns/jakartaee/web-app_6_1.xsd">

<!-- Open Session In View: OpenSessionInViewFilter (hibernate5) no longer exists -->
<filter>
    <filter-name>hibernateFilter</filter-name>
    <filter-class>org.springframework.orm.jpa.support.OpenEntityManagerInViewFilter</filter-class>
    <init-param>
        <param-name>entityManagerFactoryBeanName</param-name>
        <param-value>sessionFactory</param-value>
    </init-param>
</filter>
```
- The old `sessionFactoryBeanName` init-param becomes `entityManagerFactoryBeanName`; drop the
  `flushMode` init-param (COMMIT is set by `JpmHibernateFilter` / `hibernate.flushMode`). The
  Hibernate 7 transaction manager uses the session opened by this filter.
- Multipart (see 7.3): inside the `DispatcherServlet` `<servlet>`, after `load-on-startup` /
  `async-supported`:
  ```xml
  <multipart-config>
      <max-file-size>1000000</max-file-size>
      <max-request-size>1000000</max-request-size>
  </multipart-config>
  ```
  Use the app's former `maxUploadSize`.

### 7.3 `jpm-servlet-custom.xml`
```xml
<!-- CommonsMultipartResolver was removed in Spring 6 -->
<bean id="multipartResolver" class="org.springframework.web.multipart.support.StandardServletMultipartResolver"/>
```
`JstlView` / JSP keep working unchanged.

### 7.4 `spring-security.xml`
```xml
<!-- was: <global-method-security pre-post-annotations="enabled" /> -->
<method-security />
<!-- No "ROLE_" prefix: JPM authorities are used as they are -->
<beans:bean class="org.springframework.security.config.core.GrantedAuthorityDefaults">
    <beans:constructor-arg value=""/>
</beans:bean>
<beans:bean class="jpaoletti.jpm2.web.DefaultRolesPrefixPostProcessor"/>
<!-- Needed by the JSP <sec:authorize access="..."> tags -->
<beans:bean class="jpaoletti.jpm2.web.JpmWebSecurityExpressionHandler"/>
```
- Without `JpmWebSecurityExpressionHandler` every page with `<sec:authorize access=...>` fails with
  *"No visible WebSecurityExpressionHandler instance could be found in the application context"*
  (the login page is the first one).
- `<intercept-url ... access="hasAuthority('...')">`, `permitAll`, `form-login`, `remember-me`,
  `logout`, `<csrf disabled="true"/>` and `<headers disabled="true"/>` keep working as in 2.0.
- If the app has its own `DefaultRolesPrefixPostProcessor` copy or references
  `Jsr250MethodSecurityMetadataSource` / `DefaultWebSecurityExpressionHandler`, delete it and use
  the beans above.
- Custom login code that sets the authentication by hand must also save the context
  (`SecurityContextRepository.saveContext`): Spring Security 6+ no longer does it implicitly.

### 7.5 Spring XML schemas
Versioned XSD URLs (`spring-beans-3.0.xsd`, `spring-tx-3.1.xsd`, ...) still resolve: no change
needed. The `mvc:` namespace logs a deprecation warning in Spring 7; it still works.

## 8. Servlet container

- Tomcat **11** (Servlet 6.1). Tomcat 9/10 cannot run 2.1, and a 2.0 app cannot run on Tomcat 11.
- Remove `antiJARLocking` from context descriptors (ignored by Tomcat 11).
- Run on Java 21 or newer (21 or 25 LTS recommended). Building needs a full JDK 21 (with `javac`), not a JRE.

## 9. Verification checklist

1. `mvn clean package` succeeds and the WAR check of section 2 prints nothing.
2. The inventory greps of section 1 return nothing (except JDK `javax.*` and intentional cases).
3. Deploy on Tomcat 11 and check the startup log: no `SEVERE`, no `Hibernate: alter table ...`
   lines (if they appear, `hbm2ddl.auto` is still set somewhere).
4. Anonymous `GET /` redirects to `/login`; `/login` renders (200) — this exercises the JSP
   `sec:authorize` tags.
5. Log in; open every menu entry: list pages must render rows, not the *"Error inesperado"* page.
   That page returns HTTP 200, so check the content, not only the status code. Check the app log
   for `FATAL` / `Unexpected Exception` after each request.
6. On some entity: show, add (verify the generated id in the DB), edit (verify the DB row), delete.
7. Add a search filter on a string, a number and a boolean field and check that the list is
   filtered; sort by a column; use a lookup/select field (`/jpm/{entity}.json?textField=...&query=...`).
8. Run an asynchronous operation, an Excel export (`/jpm/{entity}/toExcel`) and a report, if the
   app has them.

## 10. Known errors and their fix

| Symptom | Cause | Fix |
|---|---|---|
| `package org.springframework.orm.hibernate5 does not exist` | Spring 7 | Section 7.1 |
| `package org.hibernate.criterion does not exist` | Hibernate 7 | Section 6 |
| `annotation @org.hibernate.annotations.Type is missing a default value for the element 'value'` | `@Type(type="yes_no")` | Section 4.1 |
| `IllegalArgumentException: Name for argument of type [...] not specified, and parameter name information not available via reflection` | compiled without `-parameters` | Section 2, step 6 |
| `No visible WebSecurityExpressionHandler instance could be found...` | missing handler bean | Section 7.4 |
| `No bean named 'editable-string-config-nolist'` while loading `entities/jpmMenu.xml` | 2.0 menu module depended on a bean of jpaoletti-generics | Fixed in 2.1 (the module defines its own list) |
| `No enum constant ...` when saving | the form sends enum **names**; only relevant for hand-made requests | — |
| Inserts fail / `Table '..._seq' doesn't exist` | `GenerationType.AUTO` | Section 4.2 |
| `incompatible types: org.hibernate.FlushMode cannot be converted to jakarta.persistence.FlushModeType` | `setFlushMode(FlushMode)` | `setHibernateFlushMode(...)` |
| Tests mocking `HibernateProxy` stop resolving the class | Hibernate 7 extracts the initializer through `asHibernateProxy()` | also stub `when(proxy.asHibernateProxy()).thenReturn(proxy)` |
| `jakarta.servlet-api-*.jar` inside `WEB-INF/lib` | transitive from a JSTL/servlet dependency | exclude it (`provided` by Tomcat) |

## 11. Production rollout

Assumes the current deployment: Tomcat 9 running the 2.0 app, MySQL, maybe a reverse proxy
(nginx / Apache) in front, and Java 21 already installed. Strategy: **install Tomcat 11 next to
Tomcat 9, test on another port, switch in a short window, and keep Tomcat 9 untouched to roll
back.**

### 11.1 Before the switch day
1. Run the whole checklist of section 9 on a staging Tomcat 11 + Java 21 **against a copy of the
   production database**. This is where HQL rejected by Hibernate 7 and unmigrated searchers /
   filters show up.
2. MySQL: 2.1 was validated on 8.0. Older production servers must be upgraded first.
3. Build the WAR with the production profile (filtered connection properties, etc.) and run the
   WAR check of section 2 (no container APIs inside).
4. Check what else runs in that Tomcat 9: Tomcat 11 cannot run `javax` apps, so other 2.0 apps
   stay on Tomcat 9 and both instances live side by side on different ports.

### 11.2 Prepare the server (no downtime)
1. Install Tomcat 11 from the Apache `tar.gz` (e.g. `/opt/tomcat11`) with its own user and a
   systemd unit. Distribution packages (`tomcat9`) do not apply.
2. `bin/setenv.sh`: `JAVA_HOME` = Java 21, plus the JVM options Tomcat 9 uses today (`-Xmx`,
   `-Duser.timezone`, `-Dfile.encoding=UTF-8`, the app's own `-D` properties).
3. Carry over the Tomcat 9 configuration:
   - `server.xml`: connector settings (`URIEncoding`, `maxPostSize`, SSL / AJP if used), on a
     **different port** for the test (e.g. 8081).
   - `context.xml` and `conf/Catalina/localhost/*.xml`: JNDI datasources, environment entries.
     Remove `antiJARLocking`.
   - The JDBC driver in `lib/` if JNDI datasources are used.
4. Permissions and paths used by the app outside the WAR: upload folders, log directories
   configured in log4j, certificates / keystores.
5. Uploads: the maximum size is now the `<multipart-config>` of the app's `web.xml` (section 7.2);
   check it, together with the connector `maxPostSize`, if the app accepts large files.

### 11.3 Parallel test against production
1. **Before starting it, disable batches and thread runners on this instance** (or point it to a
   copy of the database): otherwise scheduled tasks run twice, once on each Tomcat.
2. Deploy the WAR and read the startup log: no `SEVERE`, no `Hibernate: alter table ...` lines (a
   leftover `hbm2ddl.auto`).
3. The DDL migrator runs at startup: new statements of this release in `database.sql` are applied
   to the real database at that moment. If the release has DDL, test against a copy and let the
   migrator run only at the real switch.
4. Go through the app: login, lists, add / edit / delete, filters, lookup selects, exports,
   reports, mails, an asynchronous operation.
5. Websocket through the proxy: the proxy must forward the `Upgrade` / `Connection` headers
   (otherwise SockJS falls back to long polling: it works, but worse).
6. Dates must show the same values as the current system. Nothing changes for `java.util.Date`;
   check it if there are `OffsetDateTime` / `ZonedDateTime` fields.

### 11.4 Switch (short window)
1. Backup right before: database dump, Tomcat 9 `webapps` and `conf`.
2. **Stop the app on Tomcat 9** (or the whole service if it is not shared). It must be down before
   Tomcat 11 starts its batches.
3. Start Tomcat 11 on the final port, or point the proxy upstream to the new port and reload it.
4. Short smoke test again: login, one list, one edit, a clean log.
5. Open sessions are lost and users log in again. "Remember me" keeps working (persistent tokens
   in the `persistent_logins` table).
6. Disable Tomcat 9 autostart if nothing else uses it, but **do not uninstall it yet**.

### 11.5 Rollback
- The migration does not change the database schema (`YesNoConverter` keeps `Y`/`N` in
  `char(1)`, `IDENTITY` is the same auto_increment, same tables). Rolling back is **stop Tomcat 11,
  start Tomcat 9 with the previous WAR**.
- Exception: if the release added DDL to `database.sql`, make sure the previous version tolerates
  it, or have the reverse SQL ready.

### 11.6 Following days
- Watch `catalina.out` and the app log for `FATAL` / `Unexpected Exception`, especially on rarely
  used screens.
- After a reasonable time, remove Tomcat 9 if no system is left on it.
