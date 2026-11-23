package com.yuccasoft.yuccascont.presentation.queue.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;

import org.json.JSONArray;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class PresentationQueueJsonCodecTest {
    @Test
    public void jsonRoundTripsAllQueueFields() {
        PresentationQueueItem item = PresentationRequest.action("opaque")
                .accountScope("account")
                .destination("profile")
                .animationId("slide")
                .priority(7)
                .expiresAt(900L)
                .deduplicationKey("profile-action")
                .acknowledgementRequired(true)
                .autoComplete(false)
                .maxRetries(2)
                .badge(false)
                .build(() -> "id", () -> 10L)
                .toQueueItem();

        PresentationQueueItem restored = PresentationQueueJsonCodec.decode(
                PresentationQueueJsonCodec.encode(Collections.singletonList(item))).get(0);

        assertEquals(item.getId(), restored.getId());
        assertEquals(item.getPayload(), restored.getPayload());
        assertEquals(item.getDestination(), restored.getDestination());
        assertEquals(item.getExpiresAt(), restored.getExpiresAt());
        assertEquals(item.getDeduplicationKey(), restored.getDeduplicationKey());
        assertTrue(restored.isAcknowledgementRequired());
        assertEquals(item.getMaxRetries(), restored.getMaxRetries());
    }

    @Test
    public void jsonUsesOneArray() throws Exception {
        String encoded = PresentationQueueJsonCodec.encode(Collections.emptyList());

        assertTrue(new JSONArray(encoded).length() == 0);
    }

    @Test(expected = PresentationQueueStateException.class)
    public void corruptJsonThrowsClearStateException() {
        PresentationQueueJsonCodec.decode("not-json");
    }

    @Test
    public void unsupportedSchemaThrowsClearStateException() throws Exception {
        PresentationQueueItem item = PresentationRequest.notification("payload")
                .build(() -> "id", () -> 1L).toQueueItem();
        JSONArray array = new JSONArray();
        array.put(PresentationQueueJsonCodec.toJson(item).put("schemaVersion", 99));

        PresentationQueueStateException exception = assertThrows(
                PresentationQueueStateException.class,
                () -> PresentationQueueJsonCodec.decode(array.toString()));
        assertTrue(exception.getMessage().contains("Unsupported presentation queue schema"));
    }
}
