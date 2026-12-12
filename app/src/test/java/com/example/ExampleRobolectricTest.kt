package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.LocateBDTheme
import com.example.feature.onboarding.OnboardingScreen
import com.example.ui.components.BangladeshPhoneSearchBar
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `verify English and Bangla localization strings`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("LocateBD", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.mnp_disclaimer).contains("MNP"))
        assertTrue(context.getString(R.string.auth_privacy_pledge).contains("GPS"))

        val bnConfig = Configuration(context.resources.configuration)
        bnConfig.setLocale(Locale.forLanguageTag("bn"))
        val bnContext = context.createConfigurationContext(bnConfig)
        assertEquals("LocateBD", bnContext.getString(R.string.app_name))
        assertEquals("হোম", bnContext.getString(R.string.nav_home))
        assertEquals("এড়িয়ে যান", bnContext.getString(R.string.onb_skip))
    }

    @Test
    fun `phone search bar accepts Bangladesh number and triggers search`() {
        var latestQuery by mutableStateOf("")
        var submitted = false

        composeRule.setContent {
            LocateBDTheme {
                BangladeshPhoneSearchBar(
                    query = latestQuery,
                    onQueryChange = { latestQuery = it },
                    onSearch = { submitted = true },
                    isBangla = false
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("phone_number_input").performTextInput("01712345678")
        assertEquals("01712345678", latestQuery)
        composeRule.onNodeWithTag("search_number_button").performClick()
        assertTrue(submitted)
    }

    @Test
    fun `onboarding displays slide and lets user skip`() {
        var finished = false

        composeRule.setContent {
            LocateBDTheme {
                OnboardingScreen(onFinishOnboarding = { finished = true })
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Understand Unknown Numbers").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_skip_button").performClick()
        assertTrue(finished)
    }
}
