package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.AdhkarAndNamesCatalog
import com.example.data.local.UserPreferencesRepository
import com.example.domain.localization.AppStrings
import com.example.domain.model.AsmaUlHusnaItem
import com.example.domain.model.DhikrPreset
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaItem
import com.example.domain.model.TasbihHapticStyle
import com.example.domain.model.TasbihTapSound
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdhkarUiState(
    val selectedSectionIndex: Int = 0,
    val activePreset: DhikrPreset = AdhkarAndNamesCatalog.dhikrPresets.first(),
    val allPresets: List<DhikrPreset> = AdhkarAndNamesCatalog.dhikrPresets,
    val tasbihCurrentCount: Int = 0,
    val tasbihTarget: Int = 33,
    val tasbihSessionTotal: Int = 0,
    val tasbihLifetimeTotal: Int = 0,
    val tasbihHapticStyle: TasbihHapticStyle = TasbihHapticStyle.LIGHT,
    val tasbihTapSound: TasbihTapSound = TasbihTapSound.IPHONE_TAP,
    val selectedDuaCategory: DuaCategory = DuaCategory.ALL,
    val showFavoritesOnly: Boolean = false,
    val duaSearchQuery: String = "",
    val filteredDuas: List<DuaItem> = AdhkarAndNamesCatalog.authenticDuas,
    val favoriteDuaIds: Set<String> = emptySet(),
    val duaTapCounts: Map<String, Int> = emptyMap(),
    val namesSearchQuery: String = "",
    val filteredNames: List<AsmaUlHusnaItem> = AdhkarAndNamesCatalog.asmaUlHusna99
)

class AdhkarViewModel(
    private val prefs: UserPreferencesRepository
) : ViewModel() {

    private val _selectedSectionIndex = MutableStateFlow(0)
    private val _selectedDuaCategory = MutableStateFlow(DuaCategory.ALL)
    private val _showFavoritesOnly = MutableStateFlow(false)
    private val _duaSearchQuery = MutableStateFlow("")
    private val _duaTapCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    private val _namesSearchQuery = MutableStateFlow("")

    val uiState: StateFlow<AdhkarUiState> = combine(
        prefs.settingsFlow,
        _selectedSectionIndex,
        combine(_selectedDuaCategory, _showFavoritesOnly, _duaSearchQuery, _duaTapCounts) { cat, favOnly, q, counts ->
            DuaFilterState(cat, favOnly, q, counts)
        },
        _namesSearchQuery
    ) { settings, sectionIdx, duaFilter, namesQuery ->
        val preset = AdhkarAndNamesCatalog.dhikrPresets.firstOrNull {
            it.id == settings.tasbihPresetId
        } ?: AdhkarAndNamesCatalog.dhikrPresets.first()

        val qDua = duaFilter.query.trim()
        val duas = AdhkarAndNamesCatalog.authenticDuas.filter { dua ->
            val catMatch = duaFilter.category == DuaCategory.ALL || dua.category == duaFilter.category
            val favMatch = !duaFilter.favoritesOnly || dua.id in settings.favoriteDuaIds
            val textMatch = qDua.isEmpty() ||
                dua.titleEn.contains(qDua, ignoreCase = true) ||
                dua.titleBn.contains(qDua) ||
                dua.translationEn.contains(qDua, ignoreCase = true) ||
                dua.translationBn.contains(qDua) ||
                dua.pronunciationBn.contains(qDua) ||
                dua.transliterationEn.contains(qDua, ignoreCase = true)
            catMatch && favMatch && textMatch
        }

        val qName = namesQuery.trim()
        val asciiQName = AppStrings.toAsciiDigits(qName)
        val names = if (qName.isEmpty()) {
            AdhkarAndNamesCatalog.asmaUlHusna99
        } else {
            AdhkarAndNamesCatalog.asmaUlHusna99.filter { item ->
                item.transliteration.contains(qName, ignoreCase = true) ||
                    item.transliterationBn.contains(qName) ||
                    item.meaningEn.contains(qName, ignoreCase = true) ||
                    item.meaningBn.contains(qName) ||
                    item.arabic.contains(qName) ||
                    item.number.toString() == asciiQName
            }
        }

        AdhkarUiState(
            selectedSectionIndex = sectionIdx,
            activePreset = preset,
            allPresets = AdhkarAndNamesCatalog.dhikrPresets,
            tasbihCurrentCount = settings.tasbihCurrent,
            tasbihTarget = settings.tasbihTarget,
            tasbihSessionTotal = settings.tasbihSessionTotal,
            tasbihLifetimeTotal = settings.tasbihLifetimeTotal,
            tasbihHapticStyle = settings.tasbihHapticStyle,
            tasbihTapSound = settings.tasbihTapSound,
            selectedDuaCategory = duaFilter.category,
            showFavoritesOnly = duaFilter.favoritesOnly,
            duaSearchQuery = duaFilter.query,
            filteredDuas = duas,
            favoriteDuaIds = settings.favoriteDuaIds,
            duaTapCounts = duaFilter.counts,
            namesSearchQuery = namesQuery,
            filteredNames = names
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AdhkarUiState()
    )

    fun selectSection(index: Int) {
        _selectedSectionIndex.value = index.coerceIn(0, 2)
    }

    fun tapTasbih() {
        viewModelScope.launch { prefs.incrementTasbih() }
    }

    fun resetTasbih() {
        viewModelScope.launch { prefs.resetTasbihSession() }
    }

    fun selectPreset(preset: DhikrPreset) {
        viewModelScope.launch { prefs.selectTasbihPreset(preset.id, preset.recommendedTarget) }
    }

    fun selectTasbihTarget(target: Int) {
        viewModelScope.launch { prefs.setTasbihTarget(target) }
    }

    fun selectTasbihHapticStyle(style: TasbihHapticStyle) {
        viewModelScope.launch { prefs.setTasbihHapticStyle(style) }
    }

    fun selectTasbihTapSound(sound: TasbihTapSound) {
        viewModelScope.launch { prefs.setTasbihTapSound(sound) }
    }

    fun selectDuaCategory(category: DuaCategory) {
        _selectedDuaCategory.value = category
    }

    fun toggleShowFavoritesOnly() {
        _showFavoritesOnly.value = !_showFavoritesOnly.value
    }

    fun onDuaSearchChange(query: String) {
        _duaSearchQuery.value = query
    }

    fun toggleFavoriteDua(duaId: String) {
        viewModelScope.launch { prefs.toggleFavoriteDua(duaId) }
    }

    fun incrementDuaCounter(dua: DuaItem) {
        _duaTapCounts.update { map ->
            val current = map[dua.id] ?: 0
            val next = if (current >= dua.targetCount) 0 else current + 1
            map + (dua.id to next)
        }
    }

    fun onNamesSearchChange(query: String) {
        _namesSearchQuery.value = query
    }

    private data class DuaFilterState(
        val category: DuaCategory,
        val favoritesOnly: Boolean,
        val query: String,
        val counts: Map<String, Int>
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AdhkarViewModel(prefs = container.preferencesRepository) as T
                }
            }
    }
}
