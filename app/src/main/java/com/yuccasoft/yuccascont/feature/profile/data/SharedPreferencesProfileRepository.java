package com.yuccasoft.yuccascont.feature.profile.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class SharedPreferencesProfileRepository implements ProfileRepository {
    static final String PREFERENCES = "yucca_profiles";
    static final String SCHEMA_VERSION = "schema_version";
    static final String ACCOUNTS = "accounts";
    static final String ACTIVE_ACCOUNT = "active_account";
    static final String LEGACY_ACCOUNT = "legacy_account";
    static final int CURRENT_SCHEMA_VERSION = 1;

    private final SharedPreferences preferences;
    private final String defaultName;
    private final String defaultLevelName;

    public SharedPreferencesProfileRepository(Context context) {
        Context applicationContext = context.getApplicationContext();
        preferences = applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        defaultName = applicationContext.getString(R.string.contributor_demo_name);
        defaultLevelName = applicationContext.getString(R.string.contributor_rank_name);
        migrateLegacyProfile();
    }

    @Override
    public synchronized List<Account> getAccounts() {
        return Collections.unmodifiableList(readAccounts());
    }

    @Override
    public synchronized Account getAccount(String accountId) {
        if (accountId == null) {
            return null;
        }
        for (Account account : readAccounts()) {
            if (account.getId().equals(accountId)) {
                return account;
            }
        }
        return null;
    }

    @Override
    public synchronized Account getActiveAccount() {
        return getAccount(preferences.getString(ACTIVE_ACCOUNT, null));
    }

    @Override
    public synchronized boolean setActiveAccount(String accountId) {
        if (accountId == null || !containsAccount(accountId)) {
            return false;
        }
        return preferences.edit().putString(ACTIVE_ACCOUNT, accountId).commit();
    }

    @Override
    public synchronized boolean addAccount(Account account) {
        if (account == null) {
            return false;
        }
        List<Account> accounts = readAccounts();
        if (accounts.contains(account)) {
            return false;
        }
        accounts.add(account);
        return writeAccounts(accounts);
    }

    @Override
    public synchronized boolean updateAccount(Account account) {
        if (account == null) {
            return false;
        }
        List<Account> accounts = readAccounts();
        for (int index = 0; index < accounts.size(); index++) {
            Account existing = accounts.get(index);
            if (existing.getId().equals(account.getId())) {
                accounts.set(index, new Account(existing.getId(), account.getName(),
                        account.getDescription(), account.getXp(), account.getLevel(),
                        account.getLevelName(), account.getAvatar(), existing.getKey()));
                return writeAccounts(accounts);
            }
        }
        return false;
    }

    @Override
    public synchronized boolean removeAccount(String accountId) {
        Account account = getAccount(accountId);
        if (account == null || account.getId().equals(preferences.getString(ACTIVE_ACCOUNT, null))
                || isLegacyAccount(account)) {
            return false;
        }
        List<Account> accounts = readAccounts();
        for (int index = 0; index < accounts.size(); index++) {
            if (accounts.get(index).getId().equals(accountId)) {
                accounts.remove(index);
                return writeAccounts(accounts);
            }
        }
        return false;
    }

    @Override
    public synchronized boolean isLegacyAccount(Account account) {
        return account != null
                && account.getId().equals(preferences.getString(LEGACY_ACCOUNT, null));
    }

    private void migrateLegacyProfile() {
        if (preferences.contains(SCHEMA_VERSION)) {
            return;
        }
        Account legacy = new Account(UUID.randomUUID().toString(), defaultName, 0, 2,
                defaultLevelName, "", SecurityKeyReference.create().getValue());
        JSONArray accounts = new JSONArray();
        accounts.put(toJson(legacy));
        if (!preferences.edit()
                .putString(ACCOUNTS, accounts.toString())
                .putString(ACTIVE_ACCOUNT, legacy.getId())
                .putString(LEGACY_ACCOUNT, legacy.getId())
                .putInt(SCHEMA_VERSION, CURRENT_SCHEMA_VERSION)
                .commit()) {
            throw new IllegalStateException("Unable to migrate profile storage");
        }
    }

    private boolean containsAccount(String accountId) {
        for (Account account : readAccounts()) {
            if (account.getId().equals(accountId)) {
                return true;
            }
        }
        return false;
    }

    private List<Account> readAccounts() {
        String encoded = preferences.getString(ACCOUNTS, "[]");
        try {
            JSONArray array = new JSONArray(encoded);
            List<Account> accounts = new ArrayList<>(array.length());
            for (int index = 0; index < array.length(); index++) {
                JSONObject json = array.getJSONObject(index);
                SecurityKeyReference.fromValue(json.getString("key"));
                accounts.add(fromJson(json));
            }
            return accounts;
        } catch (JSONException | IllegalArgumentException exception) {
            throw new IllegalStateException("Profile storage is invalid", exception);
        }
    }

    private boolean writeAccounts(List<Account> accounts) {
        JSONArray encoded = new JSONArray();
        for (Account account : accounts) {
            encoded.put(toJson(account));
        }
        return preferences.edit().putString(ACCOUNTS, encoded.toString()).commit();
    }

    static JSONObject toJson(Account account) {
        try {
            return new JSONObject()
                    .put("id", account.getId())
                    .put("name", account.getName())
                    .put("description", account.getDescription())
                    .put("xp", account.getXp())
                    .put("level", account.getLevel())
                    .put("levelName", account.getLevelName())
                    .put("avatar", account.getAvatar())
                    .put("key", account.getKey());
        } catch (JSONException exception) {
            throw new IllegalStateException("Unable to encode account", exception);
        }
    }

    static Account fromJson(JSONObject json) throws JSONException {
        return new Account(json.getString("id"), json.getString("name"),
                json.optString("description", ""), json.getLong("xp"), json.getInt("level"),
                json.getString("levelName"), json.getString("avatar"), json.getString("key"));
    }
}
