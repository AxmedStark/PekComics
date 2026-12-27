package az.pekstudios.pekcomics.core.archive.rar

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process
import az.pekstudios.pekcomics.core.archive.ArchiveLimits

/**
 * Reads RAR files in a process of its own. The library for them is written in C, where a harmful
 * file can crash the process or even take it over. This process has no permissions, no internet
 * and no access to the data of the app, so there is nothing to take. It only gets the open file.
 *
 * The Application of the app starts in this process as well. What it does there must not need any of that.
 */
internal class RarService : Service() {

    override fun onBind(intent: Intent): IBinder =
        RarBinder(ArchiveLimits(), giveUp = { Process.killProcess(Process.myPid()) }, open = ::LibArchiveFile)
}
