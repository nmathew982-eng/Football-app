package com.example.data

/**
 * Single configurable image source for official club crests and player faces.
 * Swap [crestBaseUrl] / [playerPhotoBaseUrl] to your own storage bucket or licensed
 * sports data API without modifying any UI component.
 *
 * When a record has an explicit absolute URL in `crestUrl` / `photoUrl`, that is used
 * directly. Relative paths are resolved against the configured base URL. Empty values
 * fall back cleanly to circular monogram badges / player initials.
 */
object FanzoneMediaConfig {
  var crestBaseUrl: String = ""
  var playerPhotoBaseUrl: String = ""

  fun resolveCrestUrl(team: Team?): String? {
    val raw = team?.crestUrl?.trim().orEmpty()
    if (raw.isEmpty()) return null
    if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("content://")) {
      return raw
    }
    return if (crestBaseUrl.isNotBlank()) {
      "${crestBaseUrl.trimEnd('/')}/${raw.trimStart('/')}"
    } else null
  }

  fun resolvePlayerPhotoUrl(player: Player): String? {
    val raw = player.photoUrl.trim()
    if (raw.isEmpty()) return null
    if (raw.startsWith("http://") || raw.startsWith("https://") || raw.startsWith("content://")) {
      return raw
    }
    return if (playerPhotoBaseUrl.isNotBlank()) {
      "${playerPhotoBaseUrl.trimEnd('/')}/${raw.trimStart('/')}"
    } else null
  }
}
