package com.burixer85.minevera.image.presentation

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.image.data.LocalImageStore
import com.burixer85.minevera.image.domain.ImageSearch
import com.burixer85.minevera.testing.MainDispatcherRule
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImagePickerViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val search = object : ImageSearch {
        val queries = mutableListOf<String>()
        override suspend fun search(query: String): List<String> {
            queries += query
            return if (query == "Leche entera") listOf("https://off/a.jpg", "https://off/b.jpg") else emptyList()
        }
    }

    private fun viewModel() = ImagePickerViewModel(search, LocalImageStore(ApplicationProvider.getApplicationContext()))

    @Test
    fun `opening the picker looks for photos of the product`() = runTest {
        val vm = viewModel()

        vm.open("Leche entera")

        assertEquals("Leche entera", vm.state.value.query)
        assertEquals(listOf("https://off/a.jpg", "https://off/b.jpg"), vm.state.value.photos)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun `the search can be changed by hand`() = runTest {
        val vm = viewModel()
        vm.open("Leche entera")

        vm.onQueryChange("leche de cabra")
        vm.search()

        assertEquals(listOf("Leche entera", "leche de cabra"), search.queries)
        assertTrue(vm.state.value.photos.isEmpty())
        assertTrue(vm.state.value.nothingFound)
    }

    @Test
    fun `typing alone does not search`() = runTest {
        val vm = viewModel()
        vm.open("Leche entera")

        vm.onQueryChange("leche de cab")

        assertEquals(listOf("Leche entera"), search.queries)
    }
}
