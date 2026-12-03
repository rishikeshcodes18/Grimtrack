package com.rishi.habits.reminder

import android.app.Notification
import android.app.NotificationManager
import android.service.notification.StatusBarNotification
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rishi.habits.MainActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Content is checked on the built notification, so no permission is needed. The posting tests use their own
// notification id and cancel it; each runs only in the matching permission state (ColorOS refuses adb grants).
@RunWith(AndroidJUnit4::class)
class ReminderNotifierTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val notifier = ReminderNotifier(context, notificationId = TEST_ID)

    @Before
    fun setUp() {
        notifier.createChannel()
        manager.cancel(TEST_ID)
        waitFor { posted() == null }
    }

    @After
    fun tearDown() = manager.cancel(TEST_ID)

    private fun posted(): StatusBarNotification? = manager.activeNotifications.firstOrNull { it.id == TEST_ID }

    // Posting and cancelling are asynchronous.
    private fun waitFor(condition: () -> Boolean) {
        repeat(40) {
            if (condition()) return
            Thread.sleep(50)
        }
    }

    private fun Notification.text(key: String): String? = extras.getCharSequence(key)?.toString()

    @Test
    fun build_showsTitleAndNames_onRemindersChannel_noActions() {
        val notification = notifier.build(listOf("Read 20 pages", "Walk 30 min"))!!
        assertEquals("2 habits left today", notification.text(Notification.EXTRA_TITLE))
        assertEquals("Read 20 pages, Walk 30 min", notification.text(Notification.EXTRA_TEXT))
        assertEquals("reminders", notification.channelId)
        assertEquals(Notification.CATEGORY_REMINDER, notification.category)
        assertNotNull(notification.contentIntent)
        assertNull(notification.actions)
    }

    @Test
    fun oneHabit_singularTitle() {
        assertEquals("1 habit left today", notifier.build(listOf("Read 20 pages"))!!.text(Notification.EXTRA_TITLE))
    }

    @Test
    fun emptyList_buildsAndPostsNothing() {
        assertNull(notifier.build(emptyList()))
        notifier.post(emptyList())
        Thread.sleep(500)
        assertNull(posted())
    }

    @Test
    fun lockScreen_showsOnlyTheCount() {
        val notification = notifier.build(listOf("Read 20 pages", "Walk 30 min"))!!
        assertEquals(Notification.VISIBILITY_PRIVATE, notification.visibility)
        val public = notification.publicVersion
        assertEquals("2 habits left today", public.text(Notification.EXTRA_TITLE))
        assertNull(public.text(Notification.EXTRA_TEXT))
        assertEquals("reminders", public.channelId)
    }

    @Test
    fun nothingPending_removesTheEarlierReminder() {
        assumeTrue(notificationsAllowed(context))
        notifier.post(listOf("Read 20 pages"))
        waitFor { posted() != null }
        assertNotNull(posted())
        notifier.post(emptyList())
        waitFor { posted() == null }
        assertNull(posted())
    }

    @Test
    fun tapIntent_targetsMainActivity() {
        assertEquals(MainActivity::class.java.name, notifier.tapIntent().component?.className)
    }

    @Test
    fun post_allowed_showsNotification() {
        assumeTrue(notificationsAllowed(context))
        notifier.post(listOf("Read 20 pages"))
        waitFor { posted() != null }
        assertEquals("1 habit left today", posted()?.notification?.text(Notification.EXTRA_TITLE))
    }

    @Test
    fun post_blocked_postsNothing() {
        assumeFalse(notificationsAllowed(context))
        notifier.post(listOf("Read 20 pages"))
        Thread.sleep(500)
        assertNull(posted())
    }

    private companion object {
        const val TEST_ID = 9002
    }
}
