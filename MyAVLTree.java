public class MyAVLTree<T extends Comparable<T>> {

    // One node of the tree. It stores its own height for quick balance checks.
    private class Node {
        T data;
        Node left;
        Node right;
        int height;

        Node(T data) {
            this.data = data;
            this.height = 1;
        }
    }

    private Node root;
    private int size;

    // ---------- Height and balance helpers. All O(1). ----------

    private int height(Node node) {
        if (node == null) {
            return 0;
        }
        return node.height;
    }

    private void updateHeight(Node node) {
        node.height = 1 + Math.max(height(node.left), height(node.right));
    }

    // Positive = left side is taller. Negative = right side is taller.
    private int balanceFactor(Node node) {
        if (node == null) {
            return 0;
        }
        return height(node.left) - height(node.right);
    }

    // ---------- Rotations. Each is O(1). ----------

    // Used when the LEFT side is too tall.
    //       y                x
    //      / \              / \
    //     x   C    ->      A   y
    //    / \                  / \
    //   A   B                B   C
    private Node rotateRight(Node y) {
        Node x = y.left;
        Node b = x.right;
        x.right = y;
        y.left = b;
        updateHeight(y);
        updateHeight(x);
        return x;
    }

    // Used when the RIGHT side is too tall (mirror of the above).
    private Node rotateLeft(Node x) {
        Node y = x.right;
        Node b = y.left;
        y.left = x;
        x.right = b;
        updateHeight(x);
        updateHeight(y);
        return y;
    }

    // Fixes one node if it is out of balance. The four cases:
    //   Left-Left   -> one right rotation
    //   Left-Right  -> left rotation on the child, then right rotation
    //   Right-Right -> one left rotation
    //   Right-Left  -> right rotation on the child, then left rotation
    private Node rebalance(Node node) {
        updateHeight(node);
        int balance = balanceFactor(node);

        if (balance > 1) {
            if (balanceFactor(node.left) < 0) {
                node.left = rotateLeft(node.left);
            }
            return rotateRight(node);
        }
        if (balance < -1) {
            if (balanceFactor(node.right) > 0) {
                node.right = rotateRight(node.right);
            }
            return rotateLeft(node);
        }
        return node;
    }

    // ---------- Insert. O(log n). ----------

    // Returns true if added, false if an equal item already exists.
    public boolean insert(T item) {
        int before = size;
        root = insert(root, item);
        return size > before;
    }

    private Node insert(Node node, T item) {
        if (node == null) {
            size++;
            return new Node(item);
        }
        int cmp = item.compareTo(node.data);
        if (cmp < 0) {
            node.left = insert(node.left, item);
        } else if (cmp > 0) {
            node.right = insert(node.right, item);
        } else {
            return node; // duplicate, ignore
        }
        return rebalance(node);
    }

    // ---------- Delete. O(log n). ----------

    // Returns true if the item was found and removed.
    public boolean delete(T item) {
        int before = size;
        root = delete(root, item);
        return size < before;
    }

    private Node delete(Node node, T item) {
        if (node == null) {
            return null; // item not found
        }
        int cmp = item.compareTo(node.data);
        if (cmp < 0) {
            node.left = delete(node.left, item);
        } else if (cmp > 0) {
            node.right = delete(node.right, item);
        } else {
            // Found it. Case 1 and 2: zero or one child.
            if (node.left == null || node.right == null) {
                size--;
                if (node.left != null) {
                    return node.left;
                }
                return node.right; // may be null (a leaf)
            }
            // Case 3: two children. Copy the smallest item of the right side
            // here, then delete that item from the right side.
            Node successor = node.right;
            while (successor.left != null) {
                successor = successor.left;
            }
            node.data = successor.data;
            node.right = delete(node.right, successor.data);
        }
        return rebalance(node);
    }

    // Removes and returns the smallest item, or null if empty. O(log n).
    // This is the "next urgent task" operation.
    public T deleteMin() {
        T min = findMin();
        if (min != null) {
            delete(min);
        }
        return min;
    }

    // ---------- Search helpers. ----------

    // O(log n)
    public boolean contains(T item) {
        Node current = root;
        while (current != null) {
            int cmp = item.compareTo(current.data);
            if (cmp == 0) {
                return true;
            }
            current = (cmp < 0) ? current.left : current.right;
        }
        return false;
    }

    // Smallest item = leftmost node. O(log n). Returns null if empty.
    public T findMin() {
        if (root == null) {
            return null;
        }
        Node current = root;
        while (current.left != null) {
            current = current.left;
        }
        return current.data;
    }

    // Largest item that is less than or equal to the given item. O(log n).
    public T floor(T item) {
        Node current = root;
        T best = null;
        while (current != null) {
            int cmp = item.compareTo(current.data);
            if (cmp == 0) {
                return current.data;
            }
            if (cmp < 0) {
                current = current.left;
            } else {
                best = current.data;
                current = current.right;
            }
        }
        return best;
    }

    // Smallest item that is greater than or equal to the given item. O(log n).
    public T ceiling(T item) {
        Node current = root;
        T best = null;
        while (current != null) {
            int cmp = item.compareTo(current.data);
            if (cmp == 0) {
                return current.data;
            }
            if (cmp > 0) {
                current = current.right;
            } else {
                best = current.data;
                current = current.left;
            }
        }
        return best;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int size() {
        return size;
    }

    public int height() {
        return height(root);
    }

    public T rootValue() {
        if (root == null) {
            return null;
        }
        return root.data;
    }

    // Checks that every node is balanced. O(n). Used only for testing.
    public boolean isBalanced() {
        return checkBalanced(root);
    }

    private boolean checkBalanced(Node node) {
        if (node == null) {
            return true;
        }
        int balance = balanceFactor(node);
        if (balance > 1 || balance < -1) {
            return false;
        }
        return checkBalanced(node.left) && checkBalanced(node.right);
    }

    // Prints items from smallest to largest. O(n).
    public void printInOrder() {
        StringBuilder sb = new StringBuilder();
        inOrder(root, sb);
        System.out.println(sb.toString().trim());
    }

    private void inOrder(Node node, StringBuilder sb) {
        if (node == null) {
            return;
        }
        inOrder(node.left, sb);
        sb.append(node.data).append(" ");
        inOrder(node.right, sb);
    }

        // Copies all items into a list, smallest first. O(n).
    public MyDoublyLinkedList<T> toList() {
        MyDoublyLinkedList<T> list = new MyDoublyLinkedList<>();
        collect(root, list);
        return list;
    }

    private void collect(Node node, MyDoublyLinkedList<T> list) {
        if (node == null) {
            return;
        }
        collect(node.left, list);
        list.addLast(node.data);
        collect(node.right, list);
    }
    

    // ================= TESTING ONLY =================

    // A meeting slot, ordered by start time. Only used by the test below.
    private static class Slot implements Comparable<Slot> {
        int start;
        int end;

        Slot(int start, int end) {
            this.start = start;
            this.end = end;
        }

        public int compareTo(Slot other) {
            return Integer.compare(this.start, other.start);
        }

        public String toString() {
            return start + "-" + end;
        }
    }

    // A new meeting clashes if the meeting before it ends after it starts,
    // or the meeting after it starts before it ends. Two O(log n) lookups.
    private static boolean hasClash(MyAVLTree<Slot> calendar, int start, int end) {
        Slot probe = new Slot(start, end);
        Slot before = calendar.floor(probe);
        if (before != null && before.end > start) {
            return true;
        }
        Slot after = calendar.ceiling(probe);
        if (after != null && after.start < end) {
            return true;
        }
        return false;
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        // --- Delete: leaf, then a node with two children ---
        MyAVLTree<Integer> t = new MyAVLTree<>();
        int[] values = {50, 20, 70, 10, 30, 60, 80};
        for (int v : values) {
            t.insert(v);
        }
        System.out.print("Start:            ");
        t.printInOrder();
        t.delete(10);
        System.out.print("Delete 10 (leaf): ");
        t.printInOrder();
        t.delete(70);
        System.out.print("Delete 70 (two children): ");
        t.printInOrder();
        System.out.println("Delete 999 (missing): " + t.delete(999));
        System.out.println("Balanced: " + t.isBalanced());

        // --- Delete forces a rotation ---
        MyAVLTree<Integer> r = new MyAVLTree<>();
        r.insert(20);
        r.insert(10);
        r.insert(30);
        r.insert(40);
        r.delete(10);
        System.out.println("After delete forces rotation: root = " + r.rootValue()
                + ", balanced = " + r.isBalanced());

        // --- Stress test: 1000 inserts, then 500 deletes ---
        MyAVLTree<Integer> big = new MyAVLTree<>();
        for (int i = 1; i <= 1000; i++) {
            big.insert(i);
        }
        for (int i = 1; i <= 500; i++) {
            big.delete(i);
        }
        System.out.println("Stress: size = " + big.size() + ", height = " + big.height()
                + ", balanced = " + big.isBalanced());

        // --- Priority: next urgent task ---
        MyAVLTree<Integer> deadlines = new MyAVLTree<>();
        int[] days = {14, 3, 21, 7, 5};
        for (int d : days) {
            deadlines.insert(d);
        }
        System.out.print("Urgent order: ");
        while (!deadlines.isEmpty()) {
            System.out.print(deadlines.deleteMin() + " ");
        }
        System.out.println();

        // --- Calendar: clash detection ---
        MyAVLTree<Slot> calendar = new MyAVLTree<>();
        calendar.insert(new Slot(9, 10));
        calendar.insert(new Slot(11, 12));
        calendar.insert(new Slot(14, 15));
        System.out.println("Book 10-11: clash = " + hasClash(calendar, 10, 11));
        System.out.println("Book 9-10 (same slot): clash = " + hasClash(calendar, 9, 10));
        System.out.println("Book 10-12: clash = " + hasClash(calendar, 10, 12));
        System.out.println("Book 8-10: clash = " + hasClash(calendar, 8, 10));
        System.out.println("Book 13-16: clash = " + hasClash(calendar, 13, 16));
        System.out.println("Book 15-17: clash = " + hasClash(calendar, 15, 17));
    }
}