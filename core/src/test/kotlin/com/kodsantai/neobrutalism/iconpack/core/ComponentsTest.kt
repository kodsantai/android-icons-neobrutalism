package com.kodsantai.neobrutalism.iconpack.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComponentsTest {
    private val index = ComponentIndex.parse(
        sequenceOf("com.a\t.Main\t3", "com.b\tcom.other.Main\t4", "com.c\t.Main\tx", "junk", "\t.Main\t1", "com.d\t\t1"),
    )

    @Test fun `expands the class shorthand`() {
        assertEquals(3, index[Component("com.a", "com.a.Main")])
        assertEquals(3, index[Component.of("com.a", ".Main")])
        assertEquals(4, index[Component("com.b", "com.other.Main")])
    }

    @Test fun `only exact components match`() {
        assertNull(index[Component("com.a", "com.a.Other")])
        assertNull(index[Component("com.a", "com.a.main")])
        assertNull(index[Component("com.a.beta", "com.a.Main")])
    }

    @Test fun `skips malformed rows`() {
        assertNull(index[Component("com.c", "com.c.Main")])
        assertNull(index[Component("com.d", "")])
    }

    @Test fun `coverage`() {
        assertEquals(0, Coverage(0, 0).percent)
        assertEquals(99, Coverage(199, 200).percent)
        assertEquals(100, Coverage(5, 5).percent)
        assertEquals(1, Coverage(199, 200).missing)
    }
}
