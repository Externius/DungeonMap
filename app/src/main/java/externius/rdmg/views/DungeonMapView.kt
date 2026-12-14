package externius.rdmg.views

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.abs
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.graphics.withRotation
import externius.rdmg.R
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.Textures
import kotlin.math.roundToLong

class DungeonMapView(val context: Context) {

    private var marble: Bitmap? = null
    private var corridor: Bitmap? = null
    private var door: Bitmap? = null
    private var doorLocked: Bitmap? = null
    private var doorTrapped: Bitmap? = null
    private var room: Bitmap? = null
    private var entry: Bitmap? = null
    private var trap: Bitmap? = null
    private var roamingMonster: Bitmap? = null
    private var ncDoor: Bitmap? = null
    private var ncDoorLocked: Bitmap? = null
    private var ncDoorTrapped: Bitmap? = null
    private var roomEdge: Bitmap? = null

    var dungeonTiles: Array<Array<DungeonTile>>? = null
    private val paint = Paint()
    private val srcRect = Rect()
    private val dstRect = Rect()

    var roomDescription: List<RoomDescription> = ArrayList()
    var trapDescription: List<TrapDescription> = ArrayList()
    var roamingMonsterDescription: List<RoamingMonsterDescription> = ArrayList()

    var dungeonWidth: Int = 0
    var dungeonHeight: Int = 0
    var dungeonSize: Int = 0
    var theme: String? = null

    var scale: Float = 1f
    var offset: Offset = Offset.Zero
    var onRenderTrigger: (() -> Unit)? = null
    var onTileTap: ((x: Float, y: Float, isLongPress: Boolean) -> Unit)? = null

    fun layout(left: Int, top: Int, right: Int, bottom: Int) {
        val w = right - left
        val h = bottom - top
        onSizeChanged(w, h)
    }

    fun onSizeChanged(w: Int, h: Int) {
        if ((w > 0) && (h > 0)) {
            dungeonWidth = w
            dungeonHeight = h
            dungeonTiles?.let { tiles ->
                resize(tiles)
            }
            onRenderTrigger?.invoke()
        }
    }

    fun convertTouchToCanvas(touchX: Float, touchY: Float): Offset {
        val cx = dungeonWidth / 2f
        val cy = dungeonHeight / 2f
        val currentScale = if (scale != 0f) scale else 1f
        val canvasX = (touchX - offset.x - cx) / currentScale + cx
        val canvasY = (touchY - offset.y - cy) / currentScale + cy
        return Offset(canvasX, canvasY)
    }

    fun invalidate() {
        onRenderTrigger?.invoke()
    }

    fun updateDescriptions(
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>,
        roamingMonsterDescription: List<RoamingMonsterDescription>,
    ) {
        this.roomDescription = roomDescription
        this.trapDescription = trapDescription
        this.roamingMonsterDescription = roamingMonsterDescription
        invalidate()
    }

    fun loadDungeon(
        dungeonTiles: List<List<DungeonTile>>,
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>,
        hasCorridor: Boolean,
        roamingMonsterDescription: List<RoamingMonsterDescription>
    ) {
        val array = dungeonTiles.map { it.toTypedArray() }.toTypedArray()
        loadDungeon(array, roomDescription, trapDescription, hasCorridor, roamingMonsterDescription)
    }

    fun loadDungeon(
        dungeonTiles: Array<Array<DungeonTile>>,
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>,
        hasCorridor: Boolean,
        roamingMonsterDescription: List<RoamingMonsterDescription>
    ) {
        scale = 1f
        offset = Offset.Zero
        this.dungeonTiles = dungeonTiles
        this.roomDescription = roomDescription
        this.trapDescription = trapDescription
        this.roamingMonsterDescription = roamingMonsterDescription

        resize(dungeonTiles)
        setBitmaps(hasCorridor)
        setPaint()
        invalidate()
    }

    private fun resize(dungeonTiles: Array<Array<DungeonTile>>) {
        val size = dungeonTiles.size - 2
        if (size > 0) {
            dungeonSize = size
            if (dungeonWidth > 0 && dungeonHeight > 0) {
                val imgSizeX = dungeonWidth / size
                val imgSizeY = dungeonHeight / size
                for (i in 1 until dungeonTiles.size - 1) {
                    for (j in 1 until dungeonTiles[i].size - 1) {
                        val tile = dungeonTiles[i][j]
                        tile.x = (j - 1) * imgSizeX
                        tile.y = (i - 1) * imgSizeY
                        tile.width = imgSizeX
                        tile.height = imgSizeY
                    }
                }
            }
        }
    }

    private fun setPaint() {
        paint.textSize = getFontSize(dungeonSize).toFloat()
    }

    fun recycle() {
        val bitmaps = listOf(
            marble, corridor, room, roomEdge, door, doorLocked, doorTrapped,
            ncDoor, ncDoorLocked, ncDoorTrapped, trap, roamingMonster, entry
        )
        for (b in bitmaps) {
            if (b != null && !b.isRecycled) {
                b.recycle()
            }
        }
        marble = null
        corridor = null
        room = null
        roomEdge = null
        door = null
        doorLocked = null
        doorTrapped = null
        ncDoor = null
        ncDoorLocked = null
        ncDoorTrapped = null
        trap = null
        roamingMonster = null
        entry = null
    }

    private fun setBitmaps(hasCorridor: Boolean) {
        recycle()
        val res = context.resources
        corridor = BitmapFactory.decodeResource(res, R.drawable.corridor_dark)
        door = BitmapFactory.decodeResource(res, R.drawable.door_dark)
        doorLocked = BitmapFactory.decodeResource(res, R.drawable.door_locked_dark)
        doorTrapped = BitmapFactory.decodeResource(res, R.drawable.door_trapped_dark)
        trap = BitmapFactory.decodeResource(res, R.drawable.trap_dark)
        roamingMonster = BitmapFactory.decodeResource(res, R.drawable.monster_dark)
        entry = BitmapFactory.decodeResource(res, R.drawable.entry_dark)
        when (theme) {
            "light" -> setTheme(
                hasCorridor, R.drawable.marble_light, R.drawable.room_edge_light,
                R.drawable.room_light, R.drawable.nc_door_light, R.drawable.nc_door_locked_light,
                R.drawable.nc_door_trapped_light
            )

            "minimal" -> setTheme(
                hasCorridor, R.drawable.marble_white, R.drawable.marble_white,
                R.drawable.room_white, R.drawable.nc_door_white, R.drawable.nc_door_locked_white,
                R.drawable.nc_door_trapped_white
            )

            else -> setTheme(
                hasCorridor, R.drawable.marble_dark, R.drawable.room_edge_dark,
                R.drawable.room_dark, R.drawable.nc_door_dark, R.drawable.nc_door_locked_dark,
                R.drawable.nc_door_trapped_dark
            )
        }
    }

    private fun setTheme(
        hasCorridor: Boolean,
        marbleID: Int,
        roomEdgeID: Int,
        roomID: Int,
        ncDoorID: Int,
        ncDoorLockedID: Int,
        ncDoorTrappedID: Int
    ) {
        val res = context.resources
        roomEdge = if (hasCorridor) {
            BitmapFactory.decodeResource(res, marbleID)
        } else {
            BitmapFactory.decodeResource(res, roomEdgeID)
        }
        marble = BitmapFactory.decodeResource(res, marbleID)
        room = BitmapFactory.decodeResource(res, roomID)
        ncDoor = BitmapFactory.decodeResource(res, ncDoorID)
        ncDoorLocked = BitmapFactory.decodeResource(res, ncDoorLockedID)
        ncDoorTrapped = BitmapFactory.decodeResource(res, ncDoorTrappedID)
    }

    private fun getFontSize(dungeonSize: Int): Int {
        val res = context.resources
        return if (dungeonSize <= 15) {
            res.getDimensionPixelSize(R.dimen.drawTextSmallFontSize)
        } else if (dungeonSize <= 20) {
            res.getDimensionPixelSize(R.dimen.drawTextMediumFontSize)
        } else {
            res.getDimensionPixelSize(R.dimen.drawTextLargeFontSize)
        }
    }

    fun drawTiles(canvas: Canvas) {
        val tiles = dungeonTiles ?: return
        for (i in 1 until tiles.size - 1) {
            for (j in 1 until tiles[i].size - 1) {
                val tile = tiles[i][j]
                when (tile.texture) {
                    Textures.ROOM_EDGE -> {
                        roomEdge?.let { drawTileBitmap(canvas, it, tile) }
                    }

                    Textures.MARBLE -> {
                        marble?.let { drawTileBitmap(canvas, it, tile) }
                    }

                    Textures.CORRIDOR -> {
                        corridor?.let { drawTileBitmap(canvas, it, tile) }
                    }

                    Textures.DOOR -> {
                        door?.let { drawTileBitmap(canvas, it, tile, getDegree(i, j)) }
                    }

                    Textures.DOOR_LOCKED -> {
                        doorLocked?.let { drawTileBitmap(canvas, it, tile, getDegree(i, j)) }
                    }

                    Textures.DOOR_TRAPPED -> {
                        doorTrapped?.let { drawTileBitmap(canvas, it, tile, getDegree(i, j)) }
                    }

                    Textures.ROOM -> {
                        room?.let { drawTileBitmap(canvas, it, tile) }
                        canvas.drawText(
                            tile.description ?: "",
                            (tile.x + tile.width * 0.1).roundToLong().toFloat(),
                            (tile.y + tile.height * 0.65).roundToLong().toFloat(),
                            paint
                        )
                    }

                    Textures.ENTRY -> {
                        entry?.let { drawTileBitmap(canvas, it, tile) }
                    }

                    Textures.TRAP -> {
                        trap?.let { drawTileBitmap(canvas, it, tile) }
                        canvas.drawText(
                            tile.description ?: "",
                            (tile.x + tile.width * 0.1).roundToLong().toFloat(),
                            (tile.y + tile.height * 0.5).roundToLong().toFloat(),
                            paint
                        )
                    }

                    Textures.ROAMING_MONSTER -> {
                        roamingMonster?.let { drawTileBitmap(canvas, it, tile) }
                        canvas.drawText(
                            tile.description ?: "",
                            (tile.x + tile.width * 0.1).roundToLong().toFloat(),
                            (tile.y + tile.height * 0.4).roundToLong().toFloat(),
                            paint
                        )
                    }

                    Textures.NO_CORRIDOR_DOOR -> {
                        ncDoor?.let { drawTileBitmap(canvas, it, tile, getDegree(i, j)) }
                    }

                    Textures.NO_CORRIDOR_DOOR_LOCKED -> {
                        ncDoorLocked?.let { drawTileBitmap(canvas, it, tile, getDegree(i, j)) }
                    }

                    Textures.NO_CORRIDOR_DOOR_TRAPPED -> {
                        ncDoorTrapped?.let { drawTileBitmap(canvas, it, tile, getDegree(i, j)) }
                    }

                    else -> {}
                }
            }
        }
    }

    private fun drawTileBitmap(canvas: Canvas, bitmap: Bitmap, tile: DungeonTile, degree: Int = 0) {
        if (tile.width <= 0 || tile.height <= 0)
            return
        srcRect.set(0, 0, bitmap.width, bitmap.height)
        dstRect.set(tile.x, tile.y, tile.x + tile.width, tile.y + tile.height)
        if (degree != 0) {
            canvas.withRotation(
                degree.toFloat(),
                tile.x + tile.width / 2f,
                tile.y + tile.height / 2f
            ) {
                drawBitmap(bitmap, srcRect, dstRect, null)
            }
        } else {
            canvas.drawBitmap(bitmap, srcRect, dstRect, null)
        }
    }

    private fun getDegree(i: Int, j: Int): Int {
        val tiles = dungeonTiles ?: return 0
        if (tiles[i][j - 1].texture == Textures.ROOM) {
            return -90
        }
        if (tiles[i][j + 1].texture == Textures.ROOM) {
            return 90
        }
        if (tiles[i + 1][j].texture == Textures.ROOM) {
            return 180
        }
        return 0
    }
}

@Composable
fun DungeonMapViewCanvas(
    dungeonMapView: DungeonMapView,
    modifier: Modifier = Modifier
) {
    var scale by remember(dungeonMapView) { mutableFloatStateOf(dungeonMapView.scale) }
    var offset by remember(dungeonMapView) { mutableStateOf(dungeonMapView.offset) }

    fun updateTransform(zoomChange: Float, panChange: Offset) {
        val newScale = (scale * zoomChange).coerceIn(1f, 5f)
        val w = dungeonMapView.dungeonWidth.toFloat().takeIf { it > 0f } ?: 1000f
        val h = dungeonMapView.dungeonHeight.toFloat().takeIf { it > 0f } ?: 1000f
        val maxOffsetX = ((w * (newScale - 1f)) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((h * (newScale - 1f)) / 2f).coerceAtLeast(0f)
        val newOffsetX = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
        val newOffsetY = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
        scale = newScale
        offset = Offset(newOffsetX, newOffsetY)
        dungeonMapView.scale = scale
        dungeonMapView.offset = offset
    }

    var renderState by remember { mutableIntStateOf(0) }

    DisposableEffect(dungeonMapView) {
        dungeonMapView.onRenderTrigger = {
            scale = dungeonMapView.scale
            offset = dungeonMapView.offset
            renderState++
        }
        onDispose {
            dungeonMapView.onRenderTrigger = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clipToBounds()
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0 &&
                    (size.width != dungeonMapView.dungeonWidth || size.height != dungeonMapView.dungeonHeight)
                ) {
                    dungeonMapView.onSizeChanged(size.width, size.height)
                }
            }
            .pointerInput(dungeonMapView) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var zoom = 1f
                    var pan = Offset.Zero
                    var pastTouchSlop = false
                    val touchSlop = viewConfiguration.touchSlop
                    var isTapCandidate = true
                    var isCanceled = false
                    val downPosition = down.position

                    val longPressResult =
                        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            var lastEvent: PointerEvent?
                            while (true) {
                                val event = awaitPointerEvent()
                                lastEvent = event
                                if (event.changes.any { it.isConsumed }) {
                                    isCanceled = true
                                    break
                                }
                                if (!event.changes.any { it.pressed }) {
                                    break
                                }

                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val pointerCount = event.changes.size

                                zoom *= zoomChange
                                pan += panChange

                                val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                val zoomMotion = abs(1f - zoom) * centroidSize
                                val panMotion = pan.getDistance()

                                if (zoomMotion > touchSlop || panMotion > touchSlop || pointerCount > 1) {
                                    pastTouchSlop = true
                                    isTapCandidate = false
                                    return@withTimeoutOrNull event
                                }
                            }
                            lastEvent
                        }

                    if (longPressResult == null) {
                        if (!isCanceled && isTapCandidate && !pastTouchSlop) {
                            dungeonMapView.onTileTap?.invoke(downPosition.x, downPosition.y, true)
                        }
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.any { it.isConsumed }) break
                            if (!event.changes.any { it.pressed }) break
                        }
                    } else {
                        if (!isCanceled && isTapCandidate && !pastTouchSlop) {
                            dungeonMapView.onTileTap?.invoke(downPosition.x, downPosition.y, false)
                        } else if (!isCanceled && pastTouchSlop) {
                            var currentEvent: PointerEvent = longPressResult
                            while (currentEvent.changes.any { it.pressed }) {
                                val zoomChange = currentEvent.calculateZoom()
                                val panChange = currentEvent.calculatePan()
                                val pointerCount = currentEvent.changes.size

                                val isZooming = zoomChange != 1f || pointerCount > 1
                                val isZoomedIn = scale > 1.01f

                                if (isZooming || isZoomedIn) {
                                    updateTransform(zoomChange, panChange)
                                    currentEvent.changes.forEach {
                                        if (it.positionChanged()) {
                                            it.consume()
                                        }
                                    }
                                }

                                val nextEvent = awaitPointerEvent()
                                if (nextEvent.changes.any { it.isConsumed }) break
                                currentEvent = nextEvent
                            }
                        }
                    }
                }
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
        ) {
            if (renderState >= 0) {
                dungeonMapView.drawTiles(drawContext.canvas.nativeCanvas)
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DungeonMapViewCanvasPreview() {
    val context = LocalContext.current
    val mapView = remember { DungeonMapView(context) }
    DungeonMapViewCanvas(dungeonMapView = mapView)
}
