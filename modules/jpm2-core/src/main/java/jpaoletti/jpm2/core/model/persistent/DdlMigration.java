package jpaoletti.jpm2.core.model.persistent;

import jakarta.persistence.Convert;
import org.hibernate.type.YesNoConverter;
import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Objects;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import org.hibernate.annotations.Formula;

/**
 * History of DDL migration blocks applied at boot by {@code DdlMigrationService}: one row per
 * {@code database.sql} tagged revision ({@code -- @@ N} or {@code -- @@ TAG N} marker) that was
 * executed, with its outcome.
 * Replaces the silent WARNING logging and the single {@code database-revision} config counter of
 * the legacy runner: the current revision is {@code MAX(revision)} for each tag in this table.
 *
 * <p>The table is created by the service itself ({@code CREATE TABLE IF NOT EXISTS}), so it does
 * not depend on {@code hbm2ddl}; this mapping is used for the read-only admin grid.
 *
 * @author jpaoletti
 */
@Entity
@Table(name = "jpm_ddl_migration")
public class DdlMigration implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Normalized sequence tag; the empty string is the historical untagged sequence.
     * Formula keeps schema ownership in {@code DdlMigrationService}: Hibernate can build or
     * validate the SessionFactory before the service adds the column to a legacy table.
     */
    @Formula("tag")
    private String tag = "";

    /** The {@code -- @@ N} marker number of the applied block. */
    @Column(name = "revision")
    private Integer revision;

    /** The SQL statement that was executed for this revision. */
    @Column(name = "statement", columnDefinition = "longtext")
    private String statement;

    /** Whether the statement executed without error. */
    @Convert(converter = YesNoConverter.class)
    private boolean success;

    /** Error message when {@link #success} is false; null otherwise. */
    @Column(name = "error", columnDefinition = "longtext")
    private String error;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "applied_at")
    private Date appliedAt;

    /** Execution time of the statement, in milliseconds. */
    @Column(name = "duration_ms")
    private Long durationMs;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public Integer getRevision() {
        return revision;
    }

    public void setRevision(Integer revision) {
        this.revision = revision;
    }

    public String getStatement() {
        return statement;
    }

    public void setStatement(String statement) {
        this.statement = statement;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public Date getAppliedAt() {
        return appliedAt;
    }

    public void setAppliedAt(Date appliedAt) {
        this.appliedAt = appliedAt;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public String getAppliedAtStr() {
        return appliedAt == null ? "" : new SimpleDateFormat("dd/MM/yyyy HH:mm:ss").format(appliedAt);
    }

    @Override
    public int hashCode() {
        int hash = 5;
        hash = 53 * hash + Objects.hashCode(this.id);
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == null || !(obj instanceof DdlMigration)) {
            return false;
        }
        return Objects.equals(this.getId(), ((DdlMigration) obj).getId());
    }

    @Override
    public String toString() {
        final String sequence = tag == null || tag.isEmpty() ? "" : tag + " ";
        return getId() == null ? "..." : ("#" + sequence + revision + " " + (success ? "OK" : "FAIL"));
    }
}
