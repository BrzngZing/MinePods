package me.kavishdevar.librepods.presentation.screens.onboarding

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import kotlinx.coroutines.launch
import me.kavishdevar.librepods.presentation.theme.LibrePodsTheme
import me.kavishdevar.librepods.utils.XposedState
import me.kavishdevar.librepods.utils.bypassDeviceCheck
import me.kavishdevar.librepods.utils.isSupported
import me.kavishdevar.librepods.utils.removeDeviceCheckBypass

private enum class OnboardingPage {
    PrivacyPolicy,
    NotSupported,
    Permissions
}

@Composable
fun OnboardingScreen(
    onOnboardingComplete: () -> Unit,
) {
    val sharedPreferences = LocalContext.current.getSharedPreferences("settings", Context.MODE_PRIVATE)
    val isSupported = isSupported(sharedPreferences) || XposedState.bluetoothScopeEnabled

    val pages = remember(isSupported) {
        buildList {
            add(OnboardingPage.PrivacyPolicy)
            if (!isSupported) add(OnboardingPage.NotSupported)
            add(OnboardingPage.Permissions)
        }
    }

    val pagerState = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()

    fun scrollToPage(page: Int) {
        scope.launch { pagerState.animateScrollToPage(page) }
    }

    BackHandler(enabled = pagerState.currentPage > 0) {
        if (pages[pagerState.currentPage] == OnboardingPage.NotSupported) {
            removeDeviceCheckBypass(sharedPreferences)
        }
        scrollToPage(pagerState.currentPage - 1)
    }

    LibrePodsTheme {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = false,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) { index ->
            when (pages[index]) {
                OnboardingPage.PrivacyPolicy -> PrivacyPolicyPage(
                    onForward = { scrollToPage(pagerState.currentPage + 1) }
                )

                OnboardingPage.NotSupported -> NotSupportedPage(
                    onBackward = { scrollToPage(pagerState.currentPage - 1) },
                    bypassCompatibilityCheck = {
                        bypassDeviceCheck(sharedPreferences)
                        scrollToPage(pagerState.currentPage + 1)
                    }
                )

                OnboardingPage.Permissions -> PermissionsPage(
                    onBackward = { scrollToPage(pagerState.currentPage - 1) },
                    onForward = onOnboardingComplete
                )
            }
        }
    }
}

@Preview
@Composable
fun OnboardingScreenPreview() {
    OnboardingScreen {}
}
