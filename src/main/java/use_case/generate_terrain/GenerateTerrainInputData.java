package use_case.generate_terrain;

/** The landscape description the user typed. */
public final class GenerateTerrainInputData {
    private final String prompt;

    /** Creates the input from the text the user typed. */
    public GenerateTerrainInputData(String prompt) {
        this.prompt = prompt;
    }

    public String getPrompt() {
        return prompt;
    }
}