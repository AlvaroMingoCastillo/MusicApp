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

class PlaylistListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var playlistAdapter: PlaylistAdapter
    private val playlistList = mutableListOf<Playlist>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_playlist_list)

        recyclerView = findViewById(R.id.recyclerPlaylists)
        recyclerView.layoutManager = LinearLayoutManager(this)

        playlistAdapter = PlaylistAdapter(playlistList) { playlist ->
            val intent = Intent(this, PlaylistDetailActivity::class.java)
            intent.putExtra("playlistId", playlist.id)
            startActivity(intent)
        }

        recyclerView.adapter = playlistAdapter

        cargarPlaylistsDelUsuario()
    }

    private fun cargarPlaylistsDelUsuario() {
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
            .get()
            .addOnSuccessListener { result ->
                playlistList.clear()
                for (document in result) {
                    val playlist = document.toObject(Playlist::class.java).copy(id = document.id)
                    playlistList.add(playlist)
                }
                playlistAdapter.notifyDataSetChanged()
            }
            .addOnFailureListener { e ->
                Log.e("FIRESTORE", "Error al obtener playlists", e)
                Toast.makeText(this, "Error al cargar playlists", Toast.LENGTH_SHORT).show()
            }
    }
}
