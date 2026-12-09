package jpaoletti.jpm2.web.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Content version shared by attachment previews and HTTP validators. */
public final class AttachmentVersion {

    private AttachmentVersion() {
    }

    public static String hash(byte[] data, String name, String contentType) {
        try {
            return hash(new ByteArrayInputStream(data), name, contentType);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** Reads the stream without closing it; callers retain ownership. */
    public static String hash(InputStream data, String name, String contentType) throws IOException {
        final MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
        // Metadata is part of the representation too, even when the bytes are unchanged.
        updateMetadata(digest, name);
        updateMetadata(digest, contentType);
        final byte[] buffer = new byte[8192];
        int length;
        while ((length = data.read(buffer)) != -1) {
            digest.update(buffer, 0, length);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    private static void updateMetadata(MessageDigest digest, String value) {
        final byte[] bytes = (value == null ? "" : value).getBytes(StandardCharsets.UTF_8);
        digest.update(Integer.toString(bytes.length).getBytes(StandardCharsets.US_ASCII));
        digest.update((byte) ':');
        digest.update(bytes);
    }
}
