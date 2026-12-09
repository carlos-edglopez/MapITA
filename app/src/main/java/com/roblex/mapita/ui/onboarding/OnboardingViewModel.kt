package com.roblex.mapita.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.roblex.mapita.data.repository.OnboardingRepository

/** Onboarding has no data to load: the pager position lives in the UI (rememberPagerState). */
class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val onboardingRepository = OnboardingRepository(application)

    /** Saves that the onboarding was seen, so Splash skips it next time. */
    fun complete() {
        onboardingRepository.markCompleted()
    }
}
