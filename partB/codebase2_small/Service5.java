package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 5. */
public class Service5 {
    private final List<String> items = new ArrayList<>();
    private int counter5;
    public Service5(final int initialCount) { this.counter5 = initialCount; }
    public void addItem(final String item) { items.add(item); counter5++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter5; }
    public boolean hasItems() { return !items.isEmpty(); }
}
