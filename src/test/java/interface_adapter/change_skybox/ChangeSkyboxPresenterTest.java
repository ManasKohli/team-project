package interface_adapter.change_skybox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import use_case.change_skybox.ChangeSkyboxOutputData;
import use_case.change_skybox.SkyboxOption;

class ChangeSkyboxPresenterTest {

    @Test
    void startsWithNothingSelected() {
        SkyboxState state = new SkyboxViewModel().getState();
        assertNull(state.getSelectedId());
        assertEquals(-1, state.getSelectedIndex());
        assertEquals(List.of(), state.getNames());
    }

    @Test
    void successListsTheChoicesAndSelectsOne() {
        SkyboxViewModel viewModel = new SkyboxViewModel();
        List<SkyboxState> seen = new ArrayList<>();
        viewModel.addListener(seen::add);
        List<SkyboxOption> options =
                List.of(new SkyboxOption("a", "Sky A"), new SkyboxOption("b", "Sky B"));

        new ChangeSkyboxPresenter(viewModel)
                .prepareSuccessView(new ChangeSkyboxOutputData(options.get(1), options));

        SkyboxState state = viewModel.getState();
        assertEquals(List.of("a", "b"), state.getIds());
        assertEquals(List.of("Sky A", "Sky B"), state.getNames());
        assertEquals("b", state.getSelectedId());
        assertEquals(1, state.getSelectedIndex());
        assertEquals("", state.getError());
        assertEquals(List.of(state), seen);
    }

    @Test
    void failureKeepsTheSkyAndShowsTheMessage() {
        SkyboxViewModel viewModel = new SkyboxViewModel();
        ChangeSkyboxPresenter presenter = new ChangeSkyboxPresenter(viewModel);
        List<SkyboxOption> options = List.of(new SkyboxOption("a", "Sky A"));
        presenter.prepareSuccessView(new ChangeSkyboxOutputData(options.get(0), options));

        presenter.prepareFailView("Unknown skybox: x");

        assertEquals("a", viewModel.getState().getSelectedId());
        assertEquals("Unknown skybox: x", viewModel.getState().getError());
    }
}
