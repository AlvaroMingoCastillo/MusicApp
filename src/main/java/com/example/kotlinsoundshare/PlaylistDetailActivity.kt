package com.example.kotlinsoundshare

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException

class PlaylistDetailActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: SongAdapter
    private val songList = mutableListOf<Song>()
    private lateinit var playlistId: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playlist_detail)

        playlistId = intent.getStringExtra("playlistId") ?: return

        recyclerView = findViewById(R.id.recyclerCanciones)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = SongAdapter(songList) { selectedSong ->
            val position = songList.indexOfFirst {
                it.nombre == selectedSong.nombre && it.url == selectedSong.url
            }

            val intent = Intent(this, ReproductorActivity::class.java)
            intent.putParcelableArrayListExtra("listaCanciones", ArrayList(songList))
            intent.putExtra("posicion", position)
            intent.putExtra("playlistId", playlistId)
            startActivity(intent)
        }

        recyclerView.adapter = adapter
        cargarCancionesDelUsuario()
    }

    override fun onResume() {
        super.onResume()
        cargarCancionesDelUsuario() // Refrescar lista al volver del reproductor
    }

    private fun cargarCancionesDelUsuario() {
        val uid = FirebaseAuth.getInstance().currentUser?.uid

        if (uid == null) {
            Toast.makeText(this, "Usuario no autenticado", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .collection("playlists")
            .document(playlistId)
            .collection("canciones")
            .get()
            .addOnSuccessListener { result ->
                val cancionesTemporales = mutableListOf<Song>()
                var cancionesProcesadas = 0
                val totalCanciones = result.size()

                if (totalCanciones == 0) {
                    actualizarLista(emptyList())
                    return@addOnSuccessListener
                }

                for (doc in result) {
                    val song = doc.toObject(Song::class.java)

                    val storageRef = try {
                        FirebaseStorage.getInstance().getReferenceFromUrl(song.url)
                    } catch (e: Exception) {
                        cancionesProcesadas++
                        if (cancionesProcesadas == totalCanciones) {
                            actualizarLista(cancionesTemporales)
                        }
                        continue
                    }

                    storageRef.metadata
                        .addOnSuccessListener {
                            cancionesTemporales.add(song)
                            cancionesProcesadas++
                            if (cancionesProcesadas == totalCanciones) {
                                actualizarLista(cancionesTemporales)
                            }
                        }
                        .addOnFailureListener { e ->
                            if (e is StorageException && e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND) {
                                doc.reference.delete() // Eliminar de Firestore si no existe
                            }
                            cancionesProcesadas++
                            if (cancionesProcesadas == totalCanciones) {
                                actualizarLista(cancionesTemporales)
                            }
                        }
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar canciones", Toast.LENGTH_SHORT).show()
                Log.e("FIRESTORE", "Error: ${it.message}")
            }
    }

    private fun actualizarLista(listaFiltrada: List<Song>) {
        songList.clear()
        songList.addAll(listaFiltrada.distinctBy { it.url }) // Evitar duplicados exactos
        adapter.notifyDataSetChanged()

        if (songList.isEmpty()) {
            Toast.makeText(this, "No hay canciones en esta playlist.", Toast.LENGTH_SHORT).show()
        }
    }
}
