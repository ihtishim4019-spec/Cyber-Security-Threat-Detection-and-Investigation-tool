package defaultpackage;

import ds.*;
import engine.*;

public class Phase3Test {

    static void printList(SinglyLinkedList<String> list) {
        StringBuilder sb = new StringBuilder();
        for (String s : list) sb.append(s).append(" ");
        System.out.println(sb);
    }

    public static void main(String[] args) {

        // 1) Graph
        System.out.println("--- Network Graph ---");
        Graph g = new Graph(10);
        g.addEdge("Router", "Switch1", 1);
        g.addEdge("Router", "Firewall", 2);
        g.addEdge("Switch1", "PC1", 4);
        g.addEdge("Switch1", "PC2", 3);
        g.addEdge("Firewall", "Server", 7);
        g.addEdge("PC2", "Server", 2);
        g.printGraph();
        System.out.print("BFS: ");
        printList(g.bfs("Router"));
        System.out.print("DFS: ");
        printList(g.dfs("Router"));
        System.out.println("Shortest Router->Server: " + g.shortestPath("Router", "Server"));
        System.out.println("Shortest Router->PC1: " + g.shortestPath("Router", "PC1"));

        // 2) Network Matrix (2D array)
        System.out.println("\n--- Network Matrix ---");
        NetworkMatrix nm = new NetworkMatrix(new String[]{"192.168.1.1", "192.168.1.2", "10.0.0.66"});
        for (int i = 0; i < 3; i++) nm.record("10.0.0.66", "192.168.1.1");
        nm.record("10.0.0.66", "192.168.1.2");
        nm.record("192.168.1.1", "192.168.1.2");
        nm.record("192.168.1.1", "192.168.1.2");
        nm.print();
        System.out.println("10.0.0.66 ne total bheje: " + nm.totalSentBy("10.0.0.66"));

        // 3) Expressions
        System.out.println("\n--- Arithmetic Expression ---");
        String infix = "(A+B)*C";
        String post = ExpressionConverter.infixToPostfix(infix);
        String pre = ExpressionConverter.infixToPrefix(infix);
        System.out.println("Infix:   " + infix);
        System.out.println("Postfix: " + post);
        System.out.println("Prefix:  " + pre);

        HashTable<String, Integer> vars = new HashTable<>();
        vars.put("A", 2); vars.put("B", 3); vars.put("C", 4);
        System.out.println("Postfix result: " + ExpressionEvaluator.evaluatePostfix(post, vars));
        System.out.println("Prefix result:  " + ExpressionEvaluator.evaluatePrefix(pre, vars));

        ExpressionTree tree = new ExpressionTree();
        tree.buildFromPostfix(post);
        System.out.println("Tree infix:   " + tree.toInfix());
        System.out.println("Tree prefix:  " + tree.toPrefix());
        System.out.println("Tree postfix: " + tree.toPostfix());
        System.out.println("Tree result:  " + tree.evaluate(vars));
        System.out.println("Tree height:  " + tree.height());
        tree.printTree();

        // 4) Security rule: (F & U) | P
        System.out.println("\n--- Security Rule ---");
        String rule = "(F&U)|P";
        String rulePost = ExpressionConverter.infixToPostfix(rule);
        System.out.println("Rule: " + rule + "  Postfix: " + rulePost
                + "  Prefix: " + ExpressionConverter.infixToPrefix(rule));
        HashTable<String, Integer> facts = new HashTable<>();
        facts.put("F", 1);   // failed logins zyada hain
        facts.put("U", 0);   // The IP is not unknown
        facts.put("P", 1);   // port scan hua
        int result = ExpressionEvaluator.evaluatePostfix(rulePost, facts);
        System.out.println("Threat detected? " + (result == 1 ? "YES" : "NO"));
    }
}