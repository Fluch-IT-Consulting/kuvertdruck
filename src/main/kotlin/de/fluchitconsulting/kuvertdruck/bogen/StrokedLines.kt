package de.fluchitconsulting.kuvertdruck.bogen

import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine
import org.apache.pdfbox.cos.COSName
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.graphics.image.PDImage
import java.awt.geom.Point2D

/**
 * Sammelt die gestrichenen Linien einer Seite in Seitenkoordinaten. Pfade, die gefüllt, nur als Clip benutzt oder
 * verworfen werden, gehören nicht dazu: Die Post rahmt jeden Arm einer Schnittmarke mit einem Clip aus Linien.
 */
internal class StrokedLines(page: PDPage) : PDFGraphicsStreamEngine(page) {
    val lines = mutableListOf<Line>()
    private val path = mutableListOf<Line>()
    private var current = Point2D.Float()
    private var start = Point2D.Float()

    override fun moveTo(x: Float, y: Float) {
        current = Point2D.Float(x, y)
        start = current
    }

    override fun lineTo(x: Float, y: Float) {
        path += Line(current.x.toDouble(), current.y.toDouble(), x.toDouble(), y.toDouble())
        current = Point2D.Float(x, y)
    }

    override fun curveTo(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        current = Point2D.Float(x3, y3)
    }

    override fun closePath() = lineTo(start.x, start.y)

    override fun appendRectangle(p0: Point2D, p1: Point2D, p2: Point2D, p3: Point2D) {
        current = Point2D.Float(p0.x.toFloat(), p0.y.toFloat())
        start = current
    }

    override fun getCurrentPoint(): Point2D = current

    override fun strokePath() {
        val ctm = graphicsState.currentTransformationMatrix
        val width = graphicsState.lineWidth * maxOf(ctm.scalingFactorX, ctm.scalingFactorY)
        lines += path.map { it.copy(width = width.toDouble()) }
        path.clear()
    }

    override fun fillPath(windingRule: Int) = path.clear()

    override fun fillAndStrokePath(windingRule: Int) = path.clear()

    override fun endPath() = path.clear()

    override fun clip(windingRule: Int) = Unit

    override fun drawImage(pdImage: PDImage) = Unit

    override fun shadingFill(shadingName: COSName) = Unit
}
