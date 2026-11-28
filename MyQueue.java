public class MyQueue<T> {

    // One link in the chain. Each node knows the next node.
    private class Node {
        T data;
        Node next;

        Node(T data) {
            this.data = data;
        }
    }

    private Node front; // the next item to leave
    private Node rear;  // the last item added
    private int size;

    // Adds an item at the back. O(1).
    public void enqueue(T item) {
        Node node = new Node(item);
        if (rear == null) {
            front = node;
            rear = node;
        } else {
            rear.next = node;
            rear = node;
        }
        size++;
    }

    // Removes and returns the item at the front, or null if empty. O(1).
    public T dequeue() {
        if (front == null) {
            return null;
        }
        T item = front.data;
        front = front.next;
        if (front == null) {
            rear = null;
        }
        size--;
        return item;
    }

    // Returns the front item without removing it. O(1).
    public T peek() {
        if (front == null) {
            return null;
        }
        return front.data;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    // Quick test. Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyQueue<String> steps = new MyQueue<>();
        steps.enqueue("Script approved");
        steps.enqueue("Generate clips");
        steps.enqueue("Edit video");
        steps.enqueue("Client review");
        steps.enqueue("Deliver");

        System.out.println("Next step: " + steps.peek());
        System.out.println("Done: " + steps.dequeue());
        System.out.println("Done: " + steps.dequeue());
        System.out.println("Next step: " + steps.peek());
        System.out.println("Steps left: " + steps.size());

        while (!steps.isEmpty()) {
            steps.dequeue();
        }
        System.out.println("Dequeue on empty: " + steps.dequeue());
    }
}