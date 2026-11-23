package com.yuccasoft.yuccascont.presentation.queue;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;
import android.os.ParcelFileDescriptor;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.presentation.queue.data.SharedPreferencesPresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;
import com.yuccasoft.yuccascont.ui.animation.PresentationAnimationRegistry;

import org.json.JSONObject;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStream;

@RunWith(AndroidJUnit4.class)
public class PresentationQueueUiTest {
    private Context context;
    private UiDevice device;
    private SharedPreferencesPresentationQueueRepository repository;

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        context.getSharedPreferences(SharedPreferencesPresentationQueueRepository.PREFERENCES,
                Context.MODE_PRIVATE).edit().clear().commit();
        repository = new SharedPreferencesPresentationQueueRepository(context);
        executeShell("pm grant " + context.getPackageName()
                + " android.permission.POST_NOTIFICATIONS");
        executeShell("cmd statusbar collapse");
        device.pressBack();
        device.pressHome();
        executeShell("cmd statusbar collapse");
        device.pressBack();
    }

    @After
    public void tearDown() throws Exception {
        device.pressHome();
        context.getSharedPreferences(SharedPreferencesPresentationQueueRepository.PREFERENCES,
                Context.MODE_PRIVATE).edit().clear().commit();
    }

    @Test
    public void actionBadgePersistsUntilProfilePresentationIsAcknowledged() throws Exception {
        Account activeAccount = new SharedPreferencesProfileRepository(context).getActiveAccount();
        assertNotNull(activeAccount);
        String title = "Profile presentation test";
        String payload = new JSONObject()
                .put("title", title)
                .put("body", "Queued before Activity launch")
                .toString();
        PresentationQueueItem action = repository.create(PresentationRequest.action(payload)
                .accountScope(activeAccount.getId())
                .destination("PROFILE")
                .animationId(PresentationAnimationRegistry.SCALE_FADE)
                .deduplicationKey("ui-profile-action-test")
                .build());

        Intent intent = new Intent(context, com.yuccasoft.yuccascont.MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        InstrumentationRegistry.getInstrumentation().startActivitySync(intent);
        executeShell("cmd statusbar collapse");
        device.pressBack();
        UiObject2 contribute = device.wait(Until.findObject(By.res(context.getPackageName(),
                "nav_contribute")), 15000);
        Assume.assumeNotNull("Device does not expose app nodes behind a system surface", contribute);
        UiObject2 profile = device.findObject(By.res(context.getPackageName(), "nav_profile"));
        assertNotNull(profile);
        assertTrue(profile.getContentDescription().contains("pending"));

        profile.click();
        UiObject2 overlayTitle = device.wait(Until.findObject(By.text(title)), 10000);
        assertNotNull(overlayTitle);
        UiObject2 continueButton = device.wait(Until.findObject(By.res(context.getPackageName(),
                "presentation_continue")), 10000);
        assertNotNull(continueButton);
        assertEquals(PresentationStatus.AWAITING_ACK, find(action.getId()).getStatus());
        continueButton.click();
        assertNull(device.wait(Until.findObject(By.res(context.getPackageName(),
                "presentation_overlay")), 5000));
        assertEquals(PresentationStatus.COMPLETED, find(action.getId()).getStatus());
    }

    private PresentationQueueItem find(String id) {
        for (PresentationQueueItem item : repository.getAll()) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        throw new AssertionError("Presentation not found: " + id);
    }

    private void executeShell(String command) throws Exception {
        try (ParcelFileDescriptor descriptor = InstrumentationRegistry.getInstrumentation()
                .getUiAutomation().executeShellCommand(command);
             InputStream input = new ParcelFileDescriptor.AutoCloseInputStream(descriptor)) {
            while (input.read() != -1) {
                input.skip(Long.MAX_VALUE);
            }
        }
        device.waitForIdle();
    }
}
