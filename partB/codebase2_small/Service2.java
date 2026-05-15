package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 2. */
public class Service2 {
    private final List<String> items = new ArrayList<>();
    private int counter2;
    public Service2(final int initialCount) { this.counter2 = initialCount; }
    public void addItem(final String item) { items.add(item); counter2++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter2; }
    public boolean hasItems() { return !items.isEmpty(); }
}
