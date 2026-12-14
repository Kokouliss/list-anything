package com.kokouliss.listanything.feature.lists

import com.google.common.truth.Truth.assertThat
import kotlin.random.Random
import org.junit.Test

class AgingTest {

    private val motes = Random(7).let { random -> List(50) { Mote(random) } }

    @Test
    fun theDustEndsItsLoopWhereItBegan() {
        motes.forEach { mote ->
            // A fall wraps from the foot of the row to its top, so the two ends are compared round that seam.
            val gap = (mote.fall(1f) - mote.fall(0f)).let { minOf(it.mod(1f), (-it).mod(1f)) }
            assertThat(gap).isLessThan(0.001f)
            assertThat(mote.sway(1f)).isWithin(0.001f).of(mote.sway(0f))
        }
    }

    @Test
    fun aSpeckIsOutOfSightWhereItAppearsAndWhereItLands() {
        motes.forEach { mote ->
            // The end of a fall, wherever in the loop that comes for this speck.
            val landing = (0..1_000).map { it / 1_000f }.maxBy { mote.fall(it) }
            assertThat(mote.fall(landing)).isAtLeast(0.99f)
            assertThat(mote.glow(landing)).isLessThan(0.05f)
            (0..100).forEach { assertThat(mote.glow(it / 100f)).isAtLeast(0f) }
        }
    }

    @Test
    fun anOlderItemHasMoreDustInTheAir() {
        assertThat(motesFor(0f)).isEqualTo(0)
        assertThat(motesFor(0.01f)).isEqualTo(1)
        assertThat(motesFor(0.5f)).isGreaterThan(motesFor(0.1f))
        assertThat(motesFor(1f)).isEqualTo(MAX_MOTES)
    }
}
