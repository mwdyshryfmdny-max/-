package com.example.ui.state

enum class MainTab(val route: String, val label: String) {
    HOME("home", "الرئيسية"),
    TASKS("tasks", "المهام"),
    COMPETITION("competition", "المنافسة"),
    MESSAGES("messages", "الرسائل"),
    ACCOUNT("account", "حسابي"),
}

sealed interface SubRoute {
    data object MyRooms : SubRoute
    data object CreateRoom : SubRoute
    data object JoinRoom : SubRoute
    data class RoomDetails(val roomId: String) : SubRoute
    data object Achievements : SubRoute
    data object Statistics : SubRoute
    data object Settings : SubRoute
    data object Notifications : SubRoute
    data object SuperAdmin : SubRoute
}
