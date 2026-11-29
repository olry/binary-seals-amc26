package binary.seals.amc26.ui.avatar

/** One-off feedback to show once (e.g. a snackbar), then call onMessageShown. */
sealed interface AvatarMessage {
    /** The item isn't unlocked yet. */
    data object ItemLocked : AvatarMessage

    /** No item has that id (should not happen with real buttons). */
    data object UnknownItem : AvatarMessage

    /** That place already has a stamp. */
    data object AlreadyVisited : AvatarMessage

    /** The scanned QR code isn't one of our stamp codes. */
    data object InvalidQr : AvatarMessage

    /** The QR code is ours but its place isn't in the app's events. */
    data object UnknownPlace : AvatarMessage

    /** Demo: everything is ready, scan [eventTitle] to complete the passport. */
    data class DemoReady(val eventTitle: String) : AvatarMessage

    /** Demo: progress was reset. */
    data object DemoReset : AvatarMessage

    /** Debug button: every place is already stamped. */
    data object NothingLeftToVisit : AvatarMessage

    /** Data couldn't be loaded or saved (e.g. a broken JSON file). The rest of the state is the last good one. */
    data object LoadFailed : AvatarMessage
}
