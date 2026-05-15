package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 3. */
public class Service3 {
    private final List<String> items = new ArrayList<>();
    private int counter3;
    public Service3(final int initialCount) { this.counter3 = initialCount; }
    public void addItem(final String item) { items.add(item); counter3++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter3; }
    public boolean hasItems() { return !items.isEmpty(); }
}
