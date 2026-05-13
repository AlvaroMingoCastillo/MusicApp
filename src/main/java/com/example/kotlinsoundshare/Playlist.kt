package com.example.kotlinsoundshare

data class Playlist(
    val nombre: String = "",
    val linkCompartir: String = "",
    var id: String = "" // <-- mutable para asignar después de leer de Firestore
)


