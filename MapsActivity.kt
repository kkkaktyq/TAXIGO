package com.example.project1

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent // ✅ Assurez-vous que cet import est présent
import android.graphics.Color // ✅ Et celui-ci aussi
import android.os.Bundle
import android.os.Looper
import android.widget.Toast // ✅ Et celui-ci
import androidx.appcompat.app.AppCompatActivity
// ✅ 1. Importer le ViewBinding, c'est la méthode moderne
import com.example.project1.databinding.ActivityMapsBinding
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.PolylineOptions // ✅ 2. L'objet qui dessine le tracé
import pub.devrel.easypermissions.AppSettingsDialog
import pub.devrel.easypermissions.EasyPermissions

class MapsActivity : AppCompatActivity(), OnMapReadyCallback, EasyPermissions.PermissionCallbacks {

    private lateinit var binding: ActivityMapsBinding
    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    // ✅ 3. Créer une liste pour stocker tous les points du trajet
    private val pathPoints = mutableListOf<LatLng>()

    companion object {
        private const val LOCATION_PERMISSION_REQUEST_CODE = 123
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // ✅ CORRECTION : Appel de la fonction pour gérer la navigation
        setupNavigationListeners()

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        setupLocationCallback()

        // Demander la permission avant de charger la carte
        requestLocationPermission()
    }

    // ✅ CORRECTION : La nouvelle fonction pour la navigation
    private fun setupNavigationListeners() {
        binding.btnProfile.setOnClickListener {
            // Pour l'instant, on affiche un message car l'activité n'existe pas.
            Toast.makeText(this, "Page de profil non disponible", Toast.LENGTH_SHORT).show()
        }

        binding.btnMap.setOnClickListener {
            // On est déjà sur la carte, donc on ne fait rien (ou on affiche un message).
            Toast.makeText(this, "Vous êtes déjà sur la carte GPS", Toast.LENGTH_SHORT).show()
        }

        binding.btnMeter.setOnClickListener {
            // Ouvre l'activité du compteur.
            val intent = Intent(this, Compteur::class.java)
            startActivity(intent)
            // Optionnel: ferme l'activité de la carte pour ne pas les empiler.
            finish()
        }
    }


    // Charge la carte Google (appelée après l'accord de permission)
    private fun loadMap() {
        val mapFragment = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    // ✅ 4. Le "coeur" de la fonctionnalité : ce code s'exécute à chaque nouvelle position GPS
    private fun setupLocationCallback() {
        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    val newLatLng = LatLng(location.latitude, location.longitude)

                    // Si c'est le premier point, on zoome dessus
                    if (pathPoints.isEmpty()) {
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(newLatLng, 17f))
                    }

                    // Ajoute le nouveau point à notre liste de trajet
                    pathPoints.add(newLatLng)
                    // Appelle la fonction pour redessiner le tracé sur la carte
                    drawPath()
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.isMyLocationEnabled = true // Affiche le point bleu de la position
        mMap.uiSettings.isMyLocationButtonEnabled = true
        mMap.uiSettings.isCompassEnabled = true
        mMap.uiSettings.isZoomControlsEnabled = true

        startLocationUpdates() // Démarre le suivi GPS
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        // Demande des mises à jour de position très précises et fréquentes
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4000L)
            .setMinUpdateIntervalMillis(2000L).build()
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
    }

    // ✅ 5. La fonction magique qui dessine le tracé
    private fun drawPath() {
        // On ne peut pas dessiner une ligne avec moins de 2 points
        if (pathPoints.size < 2) return

        mMap.clear() // Efface l'ancien tracé pour dessiner le nouveau, plus long

        val polylineOptions = PolylineOptions()
            .addAll(pathPoints) // Ajoute tous les points du trajet
            .color(Color.RED) // Couleur de la ligne
            .width(12f) // Épaisseur de la ligne
            .geodesic(true) // Fait en sorte que la ligne suive la courbure de la Terre (mieux pour les longues distances)

        mMap.addPolyline(polylineOptions) // Applique la ligne sur la carte
    }

    // --- GESTION DES PERMISSIONS AVEC EASYPERMISSIONS (indispensable) ---
    private fun hasLocationPermission() = EasyPermissions.hasPermissions(this, Manifest.permission.ACCESS_FINE_LOCATION)

    private fun requestLocationPermission() {
        if (hasLocationPermission()) {
            loadMap()
            return
        }
        EasyPermissions.requestPermissions(
            this,
            "L'application a besoin de votre position pour afficher la carte et suivre votre trajet.",
            LOCATION_PERMISSION_REQUEST_CODE,
            Manifest.permission.ACCESS_FINE_LOCATION
        )
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        EasyPermissions.onRequestPermissionsResult(requestCode, permissions, grantResults, this)
    }

    override fun onPermissionsGranted(requestCode: Int, perms: List<String>) {
        loadMap()
    }

    override fun onPermissionsDenied(requestCode: Int, perms: List<String>) {
        if (EasyPermissions.somePermissionPermanentlyDenied(this, perms)) {
            AppSettingsDialog.Builder(this).build().show()
        }
    }

    // --- Gestion du cycle de vie (pour économiser la batterie) ---
    override fun onPause() {
        super.onPause()
        if (::fusedLocationClient.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
    }

    @SuppressLint("MissingPermission")
    override fun onResume() {
        super.onResume()
        if (::mMap.isInitialized && hasLocationPermission()) {
            startLocationUpdates()
        }
    }
}
