// Fichier : app/java/com/example/project1/RegistrationActivity.kt
package com.example.project1

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.project1.databinding.ActivityRegistrationBinding

class RegistrationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegistrationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegistrationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnSaveProfile.setOnClickListener {
            saveProfileData()
        }

        // Configure les boutons de la barre de navigation
        setupNavigationListeners()
    }

    private fun saveProfileData() {
        // IMPORTANT : La bonne façon de récupérer le texte depuis un TextInputLayout
        val driverName = binding.tilDriverName.editText?.text.toString().trim()
        val driverId = binding.tilDriverId.editText?.text.toString().trim().uppercase()
        val vehiclePlate = binding.tilVehiclePlate.editText?.text.toString().trim().uppercase()

        if (driverName.isEmpty() || driverId.isEmpty() || vehiclePlate.isEmpty()) {
            // ✅ CORRECTION : Utilise le string de traduction
            Toast.makeText(this, getString(R.string.registration_toast_fill_all), Toast.LENGTH_SHORT).show()
            return
        }

        val sharedPrefs = getSharedPreferences("DriverProfile", Context.MODE_PRIVATE)
        with(sharedPrefs.edit()) {
            putString("driverName", driverName)
            putString("driverId", driverId)
            putString("vehiclePlate", vehiclePlate)
            apply()
        }

        // ✅ CORRECTION : Utilise le string de traduction
        Toast.makeText(this, getString(R.string.registration_toast_success), Toast.LENGTH_LONG).show()

        val intent = Intent(this, DriverProfileActivity::class.java)
        startActivity(intent)
        finish()
    }

    /**
     * Configure les clics pour les boutons de la barre de navigation.
     */
    private fun setupNavigationListeners() {
        // Le bouton qui mène au compteur
        binding.btnMeter.setOnClickListener {
            val intent = Intent(this, Compteur::class.java)
            // Nettoie la pile de navigation pour éviter les retours inattendus
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish() // Ferme l'écran d'inscription
        }

        // Le bouton du profil
        binding.btnProfile.setOnClickListener {
            // L'utilisateur est déjà sur un écran lié au profil, l'envoyer sur la page du profil est le comportement attendu.
            startActivity(Intent(this, DriverProfileActivity::class.java))
        }

        // Le bouton de la carte GPS
        binding.btnMap.setOnClickListener {
            startActivity(Intent(this, MapsActivity::class.java))
        }
    }
}
