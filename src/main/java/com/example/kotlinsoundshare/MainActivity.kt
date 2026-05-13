package com.example.kotlinsoundshare

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        auth = FirebaseAuth.getInstance()

        val btnCrearPlaylist = findViewById<Button>(R.id.btnCrearPlaylist)
        val btnBorrarPlaylist = findViewById<Button>(R.id.btnBorrarPlaylist)
        val btnSubirCancion = findViewById<Button>(R.id.btnSubirCancion)

        btnSubirCancion.setOnClickListener {
            startActivity(Intent(this, SubirCancionActivity::class.java))
        }

        btnBorrarPlaylist.setOnClickListener {
            startActivity(Intent(this, EliminarPlaylistActivity::class.java))
        }

        btnCrearPlaylist.setOnClickListener {

            val intent = Intent(this, CrearPlaylistActivity::class.java)
            startActivity(intent)

        }
        // Si no hay usuario, vuelve al login
        if (auth.currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val btnVerPlaylists = findViewById<Button>(R.id.btnVerPlaylists)
        val btnLogout = findViewById<Button>(R.id.btnLogout) // Asegúrate de tener este botón en el XML

        btnVerPlaylists.setOnClickListener {
            startActivity(Intent(this, PlaylistListActivity::class.java))
        }

        btnLogout.setOnClickListener {
            auth.signOut()
            Toast.makeText(this, "Sesión cerrada", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
