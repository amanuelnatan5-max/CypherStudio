package com.project365.storage

import java.awt.Desktop
import java.io.File
import java.net.URI
import java.util.prefs.Preferences
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

actual object ProgressStorage {
    private val prefs: Preferences by lazy { Preferences.userRoot().node("com/project365") }

    actual fun loadCompletedDates(): String = prefs.get("completedDates", "")
    actual fun saveCompletedDates(value: String) = saveValue("completedDates", value)
    actual fun loadValue(key: String, fallback: String): String = prefs.get(key, fallback)

    actual fun saveValue(key: String, value: String) {
        prefs.put(key, value)
        prefs.flush()
    }
}

actual object BackupExporter {
    actual fun export(backupJson: String) {
        try {
            val chooser = JFileChooser()
            chooser.dialogTitle = "Save PROJECT 365 backup"
            chooser.selectedFile = File("PROJECT_365_Backup.json")
            chooser.fileFilter = FileNameExtensionFilter("PROJECT 365 backup (*.json)", "json")
            if (chooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
                var file = chooser.selectedFile
                if (!file.name.endsWith(".json", ignoreCase = true)) file = File(file.parentFile, file.name + ".json")
                file.writeText(backupJson, Charsets.UTF_8)
                try {
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().mail(URI("mailto:?subject=PROJECT%20365%20Progress%20Backup&body=Please%20attach%20the%20PROJECT_365_Backup.json%20file%20you%20just%20saved."))
                    }
                } catch (_: Throwable) {}
            }
        } catch (_: Throwable) {}
    }
}
