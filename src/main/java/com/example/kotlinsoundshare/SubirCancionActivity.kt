package com.example.kotlinsoundshare

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.*

class SubirCancionActivity : AppCompatActivity() {

    private lateinit var etNombre: EditText
    private lateinit var etCantante: EditText
    private lateinit var spinnerPlaylists: Spinner
    private lateinit var btnSeleccionarCancion: Button
    private lateinit var btnSeleccionarImagen: Button
    private lateinit var btnSubir: Button

    private var uriCancion: Uri? = null
    private var uriImagen: Uri? = null

    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    private val playlistMap = mutableMapOf<String, String>()

    companion object {
        const val CODIGO_SELECCION_CANCION = 1001
        const val CODIGO_SELECCION_IMAGEN = 1002
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_subir_cancion)

        etNombre = findViewById(R.id.etNombre)
        etCantante = findViewById(R.id.etCantante)
        spinnerPlaylists = findViewById(R.id.spinnerPlaylists)
        btnSeleccionarCancion = findViewById(R.id.btnSeleccionarCancion)
        btnSeleccionarImagen = findViewById(R.id.btnSeleccionarImagen)
        btnSubir = findViewById(R.id.btnSubir)

        cargarPlaylists()

        btnSeleccionarCancion.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "audio/*"
            }
            startActivityForResult(intent, CODIGO_SELECCION_CANCION)
        }

        btnSeleccionarImagen.setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                type = "image/*"
            }
            startActivityForResult(intent, CODIGO_SELECCION_IMAGEN)
        }

        btnSubir.setOnClickListener {
            val nombre = etNombre.text.toString().trim()
            val cantante = etCantante.text.toString().trim()
            val playlistNombre = spinnerPlaylists.selectedItem?.toString()
            val playlistId = playlistMap[playlistNombre]

            if (nombre.isEmpty() || cantante.isEmpty() || uriCancion == null || uriImagen == null || playlistId.isNullOrEmpty()) {
                Toast.makeText(this, "Completa todos los campos y selecciona archivos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            subirArchivosYGuardar(nombre, cantante, playlistId)
        }
    }

    private fun cargarPlaylists() {
        db.collection("users").document(uid).collection("playlists")
            .get()
            .addOnSuccessListener { result ->
                val nombres = mutableListOf<String>()
                for (doc in result) {
                    val nombre = doc.getString("nombre") ?: continue
                    playlistMap[nombre] = doc.id
                    nombres.add(nombre)
                }
                val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, nombres)
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                spinnerPlaylists.adapter = adapter
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar playlists", Toast.LENGTH_SHORT).show()
            }
    }

    private fun subirArchivosYGuardar(nombre: String, cantante: String, playlistId: String) {
        val refCancion = storage.reference.child("canciones/${UUID.randomUUID()}.mp3")
        val refImagen = storage.reference.child("imagenes/${UUID.randomUUID()}.jpg")

        try {
            val inputStreamCancion = uriCancion?.let { contentResolver.openInputStream(it) }
            if (inputStreamCancion == null) {
                Toast.makeText(this, "No se pudo abrir la canción", Toast.LENGTH_SHORT).show()
                return
            }

            refCancion.putStream(inputStreamCancion).continueWithTask {
                refCancion.downloadUrl
            }.addOnSuccessListener { cancionUrl ->

                val inputStreamImagen = uriImagen?.let { contentResolver.openInputStream(it) }
                if (inputStreamImagen == null) {
                    Toast.makeText(this, "No se pudo abrir la imagen", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                refImagen.putStream(inputStreamImagen).continueWithTask {
                    refImagen.downloadUrl
                }.addOnSuccessListener { imagenUrl ->

                    val cancion = mapOf(
                        "nombre" to nombre,
                        "cantante" to cantante,
                        "url" to cancionUrl.toString(),
                        "imagenUrl" to imagenUrl.toString()
                    )

                    db.collection("users").document(uid)
                        .collection("playlists").document(playlistId)
                        .collection("canciones").add(cancion)
                        .addOnSuccessListener {
                            Toast.makeText(this, "Canción subida correctamente", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        .addOnFailureListener {
                            Toast.makeText(this, "Error al guardar en Firestore: ${it.message}", Toast.LENGTH_SHORT).show()
                        }

                }.addOnFailureListener {
                    Toast.makeText(this, "Error al subir imagen: ${it.message}", Toast.LENGTH_SHORT).show()
                }

            }.addOnFailureListener {
                Toast.makeText(this, "Error al subir canción: ${it.message}", Toast.LENGTH_SHORT).show()
            }

        } catch (e: Exception) {
            Toast.makeText(this, "Error inesperado: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == Activity.RESULT_OK && data != null) {
            when (requestCode) {
                CODIGO_SELECCION_CANCION -> uriCancion = data.data
                CODIGO_SELECCION_IMAGEN -> uriImagen = data.data
            }
        }
    }
}
