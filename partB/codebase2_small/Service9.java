package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 9. */
public class Service9 {
    private final List<String> items = new ArrayList<>();
    private int counter9;
    public Service9(final int initialCount) { this.counter9 = initialCount; }
    public void addItem(final String item) { items.add(item); counter9++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter9; }
    public boolean hasItems() { return !items.isEmpty(); }
}
