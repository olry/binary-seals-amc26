package binary.seals.amc26.ui.passport

import androidx.annotation.DrawableRes
import binary.seals.amc26.R
import binary.seals.amc26.model.Event
import binary.seals.amc26.model.Visit

/**
 * A passport badge. Every event has its own: its photo in the stamp frame, with the art of its theme
 * (the `badge` in events.json, one of [passportBadges]) as an emblem. The theme entries themselves are the
 * templates; the hackathon one is a real badge, earned by any stamp at all ([anyVisit]).
 */
data class PassportBadge(
    val id: String,
    val title: String,
    val tag: String,
    /** Round illustration, rebuilt from the Figma (res/drawable/badge_art_*). */
    @param:DrawableRes val art: Int,
    val anyVisit: Boolean = false,
    /** Short line under the title on the unlock screen. */
    val tagline: String = "",
    /** The event this badge belongs to, null for a theme template or the any-visit badge. */
    val eventId: String? = null,
    /** The event's photo, shown in the frame under the emblem. Null = the art fills the frame. */
    val photo: String? = null,
) {
    val isEventBadge: Boolean get() = eventId != null
}

data class BadgeProgress(
    val badge: PassportBadge,
    /** When the first qualifying stamp was earned, null if locked. */
    val earnedAt: Long?,
) {
    val isEarned: Boolean get() = earnedAt != null
}

/** Does a visit at [visit] earn [badge]? */
private fun PassportBadge.earnedBy(visit: Visit): Boolean = when {
    anyVisit -> true
    eventId != null -> visit.event.id == eventId
    else -> visit.event.badgeId == id
}

/** Most recently earned first, then the locked ones in catalog order. */
fun badgeProgress(visits: List<Visit>, catalog: List<PassportBadge> = passportBadges): List<BadgeProgress> =
    catalog
        .map { badge -> BadgeProgress(badge, visits.filter { badge.earnedBy(it) }.minOfOrNull { it.stamp.earnedAt }) }
        .sortedByDescending { it.earnedAt ?: Long.MIN_VALUE }

/**
 * The badge a stamp at [event] earns: the event's own, built on its theme. Null if the theme is unknown.
 * The hackathon theme is also the any-visit badge; the event badge built on it is still earned by that event alone.
 */
fun badgeFor(event: Event, catalog: List<PassportBadge> = passportBadges): PassportBadge? {
    val theme = catalog.find { it.id == event.badgeId } ?: return null
    return theme.copy(
        id = event.id,
        title = event.title,
        eventId = event.id,
        photo = event.imageUrl.ifEmpty { null },
        anyVisit = false,
    )
}

/**
 * The passport's whole collection: one badge per event of [events] (in their order), then the any-visit badges.
 * Events with an unknown theme are skipped.
 */
fun eventBadges(events: List<Event>, catalog: List<PassportBadge> = passportBadges): List<PassportBadge> =
    events.mapNotNull { badgeFor(it, catalog) } + catalog.filter { it.anyVisit }

val passportBadges = listOf(
    PassportBadge("velo", "Mordu de vélo", "MTL · VÉLO", R.drawable.badge_art_velo, tagline = "Pédaler sur l'île"),
    PassportBadge("erable", "Cabane à sucre", "MTL · ÉRABLE", R.drawable.badge_art_erable, tagline = "Le temps des sucres"),
    PassportBadge("poutine", "Poutine", "MTL · POUTINE", R.drawable.badge_art_poutine, tagline = "Frites, fromage, sauce"),
    PassportBadge("stade", "Stade olympique", "MTL · STADE", R.drawable.badge_art_stade, tagline = "Le géant du Parc olympique"),
    PassportBadge("musique", "Mélomane", "MTL · MUSIQUE", R.drawable.badge_art_musique, tagline = "La musique dans la peau"),
    PassportBadge("musee", "Rat de musée", "MTL · MUSÉE", R.drawable.badge_art_musee, tagline = "L'art à portée de main"),
    PassportBadge("glace", "Sur la glace", "MTL · GLACE", R.drawable.badge_art_glace, tagline = "Patins aux pieds"),
    PassportBadge("quartier", "Hors des sentiers battus", "MTL · QUARTIER", R.drawable.badge_art_quartier, tagline = "Loin des sentiers touristiques"),
    PassportBadge(
        "hackathon", "Hackathon AMC", "AMC · 24 H", R.drawable.badge_art_hackathon,
        anyVisit = true, tagline = "24 h pour coder",
    ),
    PassportBadge("parc", "Pique-nique au parc", "MTL · PARC", R.drawable.badge_art_parc, tagline = "Un après-midi au soleil"),
)
