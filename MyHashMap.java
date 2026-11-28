public class MyHashMap<V> {

    // One entry in a chain. Entries in the same slot are linked together.
    private static class Entry<V> {
        String key;
        V value;
        Entry<V> next;

        Entry(String key, V value, Entry<V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Entry<V>[] table;
    private int size;

    @SuppressWarnings("unchecked")
    public MyHashMap() {
        table = (Entry<V>[]) new Entry[8];
        size = 0;
    }

    // Our own hash function: turns a String into a slot number. O(length of key).
    private int indexFor(String key, int capacity) {
        int h = 0;
        for (int i = 0; i < key.length(); i++) {
            h = h * 31 + key.charAt(i);
        }
        // & 0x7fffffff clears the sign bit so the number is never negative.
        return (h & 0x7fffffff) % capacity;
    }

    // Adds a new key, or updates the value if the key already exists.
    // O(1) on average.
    public void put(String key, V value) {
        int index = indexFor(key, table.length);
        Entry<V> current = table[index];
        while (current != null) {
            if (current.key.equals(key)) {
                current.value = value;
                return;
            }
            current = current.next;
        }
        table[index] = new Entry<>(key, value, table[index]);
        size++;
        // Load factor above 0.75 (size / capacity): grow the table.
        if (size * 4 > table.length * 3) {
            rehash();
        }
    }

    // Returns the value for a key, or null if missing. O(1) on average.
    public V get(String key) {
        Entry<V> current = table[indexFor(key, table.length)];
        while (current != null) {
            if (current.key.equals(key)) {
                return current.value;
            }
            current = current.next;
        }
        return null;
    }

    public boolean containsKey(String key) {
        Entry<V> current = table[indexFor(key, table.length)];
        while (current != null) {
            if (current.key.equals(key)) {
                return true;
            }
            current = current.next;
        }
        return false;
    }

    // Removes a key and returns its value, or null if missing. O(1) on average.
    public V remove(String key) {
        int index = indexFor(key, table.length);
        Entry<V> current = table[index];
        Entry<V> previous = null;
        while (current != null) {
            if (current.key.equals(key)) {
                if (previous == null) {
                    table[index] = current.next;
                } else {
                    previous.next = current.next;
                }
                size--;
                return current.value;
            }
            previous = current;
            current = current.next;
        }
        return null;
    }

    // Doubles the table and re-places every entry. O(n), but rare,
    // so put stays O(1) on average.
    @SuppressWarnings("unchecked")
    private void rehash() {
        Entry<V>[] old = table;
        table = (Entry<V>[]) new Entry[old.length * 2];
        for (int i = 0; i < old.length; i++) {
            Entry<V> current = old[i];
            while (current != null) {
                Entry<V> next = current.next;
                int index = indexFor(current.key, table.length);
                current.next = table[index];
                table[index] = current;
                current = next;
            }
        }
    }

    // Collects all values into a list. O(n). Used later for the client directory.
    public MyDoublyLinkedList<V> values() {
        MyDoublyLinkedList<V> list = new MyDoublyLinkedList<>();
        for (int i = 0; i < table.length; i++) {
            Entry<V> current = table[i];
            while (current != null) {
                list.addLast(current.value);
                current = current.next;
            }
        }
        return list;
    }

    public int size() {
        return size;
    }

    public int capacity() {
        return table.length;
    }

    // Quick test. Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyHashMap<String> clients = new MyHashMap<>();
        clients.put("C101", "Ali Raza");
        clients.put("C102", "Sara Khan");
        clients.put("C103", "Bilal Ahmed");

        System.out.println("C102 -> " + clients.get("C102"));
        clients.put("C102", "Sara Khan-Malik");
        System.out.println("C102 updated -> " + clients.get("C102"));
        System.out.println("Missing C999 -> " + clients.get("C999"));
        System.out.println("Has C101: " + clients.containsKey("C101"));
        System.out.println("Removed: " + clients.remove("C101"));
        System.out.println("Has C101: " + clients.containsKey("C101"));
        System.out.println("Size: " + clients.size());
        System.out.println("Capacity: " + clients.capacity());

        for (int i = 1; i <= 15; i++) {
            clients.put("K" + i, "Client " + i);
        }
        System.out.println("After adding 15 more -> Size: " + clients.size()
                + ", Capacity: " + clients.capacity());
        System.out.println("K10 -> " + clients.get("K10"));
        System.out.println("Values stored: " + clients.values().size());
    }
}