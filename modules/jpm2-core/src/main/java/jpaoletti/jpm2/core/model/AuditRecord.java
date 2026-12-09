package jpaoletti.jpm2.core.model;

import java.io.Serializable;
import java.util.Date;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;

/**
 *
 * @author jpaoletti
 */
@jakarta.persistence.Entity
@Table(name = "jpm_audit_records")
public class AuditRecord implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Temporal(jakarta.persistence.TemporalType.TIMESTAMP)
    private Date datetime;
    @Column(nullable = true)
    private String username;
    @Column(nullable = true)
    private String entity;
    @Column(nullable = true)
    private String operation;
    @Column(nullable = true)
    private String item;
    @Column(name = "item_owner", nullable = true)
    private String itemOwner;
    @Column(nullable = true)
    private String observations;

    public AuditRecord() {
    }

    public AuditRecord(Long id, String username, String entity, String operation, String item, String itemOwner, String observations) {
        this.id = id;
        this.username = username;
        this.entity = entity;
        this.operation = operation;
        this.item = item;
        this.itemOwner = itemOwner;
        this.observations = observations;
        this.datetime = new Date();
    }

    public Date getDatetime() {
        return datetime;
    }

    public void setDatetime(Date datetime) {
        this.datetime = datetime;
    }

    public String getEntity() {
        return entity;
    }

    public void setEntity(String entity) {
        this.entity = entity;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getItem() {
        return item;
    }

    public void setItem(String item) {
        this.item = item;
    }

    public String getItemOwner() {
        return itemOwner;
    }

    public void setItemOwner(String itemOwner) {
        this.itemOwner = itemOwner;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public String getOperation() {
        return operation;
    }

    public void setOperation(String operation) {
        this.operation = operation;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }
}
