package az.pekstudios.pekcomics.core.archive.rar;

import android.os.ParcelFileDescriptor;

/**
 * What the app asks the process that reads RAR files. The answers go through a pipe, as plain numbers and bytes.
 * Each one starts with a number: how much follows, or below zero what is wrong with the file.
 */
oneway interface IRarService {

    /** The answer is where the pages are in the archive, in reading order. */
    void findPages(in ParcelFileDescriptor rar, in ParcelFileDescriptor answer);

    /** The answer is the content of the page. */
    void readPage(in ParcelFileDescriptor rar, int position, in ParcelFileDescriptor answer);
}
