package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface ChurchDeskRoute {
  @Serializable data object Dashboard : ChurchDeskRoute
  @Serializable data class Members(val openAdd: Boolean = false) : ChurchDeskRoute
  @Serializable data class Attendance(val openAdd: Boolean = false) : ChurchDeskRoute
  @Serializable data class Finance(val openIncome: Boolean = false, val openExpense: Boolean = false) : ChurchDeskRoute
  @Serializable data object MoreHub : ChurchDeskRoute
  @Serializable data class Departments(val openAddWorker: Boolean = false) : ChurchDeskRoute
  @Serializable data object FollowUps : ChurchDeskRoute
  @Serializable data class Events(val openAdd: Boolean = false) : ChurchDeskRoute
  @Serializable data object Inventory : ChurchDeskRoute
  @Serializable data object Reports : ChurchDeskRoute
  @Serializable data object Reminders : ChurchDeskRoute
  @Serializable data object GlobalSearch : ChurchDeskRoute
  @Serializable data object UsersAndRoles : ChurchDeskRoute
  @Serializable data object Settings : ChurchDeskRoute
}
