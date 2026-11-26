package org.miquella.open

import android.graphics.Path
import android.graphics.RectF
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File

data class StrokeGlyph(val paths: List<Path>, val bounds: RectF)
/** Read original MOE XML at runtime; no rewritten/converted stroke data is distributed. */
fun loadStrokes(file: File): StrokeGlyph {
    require(file.length() <= 2_000_000)
    val paths=mutableListOf<Path>();var outline=false;var path:Path?=null
    file.inputStream().use { input ->
        val parser=Xml.newPullParser();parser.setInput(input,"UTF-8")
        fun n(key:String):Float = parser.getAttributeValue(null,key).toFloat().also { require(it.isFinite() && kotlin.math.abs(it)<100000) }
        while(parser.eventType!=XmlPullParser.END_DOCUMENT) {
            if(parser.eventType==XmlPullParser.DOCDECL) error("DTD is not allowed")
            if(parser.eventType==XmlPullParser.START_TAG) {
                when(parser.name) {
                    "Outline" -> {outline=true;path=Path()}
                    "MoveTo" -> if(outline) path!!.moveTo(n("x"),n("y"))
                    "LineTo" -> if(outline) path!!.lineTo(n("x"),n("y"))
                    "QuadTo" -> if(outline) path!!.quadTo(n("x1"),n("y1"),n("x2"),n("y2"))
                    "CubicTo" -> if(outline) path!!.cubicTo(n("x1"),n("y1"),n("x2"),n("y2"),n("x3"),n("y3"))
                    "Close" -> if(outline) path!!.close()
                }
            } else if(parser.eventType==XmlPullParser.END_TAG && parser.name=="Outline") {
                path!!.close();paths+=path!!;outline=false;require(paths.size<=100)
            }
            parser.next()
        }
    }
    require(paths.isNotEmpty())
    val bounds=RectF();paths.forEach { val b=RectF();it.computeBounds(b,true);bounds.union(b) }
    require(bounds.width()>0 && bounds.height()>0)
    return StrokeGlyph(paths,bounds)
}
