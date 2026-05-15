package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 4. */
public class Service4 {
    private final List<String> items = new ArrayList<>();
    private int counter4;
    public Service4(final int initialCount) { this.counter4 = initialCount; }
    public void addItem(final String item) { items.add(item); counter4++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter4; }
    public boolean hasItems() { return !items.isEmpty(); }
}
