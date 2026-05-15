package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 36. */
public class Service36 {
    private final List<String> items = new ArrayList<>();
    private int counter36;
    public Service36(final int initialCount) { this.counter36 = initialCount; }
    public void addItem(final String item) { items.add(item); counter36++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter36; }
    public boolean hasItems() { return !items.isEmpty(); }
}
