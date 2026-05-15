package com.example.mahilashaktiunnati

import android.app.Application
import com.example.mahilashaktiunnati.data.AppDatabase
import com.example.mahilashaktiunnati.data.ShgRepository

class MahilaShaktiApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val repository by lazy { ShgRepository(database) }
}
