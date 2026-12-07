package data_access;

import java.util.List;

public class AIRequest {
    private String model;
    private List<Message> messages;

    public AIRequest(List<Message> messages, String model) {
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
