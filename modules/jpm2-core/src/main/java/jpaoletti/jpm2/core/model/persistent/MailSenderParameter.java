package jpaoletti.jpm2.core.model.persistent;

import jpaoletti.jpm2.core.entityparam.EntityParameter;
import jpaoletti.jpm2.core.entityparam.ParameterizedEntity;
import jpaoletti.jpm2.core.model.Duplicable;
import jpaoletti.jpm2.core.sysparam.SysparamType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * A single name/value parameter belonging to a {@link MailSender}.
 *
 * @author jpaoletti
 */
@Entity
@Table(name = "mail_senders_parameteres")
public class MailSenderParameter extends JPMPersistentObject implements Duplicable, EntityParameter {

    @Id()
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String value;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sender")
    private MailSender sender;

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public MailSender getSender() {
        return sender;
    }

    public void setSender(MailSender sender) {
        this.sender = sender;
    }

    @Override
    public ParameterizedEntity<?> getOwnerEntity() {
        return sender;
    }

    /** No stored type hint: typing/secrecy comes from the catalog (kind "mail-sender"). */
    @Override
    public SysparamType getType() {
        return null;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    @Override
    protected boolean isValidClass(Object obj) {
        return obj instanceof MailSenderParameter;
    }

    @Override
    public Duplicable duplicate() {
        final MailSenderParameter res = new MailSenderParameter();
        res.setName(name);
        res.setValue(value);
        return res;
    }

}
