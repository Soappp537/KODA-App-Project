package com.example.kodaapplication.Services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.example.kodaapplication.Activities.BlockedActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ChildAppInterceptorService : AccessibilityService() {

    private lateinit var sharedPreferences: SharedPreferences
    @Volatile private var lockedPackageNamesCache: Set<String> = emptySet()
    private var lockedAppsListener: ListenerRegistration? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("onServiceConnected", "Service is Connected")
        // Initialize SharedPreferences
        sharedPreferences = applicationContext.getSharedPreferences("ChildIdPrefs", Context.MODE_PRIVATE)
        // Retrieve childId from SharedPreferences
        val childId = sharedPreferences.getString("childId", "") ?: ""
        Log.d("ChildAppInterceptor", "childId: $childId")
        registerLockedAppsListener(childId)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {

        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString()
            if (packageName != null) {
                checkLockStatus(packageName)
            }
        }
    }
    private fun registerLockedAppsListener(childId: String) {
        if (childId.isEmpty()) return
        lockedAppsListener?.remove()
        lockedAppsListener = FirebaseFirestore.getInstance()
            .collection("ChildAccounts")
            .whereEqualTo("childId", childId)
            .addSnapshotListener { querySnapshot, error ->
                if (error != null) {
                    Log.e("FirestoreData", "Error listening for locked-app updates", error)
                    return@addSnapshotListener
                }
                if (querySnapshot == null) return@addSnapshotListener

                val lockedPackages = mutableSetOf<String>()
                for (document in querySnapshot.documents) {
                    val appsMap = document["apps"] as? Map<*, *> ?: continue
                    for (appData in appsMap.values) {
                        val appInfo = appData as? Map<*, *> ?: continue
                        val firestorePackageName = appInfo["packageName"] as? String ?: continue
                        val isBlocked = appInfo["isBlocked"] as? Boolean ?: false
                        if (isBlocked) lockedPackages.add(firestorePackageName)
                    }
                }
                lockedPackageNamesCache = lockedPackages
            }
    }

    private fun checkLockStatus(packageName: String) {
        // Cheap local lookup -- no network call on every accessibility event.
        if (lockedPackageNamesCache.contains(packageName)) {
            preventAppLaunch()
        }
    }

    private fun preventAppLaunch() {
        // Create an Intent to start the BlockedActivity
        val intent = Intent(applicationContext, BlockedActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        // Start the BlockedActivity
        applicationContext.startActivity(intent)
    }


    override fun onInterrupt() {
        // Handle interruption
    }

    override fun onDestroy() {
        super.onDestroy()
        lockedAppsListener?.remove()
    }
}
