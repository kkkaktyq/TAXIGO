package com.example.project1

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.project1.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Configure les clics pour les boutons de l'écran d'accueil.
        setupWelcomeScreenListeners()
    }

    /**
     * Configure les clics pour les boutons de l'écran "TAXIGO".
     */
    private fun setupWelcomeScreenListeners() {
        // On accède aux boutons via l'ID de l'include.
        binding.welcomeLayout.btnGetStarted.setOnClickListener {
            // Lance l'activité du compteur, qui est l'écran principal de l'application.
            val intent = Intent(this, Compteur::class.java)
            startActivity(intent)
        }

        binding.welcomeLayout.btnRegistration.setOnClickListener {
            val intent = Intent(this, RegistrationActivity::class.java)
            startActivity(intent)
        }
    }
}
