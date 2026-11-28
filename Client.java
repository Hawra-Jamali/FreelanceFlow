public class Client implements Comparable<Client> {
    private final String id;
    private String name;
    private String email;

    public Client(String id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    // Order by name for the A-Z directory. ID breaks ties.
    @Override
    public int compareTo(Client other) {
        int byName = this.name.compareToIgnoreCase(other.name);
        if (byName != 0) {
            return byName;
        }
        return this.id.compareTo(other.id);
    }

    @Override
    public String toString() {
        return id + " | " + name + " | " + email;
    }

    // Click "Run" above this line in VS Code.
    public static void main(String[] args) {
        MyHashMap<Client> clients = new MyHashMap<>();
        clients.put("C101", new Client("C101", "Sara Khan", "sara@mail.com"));
        clients.put("C102", new Client("C102", "Ali Raza", "ali@mail.com"));
        clients.put("C103", new Client("C103", "Zainab Noor", "zainab@mail.com"));
        clients.put("C104", new Client("C104", "bilal Ahmed", "bilal@mail.com"));

        System.out.println("Lookup C103: " + clients.get("C103"));

        // Hash map has no order, so copy the values into an array and sort it.
        MyDoublyLinkedList<Client> list = clients.values();
        Client[] directory = new Client[list.size()];
        MyDoublyLinkedList.Node<Client> node = list.getHead();
        int i = 0;
        while (node != null) {
            directory[i] = node.getData();
            i++;
            node = node.next;
        }
        MyMergeSort.sort(directory);

        System.out.println("--- Directory A-Z ---");
        for (Client c : directory) {
            System.out.println(c);
        }
    }
}