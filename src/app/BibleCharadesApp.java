package app;

import javax.swing.SwingUtilities;

import controller.GameController;
import repo.WordRepository;
import model.GameModel;
import view.PresenterView;
import view.PublicView;
import util.DisplayUtil;

public class BibleCharadesApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            WordRepository repo = new WordRepository();
            repo.loadOrSeed();

            GameModel model = new GameModel(repo);
            GameController controller = new GameController(model, repo);

            PresenterView presenter = new PresenterView(controller, model, repo);
            PublicView publicView = new PublicView(controller, model, repo);

            controller.attachPresenter(presenter);
            controller.attachPublic(publicView);

            DisplayUtil.initialPlaceWindows(presenter, publicView);

            presenter.setVisible(true);
            publicView.setVisible(true);
        });
    }
}
