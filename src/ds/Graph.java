package ds;

public class Graph {
    private static class Edge {
        int to, weight;
        Edge(int to, int weight) { this.to = to; this.weight = weight; }
    }

    private String[] names;
    private SinglyLinkedList<Edge>[] adj;
    private final HashTable<String, Integer> indexOf = new HashTable<>();
    private int count;

    @SuppressWarnings("unchecked")
    public Graph(int maxNodes) {
        if (maxNodes < 1) throw new IllegalArgumentException("Graph capacity must be positive.");
        names = new String[maxNodes];
        adj = (SinglyLinkedList<Edge>[]) new SinglyLinkedList[maxNodes];
    }

    public void addNode(String name) {
        if (indexOf.containsKey(name)) return;
        ensureCapacity();
        names[count] = name;
        adj[count] = new SinglyLinkedList<>();
        indexOf.put(name, count);
        count++;
    }

    @SuppressWarnings("unchecked")
    private void ensureCapacity() {
        if (count < names.length) return;
        int newCapacity = names.length > Integer.MAX_VALUE / 2 ? Integer.MAX_VALUE : names.length * 2;
        if (newCapacity == names.length) throw new IllegalStateException("Graph capacity cannot grow further.");
        String[] expandedNames = new String[newCapacity];
        System.arraycopy(names, 0, expandedNames, 0, names.length);
        SinglyLinkedList<Edge>[] expandedAdj = (SinglyLinkedList<Edge>[]) new SinglyLinkedList[newCapacity];
        System.arraycopy(adj, 0, expandedAdj, 0, adj.length);
        names = expandedNames;
        adj = expandedAdj;
    }

    // Add an undirected connection.
    public void addEdge(String a, String b, int weight) {
        if (weight < 0) throw new IllegalArgumentException("Edge weight cannot be negative.");
        if (a.equals(b)) throw new IllegalArgumentException("Self-edges are not supported.");
        addNode(a);
        addNode(b);
        int i = indexOf.get(a), j = indexOf.get(b);
        Edge existing = findEdge(i, j);
        if (existing != null) {
            existing.weight = weight;
            findEdge(j, i).weight = weight;
            return;
        }
        adj[i].add(new Edge(j, weight));
        adj[j].add(new Edge(i, weight));
    }

    private Edge findEdge(int from, int to) {
        for (Edge edge : adj[from]) {
            if (edge.to == to) return edge;
        }
        return null;
    }

    public SinglyLinkedList<String> bfs(String start) {
        SinglyLinkedList<String> order = new SinglyLinkedList<>();
        Integer s = indexOf.get(start);
        if (s == null) return order;
        boolean[] visited = new boolean[count];
        Queue<Integer> q = new Queue<>();
        visited[s] = true;
        q.enqueue(s);
        while (!q.isEmpty()) {
            int u = q.dequeue();
            order.add(names[u]);
            for (Edge e : adj[u]) {
                if (!visited[e.to]) {
                    visited[e.to] = true;
                    q.enqueue(e.to);
                }
            }
        }
        return order;
    }

    public SinglyLinkedList<String> dfs(String start) {
        SinglyLinkedList<String> order = new SinglyLinkedList<>();
        Integer s = indexOf.get(start);
        if (s == null) return order;
        dfs(s, new boolean[count], order);
        return order;
    }

    private void dfs(int u, boolean[] visited, SinglyLinkedList<String> order) {
        visited[u] = true;
        order.add(names[u]);
        for (Edge e : adj[u]) {
            if (!visited[e.to]) dfs(e.to, visited, order);
        }
    }

    // Dijkstra shortest path.
    public String shortestPath(String from, String to) {
        Integer s = indexOf.get(from), t = indexOf.get(to);
        if (s == null || t == null) return "Node not found";

        int[] dist = new int[count];
        int[] prev = new int[count];
        boolean[] done = new boolean[count];
        for (int i = 0; i < count; i++) { dist[i] = Integer.MAX_VALUE; prev[i] = -1; }
        dist[s] = 0;

        for (int k = 0; k < count; k++) {
            int u = -1;
            for (int i = 0; i < count; i++) {
                if (!done[i] && dist[i] != Integer.MAX_VALUE && (u == -1 || dist[i] < dist[u])) u = i;
            }
            if (u == -1) break;
            done[u] = true;
            for (Edge e : adj[u]) {
                if (!done[e.to] && dist[u] + e.weight < dist[e.to]) {
                    dist[e.to] = dist[u] + e.weight;
                    prev[e.to] = u;
                }
            }
        }

        if (dist[t] == Integer.MAX_VALUE) return "No route found";

        Stack<Integer> path = new Stack<>();
        for (int v = t; v != -1; v = prev[v]) path.push(v);
        StringBuilder sb = new StringBuilder();
        while (!path.isEmpty()) {
            sb.append(names[path.pop()]);
            if (!path.isEmpty()) sb.append(" -> ");
        }
        return sb + " (distance: " + dist[t] + ")";
    }

    public void printGraph() {
        for (int i = 0; i < count; i++) {
            System.out.print(names[i] + " -> ");
            for (Edge e : adj[i]) System.out.print(names[e.to] + "(" + e.weight + ") ");
            System.out.println();
        }
    }

    public int nodeCount() { return count; }

    public void clear() {
        indexOf.clear();
        for (int i = 0; i < count; i++) {
            names[i] = null;
            adj[i] = null;
        }
        count = 0;
    }

    public String[] getNodeNames() {
        String[] result = new String[count];
        System.arraycopy(names, 0, result, 0, count);
        return result;
    }

    public SinglyLinkedList<int[]> getEdges() {
        SinglyLinkedList<int[]> result = new SinglyLinkedList<>();
        for (int i = 0; i < count; i++) {
            for (Edge e : adj[i]) {
                if (i < e.to) result.add(new int[]{i, e.to, e.weight});
            }
        }
        return result;
    }
}