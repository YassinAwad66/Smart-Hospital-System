package model;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ActivityEntry implements Identifiable, Serializable {
    private static final long serialVersionUID = 1L;
    private final String id;
    private final LocalDateTime time;
    private final String username;
    private final String text;

    public ActivityEntry(String id, String username, String text) {
        this(id, LocalDateTime.now(), username, text);
    }

    public ActivityEntry(String id, LocalDateTime time, String username, String text) {
        this.id = id;
        this.time = time;
        this.username = username;
        this.text = text;
    }
    public String getId() { return id; }
    public LocalDateTime getTime() { return time; }
    public String getUsername() { return username; }
    public String getText() { return text; }
}
