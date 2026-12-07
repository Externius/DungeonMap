package externius.rdmg.helpers

import android.content.Context
import android.database.DataSetObserver
import android.util.AttributeSet
import android.widget.ArrayAdapter
import androidx.appcompat.widget.AppCompatTextView
import externius.rdmg.R
import externius.rdmg.ui.dialogs.ComposeDialogHandle
import externius.rdmg.ui.dialogs.MonsterTypeContent
import externius.rdmg.ui.dialogs.showComposeDialog

class MultiSelectMonster @JvmOverloads constructor(
    context: Context,
    attr: AttributeSet? = null,
    defStyle: Int = androidx.appcompat.R.attr.spinnerStyle
) : AppCompatTextView(context, attr, defStyle) {

    private var mAdapter: ArrayAdapter<String>? = null
    private var mOldSelection: BooleanArray = BooleanArray(0)
    private var mSelected: BooleanArray = BooleanArray(0)
    var allText: String? = null
        private set

    private val monsterTypeList: List<String> =
        context.resources.getStringArray(R.array.monster_type_array).toList()

    private var composeDialogHandle: ComposeDialogHandle? = null

    fun dismissDialog() {
        composeDialogHandle?.dismiss()
        composeDialogHandle = null
    }

    private val dataSetObserver = object : DataSetObserver() {
        override fun onChanged() {
            setAllText(allText ?: ANY)
        }
    }

    private val onClickListener = OnClickListener {
        if (mAdapter == null) return@OnClickListener
        saveSelection()
        dismissDialog()
        var isConfirmed = false
        composeDialogHandle = showComposeDialog(
            onDismissRequest = {
                if (!isConfirmed) {
                    restoreSelection()
                }
                dismissDialog()
            }
        ) {
            MonsterTypeContent(
                monsterTypeList = monsterTypeList,
                initialSelection = mSelected,
                onDismiss = {
                    if (!isConfirmed) {
                        restoreSelection()
                    }
                    dismissDialog()
                },
                onConfirm = { newSelection ->
                    isConfirmed = true
                    System.arraycopy(newSelection, 0, mSelected, 0, newSelection.size)
                    mOldSelection = mSelected.copyOf()
                    refreshSpinnerText()
                    dismissDialog()
                }
            )
        }
    }

    init {
        init(context)
    }

    private fun init(context: Context) {
        val adapter = ArrayAdapter<String>(context, android.R.layout.simple_spinner_item)
        adapter.addAll(monsterTypeList)
        setAdapter(adapter)
    }

    private fun restoreSelection() {
        mSelected = mOldSelection.copyOf()
    }

    private fun saveSelection() {
        mOldSelection = mSelected.copyOf()
    }

    private fun setAdapter(adapter: ArrayAdapter<String>) {
        setOnClickListener(null)
        mAdapter = adapter
        adapter.registerDataSetObserver(dataSetObserver)
        selectAll(true)
        setOnClickListener(onClickListener)
        allText = ANY
        addText(ANY)
    }

    private fun selectAll(isSelected: Boolean) {
        val count = mAdapter?.count ?: 0
        mOldSelection = BooleanArray(count)
        mSelected = BooleanArray(count) { isSelected }
    }

    private fun refreshSpinnerText() {
        val adapter = mAdapter ?: return
        val stringBuilder = StringBuilder()
        var someUnselected = false
        var allUnselected = true
        var count = 0
        for (i in 0 until adapter.count) {
            if (mSelected[i]) {
                stringBuilder.append(adapter.getItem(i))
                stringBuilder.append(", ")
                allUnselected = false
                count++
            } else {
                someUnselected = true
            }
        }
        if (adapter.count == count) {
            allText = ANY
            addText(ANY)
            return
        }
        var spinnerText = NONE
        allText = NONE
        if (!allUnselected) {
            if (someUnselected) {
                spinnerText = stringBuilder.toString()
                if (spinnerText.length > 2) {
                    spinnerText = spinnerText.substring(0, spinnerText.length - 2)
                    allText = spinnerText
                }
            } else {
                allText = ANY
                spinnerText = ANY
            }
        }
        addText(spinnerText)
    }

    fun setAllText(text: String) {
        val trimmedText = text.trim()
        when {
            trimmedText.equals(ANY, ignoreCase = true) -> {
                selectAll(true)
                allText = ANY
                addText(ANY)
            }

            trimmedText.equals(NONE, ignoreCase = true) -> {
                selectAll(false)
                allText = NONE
                addText(NONE)
            }

            else -> {
                val cleanedText = trimmedText.replace(" ", "")
                val array = cleanedText.split(",")
                val adapter = mAdapter
                if (array.isNotEmpty() && adapter != null) {
                    mSelected = BooleanArray(adapter.count)
                    for (i in mSelected.indices) {
                        val monsterTypeInList = monsterTypeList.getOrNull(i) ?: ""
                        for (monster in array) {
                            if (monster.isNotBlank() && monsterTypeInList.contains(
                                    monster,
                                    ignoreCase = true
                                )
                            ) {
                                mSelected[i] = true
                                break
                            }
                        }
                    }
                }
                refreshSpinnerText()
            }
        }
    }

    private fun addText(text: String) {
        var displayText = text
        val displayMetrics = this.resources.displayMetrics
        val density = displayMetrics.density
        val w = displayMetrics.widthPixels / (density * 12)
        if (displayText.length > w && w != 0f) {
            displayText = displayText.substring(0, w.toInt()) + "..."
        }
        setText(displayText)
        textSize = 15f
    }

    companion object {
        private const val ANY = "Any"
        private const val NONE = "None"
    }
}
