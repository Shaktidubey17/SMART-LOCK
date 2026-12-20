package com.smartlock.app.security

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max

/**
 * Compares touch-drawn signatures using stroke data, never images.
 *
 * Pipeline:
 * 1. Each stroke (a list of touch points) is resampled to [POINTS_PER_STROKE] points spaced
 *    evenly along its path. This removes differences in touch sampling rate and speed.
 * 2. All strokes are normalised together: translated to the origin and scaled so the longest
 *    side of the combined bounding box is 1. The aspect ratio is kept, so shape is preserved.
 * 3. Two signatures are compared stroke by stroke in drawing order. The stroke count must match.
 *    The distance is the mean point-to-point Euclidean distance, plus a penalty for different
 *    aspect ratios (shape).
 * 4. The result is accepted when the distance is within the user's tolerance.
 *
 * Tolerance is a normalised distance: a smaller value is stricter. See [toleranceFromSlider].
 */
object SignatureMatcher {

    const val POINTS_PER_STROKE = 32
    /** Smallest allowed bounding-box diagonal, in input pixels, so a stray dot is not a signature. */
    const val MIN_DIAGONAL_PX = 40f
    /** The path must be at least this many times longer than the diagonal, so a jitter is rejected. */
    const val MIN_PATH_TO_DIAGONAL = 0.9f
    const val MIN_STROKES = 1

    data class Point(val x: Float, val y: Float)

    /** A normalised signature: each stroke has exactly [POINTS_PER_STROKE] points. */
    data class Template(val strokes: List<List<Point>>, val aspectRatio: Float)

    data class Result(val accepted: Boolean, val distance: Float, val tolerance: Float)

    /** Maps a slider value in 0.0..1.0 (strict..lenient) to a normalised distance tolerance. */
    fun toleranceFromSlider(slider: Float): Float {
        val s = slider.coerceIn(0f, 1f)
        return 0.05f + s * 0.30f // 0.05 (very strict) .. 0.35 (lenient)
    }

    /** Returns null if the raw input is too short to be a real signature. */
    fun buildTemplate(rawStrokes: List<List<Point>>): Template? {
        val usable = rawStrokes.filter { it.size >= 2 }
        if (usable.size < MIN_STROKES) return null

        val rawPoints = usable.flatten()
        val minX = rawPoints.minOf { it.x }
        val maxX = rawPoints.maxOf { it.x }
        val minY = rawPoints.minOf { it.y }
        val maxY = rawPoints.maxOf { it.y }
        val rawWidth = maxX - minX
        val rawHeight = maxY - minY
        val diagonal = hypot(rawWidth, rawHeight)
        if (diagonal < MIN_DIAGONAL_PX) return null

        val totalLength = usable.sumOf { stroke -> pathLength(stroke).toDouble() }.toFloat()
        if (totalLength < diagonal * MIN_PATH_TO_DIAGONAL) return null

        val resampled = usable.map { resample(it, POINTS_PER_STROKE) }
        val width = max(rawWidth, EPSILON)
        val height = max(rawHeight, EPSILON)
        val scale = 1f / max(width, height)

        val normalised = resampled.map { stroke ->
            stroke.map { p -> Point((p.x - minX) * scale, (p.y - minY) * scale) }
        }
        return Template(normalised, aspectRatio = width / height)
    }

    fun compare(template: Template, candidate: Template, tolerance: Float): Result {
        if (template.strokes.size != candidate.strokes.size) {
            return Result(false, Float.MAX_VALUE, tolerance)
        }

        var total = 0f
        var count = 0
        for ((a, b) in template.strokes.zip(candidate.strokes)) {
            for (i in a.indices) {
                total += distance(a[i], b[i])
                count++
            }
        }
        val pointDistance = if (count == 0) Float.MAX_VALUE else total / count

        // Shape penalty: differences in overall proportions (e.g. a tall vs wide signature).
        val ratioA = template.aspectRatio
        val ratioB = candidate.aspectRatio
        val shapePenalty = abs(ratioA - ratioB) / max(ratioA, ratioB) * 0.25f

        val distance = pointDistance + shapePenalty
        return Result(accepted = distance <= tolerance, distance = distance, tolerance = tolerance)
    }

    /** Serialises a template to text so it can be encrypted and stored. */
    fun encode(template: Template): String {
        val strokes = template.strokes.joinToString("|") { stroke ->
            stroke.joinToString(";") { p -> "${p.x},${p.y}" }
        }
        return "v1;${template.aspectRatio};$strokes"
    }

    /** Parses text produced by [encode]. Returns null if the data is malformed. */
    fun decode(text: String): Template? {
        return try {
            val parts = text.split(";", limit = 3)
            if (parts.size != 3 || parts[0] != "v1") return null
            val ratio = parts[1].toFloat()
            val strokes = parts[2].split("|").map { strokeText ->
                strokeText.split(";").map { pointText ->
                    val (x, y) = pointText.split(",")
                    Point(x.toFloat(), y.toFloat())
                }
            }
            Template(strokes, ratio)
        } catch (e: Exception) {
            null
        }
    }

    private fun pathLength(points: List<Point>): Float {
        var length = 0f
        for (i in 1 until points.size) length += distance(points[i - 1], points[i])
        return length
    }

    /** Resamples a path to [count] points evenly spaced by arc length. */
    private fun resample(points: List<Point>, count: Int): List<Point> {
        val total = pathLength(points)
        if (total <= EPSILON || points.size < 2) {
            return List(count) { points.first() }
        }
        val step = total / (count - 1)
        val out = ArrayList<Point>(count)
        out.add(points.first())
        var accumulated = 0f
        var prev = points[0]
        var idx = 1
        while (out.size < count - 1 && idx < points.size) {
            val curr = points[idx]
            val segment = distance(prev, curr)
            if (accumulated + segment >= step && segment > 0f) {
                val t = (step - accumulated) / segment
                val next = Point(prev.x + (curr.x - prev.x) * t, prev.y + (curr.y - prev.y) * t)
                out.add(next)
                prev = next
                accumulated = 0f
            } else {
                accumulated += segment
                prev = curr
                idx++
            }
        }
        while (out.size < count) out.add(points.last())
        return out
    }

    private fun distance(a: Point, b: Point): Float = hypot(a.x - b.x, a.y - b.y)

    private const val EPSILON = 1e-6f
}
