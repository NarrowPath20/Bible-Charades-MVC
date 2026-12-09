package model;

import java.util.*;
import repo.WordRepository;

public class GameModel {
    private final WordRepository repo;
    private final List<WordCard> deck = new ArrayList<>();
    private int index = -1;
    private boolean revealed = false;
    private boolean showClueOnPublic = true;

    public GameModel(WordRepository repo) {
        this.repo = repo;
        reloadFromRepository();
    }

    public synchronized void reloadFromRepository() {
        deck.clear();

        // UPDATED: snapshot now returns WordEntry (text + optional imageRelPath)
        LinkedHashMap<String, List<WordRepository.WordEntry>> snap = repo.snapshot();

        for (Map.Entry<String, List<WordRepository.WordEntry>> e : snap.entrySet()) {
            String cat = e.getKey();
            for (WordRepository.WordEntry we : e.getValue()) {
                if (we == null) continue;
                String w = (we.text == null) ? "" : we.text.trim();
                if (w.isEmpty()) continue;

                deck.add(new WordCard(w, cat, we.imageRelPath));
            }
        }

        shuffle();
        index = deck.isEmpty() ? -1 : 0;
    }

    public synchronized void shuffle() {
        Collections.shuffle(deck, new Random());
        index = deck.isEmpty() ? -1 : 0;
        revealed = false;
    }

    public synchronized WordCard current() {
        if (index < 0 || index >= deck.size()) return null;
        return deck.get(index);
    }

    public synchronized void next() {
        if (deck.isEmpty()) return;
        index = (index + 1) % deck.size();
        revealed = false;
    }

    public synchronized void prev() {
        if (deck.isEmpty()) return;
        index = (index - 1 + deck.size()) % deck.size();
        revealed = false;
    }

    public synchronized void reveal() { revealed = true; }
    public synchronized void hide() { revealed = false; }

    public synchronized boolean isRevealed() { return revealed; }
    public synchronized int size() { return deck.size(); }

    public synchronized boolean showClueOnPublic() { return showClueOnPublic; }
    public synchronized void setShowClueOnPublic(boolean v) { showClueOnPublic = v; }
}
