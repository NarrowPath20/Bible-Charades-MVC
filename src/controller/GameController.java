package controller;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import model.GameListener;
import model.GameModel;
import model.WordCard;
import repo.WordRepository;
import view.PresenterView;
import view.PublicView;

public class GameController {
    private final GameModel model;
    private final WordRepository repo;
    private final List<GameListener> listeners = new CopyOnWriteArrayList<>();

    private PresenterView presenterView;
    private PublicView publicView;

    public GameController(GameModel model, WordRepository repo) {
        this.model = model;
        this.repo = repo;
    }

    public void attachPresenter(PresenterView p) { presenterView = p; addListener(p); }
    public void attachPublic(PublicView p) { publicView = p; addListener(p); }

    public void addListener(GameListener l) { listeners.add(l); }
    public void notifyAllListeners() { for (GameListener l : listeners) l.onModelChanged(); }

    // Actions
    public void next() { model.next(); animate(Direction.RIGHT); }
    public void prev() { model.prev(); animate(Direction.LEFT); }
    public void reveal() { model.reveal(); notifyAllListeners(); }
    public void hide() { model.hide(); notifyAllListeners(); }
    public void shuffle() { model.shuffle(); notifyAllListeners(); }
    public void listChangedReload() { model.reloadFromRepository(); notifyAllListeners(); }

    public WordCard current() { return model.current(); }
    public boolean isRevealed() { return model.isRevealed(); }
    public int deckSize() { return model.size(); }

    public boolean showClueOnPublic() { return model.showClueOnPublic(); }
    public void setShowClueOnPublic(boolean v) { model.setShowClueOnPublic(v); notifyAllListeners(); }

    public WordRepository repo() { return repo; }

    // Window controls
    public void sendPublicToScreen(int screenIndex, boolean fullscreen) {
        if (publicView != null) publicView.moveToScreen(screenIndex, fullscreen);
    }
    public void togglePublicFullscreen() {
        if (publicView != null) publicView.toggleFullscreen();
    }
    public void setPublicAlwaysOnTop(boolean onTop) {
        if (publicView != null) publicView.setAlwaysOnTopSafe(onTop);
    }
    public boolean isPublicAlwaysOnTop() {
        return publicView != null && publicView.isAlwaysOnTop();
    }
    public void setPublicExclusiveMode(boolean exclusive) {
        if (publicView != null) publicView.setExclusiveMode(exclusive);
    }
    public boolean isPublicExclusiveMode() {
        return publicView != null && publicView.isExclusiveMode();
    }

    private void animate(Direction dir) {
        notifyAllListeners();
        if (publicView != null) publicView.playSlide(dir);
    }
}

