package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 16. */
public class Service16 {
    private final List<String> items = new ArrayList<>();
    private int counter16;
    public Service16(final int initialCount) { this.counter16 = initialCount; }
    public void addItem(final String item) { items.add(item); counter16++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter16; }
    public boolean hasItems() { return !items.isEmpty(); }
}
