package ru.omgtu.kolokhmatov.rapcatalog.domain

// Страница каталога и сколько всего записей по запросу на сервере.
// offline — сети не было, страница взята из сохранённого в прошлые запуски.
data class ArtistPage(
    val artists: List<Artist>,
    val total: Int,
    val offline: Boolean = false,
)

// Карточка артиста; offline — как у страницы.
data class LoadedArtist(
    val artist: Artist,
    val offline: Boolean = false,
)
