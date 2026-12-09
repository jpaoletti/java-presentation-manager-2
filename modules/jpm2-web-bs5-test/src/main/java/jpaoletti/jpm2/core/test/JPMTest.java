package jpaoletti.jpm2.core.test;

import jakarta.persistence.Convert;
import org.hibernate.type.YesNoConverter;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;

/**
 * Test model class
 *
 * @author jpaoletti
 * @since 21/09/2011
 * @version 1.0
 *
 */
@Entity
@Table(name = "test")
public class JPMTest implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "string_field")
    private String string;
    @Column(name = "int_field")
    private Integer integer;
    @Temporal(jakarta.persistence.TemporalType.TIMESTAMP)
    @Column(name = "date_field")
    private Date date;
    @Column(name = "bool_field")
    @Convert(converter = YesNoConverter.class)
    private Boolean bool;
    @Column(name = "decimal_field")
    private BigDecimal decimal;
    @ManyToOne()
    @JoinColumn(name = "test")
    private JPMTest test;
    private String bigstring;
    @Enumerated
    private TestEnum testEnum;
    @Lob
    @Column(columnDefinition = "mediumblob")
    private byte[] file;
    @OneToMany(mappedBy = "test")
    private List<JPMTestWeak> weaks;

    public JPMTest(Long id, String string, Integer integer, Date date, Boolean bool) {
        this.id = id;
        this.string = string;
        this.integer = integer;
        this.date = date;
        this.bool = bool;
        this.weaks = new ArrayList<>();
    }

    public JPMTest() {
    }

    public Boolean getBool() {
        return bool;
    }

    public void setBool(Boolean bool) {
        this.bool = bool;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getInteger() {
        return integer;
    }

    public void setInteger(Integer integer) {
        this.integer = integer;
    }

    public String getString() {
        return string;
    }

    public void setString(String string) {
        this.string = string;
    }

    public Date getDate() {
        return date;
    }

    public void setDate(Date date) {
        this.date = date;
    }

    public JPMTest getTest() {
        return test;
    }

    public void setTest(JPMTest test) {
        this.test = test;
    }

    @Override
    public String toString() {
        if (getId() == null) {
            return "...";
        }
        return "[" + getId() + "] " + getString();
    }

    public BigDecimal getDecimal() {
        return decimal;
    }

    public void setDecimal(BigDecimal decimal) {
        this.decimal = decimal;
    }

    public String getBigstring() {
        return bigstring;
    }

    public void setBigstring(String bigstring) {
        this.bigstring = bigstring;
    }

    public TestEnum getTestEnum() {
        return testEnum;
    }

    public void setTestEnum(TestEnum textEnum) {
        this.testEnum = textEnum;
    }

    public byte[] getFile() {
        return file;
    }

    public void setFile(byte[] file) {
        this.file = file;
    }

    public List<JPMTestWeak> getWeaks() {
        return weaks;
    }

    public void setWeaks(List<JPMTestWeak> weaks) {
        this.weaks = weaks;
    }
}
