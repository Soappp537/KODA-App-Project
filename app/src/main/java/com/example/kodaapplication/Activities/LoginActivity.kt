package com.example.kodaapplication.Activities

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.ConnectivityManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.example.kodaapplication.databinding.ActivityLoginBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore

@Suppress("DEPRECATION", "UNREACHABLE_CODE")
class LoginActivity : AppCompatActivity() {

    lateinit var binding: ActivityLoginBinding
    lateinit var firebaseDatabase: FirebaseDatabase /*get firebase*/
    lateinit var databaseReference: DatabaseReference /*required to create connection to the db*/
    lateinit var session: SessionManager /*added session manager*/
    private lateinit var firebaseAuth: FirebaseAuth

    public override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
//            statusBarStyle = SystemBarStyle.light(
//                Color.TRANSPARENT, Color.TRANSPARENT
//            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT, Color.TRANSPARENT
            ),
        )
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)

        firebaseAuth = FirebaseAuth.getInstance()
        firebaseDatabase = FirebaseDatabase.getInstance()
        databaseReference = firebaseDatabase.reference.child("parentAccounts") /*creation of firebase*/
        session = SessionManager(this) /*initialize session manager*/

        // Check if the user is already logged in and the flow is completed
        if (session.isLoggedIn() && childDevice()) {
            navigateToChildScreen()
            return
        }else if (session.isLoggedIn() && parentDevice()){
            navigateToMainScreen()
            return
        }

        binding.loginButton.setOnClickListener {
            val loginEmail = binding.loginEmail.text.toString().trim()

            val loginPassword = binding.loginPassword.text.toString().trim()
            if (!isNetworkAvailable(this)) {
                Toast.makeText(this, "No internet connection", Toast.LENGTH_SHORT).show()
                return@setOnClickListener // Add this line
            }
            if (loginEmail.isNotEmpty() && loginPassword.isNotEmpty()){
                firebaseAuth.signInWithEmailAndPassword(loginEmail, loginPassword).addOnCompleteListener { signInTask ->
                    if (signInTask.isSuccessful){
                        // Firebase Auth has already verified the credentials at this point,
                        // so we only need to fetch profile data here -- no need to (and no
                        // longer possible to) re-check a password against Firestore, since
                        // passwords are never stored there.
                        val usersCollection = FirebaseFirestore.getInstance().collection("ParentAccounts")
                        val lowerCaseUsername = loginEmail/*toLowerCase(Locale.ROOT)*/
                        usersCollection.whereEqualTo("email", lowerCaseUsername)
                            .get()
                            .addOnSuccessListener { querySnapshot ->
                                val document = querySnapshot.documents.firstOrNull()
                                if (document != null) {
                                    val parentId = document.getString("id") ?: ""
                                    val parentUsername = document.getString("username") ?: ""
                                    val userType = "Parent"
                                    session.createLoginSession(parentUsername, parentId, loginEmail, userType) /*create login session*/
                                    Toast.makeText(
                                        this@LoginActivity,
                                        "Login Successful",
                                        Toast.LENGTH_SHORT
                                    ).show()

                                    navigateToMainActivity()
                                } else {
                                    Toast.makeText(
                                        this@LoginActivity,
                                        "Login Failed, account profile not found",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(
                                    this@LoginActivity,
                                    "Failed to login: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    } else {
                        Toast.makeText(this@LoginActivity, "Login Failed, Account does not exist or incorrect password", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                Toast.makeText(this@LoginActivity, "Empty Fields Are not Allowed !!", Toast.LENGTH_SHORT).show()
            }

        }
        binding.signupRedirect.setOnClickListener {
            startActivity(Intent(this@LoginActivity, SignupActivity::class.java))
            finish()
        }

    }
    private fun navigateToMainActivity() {
        startActivity(Intent(this@LoginActivity, MainActivity::class.java))
        finish()
    }
    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return connectivityManager.activeNetworkInfo!= null && connectivityManager.activeNetworkInfo!!.isConnected
    }

    private fun navigateToChildScreen() {
        startActivity(Intent(this@LoginActivity, Childscreen::class.java))
        finish()
    }
    private fun navigateToMainScreen() {
        startActivity(Intent(this@LoginActivity, mainScreen::class.java))
        finish()
    }

    private fun childDevice(): Boolean {
        val sharedPreferencesChild = getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
        return sharedPreferencesChild.getBoolean("flowCompletedChild", false)
    }
    private fun parentDevice(): Boolean {
        val sharedPreferencesParent = getSharedPreferences("MyPrefs", Context.MODE_PRIVATE)
        return sharedPreferencesParent.getBoolean("flowCompletedParent", false)
    }

    @SuppressLint("MissingSuperCall")
    override fun onBackPressed() {

    }

}

class SessionManager(context: Context) {
    private val sharedPreferences: SharedPreferences

    init {
        sharedPreferences = context.getSharedPreferences("LoginSession", Context.MODE_PRIVATE)
    }
    fun createLoginSession(username: String, parentId: String, email: String, userType: String) {
        val editor = sharedPreferences.edit()
        editor.putString("username", username)
        editor.putString("parentId", parentId) //store parent ID
        editor.putString("email", email)
        editor.putString("userType", userType) // Store user type
        editor.apply()
    }

    fun isLoggedIn(): Boolean {
        return sharedPreferences.contains("username") && sharedPreferences.contains("parentId")
    }

    fun getUserType(): String {
        return sharedPreferences.getString("userType", "") ?: ""
    }

    fun getParentId(): String {
        return sharedPreferences.getString("parentId", "") ?: ""
    }

    fun logout() {
        val editor = sharedPreferences.edit()
        editor.clear()
        editor.apply()
    }

    fun getId(): String{
        return sharedPreferences.getString("parentId","")?:""
    }
    fun getParentName(): String {
        return sharedPreferences.getString("username", "")?: ""
    }
}
