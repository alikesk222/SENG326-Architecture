package com.example.large;
import java.util.Map;
import java.util.HashMap;
/** Model entity 158 with multiple fields. */
public class Model158 {
    private static final int MAX_SIZE = 100;
    private final String name;
    private final int id;
    private final Map<String, Object> attributes;
    public Model158(final String name, final int id) {
        this.name = name;
        this.id = id;
        this.attributes = new HashMap<>();
    }
    public String getName() { return name; }
    public int getId() { return id; }
    public void setAttribute(final String key, final Object value) {
        attributes.put(key, value);
    }
    public Object getAttribute(final String key) { return attributes.get(key); }
    public int getMaxSize() { return MAX_SIZE; }
}
