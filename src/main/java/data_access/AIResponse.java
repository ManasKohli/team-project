package data_access;

import java.util.List;

/** OpenRouter wraps the assistant's reply in the first choice. */
record AIResponse(List<Choice> choices) {
    record Choice(Message message) {}

    String firstContent() {
        if (choices == null || choices.isEmpty() || choices.getFirst() == null) {
            return "";
        }
        Message message = choices.getFirst().message();
        return message == null || message.getContent() == null ? "" : message.getContent();
    }
}
