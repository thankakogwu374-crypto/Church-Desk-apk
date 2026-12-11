package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.di.AppContainer

class ChurchDeskViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
  @Suppress("UNCHECKED_CAST")
  override fun <T : ViewModel> create(modelClass: Class<T>): T {
    return when {
      modelClass.isAssignableFrom(MainViewModel::class.java) -> MainViewModel(container) as T
      modelClass.isAssignableFrom(MinistryViewModel::class.java) -> MinistryViewModel(container) as T
      modelClass.isAssignableFrom(OperationsViewModel::class.java) -> OperationsViewModel(container) as T
      else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
  }
}
