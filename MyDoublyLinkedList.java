public class MyDoublyLinkedList<T> {

    // One link in the chain. It knows both its neighbours.
    public static class Node<T> {
        T data;
        Node<T> prev;
        Node<T> next;

        Node(T data) {
            this.data = data;
        }

        public T getData() {
            return data;
        }
    }

    private Node<T> head;
    private Node<T> tail;
    private int size;

    // Adds at the front. O(1).
    public Node<T> addFirst(T item) {
        Node<T> node = new Node<>(item);
        if (head == null) {
            head = node;
            tail = node;
        } else {
            node.next = head;
            head.prev = node;
            head = node;
        }
        size++;
        return node;
    }

    // Adds at the back. O(1).
    public Node<T> addLast(T item) {
        Node<T> node = new Node<>(item);
        if (tail == null) {
            head = node;
            tail = node;
        } else {
            node.prev = tail;
            tail.next = node;
            tail = node;
        }
        size++;
        return node;
    }

    // Removes a node that is already in this list. O(1), no searching.
    public void remove(Node<T> node) {
        if (node == null) {
            return;
        }
        if (node.prev != null) {
            node.prev.next = node.next;
        } else {
            head = node.next;
        }
        if (node.next != null) {
            node.next.prev = node.prev;
        } else {
            tail = node.prev;
        }
        node.prev = null;
        node.next = null;
        size--;
    }

    // Removes and returns the first item, or null if empty. O(1).
    public T removeFirst() {
        if (head == null) {
            return null;
        }
        T item = head.data;
        remove(head);
        return item;
    }

    public Node<T> getHead() {
        return head;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    // Prints the list from first to last. O(n).
    public void printForward() {
        StringBuilder sb = new StringBuilder();
        Node<T> current = head;
        while (current != null) {
            sb.append(current.data);
            if (current.next != null) {
                sb.append(" -> ");
            }
            current = current.next;
        }
        System.out.println(sb);
    }

    // Prints the list from last to first. O(n).
    public void printBackward() {
        StringBuilder sb = new StringBuilder();
        Node<T> current = tail;
        while (current != null) {
            sb.append(current.data);
            if (current.prev != null) {
                sb.append(" -> ");
            }
            current = current.prev;
        }
        System.out.println(sb);
    }

    // Quick test. Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyDoublyLinkedList<String> tasks = new MyDoublyLinkedList<>();
        tasks.addLast("Edit video");
        Node<String> render = tasks.addLast("Render clip");
        tasks.addLast("Client call");
        tasks.addFirst("Urgent fix");

        System.out.print("All tasks: ");
        tasks.printForward();

        tasks.remove(render);
        System.out.print("After deleting 'Render clip': ");
        tasks.printForward();

        System.out.print("Backwards: ");
        tasks.printBackward();

        System.out.println("Removed first: " + tasks.removeFirst());
        System.out.println("Size: " + tasks.size());
    }
}
