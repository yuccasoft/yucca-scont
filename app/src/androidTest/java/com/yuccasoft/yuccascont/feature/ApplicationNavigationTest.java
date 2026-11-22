package com.yuccasoft.yuccascont.feature;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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
import androidx.test.uiautomator.Direction;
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
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ApplicationNavigationTest {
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
        UiObject2 map = device.wait(Until.findObject(By.res(context.getPackageName(),
            "map_view")), 15000);
        if (map == null) {
            StringBuilder visibleViews = new StringBuilder();
            for (UiObject2 object : device.findObjects(By.pkg(context.getPackageName()))) {
                visibleViews.append(object.getResourceName()).append(':')
                        .append(object.getText()).append('\n');
            }
            throw new AssertionError("Explore did not open. Visible app views:\n" + visibleViews);
        }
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
        public void businessChildDestinationsReturnToPreservedCommunityAndMap() {
        device.findObject(By.res(context.getPackageName(), "nav_business")).click();
        expandSheet();
        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.business_my_community))), 10000));
        assertNotNull(device.findObject(By.text(context.getString(
            R.string.business_visibility_notice))));

        device.findObject(By.res(context.getPackageName(), "fragment_header_action")).click();
        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.notifications_title))), 10000));
        assertNotNull(device.findObject(By.text(context.getString(
            R.string.notifications_empty_title))));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.business_my_community))), 10000));

        device.findObject(By.res(context.getPackageName(), "business_view_profile")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "profile_placeholder")), 10000));
        device.pressBack();
        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.business_my_community))), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_view")));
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
        device.findObject(By.res(context.getPackageName(), "nav_business")).click();
        assertNotNull(device.wait(Until.findObject(By.res(context.getPackageName(),
            "business_placeholder")), 10000));
        assertNotNull(device.findObject(By.res(context.getPackageName(), "map_attribution")));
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
    public void allNavigationItemsRemainVisibleWhenSheetIsExpanded() {
        expandSheet();
        String[] navigationIds = {"nav_explore", "nav_profile", "nav_contribute", "nav_business"};
        for (String navigationId : navigationIds) {
            UiObject2 item = device.findObject(By.res(context.getPackageName(), navigationId));
            assertNotNull("Navigation item not found: " + navigationId, item);
            assertTrue(item.getVisibleBounds().height() > 0);
        }
    }

        @Test
        public void contributeShowsSummaryActionsMissionsAndMoreCatalogWithoutReplacingMap() {
        UiObject2 attribution = device.findObject(By.res(context.getPackageName(),
            "map_attribution"));
        device.findObject(By.res(context.getPackageName(), "nav_contribute")).click();
        expandSheet();

        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.contribute_missions_title))), 10000));
        assertNotNull(device.findObject(By.text(context.getString(
            R.string.contribute_missions_description))));
        assertEquals(3, device.findObjects(By.res(context.getPackageName(), "mission_title")).size());
        assertTrue(device.findObjects(By.res(context.getPackageName(),
            "contribution_action_title")).size() >= 5);

        UiObject2 traffic = device.findObject(By.text(context.getString(R.string.action_traffic)));
        traffic.click();
        assertNotNull(device.wait(Until.findObject(By.text(
            context.getString(R.string.action_traffic))), 10000));
        device.pressBack();

        device.findObject(By.res(context.getPackageName(), "contribution_action_list"))
            .scroll(Direction.RIGHT, 0.8f);
        UiObject2 more = device.findObject(By.text(context.getString(R.string.action_more)));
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