package jpaoletti.jpm2.web.controller;

import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import jpaoletti.jpm2.core.PresentationManager;
import jpaoletti.jpm2.core.model.ContextualEntity;
import jpaoletti.jpm2.core.model.Entity;
import jpaoletti.jpm2.core.model.IdentifiedObject;
import jpaoletti.jpm2.core.model.WithAttachment;
import jpaoletti.jpm2.core.service.JPMService;
import org.junit.Test;
import static org.junit.Assert.*;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

public class AttachmentCacheTest {

    @Test
    public void databaseAttachmentRevalidatesAndReplacementIsSent() throws Exception {
        verifyReplacement(new Attachment());
    }

    @Test
    public void externalAttachmentRevalidatesAndReplacementIsSent() throws Exception {
        Attachment attachment = new Attachment();
        attachment.file = Files.createTempFile("jpm-attachment-cache", ".pdf");
        try {
            verifyReplacement(attachment);
        } finally {
            Files.deleteIfExists(attachment.file);
        }
    }

    @Test
    public void cachedAttachmentStillRequiresAccess() throws Exception {
        TestController controller = new TestController(new Attachment());
        String etag = request(controller, null, false).getHeader("ETag");
        controller.allowed = false;
        MockHttpServletResponse response = request(controller, etag, false);
        assertEquals(404, response.getStatus());
        assertNull(response.getHeader("ETag"));
    }

    @Test
    public void explicitDownloadKeepsDispositionAndValidators() throws Exception {
        MockHttpServletResponse response = request(new TestController(new Attachment()), null, true);
        assertEquals(200, response.getStatus());
        assertTrue(response.getHeader("Content-Disposition").startsWith("attachment;"));
        assertNotNull(response.getHeader("ETag"));
    }

    private void verifyReplacement(Attachment attachment) throws Exception {
        attachment.setContent("plan A");
        TestController controller = new TestController(attachment);
        MockHttpServletResponse first = request(controller, null, false);
        assertEquals(200, first.getStatus());
        assertArrayEquals(attachment.data, first.getContentAsByteArray());
        assertEquals("private, no-cache", first.getHeader("Cache-Control"));
        assertTrue(first.getHeader("Content-Disposition").startsWith("inline;"));
        String etag = first.getHeader("ETag");
        assertTrue(etag.matches("\"[0-9a-f]{64}\""));
        MockHttpServletResponse cached = request(controller, etag, false);
        assertEquals(304, cached.getStatus());
        assertEquals(0, cached.getContentAsByteArray().length);
        assertEquals(etag, cached.getHeader("ETag"));
        attachment.setContent("plan B");
        MockHttpServletResponse replaced = request(controller, etag, false);
        assertEquals(200, replaced.getStatus());
        assertArrayEquals(attachment.data, replaced.getContentAsByteArray());
        assertNotEquals(etag, replaced.getHeader("ETag"));
    }

    private MockHttpServletResponse request(TestController controller, String etag, boolean download) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/static/plan/1/downloadAttachment");
        if (etag != null) {
            request.addHeader("If-None-Match", etag);
        }
        controller.setRequest(request);
        MockHttpServletResponse response = new MockHttpServletResponse();
        controller.downloadFileConverter(response, "plan", "1", download);
        return response;
    }

    private static class TestController extends IndexController {
        boolean allowed = true;
        final ContextualEntity entity = new ContextualEntity(new Entity(), null);
        final JPMService service;

        TestController(Attachment attachment) {
            service = (JPMService) Proxy.newProxyInstance(JPMService.class.getClassLoader(),
                    new Class<?>[]{JPMService.class}, (proxy, method, args) -> new IdentifiedObject("1", attachment));
            setJpm(new PresentationManager() {
                @Override
                public ContextualEntity getContextualEntity(String id) {
                    return entity;
                }
            });
        }

        @Override
        protected JPMService getService() { return service; }

        @Override
        protected boolean canAccessEntity(ContextualEntity ce) { return allowed; }
    }

    private static class Attachment implements WithAttachment {
        byte[] data = "plan A".getBytes(StandardCharsets.UTF_8);
        Path file;

        void setContent(String content) throws Exception {
            data = content.getBytes(StandardCharsets.UTF_8);
            if (file != null) {
                Files.write(file, data);
            }
        }

        public byte[] getAttachment() { return data; }
        public String getAttachmentName() { return "plan.pdf"; }
        public String getContentType() { return "application/pdf"; }
        public boolean isExternalFile() { return file != null; }
        public String getInternalFileName() { return file.toString(); }
        public boolean isDownloadable() { return true; }
    }
}
