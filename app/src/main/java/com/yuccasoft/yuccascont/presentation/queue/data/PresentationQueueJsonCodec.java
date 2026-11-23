package com.yuccasoft.yuccascont.presentation.queue.data;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class PresentationQueueJsonCodec {
    private PresentationQueueJsonCodec() {
    }

    public static String encode(List<PresentationQueueItem> items) {
        JSONArray array = new JSONArray();
        for (PresentationQueueItem item : items) {
            array.put(toJson(item));
        }
        return array.toString();
    }

    public static List<PresentationQueueItem> decode(String encoded) {
        if (encoded == null) {
            throw new PresentationQueueStateException("Presentation queue storage is missing");
        }
        try {
            JSONArray array = new JSONArray(encoded);
            List<PresentationQueueItem> items = new ArrayList<>(array.length());
            for (int index = 0; index < array.length(); index++) {
                items.add(fromJson(array.getJSONObject(index)));
            }
            return items;
        } catch (JSONException | IllegalArgumentException exception) {
            throw new PresentationQueueStateException("Presentation queue storage is corrupt", exception);
        }
    }

    static JSONObject toJson(PresentationQueueItem item) {
        try {
            return new JSONObject()
                    .put("id", item.getId())
                    .put("type", item.getType().name())
                    .put("status", item.getStatus().name())
                    .put("accountScope", item.getAccountScope())
                    .put("destination", item.getDestination())
                    .put("payload", item.getPayload())
                    .put("animationId", item.getAnimationId())
                    .put("priority", item.getPriority())
                    .put("createdAt", item.getCreatedAt())
                    .put("expiresAt", item.getExpiresAt())
                    .put("completedAt", item.getCompletedAt())
                    .put("schemaVersion", item.getSchemaVersion())
                    .put("deduplicationKey", item.getDeduplicationKey())
                    .put("acknowledgementRequired", item.isAcknowledgementRequired())
                    .put("autoComplete", item.isAutoComplete())
                    .put("maxRetries", item.getMaxRetries())
                    .put("retryCount", item.getRetryCount())
                    .put("badge", item.shouldBadge());
        } catch (JSONException exception) {
            throw new PresentationQueueStateException("Unable to encode presentation queue", exception);
        }
    }

    static PresentationQueueItem fromJson(JSONObject json) throws JSONException {
        int schemaVersion = json.getInt("schemaVersion");
        if (schemaVersion != PresentationQueueItem.CURRENT_SCHEMA_VERSION) {
            throw new PresentationQueueStateException(
                    "Unsupported presentation queue schema version: " + schemaVersion);
        }
        return new PresentationQueueItem(
                json.getString("id"),
                PresentationType.valueOf(json.getString("type")),
                PresentationStatus.valueOf(json.getString("status")),
                optionalString(json, "accountScope"),
                optionalString(json, "destination"),
                json.getString("payload"),
                optionalString(json, "animationId"),
                json.getInt("priority"),
                json.getLong("createdAt"),
                optionalLong(json, "expiresAt"),
                optionalLong(json, "completedAt"),
                schemaVersion,
                optionalString(json, "deduplicationKey"),
                json.getBoolean("acknowledgementRequired"),
                json.getBoolean("autoComplete"),
                json.getInt("maxRetries"),
                json.getInt("retryCount"),
                json.getBoolean("badge"));
    }

    private static String optionalString(JSONObject json, String key) throws JSONException {
        return json.isNull(key) ? null : json.getString(key);
    }

    private static Long optionalLong(JSONObject json, String key) throws JSONException {
        return json.isNull(key) ? null : json.getLong(key);
    }
}
