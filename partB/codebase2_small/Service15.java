package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 15. */
public class Service15 {
    private final List<String> items = new ArrayList<>();
    private int counter15;
    public Service15(final int initialCount) { this.counter15 = initialCount; }
    public void addItem(final String item) { items.add(item); counter15++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter15; }
    public boolean hasItems() { return !items.isEmpty(); }
}
