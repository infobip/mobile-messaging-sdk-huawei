/*
 * FullFeaturedInAppDisplayBuilderTest.java
 * Mobile Messaging SDK
 *
 * Copyright (c) 2016-2026 Infobip Limited
 * Licensed under the Apache License, Version 2.0
 */
package org.infobip.mobile.messaging;

import android.app.Application;
import android.content.Context;

import org.infobip.mobile.messaging.cloud.MobileMessagingCloudHandler;
import org.infobip.mobile.messaging.platform.Lazy;
import org.infobip.mobile.messaging.platform.Platform;
import org.infobip.mobile.messaging.tools.MobileMessagingTestCase;
import org.infobip.mobile.messaging.util.PreferenceHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicReference;

import static androidx.test.platform.app.InstrumentationRegistry.getInstrumentation;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Initial Full Featured in-app display policy set with {@link MobileMessaging.Builder#withFullFeaturedInAppDisplayEnabled(boolean)}.
 * Same cases as the Android SDK's MobileMessagingBuilderTest.
 */
public class FullFeaturedInAppDisplayBuilderTest extends MobileMessagingTestCase {

    private Application application;
    private Lazy<MobileMessagingCore, Context> originalMobileMessagingCore;
    private Lazy<MobileMessagingCloudHandler, Context> originalMobileMessagingCloudHandler;

    @Override
    @Before
    public void setUp() throws Exception {
        super.setUp();
        application = (Application) context.getApplicationContext();
        // avoid forced token reset on init, it's not what is tested here
        PreferenceHelper.saveString(context, MobileMessagingProperty.REPORTED_PUSH_SERVICE_TYPE, Platform.usedPushServiceType.name());

        // build() replaces platform singletons, restore them afterwards so other tests are not affected
        originalMobileMessagingCore = Platform.mobileMessagingCore;
        originalMobileMessagingCloudHandler = Platform.mobileMessagingCloudHandler;
    }

    @Override
    @After
    public void tearDown() throws Exception {
        build(givenBuilder()); // Restore the default for other tests.
        Platform.mobileMessagingCore = originalMobileMessagingCore;
        Platform.mobileMessagingCloudHandler = originalMobileMessagingCloudHandler;
        super.tearDown();
    }

    @Test
    public void test_full_featured_in_app_display_is_enabled_by_default() {
        MobileMessagingCore core = build(givenBuilder());

        assertTrue(core.isFullFeaturedInAppDisplayEnabled());
    }

    @Test
    public void test_full_featured_in_app_display_initial_policy_survives_runtime_changes() {
        MobileMessagingCore core = build(givenBuilder().withFullFeaturedInAppDisplayEnabled(false));
        assertFalse(core.isFullFeaturedInAppDisplayEnabled());

        getInstrumentation().runOnMainSync(() -> core.setFullFeaturedInAppDisplayEnabled(true));

        assertTrue(core.isFullFeaturedInAppDisplayEnabled());
        // Only the builder's initial policy is persisted, so a new process starts paused again.
        assertFalse(PreferenceHelper.findBoolean(context, MobileMessagingProperty.FULL_FEATURE_IN_APP_DISPLAY_ENABLED));
    }

    @Test
    public void test_full_featured_in_app_display_initial_policy_survives_cleanup() {
        MobileMessagingCore core = build(givenBuilder().withFullFeaturedInAppDisplayEnabled(false));

        core.cleanup();

        // A process started in background before the next build() must not fall back to "enabled".
        assertFalse(PreferenceHelper.findBoolean(context, MobileMessagingProperty.FULL_FEATURE_IN_APP_DISPLAY_ENABLED));
    }

    @Test
    public void test_full_featured_in_app_display_is_reset_to_initial_policy_on_subsequent_build() {
        MobileMessagingCore core = build(givenBuilder().withFullFeaturedInAppDisplayEnabled(false));
        getInstrumentation().runOnMainSync(() -> core.setFullFeaturedInAppDisplayEnabled(true));

        MobileMessagingCore rebuilt = build(givenBuilder().withFullFeaturedInAppDisplayEnabled(false));

        assertFalse(rebuilt.isFullFeaturedInAppDisplayEnabled());
    }

    private MobileMessaging.Builder givenBuilder() {
        return new MobileMessaging.Builder(application)
                .withApplicationCode("TestApplicationCode")
                .withSenderId("TestSenderId");
    }

    // SDK is initialized on the main thread in apps (Application.onCreate), build() relies on it
    private MobileMessagingCore build(MobileMessaging.Builder builder) {
        AtomicReference<MobileMessaging> mobileMessaging = new AtomicReference<>();
        getInstrumentation().runOnMainSync(() -> mobileMessaging.set(builder.build()));
        return (MobileMessagingCore) mobileMessaging.get();
    }
}
