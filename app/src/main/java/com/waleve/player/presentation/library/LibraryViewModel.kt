package com.waleve.player.presentation.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.waleve.player.domain.model.Album
import com.waleve.player.domain.model.Artist
import com.waleve.player.domain.model.Song
import com.waleve.player.domain.usecase.GetAlbumsUseCase
import com.waleve.player.domain.usecase.GetAllSongsUseCase
import com.waleve.player.domain.usecase.GetArtistsUseCase
import com.waleve.player.domain.usecase.ToggleFavoriteUseCase
import com.waleve.player.domain.repository.LocalMusicRepository
import com.waleve.player.domain.repository.UserPreferencesRepository
import com.waleve.player.domain.model.BookSortOption
import com.waleve.player.domain.model.SortOption
import com.waleve.player.domain.model.SortOrder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    getAllSongsUseCase: GetAllSongsUseCase,
    getAlbumsUseCase: GetAlbumsUseCase,
    getArtistsUseCase: GetArtistsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val localMusicRepository: LocalMusicRepository,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val positions: com.waleve.player.data.history.ChapterPositions,
) : ViewModel() {

    /** Changes whenever a listening position is saved → progress bars redraw. */
    val positionsVersion: StateFlow<Int> = positions.version

    /** Real progress: how far into each chapter you are (finished chapters = 100%). */
    fun bookProgress(chapters: List<Song>): Float = positions.bookProgress(chapters)

    /** 0..1 for one chapter (finished = 1). */
    fun chapterProgress(song: Song): Float = positions.progress(song)

    /** Where you stopped in a chapter. */
    fun chapterPosition(song: Song): Long = positions.position(song)

    /** The chapter to resume: the last one you listened to (or the next one if you finished it). */
    fun resumeIndex(chapters: List<Song>): Int {
        if (chapters.isEmpty()) return 0
        val last = chapters.withIndex().filter { positions.savedAt(it.value) > 0 }.maxByOrNull { positions.savedAt(it.value) }
            ?: return chapters.indexOfFirst { positions.progress(it) < 0.995f }.coerceAtLeast(0)
        return if (positions.progress(last.value) >= 0.995f) {
            // Finished that chapter → the next unfinished one after it (or the first unfinished one)
            (last.index + 1 until chapters.size).firstOrNull { positions.progress(chapters[it]) < 0.995f }
                ?: chapters.indexOfFirst { positions.progress(it) < 0.995f }.coerceAtLeast(0)
        } else last.index
    }

    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    val sortOption = userPreferencesRepository.sortOption.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SortOption.DATE_ADDED)
    val sortOrder = userPreferencesRepository.sortOrder.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SortOrder.DESCENDING)

    val songs: StateFlow<List<Song>> = combine(
        getAllSongsUseCase(),
        userPreferencesRepository.sortOption,
        userPreferencesRepository.sortOrder,
        _searchQuery
    ) { songsList, option, order, query ->
        val filtered = if (query.isBlank()) songsList else songsList.filter {
            it.title.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true) || it.album.contains(query, ignoreCase = true)
        }
        val sorted = when (option) {
            SortOption.DATE_ADDED -> filtered.sortedBy { it.dateAdded }
            SortOption.NAME -> filtered.sortedBy { it.title.lowercase() }
            SortOption.SIZE -> filtered.sortedBy { it.size }
            SortOption.DURATION -> filtered.sortedBy { it.duration }
            SortOption.ARTIST -> filtered.sortedBy { it.artist.lowercase() }
            SortOption.ALBUM -> filtered.sortedBy { it.album.lowercase() }
        }
        if (order == SortOrder.DESCENDING) sorted.reversed() else sorted
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = combine(
        getAlbumsUseCase(),
        _searchQuery
    ) { albumList, query ->
        if (query.isBlank()) albumList else albumList.filter {
            it.name.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = combine(
        getArtistsUseCase(),
        _searchQuery
    ) { artistList, query ->
        if (query.isBlank()) artistList else artistList.filter {
            it.name.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<String>> = combine(
        localMusicRepository.getGenres(),
        _searchQuery
    ) { genreList, query ->
        if (query.isBlank()) genreList else genreList.filter {
            it.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<String>> = combine(
        localMusicRepository.getFolders(),
        _searchQuery
    ) { folderList, query ->
        if (query.isBlank()) folderList else folderList.filter {
            it.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookSortOption = userPreferencesRepository.bookSortOption.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BookSortOption.RECENT)
    val bookSortOrder = userPreferencesRepository.bookSortOrder.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SortOrder.DESCENDING)

    /** Audiobooks are kept apart from songs: each book (album tag) is its own card. */
    val audiobookAlbums: StateFlow<List<Album>> = combine(
        localMusicRepository.getAudiobookAlbums(),
        localMusicRepository.getAudiobooks(),
        userPreferencesRepository.bookSortOption,
        userPreferencesRepository.bookSortOrder,
        _searchQuery,
    ) { books, files, option, order, query ->
        val filtered = if (query.isBlank()) books else books.filter {
            it.name.contains(query, ignoreCase = true) || it.artist.contains(query, ignoreCase = true)
        }
        // Chapter data (length, count, progress, when added) lives in the files, grouped per book.
        val byBook = files.groupBy { it.album to it.artist }
        fun chapters(b: Album) = byBook[b.name to b.artist].orEmpty()
        val sorted = when (option) {
            BookSortOption.RECENT   -> filtered.sortedBy { b -> chapters(b).maxOfOrNull { it.dateAdded } ?: 0L }
            BookSortOption.TITLE    -> filtered.sortedBy { it.name.lowercase() }
            BookSortOption.AUTHOR   -> filtered.sortedBy { it.artist.lowercase() }
            BookSortOption.DURATION -> filtered.sortedBy { b -> chapters(b).sumOf { it.duration } }
            BookSortOption.CHAPTERS -> filtered.sortedBy { b -> chapters(b).size }
            BookSortOption.PROGRESS -> filtered.sortedBy { b -> positions.bookProgress(chapters(b)) }
        }
        if (order == SortOrder.DESCENDING) sorted.reversed() else sorted
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val audiobooks: StateFlow<List<Song>> = combine(
        localMusicRepository.getAudiobooks(),
        _searchQuery
    ) { list, query ->
        if (query.isBlank()) list else list.filter {
            it.title.contains(query, ignoreCase = true) || it.album.contains(query, ignoreCase = true) ||
                it.artist.contains(query, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun toggleAudiobook(song: Song) {
        viewModelScope.launch { localMusicRepository.setMediaType(song.id, audiobook = !song.isAudiobook) }
    }

    val favoriteCount: StateFlow<Int> = localMusicRepository.getFavorites()
        .map { it.size }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val hiddenCount: StateFlow<Int> = localMusicRepository.hiddenCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Every song / chapter of one album or audiobook (both media types). */
    fun albumSongs(album: String, artist: String): kotlinx.coroutines.flow.Flow<List<Song>> =
        localMusicRepository.getSongsByAlbum(album, artist)
            .map { list -> list.sortedWith(compareBy<Song>({ it.trackNumber ?: Int.MAX_VALUE }, { it.title.lowercase() })) }

    fun rescan() { viewModelScope.launch { runCatching { localMusicRepository.scanMusic() } } }

    fun restoreHidden() { viewModelScope.launch { localMusicRepository.restoreHidden() } }

    fun selectTab(index: Int) { _selectedTab.value = index }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { toggleFavoriteUseCase(songId) }
    }

    fun setSortOption(option: SortOption) {
        viewModelScope.launch { userPreferencesRepository.setSortOption(option) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { userPreferencesRepository.setSortOrder(order) }
    }

    fun setBookSortOption(option: BookSortOption) {
        viewModelScope.launch { userPreferencesRepository.setBookSortOption(option) }
    }

    fun setBookSortOrder(order: SortOrder) {
        viewModelScope.launch { userPreferencesRepository.setBookSortOrder(order) }
    }

    fun deleteSong(songId: Long) {
        viewModelScope.launch { localMusicRepository.deleteSong(songId) }
    }
}
