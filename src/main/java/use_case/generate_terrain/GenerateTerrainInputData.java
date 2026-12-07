package use_case.generate_terrain;

/** The landscape description the user typed. */
public final class GenerateTerrainInputData {
    private final String prompt;

    public GenerateTerrainInputData(String prompt) {
        this.prompt = prompt;
    }

    public String getPrompt() {
        return prompt;
    }
}