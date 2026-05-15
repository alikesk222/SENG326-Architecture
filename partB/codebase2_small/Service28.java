package com.example.small;
import java.util.List;
import java.util.ArrayList;
/** Service class 28. */
public class Service28 {
    private final List<String> items = new ArrayList<>();
    private int counter28;
    public Service28(final int initialCount) { this.counter28 = initialCount; }
    public void addItem(final String item) { items.add(item); counter28++; }
    public List<String> getItems() { return items; }
    public int getCount() { return counter28; }
    public boolean hasItems() { return !items.isEmpty(); }
}
