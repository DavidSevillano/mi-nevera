package com.burixer85.minevera.image.domain

interface ImageSearch {
    /** Photo URLs for [query], best first; empty when nothing matches or the network is unavailable. */
    suspend fun search(query: String): List<String>
}
