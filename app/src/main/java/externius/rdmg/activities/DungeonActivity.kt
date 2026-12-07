package externius.rdmg.activities

import android.content.ActivityNotFoundException
import android.graphics.Point
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import externius.rdmg.R
import externius.rdmg.databinding.ActivityDungeonBinding
import externius.rdmg.databinding.ItemDescriptionCardBinding
import externius.rdmg.databinding.ItemRoomCardBinding
import externius.rdmg.helpers.ExportManager
import externius.rdmg.helpers.JsonResourceLoader
import externius.rdmg.models.DescriptionItem
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.Textures
import externius.rdmg.ui.dialogs.ComposeDialogHandle
import externius.rdmg.ui.dialogs.RoomDetailsContent
import externius.rdmg.ui.dialogs.RoomEditContent
import externius.rdmg.ui.dialogs.TrapEditContent
import externius.rdmg.ui.dialogs.showComposeDialog
import externius.rdmg.ui.dialogs.stripMonsterPrefix
import externius.rdmg.ui.dialogs.stripTreasurePrefix
import externius.rdmg.viewmodels.DungeonUiEvent
import externius.rdmg.viewmodels.DungeonUiState
import externius.rdmg.viewmodels.DungeonViewModel
import externius.rdmg.views.DungeonMapView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Random
import kotlin.math.min

@AndroidEntryPoint
class DungeonActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDungeonBinding
    private val viewModel: DungeonViewModel by viewModels()

    private var mLastClickTime: Long = 0
    private var area = 0
    private var composeDialogHandle: ComposeDialogHandle? = null
    private var isRestoringEditPopup = false

    private var lastLoadedDungeon: List<List<DungeonTile>>? = null
    private var lastRoomDesc: List<RoomDescription>? = null
    private var lastTrapDesc: List<TrapDescription>? = null
    private var lastMonsterDesc: List<RoamingMonsterDescription>? = null

    private lateinit var descriptionAdapter: DungeonDescriptionAdapter

    private val exportActivityResultLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.CreateDocument("text/html")) { uri: Uri? ->
            uri?.let { saveDungeonMap(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            isRestoringEditPopup = true
        }
        binding = ActivityDungeonBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                left = insets.left,
                top = insets.top,
                right = insets.right,
                bottom = insets.bottom,
            )
            windowInsets
        }
        setSupportActionBar(binding.toolbar)
        setupViews()

        val screenPoint = getScreenSize()
        setArea(screenPoint)

        lifecycleScope.launch {
            var jsonMonster: String?
            var jsonTreasure: String?
            withContext(Dispatchers.IO) {
                jsonMonster =
                    JsonResourceLoader.loadFromRawRes(this@DungeonActivity, R.raw.monsters)
                jsonTreasure =
                    JsonResourceLoader.loadFromRawRes(this@DungeonActivity, R.raw.treasures)
            }
            viewModel.initDungeon(
                extras = intent.extras,
                jsonMonster = jsonMonster,
                jsonTreasure = jsonTreasure,
                area = area,
            )
        }

        observeUiState()
        observeUiEvents()
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun setupViews() {
        setScreenText(binding.contentDungeon.screenText)

        descriptionAdapter = DungeonDescriptionAdapter(
            onItemClick = { index, texture ->
                when (texture) {
                    Textures.ROOM -> showRoomPopUp(index)
                    Textures.TRAP -> showTrapPopUp(index)
                    Textures.ROAMING_MONSTER -> showRoamingMonsterPopUp(index)
                    else -> {}
                }
            },
            onItemLongClick = { index, texture ->
                editPopUp(index, texture)
            }
        )
        binding.contentDungeon.descriptionRecyclerView.apply {
            layoutManager = LinearLayoutManager(this@DungeonActivity)
            adapter = descriptionAdapter
        }

        binding.contentDungeon.dungeonActivitySaveButton.setOnClickListener {
            if (isFastDoubleClick()) return@setOnClickListener
            viewModel.saveData()
        }
        binding.contentDungeon.dungeonActivityGenerateButton.setOnClickListener {
            if (isFastDoubleClick()) return@setOnClickListener
            viewModel.generateDungeon(area)
        }
        binding.contentDungeon.dungeonActivityExportButton.setOnClickListener {
            if (isFastDoubleClick()) return@setOnClickListener
            viewModel.onExportClicked(ExportManager.isStorageWritableAndHasSpace(this))
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    private fun observeUiEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvent.collect { event ->
                    when (event) {
                        is DungeonUiEvent.ShowToastRes -> {
                            Toast.makeText(
                                this@DungeonActivity,
                                getString(event.messageResId),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }

                        is DungeonUiEvent.LaunchExportPicker -> {
                            popUpForExport(event.defaultFileName)
                        }
                    }
                }
            }
        }
    }

    private fun renderState(state: DungeonUiState) {
        val tiles = state.loadedDungeon
        if (tiles == null) {
            binding.contentDungeon.loadingScreen.visibility = View.VISIBLE
            binding.contentDungeon.screenText.visibility = View.VISIBLE
            binding.contentDungeon.dungeonMapView.visibility = View.GONE
            binding.contentDungeon.dungeonActivitySaveButton.visibility = View.GONE
            binding.contentDungeon.dungeonActivityGenerateButton.visibility = View.GONE
            binding.contentDungeon.dungeonActivityExportButton.visibility = View.GONE
            binding.contentDungeon.descriptionRecyclerView.visibility = View.GONE
            return
        }

        binding.contentDungeon.loadingScreen.visibility = View.GONE
        binding.contentDungeon.screenText.visibility = View.GONE
        binding.contentDungeon.dungeonMapView.visibility = View.VISIBLE
        binding.contentDungeon.dungeonActivitySaveButton.visibility = View.VISIBLE
        binding.contentDungeon.dungeonActivityGenerateButton.visibility = View.VISIBLE
        binding.contentDungeon.dungeonActivityExportButton.visibility = View.VISIBLE

        val dv = binding.contentDungeon.dungeonMapView

        val dungeonChanged = lastLoadedDungeon !== tiles
        val themeChanged = dv.theme != state.dungeonConfig.theme
        val rooms = state.loadedRoomDescription ?: emptyList()
        val traps = state.loadedTrapDescription ?: emptyList()
        val monsters = state.loadedRoamingMonsterDescription ?: emptyList()

        val descChanged =
            (lastRoomDesc != rooms) || (lastTrapDesc != traps) || (lastMonsterDesc != monsters)

        if (dungeonChanged || themeChanged) {
            lastLoadedDungeon = tiles
            dv.dungeonWidth = area
            dv.dungeonHeight = area
            dv.theme = state.dungeonConfig.theme
            dv.loadDungeon(
                dungeonTiles = tiles,
                roomDescription = rooms,
                trapDescription = traps,
                hasCorridor = state.dungeonConfig.hasCorridor,
                roamingMonsterDescription = monsters,
            )
        } else if (descChanged) {
            dv.updateDescriptions(
                roomDescription = rooms,
                trapDescription = traps,
                roamingMonsterDescription = monsters,
            )
        }

        if (dungeonChanged || descChanged) {
            lastRoomDesc = rooms
            lastTrapDesc = traps
            lastMonsterDesc = monsters
            updateBackgroundColor(state)
            updateDescriptionList(rooms, traps, monsters)
        }

        addTouchListener()

        if (isRestoringEditPopup) {
            state.editPopupState?.let { popupState ->
                if (composeDialogHandle == null) {
                    editPopUp(popupState.index, popupState.texture, popupState)
                }
            }
            isRestoringEditPopup = false
        }
    }

    private fun updateBackgroundColor(state: DungeonUiState) {
        val layoutView = binding.contentDungeon.dungeonLayout
        val typedValue = android.util.TypedValue()
        state.dungeonConfig.theme?.let { _ ->
            theme.resolveAttribute(android.R.attr.colorBackground, typedValue, true)
        }
        val backgroundColor = if (typedValue.resourceId != 0) {
            ContextCompat.getColor(this, typedValue.resourceId)
        } else {
            typedValue.data
        }
        layoutView.setBackgroundColor(backgroundColor)
    }

    private fun updateDescriptionList(
        roomDescription: List<RoomDescription>,
        trapDescription: List<TrapDescription>?,
        roamingMonsterDescription: List<RoamingMonsterDescription>?
    ) {
        val items = mutableListOf<DescriptionItem>()
        for (room in roomDescription) {
            items.add(DescriptionItem.Room(room))
        }
        trapDescription?.forEach { trap ->
            items.add(DescriptionItem.Trap(trap))
        }
        roamingMonsterDescription?.forEach { monster ->
            items.add(DescriptionItem.Monster(monster))
        }
        if (items.isEmpty()) {
            binding.contentDungeon.descriptionRecyclerView.visibility = View.GONE
        } else {
            binding.contentDungeon.descriptionRecyclerView.visibility = View.VISIBLE
            descriptionAdapter.submitList(items)
        }
    }

    private fun getScreenSize(): Point {
        val metrics = windowManager.currentWindowMetrics
        val windowInsets = metrics.windowInsets
        val insets = windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout()
        )
        val insetsWidth = insets.right + insets.left
        val insetsHeight = insets.top + insets.bottom
        val bounds = metrics.bounds
        return Point(bounds.width() - insetsWidth, bounds.height() - insetsHeight)
    }

    private fun setArea(size: Point) {
        area = min(size.x, size.y)
    }

    private fun setScreenText(screenText: TextView) {
        val text = resources.getStringArray(R.array.loading_screen_gen_array)
        val random = Random()
        if (viewModel.uiState.value.dungeonId != -1L) {
            screenText.setText(R.string.loading_text)
        } else {
            screenText.text = text[random.nextInt(text.size)]
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dismissDialog()
    }

    private fun dismissDialog() {
        composeDialogHandle?.dismiss()
        composeDialogHandle = null
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    private fun addTouchListener() {
        val view: DungeonMapView = binding.contentDungeon.dungeonMapView
        view.onTileTap = { touchX, touchY, isLongPress ->
            checkTileTap(touchX, touchY, isLongPress)
        }
    }

    private fun checkTileTap(touchX: Float, touchY: Float, isLongPress: Boolean) {
        if (isFastDoubleClick()) return
        val dungeon = viewModel.uiState.value.loadedDungeon ?: return
        val dv = binding.contentDungeon.dungeonMapView
        val canvasOffset = dv.convertTouchToCanvas(touchX, touchY)
        val dungeonSize = (dungeon.size - 2).takeIf { it > 0 }
            ?: viewModel.uiState.value.dungeonConfig.dungeonSize
        val imgSize = area / dungeonSize
        if (imgSize <= 0) return
        val xIndex = (canvasOffset.y.toInt() / imgSize) + 1
        val yIndex = (canvasOffset.x.toInt() / imgSize) + 1
        if ((xIndex !in dungeon.indices) || (yIndex !in dungeon[0].indices)) {
            return
        }
        val texture = dungeon[xIndex][yIndex].texture
        val index = dungeon[xIndex][yIndex].index
        val desc = dungeon[xIndex][yIndex].description ?: ""

        if (isLongPress) {
            when (texture) {
                Textures.ROOM, Textures.TRAP, Textures.ROAMING_MONSTER -> editPopUp(index, texture)
                else -> {}
            }
        } else {
            when (texture) {
                Textures.ROOM -> showRoomPopUp(index)
                Textures.TRAP -> showTrapPopUp(index)
                Textures.DOOR, Textures.DOOR_LOCKED, Textures.DOOR_TRAPPED,
                Textures.NO_CORRIDOR_DOOR, Textures.NO_CORRIDOR_DOOR_LOCKED,
                Textures.NO_CORRIDOR_DOOR_TRAPPED ->
                    showDoorPopUp(desc)

                Textures.ENTRY -> showEntryPopUp()
                Textures.ROAMING_MONSTER -> showRoamingMonsterPopUp(index)
                else -> {}
            }
        }
    }

    private fun editPopUp(index: Int, texture: Textures, restoredState: EditPopupState? = null) {
        if ((composeDialogHandle != null) && (restoredState == null)) return
        dismissDialog()

        when (texture) {
            Textures.ROOM -> {
                val roomsList = viewModel.uiState.value.loadedRoomDescription ?: run {
                    viewModel.editPopupState = null
                    return
                }
                if ((index < 0) || (index >= roomsList.size)) {
                    viewModel.editPopupState = null
                    return
                }
                val room = roomsList[index]
                val initialMonster =
                    restoredState?.monsterText ?: (room.monster ?: "").stripMonsterPrefix()
                val initialTreasure =
                    restoredState?.treasureText ?: (room.treasure ?: "").stripTreasurePrefix()

                viewModel.editPopupState = EditPopupState(
                    index = index,
                    texture = texture,
                    monsterText = initialMonster,
                    treasureText = initialTreasure
                )

                composeDialogHandle = showComposeDialog(
                    onDismissRequest = {
                        if (!isChangingConfigurations) {
                            viewModel.editPopupState = null
                        }
                        dismissDialog()
                    }
                ) {
                    RoomEditContent(
                        roomName = room.name ?: "",
                        initialMonsters = initialMonster,
                        initialTreasures = initialTreasure,
                        onSave = { monsters, treasures ->
                            val cleanMonsters = monsters.stripMonsterPrefix()
                            val cleanTreasures = treasures.stripTreasurePrefix()
                            val newRoom = RoomDescription(
                                room.name,
                                "Treasures: $cleanTreasures",
                                "Monsters: $cleanMonsters",
                                room.doors
                            )
                            viewModel.editPopupState = null
                            viewModel.updateRoomDescriptionAt(index, newRoom)
                            dismissDialog()
                        },
                        onCancel = {
                            viewModel.editPopupState = null
                            dismissDialog()
                        },
                        onMonsterChange = { monsters ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(monsterText = monsters)
                        },
                        onTreasureChange = { treasures ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(treasureText = treasures)
                        }
                    )
                }
            }

            Textures.TRAP -> {
                val trapsList = viewModel.uiState.value.loadedTrapDescription ?: run {
                    viewModel.editPopupState = null
                    return
                }
                if ((index < 0) || (index >= trapsList.size)) {
                    viewModel.editPopupState = null
                    return
                }
                val trap = trapsList[index]
                val initialDesc = restoredState?.descriptionText ?: (trap.description ?: "")

                viewModel.editPopupState = EditPopupState(
                    index = index,
                    texture = texture,
                    descriptionText = initialDesc
                )

                composeDialogHandle = showComposeDialog(
                    onDismissRequest = {
                        if (!isChangingConfigurations) {
                            viewModel.editPopupState = null
                        }
                        dismissDialog()
                    }
                ) {
                    TrapEditContent(
                        title = trap.name ?: "",
                        initialDescription = initialDesc,
                        onSave = { newDesc ->
                            val newTrap = TrapDescription(trap.name, newDesc)
                            viewModel.editPopupState = null
                            viewModel.updateTrapDescriptionAt(index, newTrap)
                            dismissDialog()
                        },
                        onCancel = {
                            viewModel.editPopupState = null
                            dismissDialog()
                        },
                        onDescriptionChange = { newDesc ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(descriptionText = newDesc)
                        }
                    )
                }
            }

            Textures.ROAMING_MONSTER -> {
                val monstersList = viewModel.uiState.value.loadedRoamingMonsterDescription ?: run {
                    viewModel.editPopupState = null
                    return
                }
                if ((index < 0) || (index >= monstersList.size)) {
                    viewModel.editPopupState = null
                    return
                }
                val monster = monstersList[index]
                val initialDesc = restoredState?.descriptionText ?: (monster.description ?: "")

                viewModel.editPopupState = EditPopupState(
                    index = index,
                    texture = texture,
                    descriptionText = initialDesc
                )

                composeDialogHandle = showComposeDialog(
                    onDismissRequest = {
                        if (!isChangingConfigurations) {
                            viewModel.editPopupState = null
                        }
                        dismissDialog()
                    }
                ) {
                    TrapEditContent(
                        title = monster.name ?: "",
                        initialDescription = initialDesc,
                        onSave = { newDesc ->
                            val newMonster =
                                RoamingMonsterDescription(monster.name, newDesc)
                            viewModel.editPopupState = null
                            viewModel.updateRoamingMonsterDescriptionAt(index, newMonster)
                            dismissDialog()
                        },
                        onCancel = {
                            viewModel.editPopupState = null
                            dismissDialog()
                        },
                        onDescriptionChange = { newDesc ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(descriptionText = newDesc)
                        }
                    )
                }
            }

            else -> {
                viewModel.editPopupState = null
            }
        }
    }

    private fun formatTitle(rawTitle: String?): String {
        if (rawTitle.isNullOrBlank()) return ""
        val cleaned = rawTitle.replace("\n", " ").replace("#", " ").trim()
        val upper = cleaned.uppercase()
        return when {
            upper.startsWith("ROAMING MONSTER") || upper.startsWith("ROAMING_MONSTER") -> {
                val num = cleaned.substring("ROAMING MONSTER".length).trim()
                if (num.endsWith("S", ignoreCase = true)) {
                    "Roaming Monster #" + num.dropLast(1).trim()
                } else if (num.startsWith("S", ignoreCase = true)) {
                    "Roaming Monster #" + num.substring(1).trim()
                } else {
                    "Roaming Monster $num"
                }
            }

            upper.startsWith("TRAP") -> {
                "Trap #" + cleaned.substring(4).trim()
            }

            upper.startsWith("ROOM") -> {
                "Room #" + cleaned.substring(4).trim()
            }

            else -> cleaned
        }
    }

    private fun showEntryPopUp() {
        createDialog(
            title = getString(R.string.dungeon_entry),
            detailsText = "Starting entry point of the dungeon.",
            sectionLabel = "Location"
        )
    }

    private fun showDoorPopUp(description: String) {
        val start = description.indexOf(':')
        val end = description.indexOf('(')
        if (start < 0 || end < 0) return
        val doorTitle = description.substring(start + 1, end).trim()
        val details = description.substring(end).trim()
        createDialog(
            title = doorTitle,
            detailsText = details,
            sectionLabel = "Door Details"
        )
    }

    private fun showTrapPopUp(index: Int) {
        val trapsList = viewModel.uiState.value.loadedTrapDescription ?: return
        if (index < 0 || index >= trapsList.size) return
        val trap = trapsList[index]
        createDialog(
            title = formatTitle(trap.name),
            detailsText = trap.description,
            sectionLabel = "Trap Details"
        )
    }

    private fun showRoamingMonsterPopUp(index: Int) {
        val monstersList = viewModel.uiState.value.loadedRoamingMonsterDescription ?: return
        if (index < 0 || index >= monstersList.size) return
        val monster = monstersList[index]
        createDialog(
            title = formatTitle(monster.name),
            detailsText = monster.description,
            sectionLabel = "Monster Details"
        )
    }

    private fun showRoomPopUp(index: Int) {
        val roomsList = viewModel.uiState.value.loadedRoomDescription ?: return
        if (index < 0 || index >= roomsList.size) return
        val room = roomsList[index]
        createDialog(
            title = formatTitle(room.name),
            detailsText = null,
            monstersText = room.monster,
            treasuresText = room.treasure,
            doorsText = room.doors
        )
    }

    private fun createDialog(
        title: String,
        detailsText: String?,
        monstersText: String? = null,
        treasuresText: String? = null,
        doorsText: String? = null,
        sectionLabel: String? = null
    ) {
        dismissDialog()
        composeDialogHandle = showComposeDialog(
            onDismissRequest = { dismissDialog() }
        ) {
            RoomDetailsContent(
                title = title,
                detailsText = detailsText,
                monstersText = monstersText,
                treasuresText = treasuresText,
                doorsText = doorsText,
                sectionLabel = sectionLabel,
                onDismiss = { dismissDialog() }
            )
        }
    }

    private fun isFastDoubleClick(): Boolean {
        if (SystemClock.elapsedRealtime() - mLastClickTime < 400) {
            return true
        }
        mLastClickTime = SystemClock.elapsedRealtime()
        return false
    }

    private fun popUpForExport(fileName: String = "dungeon.html") {
        try {
            exportActivityResultLauncher.launch(fileName)
        } catch (e: ActivityNotFoundException) {
            Log.e("DungeonActivity", "No activity found to handle document export", e)
            Toast.makeText(this, getString(R.string.export_error_no_app), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("DungeonActivity", "Failed to launch document picker", e)
            Toast.makeText(this, getString(R.string.dungeon_save_error), Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveDungeonMap(uri: Uri) {
        val state = viewModel.uiState.value
        val roomDesc = state.loadedRoomDescription ?: emptyList()
        val trapDesc = state.loadedTrapDescription ?: emptyList()
        val monsterDesc = state.loadedRoamingMonsterDescription ?: emptyList()
        val bitmap = ExportManager.captureBitmapFromView(binding.contentDungeon.dungeonMapView)

        lifecycleScope.launch(Dispatchers.IO) {
            val success = ExportManager.exportDungeon(
                context = this@DungeonActivity,
                uri = uri,
                bitmap = bitmap,
                roomDesc = roomDesc,
                trapDesc = trapDesc,
                monsterDesc = monsterDesc
            )
            withContext(Dispatchers.Main) {
                viewModel.onExportCompleted(success)
            }
        }
    }

    class DungeonDescriptionAdapter(
        private val onItemClick: (Int, Textures) -> Unit,
        private val onItemLongClick: (Int, Textures) -> Unit
    ) : ListAdapter<DescriptionItem, RecyclerView.ViewHolder>(DescriptionDiffCallback) {

        companion object {
            private const val TYPE_ROOM = 0
            private const val TYPE_TRAP = 1
            private const val TYPE_MONSTER = 2
        }

        override fun getItemViewType(position: Int): Int {
            return when (getItem(position)) {
                is DescriptionItem.Room -> TYPE_ROOM
                is DescriptionItem.Trap -> TYPE_TRAP
                is DescriptionItem.Monster -> TYPE_MONSTER
                null -> TYPE_ROOM
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            return when (viewType) {
                TYPE_ROOM -> RoomViewHolder(
                    ItemRoomCardBinding.inflate(inflater, parent, false)
                )

                else -> DescriptionViewHolder(
                    ItemDescriptionCardBinding.inflate(inflater, parent, false)
                )
            }
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val item = getItem(position)) {
                is DescriptionItem.Room -> (holder as RoomViewHolder).bind(item.room)
                is DescriptionItem.Trap -> (holder as DescriptionViewHolder).bind(
                    item.trap.name,
                    item.trap.description?.replace("\n", "")
                )

                is DescriptionItem.Monster -> (holder as DescriptionViewHolder).bind(
                    item.monster.name,
                    item.monster.description
                )

                null -> {}
            }

            holder.itemView.setOnClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    val currentList = currentList
                    when (val currentItem = currentList.getOrNull(pos)) {
                        is DescriptionItem.Room -> {
                            val idx =
                                currentList.asSequence().filterIsInstance<DescriptionItem.Room>()
                                    .indexOf(currentItem)
                            if (idx >= 0) onItemClick(idx, Textures.ROOM)
                        }

                        is DescriptionItem.Trap -> {
                            val idx =
                                currentList.asSequence().filterIsInstance<DescriptionItem.Trap>()
                                    .indexOf(currentItem)
                            if (idx >= 0) onItemClick(idx, Textures.TRAP)
                        }

                        is DescriptionItem.Monster -> {
                            val idx =
                                currentList.asSequence().filterIsInstance<DescriptionItem.Monster>()
                                    .indexOf(currentItem)
                            if (idx >= 0) onItemClick(idx, Textures.ROAMING_MONSTER)
                        }

                        null -> {}
                    }
                }
            }

            holder.itemView.setOnLongClickListener {
                val pos = holder.bindingAdapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    val currentList = currentList
                    when (val currentItem = currentList.getOrNull(pos)) {
                        is DescriptionItem.Room -> {
                            val idx =
                                currentList.asSequence().filterIsInstance<DescriptionItem.Room>()
                                    .indexOf(currentItem)
                            if (idx >= 0) onItemLongClick(idx, Textures.ROOM)
                        }

                        is DescriptionItem.Trap -> {
                            val idx =
                                currentList.asSequence().filterIsInstance<DescriptionItem.Trap>()
                                    .indexOf(currentItem)
                            if (idx >= 0) onItemLongClick(idx, Textures.TRAP)
                        }

                        is DescriptionItem.Monster -> {
                            val idx =
                                currentList.asSequence().filterIsInstance<DescriptionItem.Monster>()
                                    .indexOf(currentItem)
                            if (idx >= 0) onItemLongClick(idx, Textures.ROAMING_MONSTER)
                        }

                        null -> {}
                    }
                }
                true
            }
        }
    }

    private object DescriptionDiffCallback : DiffUtil.ItemCallback<DescriptionItem>() {
        override fun areItemsTheSame(oldItem: DescriptionItem, newItem: DescriptionItem): Boolean {
            return when (oldItem) {
                is DescriptionItem.Room if newItem is DescriptionItem.Room -> oldItem.room.name == newItem.room.name
                is DescriptionItem.Trap if newItem is DescriptionItem.Trap -> oldItem.trap.name == newItem.trap.name
                is DescriptionItem.Monster if newItem is DescriptionItem.Monster -> oldItem.monster.name == newItem.monster.name
                else -> false
            }
        }

        override fun areContentsTheSame(
            oldItem: DescriptionItem,
            newItem: DescriptionItem
        ): Boolean {
            return oldItem == newItem
        }
    }

    class RoomViewHolder(val binding: ItemRoomCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(room: RoomDescription) {
            binding.textRoomName.text = room.name ?: ""
            bindRoomText(binding.textRoomMonster, room.monster)
            bindRoomText(binding.textRoomTreasure, room.treasure)
            bindRoomText(binding.textRoomDoors, room.doors)
        }

        private fun bindRoomText(textView: TextView, rawText: String?) {
            if (rawText.isNullOrEmpty()) {
                textView.visibility = View.GONE
            } else {
                textView.visibility = View.VISIBLE
                setRoomTexts(rawText, textView)
            }
        }

        private fun setRoomTexts(textParam: String, view: TextView) {
            val lines = textParam.replace(",\n", "").split("\n")
            val formattedText = lines
                .asSequence()
                .filter { it.isNotBlank() }
                .joinToString("<br>") { line ->
                    if (!line.contains("<b>")) {
                        val colonIndex = line.indexOf(':')
                        if (colonIndex != -1) {
                            "<b>" + line.substring(0, colonIndex) +
                                    "</b>" + line.substring(colonIndex)
                        } else {
                            line
                        }
                    } else {
                        line
                    }
                }
            view.text = HtmlCompat.fromHtml(formattedText, HtmlCompat.FROM_HTML_MODE_LEGACY)
        }
    }

    class DescriptionViewHolder(val binding: ItemDescriptionCardBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(name: String?, desc: String?) {
            binding.textCardTitle.text = name ?: ""
            if (desc.isNullOrEmpty()) {
                binding.textCardDescription.visibility = View.GONE
            } else {
                binding.textCardDescription.visibility = View.VISIBLE
                binding.textCardDescription.text = desc
            }
        }
    }
}
