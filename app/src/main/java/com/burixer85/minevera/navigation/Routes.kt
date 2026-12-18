package com.burixer85.minevera.navigation

import kotlinx.serialization.Serializable

@Serializable data object HomeRoute

@Serializable data class DetailRoute(val id: Long)

@Serializable data object ScanRoute

@Serializable data object ReviewRoute

@Serializable data object DoneRoute

@Serializable data object ShoppingListRoute
