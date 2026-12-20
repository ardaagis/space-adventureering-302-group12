package sa302.application.controllers;

import sa302.domain.model.Container;
import sa302.domain.model.Result;

/** Observer: implemented by the UI, so the Application layer does not know screen classes. */
public interface GameListener {
    void onContainerOpened(Container c);
    void onSearchResult(Result result);

    /** Called after the game state changed without player input (for example a timer tick). */
    void onGameStateChanged();
}
