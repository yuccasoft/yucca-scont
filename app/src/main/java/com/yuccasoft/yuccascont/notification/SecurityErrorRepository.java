package com.yuccasoft.yuccascont.notification;

import android.content.Context;
import android.content.SharedPreferences;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class SecurityErrorRepository {
    private static final String PREFERENCES = "yuccasoft_security_errors";
    private static final String RECORD_PREFIX = "record_";
    private static final String ACTIVE_PREFIX = "active_";
    private static final String SCOPED_RECORD_PREFIX = "record_scoped_";
    private static final String SCOPED_ACTIVE_PREFIX = "active_scoped_";
    private final SharedPreferences preferences;
    private final Context context;
    private final String scopeHash;

    public SecurityErrorRepository(Context context) {
        this(context, activeScope(context));
    }

    public SecurityErrorRepository(Context context, SecurityKeyReference keyReference) {
        this(context, keyReference.toScopedHash());
    }

    private SecurityErrorRepository(Context context, String scopeHash) {
        this.context = context.getApplicationContext();
        this.scopeHash = scopeHash;
        preferences = this.context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }

    private static String activeScope(Context context) {
        SharedPreferencesProfileRepository profiles =
                new SharedPreferencesProfileRepository(context.getApplicationContext());
        Account active = profiles.getActiveAccount();
        return active == null || profiles.isLegacyAccount(active) ? null
                : SecurityKeyReference.fromValue(active.getKey()).toScopedHash();
    }

    public synchronized SecurityErrorRecord recordFailure(SecurityException.Code code) {
        String activeId = preferences.getString(activeKey(code), null);
        SecurityErrorRecord active = activeId == null ? null : getById(activeId);
        if (active != null && isUnresolved(active.getStatus())) {
            return active;
        }

        long occurredAt = System.currentTimeMillis();
        SecurityErrorRecord created = createRecord(UUID.randomUUID().toString(), code,
                occurredAt, 0, SecurityErrorRecord.Status.ACTIVE);
        preferences.edit()
                .putString(activeKey(code), created.getId())
                .putString(recordKey(created.getId()), serialize(created))
                .apply();
        return created;
    }

    public synchronized SecurityErrorRecord getById(String id) {
        if (id == null) {
            return null;
        }
        String serialized = preferences.getString(recordKey(id), null);
        return serialized == null ? null : deserialize(serialized);
    }

    public synchronized List<SecurityErrorRecord> getUnresolved() {
        List<SecurityErrorRecord> records = new ArrayList<>();
        String prefix = recordPrefix();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            if (!entry.getKey().startsWith(prefix) || !(entry.getValue() instanceof String)
                    || scopeHash == null && entry.getKey().startsWith(SCOPED_RECORD_PREFIX)) {
                continue;
            }
            SecurityErrorRecord record = deserialize((String) entry.getValue());
            if (record != null && isUnresolved(record.getStatus())) {
                records.add(record);
            }
        }
        Collections.sort(records, new Comparator<SecurityErrorRecord>() {
            @Override
            public int compare(SecurityErrorRecord first, SecurityErrorRecord second) {
                return first.getOccurredAt() < second.getOccurredAt() ? 1
                        : first.getOccurredAt() == second.getOccurredAt() ? 0 : -1;
            }
        });
        return records;
    }

    public synchronized void resolveAll() {
        SharedPreferences.Editor editor = preferences.edit();
        long resolvedAt = System.currentTimeMillis();
        for (SecurityErrorRecord record : getUnresolved()) {
            SecurityErrorRecord resolved = record.withStatus(
                    SecurityErrorRecord.Status.RESOLVED, resolvedAt);
            editor.putString(recordKey(resolved.getId()), serialize(resolved));
            editor.remove(activeKey(resolved.getErrorCode()));
        }
        editor.apply();
    }

    private String recordPrefix() {
        return scopeHash == null ? RECORD_PREFIX : SCOPED_RECORD_PREFIX + scopeHash + "_";
    }

    private String recordKey(String id) {
        return recordPrefix() + id;
    }

    private String activeKey(SecurityException.Code code) {
        return (scopeHash == null ? ACTIVE_PREFIX : SCOPED_ACTIVE_PREFIX + scopeHash + "_")
                + code.name();
    }

    private SecurityErrorRecord createRecord(String id, SecurityException.Code code,
                                             long occurredAt, long resolvedAt,
                                             SecurityErrorRecord.Status status) {
        int category = R.string.security_error_category_initialization;
        int title = R.string.security_error_title;
        int description = R.string.security_error_description;
        int action = R.string.security_retry;
        switch (code) {
            case KEY_NOT_FOUND:
            case KEY_UNAVAILABLE:
                category = R.string.security_error_category_key;
                description = R.string.security_error_key_description;
                action = R.string.security_retry;
                break;
            case KEY_INVALIDATED:
                category = R.string.security_error_category_key;
                description = R.string.security_error_invalidated_description;
                action = R.string.security_error_recovery_required;
                break;
            case CERTIFICATE_INVALID:
                category = R.string.security_error_category_certificate;
                description = R.string.security_error_certificate_description;
                action = R.string.security_validate_certificate;
                break;
            case ISSUER_UNAVAILABLE:
                category = R.string.security_error_category_issuer;
                description = R.string.security_error_issuer_description;
                action = R.string.security_retry_later;
                break;
            case OPERATION_UNAVAILABLE:
            case INITIALIZATION_FAILED:
            default:
                category = R.string.security_error_category_initialization;
                description = R.string.security_error_description;
                action = R.string.security_retry;
                break;
        }
        return new SecurityErrorRecord(id, code, context.getString(category),
                context.getString(title), context.getString(description), occurredAt,
                resolvedAt, status, context.getString(action));
    }

    private String serialize(SecurityErrorRecord record) {
        JSONObject object = new JSONObject();
        try {
            object.put("id", record.getId());
            object.put("errorCode", record.getErrorCode().name());
            object.put("category", record.getCategory());
            object.put("title", record.getTitle());
            object.put("description", record.getDescription());
            object.put("occurredAt", record.getOccurredAt());
            object.put("resolvedAt", record.getResolvedAt());
            object.put("status", record.getStatus().name());
            object.put("recommendedAction", record.getRecommendedAction());
            return object.toString();
        } catch (JSONException exception) {
            throw new IllegalStateException("Unable to persist security error", exception);
        }
    }

    private SecurityErrorRecord deserialize(String serialized) {
        try {
            JSONObject object = new JSONObject(serialized);
            return new SecurityErrorRecord(object.getString("id"),
                    SecurityException.Code.valueOf(object.getString("errorCode")),
                    object.getString("category"), object.getString("title"),
                    object.getString("description"), object.getLong("occurredAt"),
                    object.getLong("resolvedAt"),
                    SecurityErrorRecord.Status.valueOf(object.getString("status")),
                    object.getString("recommendedAction"));
        } catch (JSONException | IllegalArgumentException exception) {
            return null;
        }
    }

    private boolean isUnresolved(SecurityErrorRecord.Status status) {
        return status == SecurityErrorRecord.Status.ACTIVE
                || status == SecurityErrorRecord.Status.DISMISSED;
    }
}