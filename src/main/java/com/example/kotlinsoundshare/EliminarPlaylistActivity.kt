package com.example.kotlinsoundshare

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class EliminarPlaylistActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: PlaylistAdapter
    private val playlists = mutableListOf<Playlist>()
    private lateinit var uid: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_eliminar_playlist)

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            Toast.makeText(this, "Debes iniciar sesión", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        uid = user.uid

        recyclerView = findViewById(R.id.recyclerEliminar)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = PlaylistAdapter(playlists) { playlist ->
            borrarPlaylist(playlist)
        }

        recyclerView.adapter = adapter
        cargarPlaylists()
    }

    private fun cargarPlaylists() {
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid).collection("playlists")
            .get()
            .addOnSuccessListener { result ->
                playlists.clear()
                for (doc in result) {
                    val playlist = doc.toObject(Playlist::class.java).copy(id = doc.id)
                    playlists.add(playlist)
                }
                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al cargar playlists", Toast.LENGTH_SHORT).show()
            }
    }

    private fun borrarPlaylist(playlist: Playlist) {
        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(uid)
            .collection("playlists").document(playlist.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(this, "Playlist eliminada", Toast.LENGTH_SHORT).show()
                playlists.remove(playlist)
                adapter.notifyDataSetChanged()
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error al eliminar", Toast.LENGTH_SHORT).show()
            }
    }
}
