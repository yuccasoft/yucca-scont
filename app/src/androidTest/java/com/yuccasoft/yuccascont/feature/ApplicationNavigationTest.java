package com.yuccasoft.yuccascont.feature;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.Application;
import android.content.Context;
import android.app.KeyguardManager;
import android.os.Build;
import android.graphics.Rect;
import android.service.notification.StatusBarNotification;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.notification.SecurityErrorRecord;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;
import com.yuccasoft.yuccascont.notification.SecurityNotificationManager;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.feature.explore.model.EventStatus;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;
import com.yuccasoft.yuccascont.feature.explore.repository.MockExploreEventRepository;

import org.junit.After;
import org.junit.Before;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestName;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ApplicationNavigationTest {
    @Rule
    public final TestName testName = new TestName();

    private Context context;
    private UiDevice device;
    private SecurityErrorRepository repository;
    private SecurityNotificationManager notifications;

    @Before
    public void launchAppFromItsLauncher() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        KeyguardManager keyguardManager = (KeyguardManager)
            context.getSystemService(Context.KEYGUARD_SERVICE);
        Assume.assumeFalse("Unlock the device to run UI instrumentation tests",
            keyguardManager.isKeyguardLocked());
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        executeShell("cmd statusbar collapse");
        device.pressBack();
        device.pressHome();
        executeShell("am start -n " + context.getPackageName()
            + "/.presentation.startup.StartupActivity");
        executeShell("cmd statusbar collapse");
        device.waitForIdle();
        UiObject2 eventTypes = device.wait(Until.findObject(By.res(context.getPackageName(),
                "contribution_action_list")), 15000);
        if (eventTypes == null) {
            StringBuilder visibleViews = new StringBuilder();
            for (UiObject2 object : device.findObjects(By.pkg(context.getPackageName()))) {
                visibleViews.append(object.getResourceName()).append(':')
                        .append(object.getText()).append('\n');
            }
            throw new AssertionError("Contribute event types did not open. Visible app views:\n"
                    + visibleViews);
        }
        if (!"contributeEventTypesAreInitialDestination".equals(testName.getMethodName())) {
            device.findObject(By.res(context.getPackageName(), "nav_explore")).click();
            device.waitForIdle();
            device.pressBack();
            device.waitForIdle();
        }
    }

    @Test
    public void contributeEventTypesAreInitialDestination() {
        assertTrue(device.findObject(By.res(context.getPackageName(), "nav_contribute"))
                .isSelected());
        assertNotNull(device.findObject(By.res(context.getPackageName(),
                "contribution_action_list")));
        assertNull(device.findObject(By.res(context.getPackageName(),
                "event_message_input")));
        assertNotNull(device.findObject(By.text(context.getString(R.string.action_traffic))));
        assertNotNull(device.findObject(By.text(context.getString(R.string.action_event))));
    }

    @Test
    public void mapIsHomeAndContributeTabOpensMissions() {
        UiObject2 contributeTab = device.findObject(By.res(context.getPackageName(),
                "nav_contribute"));
        assertNotNull(contributeTab);
        contributeTab.click();
        expandSheet();
        assertNotNull(device.wait(Until.findObject(By.text(
                context.getString(R.string.contribute_missions_title))), 10000));
    }

        @Test
        public void unavailableBusinessCannotBeOpened() {
        assertNull(device.findObject(By.res(context.getPackageName(), "nav_business")));
        assertTrue(device.findObject(By.res(context.getPackageName(), "nav_explore")).isSelected());
        }

        @Test
        public void exploreShowsOnlyApprovedMockEventsAndDetailsReturnsToSameFeed() {
        expandSheet();
            MockExploreEventRepository repository = new MockExploreEventRepository(
                    (Application) context.getApplicationContext());
            assertEquals(6, repository.getApprovedEvents().size());
            for (ExploreEvent event : repository.getApprovedEvents()) {
                assertEquals(EventStatus.APPROVED, event.getStatus());
            }
            assertEquals(null, repository.getById("event-pending-07"));
        UiObject2 firstEvent = device.findObjects(By.res(context.getPackageName(),
            "explore_event_card")).get(0);
        firstEvent.click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "event_details_title")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "event_details_image")));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_view")));
        device.findObject(By.res(context.getPackageName(), "fragment_header_back")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "explore_feed_content")), 10000));
        assertTrue(device.findObjects(By.res(context.getPackageName(),
            "explore_event_card")).size() > 0);
        }

    @Test
    public void exploreShowsNativeMapAndAttributionBeforeLocationIsRequested() {
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(), "map_view")),
            10000));
        UiObject2 attribution = device.findObject(By.res(context.getPackageName(),
            "map_attribution"));
        assertNotNull(attribution);
        assertTrue(attribution.getText().contains("OpenStreetMap contributors"));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "current_location_button")));
        }

        @Test
        public void eventDetailsBackReturnsToSameExploreFeedAndMap() {
        expandSheet();
        UiObject2 mapView = device.findObject(By.res(context.getPackageName(), "map_view"));
        UiObject2 firstCard = device.findObjects(By.res(context.getPackageName(),
            "explore_event_card")).get(0);
        String title = firstCard.getContentDescription();
        firstCard.click();

        assertEquals(title, device.wait(Until.findObject(By.res(context.getPackageName(),
            "event_details_title")), 10000).getText());
        assertNotNull(device.findObject(By.res(context.getPackageName(), "event_details_message_list")));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_view")));
        device.findObject(By.res(context.getPackageName(), "event_details_message_input"))
            .setText("A local follow-up message.");
        device.findObject(By.res(context.getPackageName(), "event_details_send_message")).click();
        assertNotNull(device.wait(Until.findObject(By.text("A local follow-up message.")), 10000));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "explore_feed_content")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_view")));
        assertNotNull(mapView);
        assertNotNull(device.findObject(By.text(title)));
        }

    @Test
        public void navigationChangesSheetContentWithoutRemovingMap() {
        UiObject2 map = device.findObject(By.res(context.getPackageName(), "map_view"));
        assertNotNull(map);
        device.findObject(By.res(context.getPackageName(), "nav_profile")).click();
        expandSheet();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "profile_placeholder")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_attribution")));
        device.findObject(By.res(context.getPackageName(), "nav_contribute")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "contribute_missions_title")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_attribution")));
        assertNull(device.findObject(By.res(context.getPackageName(), "nav_business")));
        }

    @Test
    public void activeProfileAccountOpensDetailsWithSecurityView() {
        device.findObject(By.res(context.getPackageName(), "nav_profile")).click();
        expandSheet();
        UiObject2 activeAccount = device.wait(Until.findObject(By.res(context.getPackageName(),
                "profile_current_account_card")), 10000);
        assertNotNull(activeAccount);
        activeAccount.click();
        assertNotNull(device.wait(Until.findObject(
                By.res(context.getPackageName(), "account_details_name")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "account_details_id")));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "security_status_details")));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "profile_current_account_card")), 10000));
    }

    @Test
    public void accountCreationMethodsNavigateBackToSelectionAndProfile() {
        device.findObject(By.res(context.getPackageName(), "nav_profile")).click();
        expandSheet();
        device.wait(Until.findObject(By.res(context.getPackageName(),
                "profile_add_account")), 10000).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_methods")), 10000));

        device.findObject(By.text(context.getString(
                R.string.profile_account_creation_anonymous))).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_name")), 10000));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_methods")), 10000));

        device.findObject(By.text(context.getString(
                R.string.profile_account_creation_import))).click();
        assertNotNull(device.wait(Until.findObject(By.text(context.getString(
                R.string.profile_account_creation_under_construction))), 10000));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_methods")), 10000));

        device.findObject(By.text(context.getString(
                R.string.profile_account_creation_username_password))).click();
        assertNotNull(device.wait(Until.findObject(By.text(context.getString(
                R.string.profile_account_creation_under_construction))), 10000));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_methods")), 10000));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "profile_current_account_card")), 10000));
    }

    @Test
    public void successfulAnonymousCreationOpensSuccessAndAddsInactiveAccount() {
        device.findObject(By.res(context.getPackageName(), "nav_profile")).click();
        expandSheet();
        String activeName = device.findObject(By.res(context.getPackageName(),
                "profile_current_name")).getText();
        device.findObject(By.res(context.getPackageName(), "profile_add_account")).click();
        device.wait(Until.findObject(By.text(context.getString(
                R.string.profile_account_creation_anonymous))), 10000).click();
        String accountName = "Anonymous " + System.currentTimeMillis();
        device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_name")), 10000).setText(accountName);
        device.findObject(By.res(context.getPackageName(), "account_creation_description"))
                .setText("Created by navigation test");
        device.findObject(By.res(context.getPackageName(), "account_creation_submit")).click();

        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "account_creation_success_name")), 30000));
        assertEquals(accountName, device.findObject(By.res(context.getPackageName(),
                "account_creation_success_name")).getText());
        assertEquals(context.getString(R.string.profile_account_creation_success_level, 0),
                device.findObject(By.res(context.getPackageName(),
                        "account_creation_success_level")).getText());
        device.findObject(By.res(context.getPackageName(),
                "account_creation_return_profile")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "profile_current_account_card")), 10000));
        assertEquals(activeName, device.findObject(By.res(context.getPackageName(),
                "profile_current_name")).getText());
        assertNotNull(device.findObject(By.text(accountName)));

        switchToAccount(accountName);
        device.findObject(By.res(context.getPackageName(), "nav_contribute")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "contribution_action_list")), 10000));
        assertNull(device.findObject(By.res(context.getPackageName(),
                "contribute_user_information")));
        assertNull(device.findObject(By.res(context.getPackageName(),
                "contribute_challenges")));

        device.findObject(By.res(context.getPackageName(), "nav_profile")).click();
        expandSheet();
        switchToAccount(activeName);
        device.findObject(By.res(context.getPackageName(), "nav_contribute")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "contribute_user_information")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(),
                "contribute_challenges")));
    }

    private void switchToAccount(String accountName) {
        for (UiObject2 name : device.findObjects(By.res(context.getPackageName(),
                "profile_account_name"))) {
            if (!accountName.equals(name.getText())) {
                continue;
            }
            UiObject2 row = name.getParent().getParent();
            row.findObject(By.res(context.getPackageName(), "profile_account_select")).click();
            assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                    "profile_current_name").text(accountName)), 10000));
            return;
        }
        throw new AssertionError("Account row not found: " + accountName);
    }

    private void expandSheet() {
        Rect bounds = device.findObject(By.res(context.getPackageName(),
                "bottom_sheet_header")).getVisibleBounds();
        device.swipe(bounds.centerX(), bounds.centerY(), bounds.centerX(),
                Math.max(140, bounds.centerY() - device.getDisplayHeight() / 2), 20);
        device.waitForIdle();
    }

    @Test
    public void collapsedBottomSheetShowsOnlyStandardHeader() {
        UiObject2 header = device.findObject(By.res(context.getPackageName(),
                "bottom_sheet_header"));
        UiObject2 content = device.findObject(By.res(context.getPackageName(),
                "section_content_host"));
        assertNotNull(header);
        assertNotNull(content);
        int expectedHeight = context.getResources()
                .getDimensionPixelSize(R.dimen.fragment_header_height);
        assertEquals(expectedHeight, header.getVisibleBounds().height());
        assertEquals(0, content.getVisibleBounds().height());
    }

    @Test
    public void navigationOpensCurrentSectionHalfAndNewSectionFully() {
        UiObject2 header = device.findObject(By.res(context.getPackageName(),
                "bottom_sheet_header"));
        UiObject2 explore = device.findObject(By.res(context.getPackageName(), "nav_explore"));
        UiObject2 profile = device.findObject(By.res(context.getPackageName(), "nav_profile"));
        assertNotNull(header);
        assertNotNull(explore);
        assertNotNull(profile);

        int collapsedTop = header.getVisibleBounds().top;
        explore.click();
        device.waitForIdle();
        int halfExpandedTop = header.getVisibleBounds().top;
        assertTrue(halfExpandedTop < collapsedTop);

        explore.click();
        device.waitForIdle();
        assertEquals(halfExpandedTop, header.getVisibleBounds().top);

        profile.click();
        device.waitForIdle();
        int expandedTop = header.getVisibleBounds().top;
        assertTrue(expandedTop < halfExpandedTop);

        profile.click();
        device.waitForIdle();
        assertEquals(expandedTop, header.getVisibleBounds().top);
    }

    @Test
    public void bottomSheetDragsAndBackCollapsesIt() {
        UiObject2 header = device.findObject(By.res(context.getPackageName(),
                "bottom_sheet_header"));
        assertNotNull(header);
        Rect collapsedBounds = header.getVisibleBounds();
        int centerX = collapsedBounds.centerX();
        int centerY = collapsedBounds.centerY();
        int expandedY = Math.max(140, centerY - device.getDisplayHeight() / 2);
        device.swipe(centerX, centerY, centerX, expandedY, 20);
        device.waitForIdle();
        Rect expandedBounds = header.getVisibleBounds();
        assertTrue(expandedBounds.top < collapsedBounds.top);

        device.pressBack();
        device.waitForIdle();
        Rect recollapsedBounds = header.getVisibleBounds();
        assertTrue(recollapsedBounds.top > expandedBounds.top);
    }

    @Test
    public void accessibleNavigationItemsRemainVisibleWhenSheetIsExpanded() {
        expandSheet();
        String[] navigationIds = {"nav_explore", "nav_profile", "nav_contribute"};
        for (String navigationId : navigationIds) {
            UiObject2 item = device.findObject(By.res(context.getPackageName(), navigationId));
            assertNotNull("Navigation item not found: " + navigationId, item);
            assertTrue(item.getVisibleBounds().height() > 0);
        }
        assertNull(device.findObject(By.res(context.getPackageName(), "nav_business")));
    }

    @Test
    public void contributeShowsSummaryActionTilesAndMissionsWithoutReplacingMap() {
        UiObject2 attribution = device.findObject(By.res(context.getPackageName(),
                "map_attribution"));
        device.findObject(By.res(context.getPackageName(), "nav_contribute")).click();
        expandSheet();

        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "contribute_user_information")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(),
                "contribute_challenges")));
        assertNotNull(device.findObject(By.text(context.getString(
                R.string.contribute_missions_title))));
        assertEquals(3, device.findObjects(By.res(context.getPackageName(),
                "mission_title")).size());
        assertTrue(device.findObjects(By.res(context.getPackageName(),
                "contribution_action_title")).size() >= 5);
        UiObject2 firstIcon = device.findObject(By.res(context.getPackageName(),
                "contribution_action_icon"));
        assertNotNull(firstIcon);
        int expectedIconSize = (int) (72 * context.getResources().getDisplayMetrics().density);
        assertEquals(expectedIconSize, firstIcon.getVisibleBounds().width());
        assertEquals(expectedIconSize, firstIcon.getVisibleBounds().height());

        UiObject2 traffic = device.findObject(By.text(context.getString(R.string.action_traffic)));
        traffic.click();
        assertNotNull(device.wait(Until.findObject(By.text(
                context.getString(R.string.action_traffic))), 10000));
        device.pressBack();

        UiObject2 more = device.wait(Until.findObject(By.text(
                context.getString(R.string.action_more))), 10000);
        assertNotNull(more);
        more.click();
        assertNotNull(device.wait(Until.findObject(By.text(
                context.getString(R.string.more_actions_title))), 10000));
        assertNotNull(device.findObject(By.text(context.getString(R.string.action_road_closure))));
        device.findObject(By.text(context.getString(R.string.action_road_closure))).click();
        assertNotNull(device.wait(Until.findObject(By.text(
                context.getString(R.string.action_road_closure))), 10000));
        device.pressBack();
        assertNotNull(attribution);
    }

        @Test
        public void selectedActionAcceptsMultipleMessagesAndMockSuccessReturnsToExplore() {
        device.findObject(By.res(context.getPackageName(), "nav_contribute")).click();
        expandSheet();
        device.findObject(By.text(context.getString(R.string.action_traffic))).click();

        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.action_traffic))), 10000));
        UiObject2 messageInput = device.findObject(By.res(context.getPackageName(),
            "event_message_input"));
        messageInput.setText("Traffic is moving slowly.");
        device.findObject(By.res(context.getPackageName(), "event_add_message")).click();
        messageInput.setText("The delay started about 20 minutes ago.");
        device.findObject(By.res(context.getPackageName(), "event_add_message")).click();
        assertEquals(2, device.findObjects(By.res(context.getPackageName(),
            "event_message_text")).size());

        device.findObject(By.res(context.getPackageName(), "fragment_header_action")).click();
        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.event_mock_success_title))), 10000));
        assertNotNull(device.findObject(By.text(context.getString(
            R.string.event_mock_success_notice))));
        device.findObject(By.res(context.getPackageName(), "fragment_header_back")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "map_view")), 10000));
        assertTrue(device.findObject(By.res(context.getPackageName(), "nav_explore")).isSelected());
        }

    @Test
    public void securityNotificationUsesChannelAndDeepLinksToError() throws Exception {
        repository = new SecurityErrorRepository(context);
        notifications = new SecurityNotificationManager(context);
        repository.resolveAll();
        SecurityErrorRecord record = repository.recordFailure(
                SecurityException.Code.CERTIFICATE_INVALID);
        SecurityErrorRecord duplicate = repository.recordFailure(
                SecurityException.Code.CERTIFICATE_INVALID);

        assertEquals(record.getId(), duplicate.getId());
        notifications.show(record);
        NotificationManager platformManager = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            assertNotNull(platformManager.getNotificationChannel(SecurityNotificationManager.CHANNEL_ID));
        }
        int notificationId = SecurityNotificationManager.notificationIdFor(record.getErrorCode());
        StatusBarNotification posted = findNotification(platformManager, notificationId);
        assertNotNull(posted);
        Notification notification = posted.getNotification();
        assertNotNull(notification.contentIntent);
        notification.contentIntent.send();

        UiObject2 errorTitle = device.wait(Until.findObject(
                By.res(context.getPackageName(), "security_error_title")), 10000);
        assertNotNull(errorTitle);
        assertEquals(record.getTitle(), errorTitle.getText());
        notifications.cancel(record);
        assertTrue(repository.getUnresolved().stream()
                .anyMatch(unresolved -> unresolved.getId().equals(record.getId())));
    }

    @After
    public void cleanNotificationsAndErrors() {
        if (notifications != null) {
            notifications.cancelAll();
        }
        if (repository != null) {
            repository.resolveAll();
        }
    }

    private StatusBarNotification findNotification(NotificationManager manager, int id) {
        for (StatusBarNotification notification : manager.getActiveNotifications()) {
            if (notification.getId() == id) {
                return notification;
            }
        }
        return null;
    }

    private void executeShell(String command) {
        try {
            device.executeShellCommand(command);
        } catch (java.io.IOException exception) {
            throw new AssertionError("Unable to run device command", exception);
        }
    }
}