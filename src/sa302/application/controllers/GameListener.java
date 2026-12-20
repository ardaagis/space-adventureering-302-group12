package sa302.application.controllers;

import sa302.domain.model.Container;
import sa302.domain.model.Result;

/** Observer: implemented by the UI, so the Application layer does not know screen classes. */
public interface GameListener {
    void onGameStateChanged(GameViewState state);
    void onContainerOpened(Container c);
    void onSearchResult(Result result);
}
