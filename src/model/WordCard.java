package model;

public class WordCard {
    public final String word;
    public final String category;

    // Optional: stored as RELATIVE path like "images/abc123.png"
    // Resolve it via repo.resolveLocalAsset(imageRelPath) when you need the actual file.
    public final String imageRelPath;

    public WordCard(String word, String category, String imageRelPath) {
        this.word = word;
        this.category = category;
        this.imageRelPath = imageRelPath;
    }

    public boolean hasImage() {
        return imageRelPath != null && !imageRelPath.isBlank();
    }

    @Override
    public String toString() {
        return word + " (" + category + ")" + (hasImage() ? " [img]" : "");
    }
}

