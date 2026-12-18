# Data Structure Map

| Data structure | Class | Visible application use |
|---|---|---|
| 2D array | `engine.NetworkMatrix` | Network traffic heat table and totals per device |
| Singly linked list | `ds.SinglyLinkedList` | Event log and alert collection |
| Doubly linked list | `ds.DoublyLinkedList` | Investigation history with Previous/Next navigation |
| Circular linked list | `ds.CircularLinkedList` | Rotating system log |
| Stack | `ds.Stack` | Investigation undo and expression evaluation |
| Queue | `ds.Queue` | Incoming event queue |
| Circular queue | `ds.CircularQueue` | Recent-event dashboard buffer |
| Priority queue | `ds.PriorityQueue` | Priority-sorted Alert Center |
| Max heap | `ds.MaxHeap` | Highest-priority alert ordering |
| Hash table | `ds.HashTable` | Failed-login counters and IP/variable lookups |
| Binary tree | `ds.BinaryTree` | Threat decision tree traversal view |
| Binary search tree | `ds.BinarySearchTree` | Sorted flagged-IP registry |
| AVL tree | `ds.AVLTree` | Balanced flagged-IP registry and height comparison |
| Trie | `ds.Trie` | Alert IP prefix search |
| Graph | `ds.Graph` | Network topology, BFS, DFS, and Dijkstra path |
| Expression tree | `engine.ExpressionTree` | Rule expression representations and height |
| Expression converter/evaluator | `engine.ExpressionConverter`, `engine.ExpressionEvaluator` | Rule conversion and stack evaluation |
| JavaFX/FXML | `resources/login.fxml`, `resources/dashboard.fxml`, `gui.fx.*` | Login, navigation, cards, tables, graphs, forms, reports, and dialogs |
