package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 27. */
public class Service27 {
    private final List<String> items = new ArrayList<>();
    private int counter27;
    public Service27(final int initialCount) { this.counter27 = initialCount; }
    public void addItem(final String item) { items.add(item); counter27++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter27; }
    public boolean hasItems() { return !items.isEmpty(); }
}
