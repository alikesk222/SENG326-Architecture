package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 34. */
public class Service34 {
    private final List<String> items = new ArrayList<>();
    private int counter34;
    public Service34(final int initialCount) { this.counter34 = initialCount; }
    public void addItem(final String item) { items.add(item); counter34++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter34; }
    public boolean hasItems() { return !items.isEmpty(); }
}
