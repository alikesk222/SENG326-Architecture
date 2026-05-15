package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 26. */
public class Service26 {
    private final List<String> items = new ArrayList<>();
    private int counter26;
    public Service26(final int initialCount) { this.counter26 = initialCount; }
    public void addItem(final String item) { items.add(item); counter26++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter26; }
    public boolean hasItems() { return !items.isEmpty(); }
}
