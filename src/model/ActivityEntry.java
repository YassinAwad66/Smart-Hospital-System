package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

public class ActivityEntry implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id = UUID.randomUUID().toString();
    private final LocalDateTime time = LocalDateTime.now();
    private final String username;
    private final String text;

    public ActivityEntry(String username, String text) {
        this.username = username;
        this.text = text;
    }
    public String getId() { return id; }
    public LocalDateTime getTime() { return time; }
    public String getUsername() { return username; }
    public String getText() { return text; }
}
