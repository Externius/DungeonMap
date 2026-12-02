package externius.rdmg.views

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.AbstractComposeView
import androidx.core.graphics.withRotation
import externius.rdmg.R
import externius.rdmg.core.Dungeon
import externius.rdmg.core.DungeonNoCorridor
import externius.rdmg.helpers.DungeonHelper
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.Textures
import externius.rdmg.models.enums.TreasureValue
import kotlin.math.roundToLong

class DungeonMapView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AbstractComposeView(context, attrs, defStyleAttr) {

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

    var dungeonHelper: DungeonHelper? = null
    var dungeonDifficultyEnum: DungeonDifficulty = DungeonDifficulty.Medium
    var treasureValueEnum: TreasureValue = TreasureValue.Standard
    var itemsRarityEnum: ItemRarity = ItemRarity.Rare

    var dungeonTiles: Array<Array<DungeonTile>>? = null
    private val paint = Paint()
    private val srcRect = Rect()
    private val dstRect = Rect()

    var roomDescription: List<RoomDescription> = ArrayList()
    var trapDescription: List<TrapDescription> = ArrayList()
    var roamingMonsterDescription: List<RoamingMonsterDescription> = ArrayList()

    var jsonMonster: String? = null
    var jsonTreasure: String? = null
    var dungeonWidth: Int = 0
    var dungeonHeight: Int = 0
    var dungeonSize: Int = 0
    var roomDensity: Int = 0
    var roomSizePercent: Int = 0
    var trapPercent: Int = 0
    var roamingPercent: Int = 0
    var partyLevel: Int = 0
    var hasCorridor: Boolean = false
    var hasDeadEnds: Boolean = false
    var partySize: Int = 0
    var monsterType: String? = null
    var theme: String? = null

    var scale: Float = 1f
    var offset: Offset = Offset.Zero
    var onRenderTrigger: (() -> Unit)? = null
    var onTileTap: ((x: Float, y: Float, isLongPress: Boolean) -> Unit)? = null

    @Composable
    override fun Content() {
        DungeonMapViewCanvas(dungeonMapView = this)
    }

    fun convertTouchToCanvas(touchX: Float, touchY: Float): Offset {
        val cx = width / 2f
        val cy = height / 2f
        val currentScale = if (scale != 0f) scale else 1f
        val canvasX = (touchX - offset.x - cx) / currentScale + cx
        val canvasY = (touchY - offset.y - cy) / currentScale + cy
        return Offset(canvasX, canvasY)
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
        onRenderTrigger?.invoke()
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

    fun generateDungeon() {
        scale = 1f
        offset = Offset.Zero
        val helper = dungeonHelper ?: DungeonHelper(
            kotlinx.serialization.json.Json {
                ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true
            },
            java.util.Random()
        )
        val params = helper.createParams(
            partyLevel = partyLevel,
            partySize = partySize,
            dungeonDifficulty = dungeonDifficultyEnum,
            treasureValue = treasureValueEnum,
            itemsRarity = itemsRarityEnum,
            monsterType = monsterType ?: "",
            jsonMonster = jsonMonster ?: "",
            jsonTreasure = jsonTreasure ?: ""
        )
        setPaint()
        setBitmaps(hasCorridor)
        if (hasCorridor) {
            val dungeon = Dungeon(
                dungeonWidth, dungeonHeight, dungeonSize, roomDensity,
                roomSizePercent, trapPercent, hasDeadEnds, roamingPercent,
                params, helper
            )
            dungeon.generate()
            roomDescription = dungeon.roomDescription
            trapDescription = dungeon.trapDescription
            roamingMonsterDescription = dungeon.roamingMonsterDescriptions
            dungeonTiles = dungeon.dungeonTiles
        } else {
            val dungeonNoCorridor = DungeonNoCorridor(
                dungeonWidth, dungeonHeight, dungeonSize, roomSizePercent,
                params, helper
            )
            dungeonNoCorridor.generate()
            roomDescription = dungeonNoCorridor.roomDescription
            dungeonTiles = dungeonNoCorridor.dungeonTiles
        }
        onRenderTrigger?.invoke()
    }

    private fun setPaint() {
        paint.textSize = getFontSize(dungeonSize).toFloat()
    }

    private fun setBitmaps(hasCorridor: Boolean) {
        corridor = BitmapFactory.decodeResource(resources, R.drawable.corridor_dark)
        door = BitmapFactory.decodeResource(resources, R.drawable.door_dark)
        doorLocked = BitmapFactory.decodeResource(resources, R.drawable.door_locked_dark)
        doorTrapped = BitmapFactory.decodeResource(resources, R.drawable.door_trapped_dark)
        trap = BitmapFactory.decodeResource(resources, R.drawable.trap_dark)
        roamingMonster = BitmapFactory.decodeResource(resources, R.drawable.monster_dark)
        entry = BitmapFactory.decodeResource(resources, R.drawable.entry_dark)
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
        roomEdge = if (hasCorridor) {
            BitmapFactory.decodeResource(resources, marbleID)
        } else {
            BitmapFactory.decodeResource(resources, roomEdgeID)
        }
        marble = BitmapFactory.decodeResource(resources, marbleID)
        room = BitmapFactory.decodeResource(resources, roomID)
        ncDoor = BitmapFactory.decodeResource(resources, ncDoorID)
        ncDoorLocked = BitmapFactory.decodeResource(resources, ncDoorLockedID)
        ncDoorTrapped = BitmapFactory.decodeResource(resources, ncDoorTrappedID)
    }

    private fun getFontSize(dungeonSize: Int): Int {
        return if (dungeonSize <= 15) {
            resources.getDimensionPixelSize(R.dimen.drawTextSmallFontSize)
        } else if (dungeonSize <= 20) {
            resources.getDimensionPixelSize(R.dimen.drawTextMediumFontSize)
        } else {
            resources.getDimensionPixelSize(R.dimen.drawTextLargeFontSize)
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

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            dungeonWidth = w
            dungeonHeight = h
            dungeonTiles?.let { tiles ->
                resize(tiles)
            }
            onRenderTrigger?.invoke()
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}

@Composable
fun DungeonMapViewCanvas(
    dungeonMapView: DungeonMapView,
    modifier: Modifier = Modifier
) {
    var scale by remember(dungeonMapView) { mutableFloatStateOf(dungeonMapView.scale) }
    var offset by remember(dungeonMapView) { mutableStateOf(dungeonMapView.offset) }
    val transformState = rememberTransformableState { _, zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(0.5f, 5f)
        val w = dungeonMapView.dungeonWidth.toFloat().takeIf { it > 0f } ?: 1000f
        val h = dungeonMapView.dungeonHeight.toFloat().takeIf { it > 0f } ?: 1000f
        val maxOffsetX = (w * scale) / 2f
        val maxOffsetY = (h * scale) / 2f
        val newOffsetX = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX)
        val newOffsetY = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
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
            .transformable(state = transformState)
            .pointerInput(dungeonMapView) {
                detectTapGestures(
                    onTap = { tapOffset ->
                        dungeonMapView.performClick()
                        dungeonMapView.onTileTap?.invoke(tapOffset.x, tapOffset.y, false)
                    },
                    onLongPress = { tapOffset ->
                        dungeonMapView.performClick()
                        dungeonMapView.onTileTap?.invoke(tapOffset.x, tapOffset.y, true)
                    }
                )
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
