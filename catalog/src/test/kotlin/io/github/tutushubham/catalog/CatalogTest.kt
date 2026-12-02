package io.github.tutushubham.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogTest {
    @Test
    fun entriesAreUnique() {
        assertEquals(catalogEntries.size, catalogEntries.map { it.id }.toSet().size)
    }
}
