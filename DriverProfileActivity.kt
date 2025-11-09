// Fichier : app/java/com/example/project1/DriverProfileActivity.kt
package com.example.project1

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.project1.databinding.ActivityDriverProfileBinding
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder

class DriverProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDriverProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDriverProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Charge les données du profil
        loadProfileData()

        // Configure les boutons de la barre de navigation
        setupNavigationListeners()
    }

    private fun loadProfileData() {
        val sharedPrefs = getSharedPreferences("DriverProfile", Context.MODE_PRIVATE)
        val driverName = sharedPrefs.getString("driverName", null)
        val driverId = sharedPrefs.getString("driverId", null)
        val vehiclePlate = sharedPrefs.getString("vehiclePlate", null)

        if (driverName == null) {
            // ✅ CORRECTION : Utilise le string de traduction
            Toast.makeText(this, getString(R.string.profile_toast_not_found), Toast.LENGTH_LONG).show()
            startActivity(Intent(this, RegistrationActivity::class.java))
            finish()
            return
        }

        binding.tvDriverName.text = driverName
        // ✅ CORRECTION : Construit le texte avec les labels traduits
        binding.tvDriverId.text = "${getString(R.string.profile_label_id)}: $driverId"
        binding.tvVehiclePlate.text = "${getString(R.string.profile_label_plate)}: $vehiclePlate"

        // Le contenu du QR code reste souvent en anglais ou dans un format standard non traduit
        val qrContent = "Name: $driverName\nID: $driverId\nPlate: $vehiclePlate"
        generateAndShowQrCode(qrContent)
    }

    private fun generateAndShowQrCode(content: String) {
        try {
            val barcodeEncoder = BarcodeEncoder()
            // J'ai remis la référence complète à BarcodeFormat pour éviter toute ambiguïté
            val bitmap: Bitmap = barcodeEncoder.encodeBitmap(content, BarcodeFormat.QR_CODE, 400, 400)
            binding.ivQrCode.setImageBitmap(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
            // ✅ CORRECTION : Utilise le string de traduction
            Toast.makeText(this, getString(R.string.profile_toast_qr_error), Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Configure les clics pour les boutons de la barre de navigation.
     */
    private fun setupNavigationListeners() {
        // Le bouton qui mène au compteur
        binding.btnMeter.setOnClickListener {
            val intent = Intent(this, Compteur::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish() // Ferme l'écran du profil
        }

        // Le bouton du profil (déjà sur cet écran)
        binding.btnProfile.setOnClickListener {
            // ✅ CORRECTION : Utilise le string de traduction
            Toast.makeText(this, getString(R.string.profile_toast_already_on_page), Toast.LENGTH_SHORT).show()
        }

        // Le bouton de la carte GPS
        binding.btnMap.setOnClickListener {
            startActivity(Intent(this, MapsActivity::class.java))
        }
    }
}
