package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 13. */
public class Service13 {
    private final List<String> items = new ArrayList<>();
    private int counter13;
    public Service13(final int initialCount) { this.counter13 = initialCount; }
    public void addItem(final String item) { items.add(item); counter13++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter13; }
    public boolean hasItems() { return !items.isEmpty(); }
}
