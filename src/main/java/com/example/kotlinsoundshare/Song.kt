package com.example.kotlinsoundshare

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Song(
    val nombre: String = "",
    val cantante: String = "",
    val url: String = "",
    val imagenUrl: String = ""
) : Parcelable

