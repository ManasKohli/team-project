package data_access;

import com.google.gson.annotations.SerializedName;

/** One chat message sent to or received from the language model. */
public class Message {

    @SerializedName("role")
    private String role;

    @SerializedName("content")
    private String content;

    /**
     * Creates a message.
     *
     * @param role who wrote the message, such as "user" or "assistant"
     * @param content the message text
     */
    public Message(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

}
