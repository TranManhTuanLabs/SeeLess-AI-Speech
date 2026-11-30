package com.seeless.ai.speech.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainResultTest {

    @Test
    fun map_transformsOk() {
        val r = DomainResult.Ok(2).map { it * 3 }
        assertEquals(6, r.getOrNull())
    }

    @Test
    fun map_preservesErr() {
        val err = DomainError.EmptyText()
        val r: DomainResult<Int> = DomainResult.Err(err)
        assertTrue(r.map { it + 1 }.isErr)
        assertEquals(err, r.errorOrNull())
        assertNull(r.getOrNull())
    }
}
