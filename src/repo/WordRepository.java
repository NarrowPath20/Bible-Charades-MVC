package repo;

import javax.imageio.ImageIO;
import javax.swing.JOptionPane;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class WordRepository {
    private final Path dataDir = Paths.get(System.getProperty("user.home"), ".biblecharades");
    private final Path dataFile = dataDir.resolve("words_v1.txt");

    // Images stored beside the DB file: ~/.biblecharades/images/
    private final Path imagesDir = dataDir.resolve("images");

    // category -> list of entries (word + optional imageRelPath)
    private final LinkedHashMap<String, List<WordEntry>> categories = new LinkedHashMap<>();

    /** Word entry with optional image reference (relative to dataDir) */
    public static class WordEntry {
        public final String text;
        public final String imageRelPath; // nullable

        public WordEntry(String text, String imageRelPath) {
            this.text = text;
            this.imageRelPath = imageRelPath;
        }

        public boolean hasImage() {
            return imageRelPath != null && !imageRelPath.isBlank();
        }
    }

    public synchronized void loadOrSeed() {
        try {
            if (Files.exists(dataFile)) load();
            else {
                seedDefaultsFromSpec(); // defaults have no images
                save();
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Failed to load/save word list:\n" + e.getMessage(),
                    "Word List Error", JOptionPane.ERROR_MESSAGE);
            categories.clear();
            seedDefaultsFromSpec();
        }
    }

    private void ensureDir() throws IOException {
        if (!Files.exists(dataDir)) Files.createDirectories(dataDir);
    }

    private void ensureImagesDir() throws IOException {
        ensureDir();
        if (!Files.exists(imagesDir)) Files.createDirectories(imagesDir);
    }

    /**
     * BACKWARD COMPATIBLE LOADER:
     * - old lines: "Building an Ark"
     * - new lines: "Building an Ark | img=images/abc.png"
     */
    public synchronized void load() throws IOException {
        categories.clear();
        List<String> lines = Files.readAllLines(dataFile, StandardCharsets.UTF_8);
        String currentCat = null;

        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) continue;

            if (line.startsWith("[") && line.endsWith("]")) {
                currentCat = line.substring(1, line.length() - 1).trim();
                categories.putIfAbsent(currentCat, new ArrayList<>());
            } else if (currentCat != null) {
                WordEntry parsed = parseWordLine(line);
                if (parsed != null && parsed.text != null && !parsed.text.isBlank()) {
                    categories.get(currentCat).add(parsed);
                }
            }
        }
    }

    /**
     * Writes v1 format with OPTIONAL metadata appended.
     * Still uses words_v1.txt and is readable by the older loader (it would just treat the whole line as a word),
     * but your new loader reads the metadata properly.
     */
    public synchronized void save() throws IOException {
        ensureDir();
        try (BufferedWriter w = Files.newBufferedWriter(dataFile, StandardCharsets.UTF_8)) {
            w.write("# BibleCharades word list v1\n");
            for (Map.Entry<String, List<WordEntry>> e : categories.entrySet()) {
                w.write("[" + e.getKey() + "]\n");
                for (WordEntry entry : e.getValue()) {
                    if (entry != null && entry.hasImage()) {
                        w.write(entry.text + " | img=" + entry.imageRelPath);
                    } else if (entry != null) {
                        w.write(entry.text);
                    }
                    w.write("\n");
                }
                w.write("\n");
            }
        }
    }

    /** Clears ALL categories and words from the local database file */
    public synchronized void clearAll() throws IOException {
        categories.clear();
        save(); // rewrites file as empty (just header)
    }

    // ============================================================
    // Image file import + association (BACKWARD COMPATIBLE storage)
    // ============================================================

    /**
     * Copies a user-selected image file into ~/.biblecharades/images
     * and returns a RELATIVE path to store in words_v1.txt, like:
     *   "images/abc123.png"
     *
     * IMPORTANT: This method does "hard validation" to ensure the selected file
     * is a real, decodable image (not just a renamed .docx, etc).
     */
    public synchronized String importImageToLocal(File chosen) throws IOException {
        if (chosen == null) return null;

        // HARD VALIDATION: confirm the file is actually an image we can decode
        BufferedImage probe = ImageIO.read(chosen);
        if (probe == null) {
            throw new IOException(
                    "The selected file is not a valid image.\n\n" +
                            "Please choose a PNG, JPG, or GIF file."
            );
        }

        ensureImagesDir();

        String name = chosen.getName();
        String ext = ".png";
        int dot = name.lastIndexOf('.');
        if (dot >= 0 && dot < name.length() - 1) {
            String rawExt = name.substring(dot).toLowerCase(Locale.ROOT);
            if (rawExt.equals(".png") || rawExt.equals(".jpg") || rawExt.equals(".jpeg") || rawExt.equals(".gif")) {
                ext = rawExt;
            }
        }

        String fileName = UUID.randomUUID().toString().replace("-", "") + ext;
        Path dest = imagesDir.resolve(fileName);

        Files.copy(chosen.toPath(), dest, StandardCopyOption.REPLACE_EXISTING);

        return "images/" + fileName;
    }

    /**
     * Converts a stored relative asset path (e.g. "images/abc.png")
     * into an absolute file path under ~/.biblecharades/
     */
    public synchronized Path resolveLocalAsset(String relPath) {
        if (relPath == null || relPath.isBlank()) return null;
        return dataDir.resolve(relPath);
    }

    public Path getImagesDir() { return imagesDir; }

    /**
     * Associate an image with a word (copies the file locally first).
     * Updates the entry and saves words_v1.txt with "| img=images/...."
     */
    public synchronized void setWordImage(String category, String wordText, File chosenImage) throws IOException {
        if (category == null || wordText == null || chosenImage == null) return;
        category = category.trim();
        wordText = wordText.trim();
        if (category.isEmpty() || wordText.isEmpty()) return;

        List<WordEntry> list = categories.get(category);
        if (list == null) return;

        String rel = importImageToLocal(chosenImage);
        if (rel == null || rel.isBlank()) return;

        for (int i = 0; i < list.size(); i++) {
            WordEntry e = list.get(i);
            if (e != null && e.text.equalsIgnoreCase(wordText)) {
                list.set(i, new WordEntry(e.text, rel));
                save();
                return;
            }
        }
    }

    /** Remove image association (does NOT delete the image file; keeps it simple & safe) */
    public synchronized void clearWordImage(String category, String wordText) throws IOException {
        if (category == null || wordText == null) return;
        category = category.trim();
        wordText = wordText.trim();
        if (category.isEmpty() || wordText.isEmpty()) return;

        List<WordEntry> list = categories.get(category);
        if (list == null) return;

        for (int i = 0; i < list.size(); i++) {
            WordEntry e = list.get(i);
            if (e != null && e.text.equalsIgnoreCase(wordText)) {
                list.set(i, new WordEntry(e.text, null));
                save();
                return;
            }
        }
    }

    // ============================================================
    // Bulk category image helpers (used by ManageWordsDialog)
    // ============================================================

    /**
     * Apply ONE image to ALL words in a category.
     * Copies the file locally once, then sets every word to reference that same local image.
     */
    public synchronized void setCategoryImage(String category, File chosenImage) throws IOException {
        if (category == null || chosenImage == null) return;
        category = category.trim();
        if (category.isEmpty()) return;

        List<WordEntry> list = categories.get(category);
        if (list == null) return;

        String rel = importImageToLocal(chosenImage);
        if (rel == null || rel.isBlank()) return;

        for (int i = 0; i < list.size(); i++) {
            WordEntry e = list.get(i);
            if (e != null) list.set(i, new WordEntry(e.text, rel));
        }
        save();
    }

    /** Remove image associations from ALL words in a category (does NOT delete files) */
    public synchronized void clearCategoryImages(String category) throws IOException {
        if (category == null) return;
        category = category.trim();
        if (category.isEmpty()) return;

        List<WordEntry> list = categories.get(category);
        if (list == null) return;

        for (int i = 0; i < list.size(); i++) {
            WordEntry e = list.get(i);
            if (e != null) list.set(i, new WordEntry(e.text, null));
        }
        save();
    }

    /** Returns true if the given word currently has an image associated */
    public synchronized boolean wordHasImage(String category, String wordText) {
        if (category == null || wordText == null) return false;
        category = category.trim();
        wordText = wordText.trim();
        if (category.isEmpty() || wordText.isEmpty()) return false;

        List<WordEntry> list = categories.get(category);
        if (list == null) return false;

        for (WordEntry e : list) {
            if (e != null && e.text.equalsIgnoreCase(wordText)) {
                return e.hasImage();
            }
        }
        return false;
    }

    // ============================================================
    // Defaults (no images)
    // ============================================================

    /** Public so Presenter menu can reset defaults */
    public synchronized void seedDefaultsFromSpec() {
        categories.clear();

        putAll("Simple Actions", Arrays.asList(
                "Building an Ark", "Herding Sheep", "Casting a Net", "Fishing with a Rod",
                "Searching for a Lost Sheep", "Planting Seeds", "Harvesting Grain",
                "Blowing a Trumpet", "Writing on Stone Tablets", "Carrying a Cross",
                "Knocking at the Door", "Anointing with Oil", "Praying on Knees",
                "Fasting", "Preaching on a Hill", "Climbing a Tree", "Throwing a Cloak",
                "Breaking Bread and Sharing", "Casting Lots", "Running from Temptation",
                "Dancing Like David", "Knocking Down an Idol", "Putting on Armor",
                "Lighting an Oil Lamp", "Unrolling a Scroll", "Mending a Net"
        ));

        putAll("Parables & Scenes", Arrays.asList(
                "Good Samaritan Helping", "Prodigal Son Returning",
                "Lost Sheep Celebration", "Sower Scattering Seed",
                "House on the Rock", "Hidden Treasure Found",
                "Workers in the Vineyard", "Unforgiving Servant",
                "Investing the Talents", "Humble Prayer"
        ));

        putAll("People — Signature Moves", Arrays.asList(
                "Moses Raising Staff", "Joshua Marching Jericho", "Gideon with Torch and Jar",
                "Samson Breaking Ropes", "Ruth Gleaning", "David Playing a Harp",
                "Solomon Reading a Scroll", "Elijah Praying", "Elisha Tossing a Stick",
                "Esther Approaching the King", "Daniel Praying by Window",
                "John the Baptist Baptizing", "Peter Casting a Net",
                "Zacchaeus Climbing", "Paul Writing a Letter", "Barnabas Encouraging",
                "Timothy Teaching"
        ));

        putAll("Church & Community", Arrays.asList(
                "Sharing a Meal", "Breaking Bread",
                "Reading a Scroll Aloud",
                "Singing Psalms", "Taking Up an Offering", "Traveling by Boat",
                "Tentmaking", "Shaking Dust from Sandals"
        ));
    }

    private void putAll(String cat, List<String> words) {
        List<WordEntry> list = new ArrayList<>();
        for (String w : words) list.add(new WordEntry(w, null));
        categories.put(cat, list);
    }

    // ============================================================
    // CRUD API (kept similar to your original signatures)
    // ============================================================

    /** Snapshot of entries (used by GameModel to build WordCards) */
    public synchronized LinkedHashMap<String, List<WordEntry>> snapshot() {
        LinkedHashMap<String, List<WordEntry>> copy = new LinkedHashMap<>();
        for (Map.Entry<String, List<WordEntry>> e : categories.entrySet()) {
            copy.put(e.getKey(), new ArrayList<>(e.getValue()));
        }
        return copy;
    }

    public synchronized List<String> categories() {
        return new ArrayList<>(categories.keySet());
    }

    /** Returns just the word text list (for existing UI lists) */
    public synchronized List<String> wordsIn(String category) {
        List<WordEntry> list = categories.get(category);
        if (list == null) return new ArrayList<>();
        List<String> out = new ArrayList<>();
        for (WordEntry e : list) out.add(e.text);
        return out;
    }

    public synchronized void addCategory(String name) throws IOException {
        String n = name.trim();
        if (n.isEmpty()) return;
        if (!categories.containsKey(n)) {
            categories.put(n, new ArrayList<>());
            save();
        }
    }

    public synchronized void renameCategory(String oldName, String newName) throws IOException {
        if (oldName == null || newName == null) return;
        oldName = oldName.trim();
        newName = newName.trim();
        if (oldName.isEmpty() || newName.isEmpty() || oldName.equals(newName)) return;
        if (!categories.containsKey(oldName)) return;
        if (categories.containsKey(newName)) return;

        List<WordEntry> list = categories.remove(oldName);
        categories.put(newName, list);
        save();
    }

    public synchronized void removeCategory(String name) throws IOException {
        if (name == null) return;
        categories.remove(name);
        save();
    }

    public synchronized void addWord(String category, String word) throws IOException {
        if (category == null || word == null) return;
        category = category.trim();
        word = word.trim();
        if (category.isEmpty() || word.isEmpty()) return;

        categories.putIfAbsent(category, new ArrayList<>());
        List<WordEntry> list = categories.get(category);

        for (WordEntry e : list) {
            if (e.text.equalsIgnoreCase(word)) return;
        }
        list.add(new WordEntry(word, null));
        save();
    }

    public synchronized void removeWord(String category, String word) throws IOException {
        if (category == null || word == null) return;
        List<WordEntry> list = categories.get(category);
        if (list != null) {
            list.removeIf(e -> e != null && e.text.equalsIgnoreCase(word));
            save();
        }
    }

    public Path getDataDir() { return dataDir; }
    public Path getDataFile() { return dataFile; }

    // ============================================================
    // Parsing helpers
    // ============================================================

    /**
     * Parse a line that is either:
     *  - "Word Text"
     *  - "Word Text | img=images/abc.png"
     *
     * Backward compatible: if no metadata, imageRelPath is null.
     */
    private WordEntry parseWordLine(String line) {
        if (line == null) return null;
        String raw = line.trim();
        if (raw.isEmpty()) return null;

        String wordText = raw;
        String img = null;

        int pipe = raw.indexOf('|');
        if (pipe >= 0) {
            wordText = raw.substring(0, pipe).trim();
            String meta = raw.substring(pipe + 1).trim();

            // allow multiple metadata tokens separated by whitespace, e.g. "img=... foo=..."
            for (String token : meta.split("\\s+")) {
                token = token.trim();
                if (token.startsWith("img=")) {
                    img = token.substring("img=".length()).trim();
                }
            }
        }

        if (wordText == null || wordText.isBlank()) return null;
        if (img != null && img.isBlank()) img = null;

        return new WordEntry(wordText, img);
    }
}