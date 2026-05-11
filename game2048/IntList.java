package game2048;

public class IntList {
    private int[] items;
    private int size;
    
    public IntList() {
        items = new int[10];
        size = 0;
    }
    
    public void add(int x) {
        if (size == items.length) {
            int[] newItems = new int[size * 2];
            System.arraycopy(items, 0, newItems, 0, size);
            items = newItems;
        }
        items[size] = x;
        size++;
    }
    
    public int get(int i) {
        return items[i];
    }
    
    public int size() {
        return size;
    }
}
