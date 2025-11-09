package com.example.project1

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import com.example.project1.databinding.CompteurBinding
import com.google.android.gms.location.*
import pub.devrel.easypermissions.AppSettingsDialog
import pub.devrel.easypermissions.EasyPermissions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class Compteur : AppCompatActivity(), EasyPermissions.PermissionCallbacks {

    private lateinit var binding: CompteurBinding

    // --- Variables ---
    private val timeHandler = Handler(Looper.getMainLooper())
    private lateinit var timeRunnable: Runnable
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private var lastLocation: Location? = null
    private var totalDistance: Float = 0f
    private var startTime: Long = 0L
    private var isCounterRunning = false

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 456
        private const val NOTIFICATION_PERMISSION_REQUEST_CODE = 789 // Pour la demande de permission
        private const val NOTIFICATION_CHANNEL_ID = "trip_summary_channel"
        private const val NOTIFICATION_CHANNEL_NAME = "Résumés de course"
        private const val PRICE_PER_KM = 1.5
        private const val PRICE_PER_MINUTE = 0.5
        private const val BASE_FARE = 2.5
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = CompteurBinding.inflate(layoutInflater)
        setContentView(binding.root)

        createNotificationChannel() // Doit être appelé avant toute notification

        setupNavigationListeners()
        setupControlListeners()
        setupRealTimeClock()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        setupLocationCallback()

        requestLocationPermission()
        requestNotificationPermission() // On demande la permission au démarrage

        updateUI()
    }

    // --- Gestion du Cycle de Vie ---
    override fun onResume() {
        super.onResume()
        timeHandler.post(timeRunnable)
        if (isCounterRunning && hasLocationPermission()) {
            startLocationUpdates()
        }
    }

    override fun onPause() {
        super.onPause()
        timeHandler.removeCallbacks(timeRunnable)
        if (::fusedLocationClient.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }


    // --- Logique du Compteur ---
    private fun startCounterLogic() {
        if (!isLocationEnabled()) {
            Toast.makeText(this, "Veuillez activer votre GPS", Toast.LENGTH_LONG).show()
            startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            return
        }
        isCounterRunning = true
        startTime = System.currentTimeMillis()
        totalDistance = 0f
        lastLocation = null
        updateUI()
        startLocationUpdates()
        Toast.makeText(this, "Course démarrée !", Toast.LENGTH_SHORT).show()
    }

    private fun stopCounterLogic() {
        isCounterRunning = false
        fusedLocationClient.removeLocationUpdates(locationCallback)

        val finalDistanceKm = totalDistance / 1000f
        val finalElapsedTime = System.currentTimeMillis() - startTime
        val finalPrice = calculatePrice(finalDistanceKm, finalElapsedTime)

        // Appel à la fonction qui gère les notifications
        showTripSummaryNotification(finalPrice, finalDistanceKm, finalElapsedTime)

        updateUI()
        Toast.makeText(this, getString(R.string.meter_toast_trip_finished), Toast.LENGTH_SHORT).show()
    }

    private fun calculatePrice(distanceInKm: Float, elapsedTimeMs: Long): Double {
        val elapsedTimeMinutes = TimeUnit.MILLISECONDS.toMinutes(elapsedTimeMs)
        return BASE_FARE + (distanceInKm * PRICE_PER_KM) + (elapsedTimeMinutes * PRICE_PER_MINUTE)
    }


    // --- Notifications ---
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Log.d("NotificationDebug", "Création du canal de notification...")
            val channel = NotificationChannel(
                NOTIFICATION_CHANNEL_ID,
                NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Affiche le résumé des courses terminées."
            }
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
            Log.d("NotificationDebug", "Canal de notification créé.")
        }
    }

    // --- Notifications ---
    // ... (la fonction createNotificationChannel ne change pas)

    @SuppressLint("MissingPermission") // La permission est vérifiée à l'intérieur
    private fun showTripSummaryNotification(price: Double, distanceKm: Float, elapsedTimeMs: Long) {
        Log.d("NotificationDebug", "showTripSummaryNotification appelée.")

        if (!hasNotificationPermission()) {
            Log.e("NotificationDebug", "ÉCHEC : Permission POST_NOTIFICATIONS non accordée. La notification ne sera pas affichée.")
            return
        }

        Log.d("NotificationDebug", "Permission OK. Préparation de la notification.")

        val hours = TimeUnit.MILLISECONDS.toHours(elapsedTimeMs)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(elapsedTimeMs) % 60
        val timeFormatted = String.format(Locale.getDefault(), "%dh %02dm", hours, minutes)
        val distanceFormatted = String.format(Locale.getDefault(), "%.2f km", distanceKm)
        val priceFormatted = String.format(Locale.getDefault(), "%.2f DH", price)

        // ✅ AMÉLIORATION : Utilisation des ressources string que vous avez déjà créées !
        val notificationTitle = getString(R.string.notification_title_trip_finished)
        val notificationContent = getString(R.string.notification_content_fare, priceFormatted)
        val notificationBigText = getString(R.string.notification_big_text_details, distanceFormatted, timeFormatted)

        try {
            val builder = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                // ✅✅✅ CORRECTION DÉCISIVE : On utilise une icône système Android standard pour le test.
                // Celle-ci est garantie de fonctionner et éliminera l'icône comme source du problème.
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(notificationTitle)
                .setContentText(notificationContent)
                .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBigText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notificationId = Date().time.toInt()

            Log.d("NotificationDebug", "Envoi de la notification (ID: $notificationId).")
            notificationManager.notify(notificationId, builder.build())
            Log.d("NotificationDebug", "Appel à notify() terminé.")

        } catch (e: Exception) {
            Log.e("NotificationDebug", "ERREUR CRITIQUE lors de la création de la notif.", e)
        }
    }


    // --- Permissions ---
    private fun hasLocationPermission() = EasyPermissions.hasPermissions(this, Manifest.permission.ACCESS_FINE_LOCATION)

    private fun requestLocationPermission() {
        if (hasLocationPermission()) return
        EasyPermissions.requestPermissions(
            this, "Le compteur a besoin de l'accès à votre position.",
            LOCATION_PERMISSION_REQUEST_CODE, Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    // Fonction pour VÉRIFIER la permission de notifier
    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            EasyPermissions.hasPermissions(this, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true // La permission est automatique sur les anciennes versions
        }
    }

    // Fonction pour DEMANDER la permission de notifier
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (hasNotificationPermission()) return
            EasyPermissions.requestPermissions(
                this,
                "L'application a besoin d'afficher des notifications pour le résumé de la course.",
                NOTIFICATION_PERMISSION_REQUEST_CODE,
                Manifest.permission.POST_NOTIFICATIONS
            )
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: List<String>) {
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            Toast.makeText(this, "Permission de localisation accordée.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onPermissionsDenied(requestCode: Int, perms: List<String>) {
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            AppSettingsDialog.Builder(this).build().show()
        } else {
            if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
                Toast.makeText(this, "Permission de localisation refusée.", Toast.LENGTH_LONG).show()
            }
            if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
                Toast.makeText(this, "Permission de notification refusée.", Toast.LENGTH_LONG).show()
            }
        }
    }


    // --- UI & Setup ---
    private fun setupRealTimeClock() {
        val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        timeRunnable = object : Runnable {
            override fun run() {
                binding.textTime.text = timeFormat.format(Date())
                timeHandler.postDelayed(this, 1000)
            }
        }
    }

    private fun setupNavigationListeners() {
        binding.btnProfile.setOnClickListener { startActivity(Intent(this, DriverProfileActivity::class.java)) }
        binding.btnMap.setOnClickListener { startActivity(Intent(this, MapsActivity::class.java)) }
        binding.btnMeter.setOnClickListener {
            Toast.makeText(this, "Vous êtes déjà sur le compteur", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupControlListeners() {
        binding.btnStart.setOnClickListener {
            if (!isCounterRunning && hasLocationPermission()) startCounterLogic()
            else if (!hasLocationPermission()) requestLocationPermission()
        }
        binding.btnStop.setOnClickListener { if (isCounterRunning) stopCounterLogic() }
    }

    private fun isLocationEnabled(): Boolean {
        val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                if (!isCounterRunning) return
                locationResult.lastLocation?.let { newLocation ->
                    val previousLocation = lastLocation
                    lastLocation = newLocation
                    if (previousLocation != null && newLocation.accuracy < 40.0f) {
                        totalDistance += previousLocation.distanceTo(newLocation)
                    }
                    updateUI()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
            .setMinUpdateIntervalMillis(2000L).build()
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    private fun updateUI() {
        val distanceInKm = totalDistance / 1000f
        var elapsedTimeMs: Long = 0
        if (isCounterRunning) {
            elapsedTimeMs = System.currentTimeMillis() - startTime
        }

        if (isCounterRunning) {
            binding.textStatus.text = getString(R.string.meter_status_hired)
            binding.textStatus.setTextColor(getColor(R.color.yellow_primary))
            val hours = TimeUnit.MILLISECONDS.toHours(elapsedTimeMs)
            val minutes = TimeUnit.MILLISECONDS.toMinutes(elapsedTimeMs) % 60
            val seconds = TimeUnit.MILLISECONDS.toSeconds(elapsedTimeMs) % 60
            binding.textElapsed.text = String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            binding.textStatus.text = getString(R.string.meter_status_vacant)
            binding.textStatus.setTextColor(getColor(android.R.color.holo_green_light))
            binding.textElapsed.text = "00:00:00"
        }

        binding.textDistance.text = String.format(Locale.US, "%.2f km", distanceInKm)
        val price = calculatePrice(distanceInKm, elapsedTimeMs)
        updatePrice(price)
    }

    private fun updatePrice(price: Double) {
        val priceString = String.format(Locale.US, "%.2f", price)
        binding.textAmount.text = priceString
    }
}
