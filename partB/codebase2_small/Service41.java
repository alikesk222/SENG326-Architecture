package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 41. */
public class Service41 {
    private final List<String> items = new ArrayList<>();
    private int counter41;
    public Service41(final int initialCount) { this.counter41 = initialCount; }
    public void addItem(final String item) { items.add(item); counter41++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter41; }
    public boolean hasItems() { return !items.isEmpty(); }
}
