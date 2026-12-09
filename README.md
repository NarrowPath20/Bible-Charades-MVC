# Bible Charades MVC

Bible Charades MVC is a Java Swing desktop game for hosting Bible-themed charades. The **Presenter** window shows the host the current prompt and controls. The **Public** window gives the audience an optional category clue and keeps the answer hidden until the host reveals it. Both windows run on one computer and work with a single monitor or a second display such as a TV or projector.

## Download and run

1. Install [Java 24](https://jdk.java.net/archive/) or a newer version with desktop support.
2. Download [Bible Charades MVC.jar](https://github.com/NarrowPath20/Bible-Charades-MVC/raw/refs/heads/master/Bible%20Charades%20MVC.jar).
3. Open a terminal in the download folder and run:

   ```sh
   java -jar "Bible Charades MVC.jar"
   ```

The game runs offline using Java's standard library. If the command fails, run `java -version` to check which Java installation the terminal is using.

## Host a game

1. Keep the Presenter window facing the host and put the Public window where the audience can see it. With two or more displays, the game opens the Presenter on the primary screen and the Public window fullscreen on a secondary screen. With one display, both windows open in windowed mode.
2. Show the prompt privately to the actor, who acts it out without speaking while the audience guesses. The Public window displays **Guess!** and shows the category when **Show category on Public screen** is checked.
3. Reveal the answer when the round ends, then advance to the next prompt. If the card has an image, it appears as a background when revealed. **Show image preview on Presenter** controls the host's preview.

Use these controls while the Presenter window is focused.

| Key | Action |
| --- | --- |
| Left arrow | Go to the previous card and hide its answer. |
| Right arrow | Go to the next card and hide its answer. |
| Up arrow | Reveal the current answer on the Public window. |
| Down arrow | Hide the current answer again. |

The deck starts shuffled, and navigation wraps at both ends. **Shuffle Deck** reshuffles all prompts and starts at the first card with its answer hidden.

### Public display controls

- Use **View → Send Public Window to…** to move the audience window to a different screen and enter fullscreen.
- Use **View → Toggle Public Fullscreen** or double-click the Public window to switch between fullscreen and windowed mode.
- Use **View → Public Window Mode** to choose borderless fullscreen (the default) or exclusive fullscreen.
- Use **View → Keep Public On Top** to control whether the Public window stays above other windows. If it covers the Presenter on a single monitor, turn this option off.

Close the Presenter window to exit the game.

## Manage prompts and images

On first launch, the game creates a local deck with 61 prompts in four categories: Simple Actions, Parables & Scenes, People — Signature Moves, and Church & Community.

Open **Words → Manage Word List…** to add, rename, or delete categories and to add or delete prompts within the selected category. The game reloads and reshuffles its deck after list changes.

- Select a word and choose **Set Image** to attach a PNG, JPEG, or GIF. **Clear Image** removes the association.
- Select a category and choose **Set Category Image** to apply the same image to all its current prompts. You can set an individual word's image afterward. **Clear Category Images** removes all image associations for that category.
- The app copies imported images into its local data folder. Clearing an association leaves the copied image file in that folder.

**Words → Reset to Defaults** replaces the local word list with the original prompts. **Words → Clear All (Empty Database)** empties the list so you can start from scratch. The empty list persists after restarting.

### Data and backups

Use **Words → Open Data Folder** to find the app's local files. The folder is `.biblecharades` in your user home directory, for example `C:\Users\<username>\.biblecharades` on Windows or `~/.biblecharades` on macOS and Linux.

| File or directory | Contents |
| --- | --- |
| `words_v1.txt` | The UTF-8 word list. It uses `[Category]` headers and one prompt per line, with optional metadata such as `Building an Ark \| img=images/ark.png`. |
| `images/` | Local copies of imported images. Image paths in the word list are relative to `.biblecharades`. |

To back up or move a custom deck, close the game and copy the entire `.biblecharades` folder. To restore it, close the game and place the backed-up folder in your user home directory before launching again.

## Build from source

### IntelliJ IDEA

1. Open the repository folder as a project and select JDK 24 as the project SDK.
2. Run `app.BibleCharadesApp` to launch the game from source.
3. To package a JAR, select **Build → Build Artifacts → Bible Charades MVC:jar → Build**. IntelliJ writes `out/artifacts/Bible_Charades_MVC_jar/Bible Charades MVC.jar`.

### Command line (PowerShell)

With JDK 24 or newer on your `PATH`, run the following from the repository root. The build output goes into a fresh directory under `out`.

```powershell
$buildDir = New-Item -ItemType Directory -Path (Join-Path 'out' ([guid]::NewGuid().ToString()))
$classes = New-Item -ItemType Directory -Path (Join-Path $buildDir.FullName 'classes')
$sources = Get-ChildItem -LiteralPath src -Recurse -Filter '*.java' -File
javac -encoding UTF-8 --release 24 -d $classes.FullName $sources.FullName
if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
$jarPath = Join-Path $buildDir.FullName 'Bible Charades MVC.jar'
jar --create --file $jarPath --manifest src/META-INF/MANIFEST.MF -C $classes.FullName .
if ($LASTEXITCODE -ne 0) { throw 'JAR packaging failed' }
java -jar $jarPath
```

## Project layout

| Path | Responsibility |
| --- | --- |
| `src/app/` | `BibleCharadesApp` starts Swing, loads the word list, and connects the model, controller, and windows. |
| `src/model/` | `GameModel` builds and navigates the deck, tracks answer visibility and the category clue, and uses `WordCard` for each prompt. `GameListener` is the change callback for views. |
| `src/controller/` | `GameController` applies game actions, notifies the views, triggers slide animations, and routes Public window commands. |
| `src/view/` | `PresenterView`, `PublicView`, and `ManageWordsFrame` implement the three windows. `FitText` scales audience text to fit the available space. |
| `src/repo/` | `WordRepository` seeds the default prompts, reads and writes the local word list, and imports images. |
| `src/util/` | Desktop helpers handle monitor placement, fullscreen modes, and opening the data folder. |
| `src/META-INF/MANIFEST.MF` | Declares `app.BibleCharadesApp` as the JAR entry point. |
| `.idea/artifacts/` | Stores the IntelliJ JAR build configuration. |
