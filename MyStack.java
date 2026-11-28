public class MyStack<T> {
    private Object[] data;
    private int size;

    public MyStack() {
        data = new Object[4];
        size = 0;
    }

    // Adds an item on top. O(1) amortized.
    public void push(T item) {
        if (size == data.length) {
            resize();
        }
        data[size] = item;
        size++;
    }

    // Removes and returns the top item, or null if empty. O(1).
    @SuppressWarnings("unchecked")
    public T pop() {
        if (isEmpty()) {
            return null;
        }
        size--;
        T item = (T) data[size];
        data[size] = null;
        return item;
    }

    // Returns the top item without removing it. O(1).
    @SuppressWarnings("unchecked")
    public T peek() {
        if (isEmpty()) {
            return null;
        }
        return (T) data[size - 1];
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    // Doubles the array when full, so pushes stay O(1) on average.
    private void resize() {
        Object[] bigger = new Object[data.length * 2];
        for (int i = 0; i < size; i++) {
            bigger[i] = data[i];
        }
        data = bigger;
    }

    // Quick test. Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyStack<String> undo = new MyStack<>();
        undo.push("Add task: Edit video");
        undo.push("Add client: Ali");
        undo.push("Delete task: Render clip");
        undo.push("Change deadline");
        undo.push("Add task: Final delivery");

        System.out.println("Top action: " + undo.peek());
        System.out.println("Undo 1: " + undo.pop());
        System.out.println("Undo 2: " + undo.pop());
        System.out.println("Items left: " + undo.size());

        while (!undo.isEmpty()) {
            undo.pop();
        }
        System.out.println("Pop on empty: " + undo.pop());
    }
}