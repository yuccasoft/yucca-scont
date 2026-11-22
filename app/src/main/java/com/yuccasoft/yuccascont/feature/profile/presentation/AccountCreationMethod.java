package com.yuccasoft.yuccascont.feature.profile.presentation;

import com.yuccasoft.yuccascont.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum AccountCreationMethod {
    ANONYMOUS(Destination.ANONYMOUS, R.string.profile_account_creation_anonymous,
            R.string.profile_account_creation_anonymous_description,
            R.drawable.ic_nav_profile),
    IMPORT(Destination.IMPORT, R.string.profile_account_creation_import,
            R.string.profile_account_creation_import_description,
            R.drawable.ic_event_attachment),
    USERNAME_PASSWORD(Destination.USERNAME_PASSWORD,
            R.string.profile_account_creation_username_password,
            R.string.profile_account_creation_username_password_description,
            R.drawable.ic_nav_profile);

    public enum Destination {
        ANONYMOUS,
        IMPORT,
        USERNAME_PASSWORD
    }

    private static final List<AccountCreationMethod> METHODS =
            Collections.unmodifiableList(Arrays.asList(values()));

    private final Destination destination;
    private final int titleResourceId;
    private final int descriptionResourceId;
    private final int iconResourceId;

    AccountCreationMethod(Destination destination, int titleResourceId,
                          int descriptionResourceId, int iconResourceId) {
        this.destination = destination;
        this.titleResourceId = titleResourceId;
        this.descriptionResourceId = descriptionResourceId;
        this.iconResourceId = iconResourceId;
    }

    public Destination getDestination() { return destination; }
    public int getTitleResourceId() { return titleResourceId; }
    public int getDescriptionResourceId() { return descriptionResourceId; }
    public int getIconResourceId() { return iconResourceId; }

    public static List<AccountCreationMethod> definitions() {
        return METHODS;
    }
}
