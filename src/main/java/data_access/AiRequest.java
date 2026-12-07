package data_access;

import java.util.List;

/** The JSON body sent to the LLM chat API: which model to use and the conversation so far. */
public class AiRequest {
    private String model;
    private List<Message> messages;

    /** Creates a request for this model with these messages. */
    public AiRequest(List<Message> messages, String model) {
        this.messages = messages;
        this.model = model;
    }

    public String getModel() {
        return model;
    }

    public List<Message> getMessages() {
        return messages;
    }
}
