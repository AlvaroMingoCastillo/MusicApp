package com.example.kotlinsoundshare

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.util.Log
import android.webkit.URLUtil
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException

class ReproductorActivity : AppCompatActivity() {

    private var mediaPlayer: MediaPlayer? = null
    private val handler = Handler()

    private lateinit var txtInicio: TextView
    private lateinit var txtFin: TextView
    private lateinit var txtNombre: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var imageView: ImageView
    private lateinit var btnPlay: ImageButton
    private lateinit var btnNext: ImageButton
    private lateinit var btnPrev: ImageButton
    private lateinit var btnFwd: ImageButton
    private lateinit var btnRew: ImageButton
    private lateinit var btnBorrar: ImageButton

    private var canciones: List<Song> = emptyList()
    private var posicionActual = 0
    private var isPlaying = false
    private var isPrepared = false
    private lateinit var playlistId: String

    private val defaultImageUrl = "https://firebasestorage.googleapis.com/v0/b/YOUR_PROJECT.appspot.com/o/default_cover.png?alt=media"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_reproductor)

        imageView = findViewById(R.id.imageView)
        txtNombre = findViewById(R.id.txtNombre)
        txtInicio = findViewById(R.id.txtInicio)
        txtFin = findViewById(R.id.txtFin)
        seekBar = findViewById(R.id.seekBar)
        btnPlay = findViewById(R.id.btnPlay)
        btnNext = findViewById(R.id.btnNext)
        btnPrev = findViewById(R.id.btnPrev)
        btnFwd = findViewById(R.id.btnFwd)
        btnRew = findViewById(R.id.btnRew)
        btnBorrar = findViewById(R.id.btnBorrarCancion)

        canciones = intent.getParcelableArrayListExtra("listaCanciones") ?: emptyList()
        posicionActual = intent.getIntExtra("posicion", 0)
        playlistId = intent.getStringExtra("playlistId") ?: ""

        checkUrlExiste(canciones[posicionActual].url)

        btnPlay.setOnClickListener {
            mediaPlayer?.let { mp ->
                if (!isPrepared) {
                    Toast.makeText(this, "La canción aún se está cargando...", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                if (isPlaying) {
                    mp.pause()
                    btnPlay.setImageResource(R.drawable.baseline_play_arrow_24)
                } else {
                    mp.start()
                    btnPlay.setImageResource(R.drawable.baseline_pause_24)
                    updateSeekBar()
                }
                isPlaying = !isPlaying
            }
        }

        btnNext.setOnClickListener {
            posicionActual = (posicionActual + 1) % canciones.size
            checkUrlExiste(canciones[posicionActual].url)
        }

        btnPrev.setOnClickListener {
            posicionActual = if (posicionActual > 0) posicionActual - 1 else canciones.size - 1
            checkUrlExiste(canciones[posicionActual].url)
        }

        btnFwd.setOnClickListener {
            mediaPlayer?.let {
                val nuevaPos = (it.currentPosition + 5000).coerceAtMost(it.duration)
                it.seekTo(nuevaPos)
            }
        }

        btnRew.setOnClickListener {
            mediaPlayer?.let {
                val nuevaPos = (it.currentPosition - 5000).coerceAtLeast(0)
                it.seekTo(nuevaPos)
            }
        }

        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) mediaPlayer?.seekTo(progress)
            }

            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        btnBorrar.setOnClickListener {
            mostrarDialogoBorrado()
        }
    }

    private fun checkUrlExiste(url: String) {
        if (!URLUtil.isValidUrl(url)) {
            Toast.makeText(this, "URL inválida", Toast.LENGTH_SHORT).show()
            return
        }

        val ref = FirebaseStorage.getInstance().getReferenceFromUrl(url)
        ref.metadata.addOnSuccessListener {
            reproducirCancionActual()
        }.addOnFailureListener {
            Toast.makeText(this, "La canción ya no existe", Toast.LENGTH_LONG).show()
        }
    }

    private fun reproducirCancionActual() {
        val song = canciones[posicionActual]
        txtNombre.text = song.nombre

        val urlImagen = song.imagenUrl.takeIf { it.isNotBlank() } ?: defaultImageUrl

        Glide.with(this)
            .load(urlImagen)
            .placeholder(R.drawable.albumcover)
            .into(imageView)

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer()
        isPrepared = false
        isPlaying = false
        btnPlay.setImageResource(R.drawable.baseline_play_arrow_24)

        try {
            mediaPlayer?.apply {
                setDataSource(song.url)
                setOnPreparedListener { mp ->
                    seekBar.max = mp.duration
                    txtFin.text = formatTime(mp.duration)
                    mp.start()
                    isPrepared = true
                    this@ReproductorActivity.isPlaying = true
                    btnPlay.setImageResource(R.drawable.baseline_pause_24)
                    updateSeekBar()
                }
                setOnErrorListener { _, what, extra ->
                    Toast.makeText(this@ReproductorActivity, "Error al reproducir", Toast.LENGTH_SHORT).show()
                    Log.e("MediaPlayer", "Error al reproducir: what=$what, extra=$extra")
                    release()
                    isPrepared = false
                    this@ReproductorActivity.isPlaying = false
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error al reproducir: ${e.message}", Toast.LENGTH_LONG).show()
            Log.e("MediaPlayer", "Excepción: ${e.message}", e)
        }
    }

    private fun mostrarDialogoBorrado() {
        AlertDialog.Builder(this)
            .setTitle("¿Borrar canción?")
            .setMessage("¿Seguro que quieres borrar esta canción de la playlist?")
            .setPositiveButton("Sí") { _, _ -> eliminarConTolerancia() }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun eliminarConTolerancia() {
        val song = canciones[posicionActual]
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        FirebaseStorage.getInstance().getReferenceFromUrl(song.url)
            .delete()
            .addOnSuccessListener { eliminarEnFirestore() }
            .addOnFailureListener { e ->
                if (e is StorageException && e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND) {
                    eliminarEnFirestore() // archivo ya no existe, aún así eliminamos de Firestore
                } else {
                    Toast.makeText(this, "Error al eliminar archivo", Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun eliminarEnFirestore() {
        val song = canciones[posicionActual]
        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return

        if (song.imagenUrl.isNotBlank() && song.imagenUrl != defaultImageUrl) {
            FirebaseStorage.getInstance().getReferenceFromUrl(song.imagenUrl)
                .delete() // no nos importa si falla
        }

        FirebaseFirestore.getInstance()
            .collection("users")
            .document(uid)
            .collection("playlists")
            .document(playlistId)
            .collection("canciones")
            .whereEqualTo("url", song.url)
            .get()
            .addOnSuccessListener { result ->
                for (doc in result) {
                    doc.reference.delete()
                }
                Toast.makeText(this, "Canción eliminada", Toast.LENGTH_SHORT).show()
                finish()
            }
    }

    private fun updateSeekBar() {
        mediaPlayer?.let {
            seekBar.progress = it.currentPosition
            txtInicio.text = formatTime(it.currentPosition)
            if (it.isPlaying) {
                handler.postDelayed({ updateSeekBar() }, 1000)
            }
        }
    }

    private fun formatTime(ms: Int): String {
        val minutes = ms / 1000 / 60
        val seconds = (ms / 1000) % 60
        return String.format("%d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
    }
}

