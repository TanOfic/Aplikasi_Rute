package com.example.ui.auth

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.R
import com.example.RuteKuApplication
import com.example.auth.GoogleAuthHelper
import com.example.sync.CloudSyncWorker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val containerView = FragmentContainerView(this).apply {
            id = R.id.auth_fragment_container
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        setContentView(containerView)

        val forceShow = intent.getBooleanExtra(EXTRA_FORCE_SHOW, false)
        if (!forceShow && savedInstanceState == null) {
            val app = application as RuteKuApplication
            lifecycleScope.launch {
                val prefs = app.container.preferencesDataStore.preferencesFlow.first()
                if (Firebase.auth.currentUser != null) {
                    CloudSyncWorker.enqueue(this@AuthActivity)
                    navigateToMain()
                    return@launch
                }
                if (prefs.onboardingCompleted) {
                    // Try silent auto sign-in in case user previously authorized Google account
                    if (GoogleAuthHelper.attemptAutoSignIn(this@AuthActivity)) {
                        CloudSyncWorker.enqueue(this@AuthActivity)
                    }
                    navigateToMain()
                    return@launch
                }
                mountWelcomeFragment()
            }
        } else if (savedInstanceState == null) {
            mountWelcomeFragment()
        }
    }

    private fun mountWelcomeFragment() {
        if (supportFragmentManager.findFragmentById(R.id.auth_fragment_container) == null) {
            supportFragmentManager.beginTransaction()
                .setCustomAnimations(R.anim.slide_in_right, R.anim.slide_out_left)
                .replace(R.id.auth_fragment_container, WelcomeAuthFragment())
                .commit()
        }
    }

    fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        finish()
    }

    companion object {
        const val EXTRA_FORCE_SHOW = "extra_force_show"

        fun createIntent(context: Context, forceShow: Boolean = false): Intent {
            return Intent(context, AuthActivity::class.java).apply {
                putExtra(EXTRA_FORCE_SHOW, forceShow)
            }
        }
    }
}
