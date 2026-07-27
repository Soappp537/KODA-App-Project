package com.example.kodaapplication.Activities


import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Root
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import com.example.kodaapplication.R
import org.hamcrest.Description
import org.hamcrest.Matcher
import org.hamcrest.TypeSafeMatcher
import org.hamcrest.core.AllOf.allOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@LargeTest
@RunWith(AndroidJUnit4::class)
class LoginActivityTest {

    @Before
    fun clearAnyExistingSession() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("LoginSession", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Rule
    @JvmField
    var mActivityScenarioRule = ActivityScenarioRule(LoginActivity::class.java)

    @Test
    fun emptyFields_showsValidationToast() {
        // Per LoginActivity's click listener: empty email/password should be
        // rejected before Firebase Auth is ever called, with this toast.
        onView(withId(R.id.login_button)).perform(click())

        onView(withText("Empty Fields Are not Allowed !!"))
            .inRoot(isToast())
            .check(matches(isDisplayed()))
    }

    @Test
    fun invalidCredentials_showsLoginFailedToast() {
        typeInto(R.id.login_email, R.id.inputLayout_email, "not-a-real-account@example.com")
        typeInto(R.id.login_password, R.id.inputLayout_password2, "definitely-wrong-password")

        onView(withId(R.id.login_button)).perform(click())

        // Firebase Auth's signInWithEmailAndPassword() is asynchronous, and
        // there's no IdlingResource wired up in the app to let Espresso wait
        // for it automatically. A fixed wait is a known limitation here --
        // the correct long-term fix is registering a proper IdlingResource
        // around the auth call -- but it keeps this test honest about what
        // it's actually doing rather than silently flaking.
        Thread.sleep(5000)

        onView(withText("Login Failed, Account does not exist or incorrect password"))
            .inRoot(isToast())
            .check(matches(isDisplayed()))
    }

    private fun typeInto(fieldId: Int, layoutId: Int, text: String) {
        onView(
            allOf(
                withId(fieldId),
                childAtPosition(
                    childAtPosition(
                        withId(layoutId),
                        0
                    ),
                    0
                ),
                isDisplayed()
            )
        ).perform(replaceText(text), closeSoftKeyboard())
    }

    // Espresso has no built-in matcher for system Toasts (they live in a
    // separate window from the Activity's own view hierarchy), so this is
    // the standard custom Root matcher used to assert on them.
    private fun isToast(): Matcher<Root> {
        return object : TypeSafeMatcher<Root>() {
            override fun describeTo(description: Description) {
                description.appendText("is toast")
            }

            override fun matchesSafely(item: Root): Boolean {
                val type = item.windowLayoutParams.get().type
                if (type == WindowManager.LayoutParams.TYPE_TOAST ||
                    type == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                ) {
                    val windowToken = item.decorView.windowToken
                    val appToken = item.decorView.applicationWindowToken
                    return windowToken === appToken
                }
                return false
            }
        }
    }

    private fun childAtPosition(
        parentMatcher: Matcher<View>, position: Int
    ): Matcher<View> {

        return object : TypeSafeMatcher<View>() {
            override fun describeTo(description: Description) {
                description.appendText("Child at position $position in parent ")
                parentMatcher.describeTo(description)
            }

            public override fun matchesSafely(view: View): Boolean {
                val parent = view.parent
                return parent is ViewGroup && parentMatcher.matches(parent)
                        && view == parent.getChildAt(position)
            }
        }
    }
}
