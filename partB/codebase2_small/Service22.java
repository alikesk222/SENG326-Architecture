package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 22. */
public class Service22 {
    private final List<String> items = new ArrayList<>();
    private int counter22;
    public Service22(final int initialCount) { this.counter22 = initialCount; }
    public void addItem(final String item) { items.add(item); counter22++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter22; }
    public boolean hasItems() { return !items.isEmpty(); }
}
