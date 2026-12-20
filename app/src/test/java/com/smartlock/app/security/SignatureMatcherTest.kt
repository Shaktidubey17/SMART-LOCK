package com.smartlock.app.security

import com.smartlock.app.security.SignatureMatcher.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class SignatureMatcherTest {

    /** A wavy stroke drawn at a given scale and offset, mimicking the same signature drawn twice. */
    private fun wave(scale: Float = 1f, dx: Float = 0f, dy: Float = 0f, jitter: Float = 0f): List<Point> {
        return (0..80).map { i ->
            val t = i / 80f
            val x = (50 + 300 * t) * scale + dx + jitter * sin(i * 1.7).toFloat()
            val y = (200 + 90 * sin(t * 6.28f * 1.5f)) * scale + dy + jitter * cos(i * 1.3).toFloat()
            Point(x, y)
        }
    }

    private fun template(vararg strokes: List<Point>): SignatureMatcher.Template {
        val built = SignatureMatcher.buildTemplate(strokes.toList())
        assertNotNull("template should build from valid strokes", built)
        return built!!
    }

    @Test
    fun sameSignatureAtDifferentScaleAndPositionMatches() {
        val a = template(wave())
        val b = template(wave(scale = 1.6f, dx = 120f, dy = -40f))
        val result = SignatureMatcher.compare(a, b, SignatureMatcher.toleranceFromSlider(0.5f))
        assertTrue("distance=${result.distance}", result.accepted)
    }

    @Test
    fun slightlyShakyCopyStillMatchesAtBalancedTolerance() {
        val a = template(wave())
        val b = template(wave(jitter = 2f))
        val result = SignatureMatcher.compare(a, b, SignatureMatcher.toleranceFromSlider(0.5f))
        assertTrue("distance=${result.distance}", result.accepted)
    }

    @Test
    fun differentShapeIsRejected() {
        val a = template(wave())
        // A vertical zig-zag with two strokes is clearly a different signature.
        val other = template(
            List(40) { Point(200f, 40f + it * 8f) },
            List(40) { Point(260f + (it % 2) * 40f, 40f + it * 8f) }
        )
        val result = SignatureMatcher.compare(a, other, SignatureMatcher.toleranceFromSlider(0.2f))
        assertFalse("distance=${result.distance}", result.accepted)
    }

    @Test
    fun differentStrokeCountIsRejected() {
        val one = template(wave())
        val two = template(wave().take(40), wave().drop(40))
        val result = SignatureMatcher.compare(one, two, SignatureMatcher.toleranceFromSlider(1f))
        assertFalse(result.accepted)
    }

    @Test
    fun tinyScribbleIsNotATemplate() {
        val dot = listOf(Point(10f, 10f), Point(11f, 11f))
        assertNull(SignatureMatcher.buildTemplate(listOf(dot)))
    }

    @Test
    fun encodeAndDecodeRoundTrip() {
        val original = template(wave())
        val decoded = SignatureMatcher.decode(SignatureMatcher.encode(original))
        assertNotNull(decoded)
        val result = SignatureMatcher.compare(original, decoded!!, 0.001f)
        assertTrue("distance=${result.distance}", result.accepted)
    }

    @Test
    fun malformedTextDecodesToNull() {
        assertNull(SignatureMatcher.decode("garbage"))
        assertNull(SignatureMatcher.decode("v2;1.0;1,2"))
    }

    @Test
    fun toleranceSliderMapsIntoExpectedRange() {
        assertEquals(0.05f, SignatureMatcher.toleranceFromSlider(0f), 0.0001f)
        assertEquals(0.35f, SignatureMatcher.toleranceFromSlider(1f), 0.0001f)
        assertTrue(SignatureMatcher.toleranceFromSlider(0.2f) < SignatureMatcher.toleranceFromSlider(0.8f))
    }
}
