package az.pekstudios.pekcomics.core.archive.pdf

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import az.pekstudios.pekcomics.core.archive.ArchiveLimits
import az.pekstudios.pekcomics.core.archive.rar.RarService

/**
 * Draws PDF files in a process of its own, for the same reasons as [RarService]. Android's own code for them
 * is written in C++ as well, and Android asks apps to use it like this for files from anywhere.
 */
internal class PdfService : Service() {

    override fun onBind(intent: Intent): IBinder =
        PdfBinder(ArchiveLimits(), giveUp = { Process.killProcess(Process.myPid()) }, open = ::AndroidPdf)
}
