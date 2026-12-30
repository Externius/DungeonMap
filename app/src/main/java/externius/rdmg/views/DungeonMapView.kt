package externius.rdmg.views

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.collection.LruCache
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import externius.rdmg.R
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.MapTheme
import externius.rdmg.models.enums.Textures
import kotlin.math.abs
import kotlin.math.roundToLong

object BitmapCache {
    private const val BITMAP_CACHE_SIZE = 32
    private val cache = LruCache<Int, ImageBitmap>(BITMAP_CACHE_SIZE)

    @Volatile
    private var lastConfigHash: Int = 0

    @Synchronized
    fun getBitmap(context: Context?, resId: Int): ImageBitmap? {
        if (context == null || resId <= 0) return null
        val configHash = context.resources.configuration.hashCode()
        if (lastConfigHash != 0 && lastConfigHash != configHash) {
            clear()
        }
        lastConfigHash = configHash
        cache[resId]?.let { return it }

        val bitmap = try {
            BitmapFactory.decodeResource(context.resources, resId)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
        bitmap?.let { cache.put(resId, it) }
        return bitmap
    }

    @Synchronized
    fun clear() {
        cache.evictAll()
        lastConfigHash = 0
    }
}

class DungeonMapView(context: Context? = null) {

    val context: Context? = context?.applicationContext

    private var marble: ImageBitmap? = null
    private var corridor: ImageBitmap? = null
    private var door: ImageBitmap? = null
    private var doorLocked: ImageBitmap? = null
    private var doorTrapped: ImageBitmap? = null
    private var room: ImageBitmap? = null
    private var entry: ImageBitmap? = null
    private var trap: ImageBitmap? = null
    private var roamingMonster: ImageBitmap? = null
    private var ncDoor: ImageBitmap? = null
    private var ncDoorLocked: ImageBitmap? = null
    private var ncDoorTrapped: ImageBitmap? = null
    private var roomEdge: ImageBitmap? = null

    private var cachedTextStyle: TextStyle? = null
    private var cachedTextStyleDungeonSize: Int = -1
    private var cachedDensity: Float = -1f

    private var cachedFontFamilyResolver: FontFamily.Resolver? = null
    private var fallbackTextMeasurer: TextMeasurer? = null
    private var cachedTextMeasurerDensity: Float = -1f
    private var cachedTextMeasurerLayoutDirection: LayoutDirection? = null

    var dungeonTiles: List<List<DungeonTile>>? by mutableStateOf(null)
    private var rawDungeonTiles: Any? = null
    private var lastHasCorridor: Boolean = true

    var roomDescription: List<RoomDescription> by mutableStateOf(emptyList())
    var trapDescription: List<TrapDescription> by mutableStateOf(emptyList())
    var roamingMonsterDescription: List<RoamingMonsterDescription> by mutableStateOf(emptyList())

    var dungeonWidth: Int by mutableIntStateOf(0)
    var dungeonHeight: Int by mutableIntStateOf(0)
    var dungeonSize: Int by mutableIntStateOf(0)
    private val _theme = mutableStateOf<String?>(null)
    var theme: String?
        get() = _theme.value
        set(value) {
            if (_theme.value != value) {
                _theme.value = value
                ensureBitmapsLoaded()
            }
        }

    var scale: Float by mutableFloatStateOf(1f)
    var offset: Offset by mutableStateOf(Offset.Zero)
    var onTileTap: ((x: Float, y: Float, isLongPress: Boolean) -> Unit)? = null

    fun onSizeChanged(w: Int, h: Int) {
        if (w > 0 && h > 0) {
            dungeonWidth = w
            dungeonHeight = h
            dungeonTiles?.let { tiles ->
                resize(tiles)
            }
            val maxOffsetX = ((w * (scale - 1f)) / 2f).coerceAtLeast(0f)
            val maxOffsetY = ((h * (scale - 1f)) / 2f).coerceAtLeast(0f)
            offset = Offset(
                offset.x.coerceIn(-maxOffsetX, maxOffsetX),
                offset.y.coerceIn(-maxOffsetY, maxOffsetY),
            )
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

    fun updateDescriptions(
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>,
        roamingMonsterDescription: List<RoamingMonsterDescription>,
    ) {
        this.roomDescription = roomDescription
        this.trapDescription = trapDescription
        this.roamingMonsterDescription = roamingMonsterDescription
    }

    fun loadDungeon(
        dungeonTiles: List<List<DungeonTile>>,
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>,
        hasCorridor: Boolean,
        roamingMonsterDescription: List<RoamingMonsterDescription>,
    ) {
        val isNewDungeon = this.rawDungeonTiles !== dungeonTiles
        this.rawDungeonTiles = dungeonTiles
        loadDungeonInternal(
            dungeonTiles,
            roomDescription,
            trapDescription,
            hasCorridor,
            roamingMonsterDescription,
            resetTransform = isNewDungeon,
        )
    }

    private fun loadDungeonInternal(
        dungeonTiles: List<List<DungeonTile>>,
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>,
        hasCorridor: Boolean,
        roamingMonsterDescription: List<RoamingMonsterDescription>,
        resetTransform: Boolean,
    ) {
        if (resetTransform) {
            scale = 1f
            offset = Offset.Zero
        }
        this.dungeonTiles = dungeonTiles
        this.roomDescription = roomDescription
        this.trapDescription = trapDescription
        this.roamingMonsterDescription = roamingMonsterDescription
        this.lastHasCorridor = hasCorridor

        resize(dungeonTiles)
        setBitmaps(hasCorridor)
    }

    private fun resize(dungeonTiles: List<List<DungeonTile>>) {
        val size = dungeonTiles.size - 2
        if (size > 0) {
            dungeonSize = size
            if (dungeonWidth > 0 && dungeonHeight > 0) {
                for (i in 1 until dungeonTiles.size - 1) {
                    val tileY = ((i - 1) * dungeonHeight) / size
                    val tileHeight = (i * dungeonHeight) / size - tileY
                    for (j in 1 until dungeonTiles[i].size - 1) {
                        val tileX = ((j - 1) * dungeonWidth) / size
                        val tileWidth = (j * dungeonWidth) / size - tileX
                        val tile = dungeonTiles[i][j]
                        tile.x = tileX
                        tile.y = tileY
                        tile.width = tileWidth
                        tile.height = tileHeight
                    }
                }
            }
        }
    }

    fun ensureBitmapsLoaded(contextOverride: Context? = null) {
        val ctx = contextOverride?.applicationContext ?: this.context ?: return
        setBitmaps(lastHasCorridor, ctx)
    }

    private fun setBitmaps(hasCorridor: Boolean, contextOverride: Context? = null) {
        val ctx = contextOverride?.applicationContext ?: this.context
        if (ctx == null) return

        corridor = BitmapCache.getBitmap(ctx, R.drawable.corridor_dark)
        door = BitmapCache.getBitmap(ctx, R.drawable.door_dark)
        doorLocked = BitmapCache.getBitmap(ctx, R.drawable.door_locked_dark)
        doorTrapped = BitmapCache.getBitmap(ctx, R.drawable.door_trapped_dark)
        trap = BitmapCache.getBitmap(ctx, R.drawable.trap_dark)
        roamingMonster = BitmapCache.getBitmap(ctx, R.drawable.monster_dark)
        entry = BitmapCache.getBitmap(ctx, R.drawable.entry_dark)
        when (MapTheme.fromString(theme)) {
            MapTheme.Light -> setTheme(
                ctx, hasCorridor, R.drawable.marble_light, R.drawable.room_edge_light,
                R.drawable.room_light, R.drawable.nc_door_light, R.drawable.nc_door_locked_light,
                R.drawable.nc_door_trapped_light,
            )

            MapTheme.Minimal -> setTheme(
                ctx, hasCorridor, R.drawable.marble_white, R.drawable.marble_white,
                R.drawable.room_white, R.drawable.nc_door_white, R.drawable.nc_door_locked_white,
                R.drawable.nc_door_trapped_white,
            )

            MapTheme.Dark -> setTheme(
                ctx, hasCorridor, R.drawable.marble_dark, R.drawable.room_edge_dark,
                R.drawable.room_dark, R.drawable.nc_door_dark, R.drawable.nc_door_locked_dark,
                R.drawable.nc_door_trapped_dark,
            )
        }
    }

    private fun setTheme(
        ctx: Context,
        hasCorridor: Boolean,
        marbleID: Int,
        roomEdgeID: Int,
        roomID: Int,
        ncDoorID: Int,
        ncDoorLockedID: Int,
        ncDoorTrappedID: Int
    ) {
        roomEdge = if (hasCorridor) {
            BitmapCache.getBitmap(ctx, marbleID)
        } else {
            BitmapCache.getBitmap(ctx, roomEdgeID)
        }
        marble = BitmapCache.getBitmap(ctx, marbleID)
        room = BitmapCache.getBitmap(ctx, roomID)
        ncDoor = BitmapCache.getBitmap(ctx, ncDoorID)
        ncDoorLocked = BitmapCache.getBitmap(ctx, ncDoorLockedID)
        ncDoorTrapped = BitmapCache.getBitmap(ctx, ncDoorTrappedID)
    }

    private fun getFontSize(dungeonSize: Int, contextOverride: Context? = null): Int {
        val res = (contextOverride?.applicationContext ?: this.context)?.resources
        if (res != null) {
            return if (dungeonSize <= 15) {
                res.getDimensionPixelSize(R.dimen.drawTextSmallFontSize)
            } else if (dungeonSize <= 20) {
                res.getDimensionPixelSize(R.dimen.drawTextMediumFontSize)
            } else {
                res.getDimensionPixelSize(R.dimen.drawTextLargeFontSize)
            }
        }
        return if (dungeonSize <= 15) 12 else if (dungeonSize <= 20) 14 else 16
    }

    fun drawTiles(canvas: Canvas) {
        val composeCanvas = androidx.compose.ui.graphics.Canvas(canvas)
        val canvasDrawScope = CanvasDrawScope()
        val w = dungeonWidth.toFloat().takeIf { it > 0f } ?: DEFAULT_CANVAS_SIZE
        val h = dungeonHeight.toFloat().takeIf { it > 0f } ?: DEFAULT_CANVAS_SIZE
        canvasDrawScope.draw(
            density = Density(1f),
            layoutDirection = LayoutDirection.Ltr,
            canvas = composeCanvas,
            size = Size(w, h)
        ) {
            drawTiles(this)
        }
    }

    fun drawTiles(drawScope: DrawScope, textMeasurer: TextMeasurer? = null) {
        _theme.value // Observe theme state changes for Compose Canvas redraws
        val tiles = dungeonTiles ?: return
        val fontSizePx = getFontSize(dungeonSize).toFloat()
        val currentDensity = drawScope.density
        val textStyle = if (cachedTextStyle != null &&
            cachedTextStyleDungeonSize == dungeonSize &&
            cachedDensity == currentDensity
        ) {
            cachedTextStyle!!
        } else {
            val fontSizeSp = with(drawScope) { fontSizePx.toSp() }
            val style = TextStyle(
                fontSize = fontSizeSp,
                color = Color.Black
            )
            cachedTextStyle = style
            cachedTextStyleDungeonSize = dungeonSize
            cachedDensity = currentDensity
            style
        }
        val effectiveTextMeasurer = textMeasurer ?: createTextMeasurer(drawScope)

        for (i in 1 until tiles.size - 1) {
            for (j in 1 until tiles[i].size - 1) {
                val tile = tiles[i][j]
                when (tile.texture) {
                    Textures.ROOM_EDGE -> {
                        roomEdge?.let { drawTileBitmap(drawScope, it, tile) }
                    }

                    Textures.MARBLE -> {
                        marble?.let { drawTileBitmap(drawScope, it, tile) }
                    }

                    Textures.CORRIDOR -> {
                        corridor?.let { drawTileBitmap(drawScope, it, tile) }
                    }

                    Textures.DOOR -> {
                        door?.let { drawTileBitmap(drawScope, it, tile, getDegree(i, j)) }
                    }

                    Textures.DOOR_LOCKED -> {
                        doorLocked?.let { drawTileBitmap(drawScope, it, tile, getDegree(i, j)) }
                    }

                    Textures.DOOR_TRAPPED -> {
                        doorTrapped?.let { drawTileBitmap(drawScope, it, tile, getDegree(i, j)) }
                    }

                    Textures.ROOM -> {
                        room?.let { drawTileBitmap(drawScope, it, tile) }
                        drawTileText(
                            drawScope = drawScope,
                            text = tile.description ?: EMPTY_STRING,
                            x = (tile.x + tile.width * 0.1).roundToLong().toFloat(),
                            y = (tile.y + tile.height * 0.65).roundToLong().toFloat(),
                            textStyle = textStyle,
                            textMeasurer = effectiveTextMeasurer
                        )
                    }

                    Textures.ENTRY -> {
                        entry?.let { drawTileBitmap(drawScope, it, tile) }
                    }

                    Textures.TRAP -> {
                        trap?.let { drawTileBitmap(drawScope, it, tile) }
                        drawTileText(
                            drawScope = drawScope,
                            text = tile.description ?: EMPTY_STRING,
                            x = (tile.x + tile.width * 0.1).roundToLong().toFloat(),
                            y = (tile.y + tile.height * 0.5).roundToLong().toFloat(),
                            textStyle = textStyle,
                            textMeasurer = effectiveTextMeasurer
                        )
                    }

                    Textures.ROAMING_MONSTER -> {
                        roamingMonster?.let { drawTileBitmap(drawScope, it, tile) }
                        drawTileText(
                            drawScope = drawScope,
                            text = tile.description ?: EMPTY_STRING,
                            x = (tile.x + tile.width * 0.1).roundToLong().toFloat(),
                            y = (tile.y + tile.height * 0.4).roundToLong().toFloat(),
                            textStyle = textStyle,
                            textMeasurer = effectiveTextMeasurer
                        )
                    }

                    Textures.NO_CORRIDOR_DOOR -> {
                        ncDoor?.let { drawTileBitmap(drawScope, it, tile, getDegree(i, j)) }
                    }

                    Textures.NO_CORRIDOR_DOOR_LOCKED -> {
                        ncDoorLocked?.let { drawTileBitmap(drawScope, it, tile, getDegree(i, j)) }
                    }

                    Textures.NO_CORRIDOR_DOOR_TRAPPED -> {
                        ncDoorTrapped?.let { drawTileBitmap(drawScope, it, tile, getDegree(i, j)) }
                    }

                    else -> {}
                }
            }
        }
    }

    private fun createTextMeasurer(drawScope: DrawScope): TextMeasurer? {
        val ctx = context ?: return null
        val currentDensity = drawScope.density
        val currentLayoutDirection = drawScope.layoutDirection

        if (fallbackTextMeasurer != null &&
            cachedTextMeasurerDensity == currentDensity &&
            cachedTextMeasurerLayoutDirection == currentLayoutDirection
        ) {
            return fallbackTextMeasurer
        }

        val resolver = cachedFontFamilyResolver ?: createFontFamilyResolver(ctx).also {
            cachedFontFamilyResolver = it
        }
        val measurer = TextMeasurer(
            defaultFontFamilyResolver = resolver,
            defaultLocaleList = LocaleList(Locale(DEFAULT_LOCALE_LANGUAGE)),
            defaultDensity = drawScope,
            defaultLayoutDirection = currentLayoutDirection
        )
        fallbackTextMeasurer = measurer
        cachedTextMeasurerDensity = currentDensity
        cachedTextMeasurerLayoutDirection = currentLayoutDirection
        return measurer
    }

    private fun drawTileBitmap(
        drawScope: DrawScope,
        bitmap: ImageBitmap,
        tile: DungeonTile,
        degree: Int = 0
    ) {
        if (tile.width <= 0 || tile.height <= 0) return
        val dstOffset = IntOffset(tile.x, tile.y)
        val dstSize = IntSize(tile.width, tile.height)
        if (degree != 0) {
            val pivot = Offset(tile.x + tile.width / 2f, tile.y + tile.height / 2f)
            drawScope.rotate(degrees = degree.toFloat(), pivot = pivot) {
                drawImage(
                    image = bitmap,
                    dstOffset = dstOffset,
                    dstSize = dstSize
                )
            }
        } else {
            drawScope.drawImage(
                image = bitmap,
                dstOffset = dstOffset,
                dstSize = dstSize
            )
        }
    }

    private fun drawTileText(
        drawScope: DrawScope,
        text: String,
        x: Float,
        y: Float,
        textStyle: TextStyle,
        textMeasurer: TextMeasurer?
    ) {
        if (text.isEmpty() || textMeasurer == null) return
        val layoutResult = textMeasurer.measure(text = text, style = textStyle)
        drawScope.drawText(
            textLayoutResult = layoutResult,
            topLeft = Offset(x, y - layoutResult.firstBaseline)
        )
    }

    private fun getDegree(i: Int, j: Int): Int {
        val tiles = dungeonTiles ?: return 0
        if (tiles[i][j - 1].texture == Textures.ROOM) return -90
        if (tiles[i][j + 1].texture == Textures.ROOM) return 90
        if (tiles[i + 1][j].texture == Textures.ROOM) return 180
        return 0
    }

    companion object {
        const val DEFAULT_CANVAS_SIZE = 1000f
        private const val DEFAULT_LOCALE_LANGUAGE = "en"
        private const val EMPTY_STRING = ""
    }
}

@Composable
fun rememberDungeonMapState(
    context: Context = LocalContext.current
): DungeonMapView {
    val appContext = remember(context) { context.applicationContext }
    return remember(appContext) { DungeonMapView(appContext) }
}

@Composable
fun DungeonMapViewCanvas(
    dungeonMapView: DungeonMapView,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    SideEffect {
        dungeonMapView.ensureBitmapsLoaded(context)
    }

    fun updateTransform(zoomChange: Float, panChange: Offset) {
        val newScale = (dungeonMapView.scale * zoomChange).coerceIn(1f, 5f)
        val w = dungeonMapView.dungeonWidth.toFloat().takeIf { it > 0f }
            ?: DungeonMapView.DEFAULT_CANVAS_SIZE
        val h = dungeonMapView.dungeonHeight.toFloat().takeIf { it > 0f }
            ?: DungeonMapView.DEFAULT_CANVAS_SIZE
        val maxOffsetX = ((w * (newScale - 1f)) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((h * (newScale - 1f)) / 2f).coerceAtLeast(0f)
        val newOffsetX = (dungeonMapView.offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
        val newOffsetY = (dungeonMapView.offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
        dungeonMapView.scale = newScale
        dungeonMapView.offset = Offset(newOffsetX, newOffsetY)
    }

    val textMeasurer = rememberTextMeasurer()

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
                                val isZoomedIn = dungeonMapView.scale > 1.01f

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
                .graphicsLayer {
                    scaleX = dungeonMapView.scale
                    scaleY = dungeonMapView.scale
                    translationX = dungeonMapView.offset.x
                    translationY = dungeonMapView.offset.y
                }
        ) {
            dungeonMapView.drawTiles(this, textMeasurer)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DungeonMapViewCanvasPreview() {
    val mapView = rememberDungeonMapState()
    DungeonMapViewCanvas(dungeonMapView = mapView)
}
