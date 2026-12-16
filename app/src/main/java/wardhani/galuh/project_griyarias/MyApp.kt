package wardhani.galuh.project_griyarias

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.util.Log
import com.google.firebase.inappmessaging.FirebaseInAppMessaging
import wardhani.galuh.project_griyarias.client.ClientDashboardActivity
import wardhani.galuh.project_griyarias.util.ThemeHelper

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ThemeHelper.applySavedTheme(this)

        val fiam = FirebaseInAppMessaging.getInstance()
        fiam.setMessagesSuppressed(true)
        fiam.addImpressionListener { message ->
            Log.d("FIAM_DEBUG", "Pop-up tampil: ${message.campaignMetadata?.campaignName}")
        }
        fiam.addDisplayErrorListener { _, reason ->
            Log.e("FIAM_DEBUG", "Pop-up gagal tampil: $reason")
        }

        // Satu-satunya tempat yang mengatur suppress
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                fiam.setMessagesSuppressed(activity !is ClientDashboardActivity)
                Log.d("FIAM_DEBUG", "resume ${activity.javaClass.simpleName}")
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }
}