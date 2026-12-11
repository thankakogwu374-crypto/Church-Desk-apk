package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.navigation.ChurchDeskRoot
import com.example.ui.theme.ChurchDeskTheme
import com.example.ui.viewmodel.ChurchDeskViewModelFactory
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.MinistryViewModel
import com.example.ui.viewmodel.OperationsViewModel

class MainActivity : FragmentActivity() {
  private lateinit var app: ChurchDeskApp

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    app = application as ChurchDeskApp
    enableEdgeToEdge()

    val factory = ChurchDeskViewModelFactory(app.container)

    setContent {
      val mainViewModel: MainViewModel = viewModel(factory = factory)
      val ministryViewModel: MinistryViewModel = viewModel(factory = factory)
      val operationsViewModel: OperationsViewModel = viewModel(factory = factory)
      val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()

      ChurchDeskTheme(themeMode = themeMode) {
        ChurchDeskRoot(
          mainViewModel = mainViewModel,
          ministryViewModel = ministryViewModel,
          operationsViewModel = operationsViewModel,
        )
      }
    }
  }

  override fun onUserInteraction() {
    super.onUserInteraction()
    if (::app.isInitialized) {
      app.container.sessionManager.recordInteraction()
    }
  }
}
