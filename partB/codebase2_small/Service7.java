package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 7. */
public class Service7 {
    private final List<String> items = new ArrayList<>();
    private int counter7;
    public Service7(final int initialCount) { this.counter7 = initialCount; }
    public void addItem(final String item) { items.add(item); counter7++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter7; }
    public boolean hasItems() { return !items.isEmpty(); }
}
