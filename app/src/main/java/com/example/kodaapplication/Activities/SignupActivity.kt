package com.example.kodaapplication.Activities

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.kodaapplication.databinding.ActivitySignupBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var firebaseDatabase: FirebaseDatabase
    private lateinit var databaseReference: DatabaseReference /*required to create connection to the db*/
    private lateinit var firebaseauth: FirebaseAuth
    // Declare authStateListener as a member variable
    private var authStateListener: FirebaseAuth.AuthStateListener? = null


    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
//            statusBarStyle = SystemBarStyle.light(
//                Color.TRANSPARENT, Color.TRANSPARENT
//            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT, Color.TRANSPARENT
            ),
        )
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseauth = FirebaseAuth.getInstance()

        firebaseDatabase = FirebaseDatabase.getInstance()
        databaseReference = firebaseDatabase.reference.child("parentAccounts")

        binding.signupButton.setOnClickListener {
            /*bale after mag signup or gumawa nung parent, mareredirect sa login page tas ichecheck ni parent
            sa gmail nya ung verification email*/
            val signupUsername = binding.getUsername.text.toString()
            val signupEmail = binding.getEmail.text.toString()
            val signupPassword = binding.getPassword.text.toString()
            val signupConfirmPassword = binding.getConfPassword.text.toString()

            if (signupUsername.isNotEmpty() && signupEmail.isNotEmpty() && signupPassword.isNotEmpty() && signupConfirmPassword.isNotEmpty()) {
                if (signupPassword.length < 6) {
                    Toast.makeText(this@SignupActivity, "Password must be at least 6 characters long", Toast.LENGTH_SHORT).show()
                } else if (signupPassword == signupConfirmPassword) {
                    firebaseauth.createUserWithEmailAndPassword(signupEmail, signupPassword).addOnCompleteListener { createTask ->
                        if (createTask.isSuccessful) {
                            val user = firebaseauth.currentUser
                            user?.sendEmailVerification()?.addOnCompleteListener { emailTask ->
                                if (emailTask.isSuccessful) {
                                    // Email sent, update UI accordingly
                                    Toast.makeText(this@SignupActivity, "Verification email sent, please check your inbox or spam folder.", Toast.LENGTH_SHORT).show()

                                    // Add the user to "ParentAccounts"
                                    val uniqueId = user?.uid ?: ""
                                    val lowerCaseUsername = signupUsername.lowercase(Locale.getDefault())

                                    // Note: password is intentionally NOT stored here.
                                    // Firebase Auth already stores credentials securely;
                                    // keeping a plaintext copy in Firestore would be a security risk.
                                    val userData = mapOf(
                                        "id" to uniqueId,
                                        "username" to lowerCaseUsername,
                                        "email" to signupEmail
                                    )
                                    val usersCollection = FirebaseFirestore.getInstance().collection("ParentAccounts")
                                    usersCollection.document(uniqueId).set(userData)
                                        .addOnSuccessListener {
                                            Toast.makeText(
                                                this@SignupActivity,
                                                "Account created successfully",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            val intent = Intent(this, LoginActivity::class.java)
                                            startActivity(intent)
                                            finish()
                                        }
                                        .addOnFailureListener { e ->
                                            Toast.makeText(
                                                this@SignupActivity,
                                                "Failed to create account: ${e.message}",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                } else {
                                    // Email not sent, display an error message
                                    Toast.makeText(this@SignupActivity, "Failed to send verification email: ${emailTask.exception?.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            // Handle Firebase authentication failure
                            Toast.makeText(this@SignupActivity, "Failed to create account: ${createTask.exception?.message}", Toast.LENGTH_SHORT).show()
                        }
                    }

                } else {
                    Toast.makeText(this@SignupActivity, "Password does not match", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this@SignupActivity, "Empty Fields Are not Allowed !!", Toast.LENGTH_SHORT).show()
            }
        }



        binding.loginRedirect.setOnClickListener {
            startActivity(Intent(this@SignupActivity, LoginActivity::class.java))
            finish()
        }
    }
    override fun onBackPressed() {
        val alertDialog = AlertDialog.Builder(this)
            .setTitle("Warning")
            .setMessage("Are you sure you want to go back to the login screen?")
            .setPositiveButton("Yes") { _, _ ->
                startActivity(Intent(this@SignupActivity, LoginActivity::class.java))
                super.onBackPressed()
            }
            .setNegativeButton("No", null)
            .create()
        alertDialog.show()
    }


}
