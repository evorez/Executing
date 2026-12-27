package `in`.evorez.executing.ui.screens.settings


internal enum class EncryptedExportTarget {
    LOCAL_FILE,
    SHARE_ENCRYPTED,
    DRIVE_LINK_FILE,
    DRIVE_SYNC_NOW,
    DRIVE_LINK_FOLDER
}

internal enum class PlaintextExportTarget {
    LOCAL_FILE,
    DRIVE_LINK_FILE,
    DRIVE_SYNC_NOW,
    DRIVE_LINK_FOLDER
}
