package com.rojasdev.apprecconproject.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CollectorAvatarTest {
    @Test fun storedKeysResolve() {
        assertEquals(CollectorAvatar.MALE, CollectorAvatar.fromKey("m"))
        assertEquals(CollectorAvatar.FEMALE, CollectorAvatar.fromKey("f"))
    }

    @Test fun missingOrUnknownIsNullWhateverTheName() {
        // "Luis" has no stored choice: nothing is guessed, the UI shows the initial.
        assertNull(CollectorAvatar.fromKey(null))
        assertNull(CollectorAvatar.fromKey("x"))
        assertNull(decodeCollectorAvatars("2:f")[7])
    }

    @Test fun mapRoundTrips() {
        val map = mapOf(1 to CollectorAvatar.MALE, 12 to CollectorAvatar.FEMALE)
        assertEquals("1:m,12:f", encodeCollectorAvatars(map))
        assertEquals(map, decodeCollectorAvatars("1:m,12:f"))
    }

    @Test fun badEntriesAreSkipped() {
        assertEquals(mapOf(3 to CollectorAvatar.FEMALE), decodeCollectorAvatars("x:m,3:f,4:z,5,"))
        assertEquals(emptyMap<Int, CollectorAvatar>(), decodeCollectorAvatars(null))
        assertEquals(emptyMap<Int, CollectorAvatar>(), decodeCollectorAvatars(""))
    }
}
