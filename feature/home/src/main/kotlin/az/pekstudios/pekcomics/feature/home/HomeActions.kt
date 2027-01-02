package az.pekstudios.pekcomics.feature.home

import az.pekstudios.pekcomics.core.model.SeriesId

/** What can be tapped on the page. */
internal data class HomeActions(
    val onWeek: (Week) -> Unit = {},
    val onPublisher: (String?) -> Unit = {},
    val onSeries: (SeriesId) -> Unit = {},
    val onRetry: () -> Unit = {},
)
