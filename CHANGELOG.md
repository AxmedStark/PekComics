# Changelog

All notable changes to PekComics will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.38] - 2027-01-02
### Added
- **Home:** The dev app starts with the comics that come out this week and next week, day by day. You can show only one publisher, and a tap opens the series. With made-up comics until there is a server.

## [0.1.37] - 2027-01-02
### Added
- **Privacy Policy:** The sign-in page and Profile of the dev app open a page that says which data the app uses, why, and how to delete it.
- **Credits:** Profile of the dev app names the author of the free comics and the library that opens CBR files, with links to their licenses.

## [0.1.36] - 2027-01-02
### Removed
- **Going On Without An Account:** The dev app always asks you to sign in first, as PekSeries does. A comic from another app still opens without it.

## [0.1.35] - 2027-01-02
### Added
- **Delete Account:** The profile page deletes your account and the list of series you follow, after you confirm it with Google. Your comics stay on the phone. Only in the dev app.

## [0.1.34] - 2027-01-02
### Added
- **Profile:** The tab is a real profile page now: your photo, name and email, how many series you follow, and how many comics and pages you have read. Only in the dev app.

## [0.1.33] - 2027-01-02
### Added
- **Sign-in:** The dev app opens with a page to sign in with Google, or to continue without an account. Comics from other apps still open at once.
- **Profile:** A new tab to log out, or to sign in later.

## [0.1.32] - 2027-01-02
### Added
- **Firebase:** The dev app is connected to the Firebase project of PekComics. The sign-in will use it. The app for Google Play does not start Firebase until there is something to sign in for.

## [0.1.31] - 2027-01-01
### Changed
- **PDF and Zoom:** The code that draws the pages of a PDF and the code that zooms a page now come from pek-platform, shared with PekBooks. Nothing changes for the user.

## [0.1.30] - 2027-01-01
### Changed
- **Folder of Comics:** The code that finds the files in the chosen folder and copies files of other apps now comes from pek-platform, shared with PekBooks.
### Fixed
- **Same Comic in Two Folders:** Google Drive can show one file in two folders. Such a comic is now listed once.

## [0.1.29] - 2027-01-01
### Fixed
- **Covers:** After a new start of the app the covers are there at once, instead of staying grey for some seconds. The app now keeps the small covers of the last comics on the phone. A comic that has changed gets its new cover, and removed comics take their covers along.

## [0.1.28] - 2026-12-31
### Added
- **Following, Only in the Dev App:** A third tab shows the coming issues of all followed series, the next one first, and a list of these series. If some of them can't be loaded, the rest is still shown.

## [0.1.27] - 2026-12-31
### Added
- **Page of a Series, Only in the Dev App:** A tap on a found comic opens its page: what it is about, which issues are coming and which are out, with their dates.
- **Follow:** A button on that page. A followed comic has a mark in the search. It is kept on the phone, notifications come with the server.

## [0.1.26] - 2026-12-31
### Added
- **Search, Only in the Dev App:** a second tab finds comics and manga by title or publisher. It shows made-up comics until there is a server, so the app for Google Play has neither the tab nor its code.

## [0.1.25] - 2026-12-31
### Changed
- **Shared Code:** pek-platform 1.0.14, which has the sign-in with Google and the notifications. The app does not use them yet, so nothing changes for the user.

## [0.1.24] - 2026-12-31
### Changed
- **Shared code for files:** the safe reader of zips, the errors of files and the order of pages move to `pek-platform`, because PekBooks needs them too. Comics open as before.

## [0.1.23] - 2026-12-31
### Added
- **Free Comics:** "My comics" has a way to Pepper&Carrot by David Revoy (CC BY 4.0). Choose a language and an episode: the app downloads it, opens it in the reader and keeps it, to read without the internet.
### Changed
- **Removing:** the question before a copy is removed fits downloaded comics too.

## [0.1.22] - 2026-12-31
### Added
- **Free Comics, First Part:** the app can download episodes of Pepper&Carrot by David Revoy (CC BY 4.0) and keep them with the other comics, to read without the internet. The screen for it comes next.
- **Safe Downloads:** only from the site of the comic, with limits for the size of a page, the number of pages and the whole episode. An episode is kept as a whole or not at all.
- **Internet Permission:** the app has it from this version on. It only downloads, nothing about the user's comics is sent.

## [0.1.21] - 2026-12-31
### Added
- **Test and Release Tags:** `test-0.1.21.1` builds `devDebug` and `prodDebug` for the testers, `rel-0.1.21.1` builds the signed version for Google Play. The last number is the build number. A tag for another version than the one in `version.properties` is refused. The accounts and keys still have to be added on GitHub, the README says how.
- **Release Rules:** Only a commit on `main` with green checks and a changelog entry can be released, and only after an approval.
### Changed
- **Faster Checks:** Tests, the debug build with lint and the release build run at the same time. The test results are shown on the pull request.

## [0.1.20] - 2026-12-27
### Changed
- **License:** all rights reserved from this version on. The code is public to read, but nobody may reuse it. Versions up to 0.1.19 stay under the Apache License 2.0.

## [0.1.19] - 2026-12-27
### Added
- **Remove the folder:** the folder in "My comics" has a remove button. After a question the app forgets the folder and may not read it any more. The files stay on the phone, and so do the single comics in the app.

## [0.1.18] - 2026-12-27
### Added
- **Open one comic:** "My comics" has a button to open a single file, without choosing a folder. It also works for files in the Download folder.
### Changed
- **Single comics:** The place for comics that were opened one by one has this name now, because they no longer come only from other apps.

## [0.1.17] - 2026-12-27
### Fixed
- **Empty screen:** On Samsung phones the screen stayed empty when a comic was opened about four seconds after leaving PekComics. The app now asks for a new picture as soon as its window is in front.

## [0.1.16] - 2026-12-27
### Added
- **Open with PekComics:** Tap a CBZ, CBR or PDF file in a browser or a file app, and choose PekComics. The app makes its own copy and opens it in the reader. A file that can't be opened says why.

## [0.1.15] - 2026-12-27
### Added
- **Copies in "My comics":** Comics that came from other apps have a place of their own above the comics of your folder. They can be removed there, after a question. The original file stays.

## [0.1.14] - 2026-12-27
### Added
- **Copies:** A comic from another app can be copied into PekComics, because the permission to read it ends. The same file is kept only once, a broken one not at all, and 500 MB always stay free on the phone. Nothing uses it yet.

## [0.1.13] - 2026-12-27
### Added
- **Webtoons:** Choose "Top to bottom" at the top of the reader, and all pages follow each other in one long strip, as wide as the screen.

## [0.1.12] - 2026-12-27
### Added
- **Manga:** A comic can be read from right to left. Choose it with the two arrows at the top of the reader, and the app remembers it for this comic.

## [0.1.11] - 2026-12-27
### Added
- **PDF Files:** The app opens comics in PDF files too. Android itself draws the pages, in a separate process without any rights. Files with a password cannot be opened, and the app says so.

## [0.1.10] - 2026-12-27
### Added
- **CBR Files:** The app opens comics in CBR files too. A separate process without any rights reads them, so a harmful file cannot get at the app or its data. Files with a password cannot be opened, and neither can files from before 2013 that have all pages packed as one block. The app says so.

## [0.1.9] - 2026-12-27
### Added
- **My Comics:** The app now starts with your comics: choose a folder once, and you see their covers and how far you have read each one. Tap one to read it, pull the list down to find new files.

## [0.1.8] - 2026-12-27
### Added
- **Your Folder:** The app can find the comics in a folder that you pick, also in the folders inside it. It gets no other files to see, and Android remembers the folder. No screen uses it yet.

## [0.1.7] - 2026-12-27
### Added
- **Zoom:** Zoom into a page with two fingers or a double tap. One finger moves the page, and turns it at the edge. A page stays sharp when it is zoomed in, and is whole again when you come back to it.
- **Full Screen:** A tap on the page also hides the clock and the buttons of the phone.

## [0.1.6] - 2026-12-27
### Added
- **Reader:** Swipe through the pages of a comic, with the page number at the bottom. It goes on at the page where you stopped. A tap hides everything but the page. A broken page can be tried again and doesn't stop the others. No screen leads to it yet, the list of your comics comes later.

## [0.1.5] - 2026-12-27
### Added
- **Your Files:** The app can open a comic where it is on the phone, without copying it, and show its pages. Only two pages are read at the same time, to save memory. No screen uses it yet.

## [0.1.4] - 2026-12-27
### Added
- **Last Page:** The app can remember the last page of every comic, in a database on the phone. The reader will use it to go on where you stopped.

### Security
- **No Backup:** Android no longer uploads the data of the app to the backup of the Google account. The names of your files would have been in it.

## [0.1.3] - 2026-12-27
### Added
- **Pages Become Pictures:** An open comic gives its pages as pictures, not larger than the screen needs. A page that stops halfway shows what is there.
- **No Crash from Huge Pages:** The size of a page is checked before it takes memory. A gigantic one gives a clear error, and a large one is made smaller.

## [0.1.2] - 2026-12-27
### Added
- **Open CBZ Files:** `core:archive` opens a comic from where it is, without copying it, and puts the pages in the right order: page 10 comes after page 9. No screen uses it yet.
- **Safe with Any File:** The number and the size of the pages are limited. A file that is damaged, locked, empty, too large or no comic gives a clear error, and one bad page doesn't affect the others.

## [0.1.1] - 2026-12-27
### Changed
- **Duck Icon:** the app icon is now the PekSeries duck, holding a sign that says "PekComics". It also has a one-color version for phones with themed icons.

## [0.1.0] - 2026-12-27
### Added
- **First App:** PekComics can be built and opened. It shows its name and has an icon of its own, but no comics yet.
- **Shared Code:** The build, the design and the test tools come from `pek-platform`, the same as in PekSeries.
- **Checks:** Every pull request is checked on GitHub: code format, detekt, lint, all tests with their coverage, the debug and the release build. Dependabot suggests updates once a week.
