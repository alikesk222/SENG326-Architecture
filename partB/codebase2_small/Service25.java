package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 25. */
public class Service25 {
    private final List<String> items = new ArrayList<>();
    private int counter25;
    public Service25(final int initialCount) { this.counter25 = initialCount; }
    public void addItem(final String item) { items.add(item); counter25++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter25; }
    public boolean hasItems() { return !items.isEmpty(); }
}
