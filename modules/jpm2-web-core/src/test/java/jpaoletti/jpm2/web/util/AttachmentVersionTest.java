package jpaoletti.jpm2.web.util;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import static org.junit.Assert.*;

public class AttachmentVersionTest {

    @Test
    public void replacementWithSameLengthChangesVersion() {
        assertNotEquals(hash("plan A"), hash("plan B"));
        assertEquals(hash("plan A"), hash("plan A"));
    }

    @Test
    public void metadataChangesVersion() {
        byte[] data = "plan".getBytes(StandardCharsets.UTF_8);
        assertNotEquals(AttachmentVersion.hash(data, "a.pdf", "application/pdf"),
                AttachmentVersion.hash(data, "b.pdf", "application/pdf"));
        assertNotEquals(AttachmentVersion.hash(data, "a.pdf", "application/pdf"),
                AttachmentVersion.hash(data, "a.pdf", "image/png"));
    }

    @Test
    public void diskAndDatabaseContentHaveSameVersion() throws Exception {
        byte[] data = new byte[20000];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) i;
        }
        assertEquals(AttachmentVersion.hash(data, "plan.pdf", "application/pdf"),
                AttachmentVersion.hash(new ByteArrayInputStream(data), "plan.pdf", "application/pdf"));
    }

    @Test
    public void emptyContentHasStableVersion() {
        assertEquals(64, AttachmentVersion.hash(new byte[0], null, null).length());
        assertEquals(AttachmentVersion.hash(new byte[0], null, null),
                AttachmentVersion.hash(new byte[0], "", ""));
    }

    private String hash(String value) {
        return AttachmentVersion.hash(value.getBytes(StandardCharsets.UTF_8), "plan.pdf", "application/pdf");
    }
}
