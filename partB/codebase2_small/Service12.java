package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 12. */
public class Service12 {
    private final List<String> items = new ArrayList<>();
    private int counter12;
    public Service12(final int initialCount) { this.counter12 = initialCount; }
    public void addItem(final String item) { items.add(item); counter12++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter12; }
    public boolean hasItems() { return !items.isEmpty(); }
}
