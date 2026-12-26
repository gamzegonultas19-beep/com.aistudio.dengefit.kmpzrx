package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.data.db.DengeDatabase
import com.example.data.repository.DengeRepository
import com.example.ui.navigation.DengeApp
import com.example.ui.theme.DengeTheme
import com.example.ui.viewmodel.DengeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = DengeDatabase.getInstance(applicationContext)
        val repository = DengeRepository(database)
        val viewModel = ViewModelProvider(this, DengeViewModel.Factory(repository))[DengeViewModel::class.java]

        setContent {
            DengeTheme {
                DengeApp(viewModel = viewModel)
            }
        }
    }
}
