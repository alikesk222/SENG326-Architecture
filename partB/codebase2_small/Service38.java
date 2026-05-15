package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 38. */
public class Service38 {
    private final List<String> items = new ArrayList<>();
    private int counter38;
    public Service38(final int initialCount) { this.counter38 = initialCount; }
    public void addItem(final String item) { items.add(item); counter38++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter38; }
    public boolean hasItems() { return !items.isEmpty(); }
}
