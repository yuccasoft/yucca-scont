package com.yuccasoft.yuccascont.presentation.queue.coordinator;

public final class PresentationViewModelLogic {
    private PresentationViewModelLogic() {
    }

    public static boolean shouldAttach(String destination, String accountId,
                                        boolean accountLoading, boolean rootVisible,
                                        boolean foreground, boolean safe, boolean hostAttached) {
        return isText(destination) && !accountLoading && rootVisible && foreground && safe
                && hostAttached;
    }

    public static boolean shouldKeepMandatoryGlobal(boolean isGlobalNotification,
                                                       boolean acknowledgementRequired,
                                                       boolean foreground, boolean hostAttached) {
        return isGlobalNotification && acknowledgementRequired && foreground && hostAttached;
    }

    public static boolean shouldAttachActionAccount(String accountId) {
        return isText(accountId);
    }

    private static boolean isText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
