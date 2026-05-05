import java.util.ArrayList;
import java.util.List;

public class TwoThreeTree<T extends Comparable<? super T>> {

    private Node root;
    private long operationCount;

    public void resetOperationCount() {
        operationCount = 0;
    }

    public long getOperationCount() {
        return operationCount;
    }

    // Узел 2-3 дерева
    private final class Node {
        // 1 или 2 ключа
        List<T> keys = new ArrayList<>(2);

        // 0, 2 или 3 сына
        List<Node> children = new ArrayList<>(3);

        Node parent;

        boolean isLeaf() {
            return children.isEmpty();
        }

        @Override
        public String toString() {
            return keys.toString();
        }
    }

    // Результат расщепления узла
    private final class SplitResult {
        T promoted;   // ключ, который поднимается наверх
        Node left;    // левая часть после split
        Node right;   // правая часть после split
    }

    // ---------- ПОИСК ----------

    public boolean contains(T key) {
        if (key == null) throw new IllegalArgumentException("key == null");
        return contains(root, key);
    }

    private boolean contains(Node node, T key) {
        operationCount++;
        if (node == null) return false;

        int i = 0;
        while (i < node.keys.size() && key.compareTo(node.keys.get(i)) > 0) {
            i++;
        }

        if (i < node.keys.size() && key.compareTo(node.keys.get(i)) == 0) {
            return true;
        }

        if (node.isLeaf()) {
            return false;
        }

        return contains(node.children.get(i), key);
    }

    // ---------- ВСТАВКА ----------

    public void insert(T key) {
        if (key == null) throw new IllegalArgumentException("key == null");

        if (root == null) {
            root = new Node();
            root.keys.add(key);
            return;
        }

        SplitResult split = insert(root, key);

        // Если корень раскололся, создаём новый корень
        if (split != null) {
            Node newRoot = new Node();
            newRoot.keys.add(split.promoted);
            newRoot.children.add(split.left);
            newRoot.children.add(split.right);
            split.left.parent = newRoot;
            split.right.parent = newRoot;
            root = newRoot;
        }
    }

    private SplitResult insert(Node node, T key) {
        operationCount++;
        int pos = 0;
        while (pos < node.keys.size() && key.compareTo(node.keys.get(pos)) > 0) {
            pos++;
        }

        // Лист: просто вставляем ключ в отсортированном порядке
        if (node.isLeaf()) {
            // Дубликаты игнорируем
            if (pos < node.keys.size() && key.compareTo(node.keys.get(pos)) == 0) {
                return null;
            }

            node.keys.add(pos, key);

            if (node.keys.size() <= 2) {
                return null;
            }

            return split(node);
        }

        // Внутренний узел: идём в нужного сына
        if (pos < node.keys.size() && key.compareTo(node.keys.get(pos)) == 0) {
            return null; // дубликат
        }

        SplitResult childSplit = insert(node.children.get(pos), key);

        if (childSplit == null) {
            return null;
        }

        // Вставляем поднятый ключ и нового правого сына
        node.keys.add(pos, childSplit.promoted);
        node.children.set(pos, childSplit.left);
        node.children.add(pos + 1, childSplit.right);
        childSplit.left.parent = node;
        childSplit.right.parent = node;

        if (node.keys.size() <= 2) {
            return null;
        }

        return split(node);
    }

    private SplitResult split(Node node) {
        // node содержит 3 ключа: k0, k1, k2
        // k1 поднимается, k0 остаётся слева, k2 уходит вправо
        SplitResult result = new SplitResult();

        Node left = new Node();
        Node right = new Node();

        left.parent = node.parent;
        right.parent = node.parent;

        result.promoted = node.keys.get(1);
        result.left = left;
        result.right = right;

        left.keys.add(node.keys.get(0));
        right.keys.add(node.keys.get(2));

        // Если node был внутренним, перераспределяем 4 потомка
        if (!node.isLeaf()) {
            Node c0 = node.children.get(0);
            Node c1 = node.children.get(1);
            Node c2 = node.children.get(2);
            Node c3 = node.children.get(3);

            left.children.add(c0);
            left.children.add(c1);
            c0.parent = left;
            c1.parent = left;

            right.children.add(c2);
            right.children.add(c3);
            c2.parent = right;
            c3.parent = right;
        }

        return result;
    }

    // ---------- УДАЛЕНИЕ ----------

    public boolean delete(T key) {
        if (key == null) throw new IllegalArgumentException("key == null");
        if (root == null) return false;

        boolean removed = delete(root, key);
        normalizeRoot();
        return removed;
    }

    private boolean delete(Node node, T key) {
        operationCount++;
        int pos = 0;
        while (pos < node.keys.size() && key.compareTo(node.keys.get(pos)) > 0) {
            pos++;
        }

        // Ключ ищем в листе
        if (node.isLeaf()) {
            if (pos == node.keys.size() || key.compareTo(node.keys.get(pos)) != 0) {
                return false;
            }

            node.keys.remove(pos);

            // Если лист стал пустым, чинить недобор
            if (node != root && node.keys.isEmpty()) {
                fixUnderflow(node);
            }
            return true;
        }

        // Ключ найден во внутреннем узле
        if (pos < node.keys.size() && key.compareTo(node.keys.get(pos)) == 0) {
            // Берём предшественника: максимум из левого поддерева
            Node pred = node.children.get(pos);
            while (!pred.isLeaf()) {
                pred = pred.children.get(pred.children.size() - 1);
            }

            T replacement = pred.keys.get(pred.keys.size() - 1);
            node.keys.set(pos, replacement);

            // Удаляем replacement из левого поддерева
            boolean removed = delete(node.children.get(pos), replacement);
            if (node != root && node.keys.isEmpty()) {
                fixUnderflow(node);
            }
            return removed;
        }

        // Идём в нужного сына
        boolean removed = delete(node.children.get(pos), key);

        // Если после удаления текущий узел стал пустым, чиним его
        if (node != root && node.keys.isEmpty()) {
            fixUnderflow(node);
        }

        return removed;
    }

    // Возвращает дерево в корректное состояние после появления узла с 0 ключей
    private void fixUnderflow(Node node) {
        if (node == null || node == root || !node.keys.isEmpty()) {
            return;
        }

        Node parent = node.parent;
        if (parent == null) return;

        int idx = parent.children.indexOf(node);

        Node left = (idx > 0) ? parent.children.get(idx - 1) : null;
        Node right = (idx < parent.children.size() - 1) ? parent.children.get(idx + 1) : null;

        // 1) Заимствуем у левого брата
        if (left != null && left.keys.size() == 2) {
            borrowFromLeft(node, parent, idx, left);
            return;
        }

        // 2) Заимствуем у правого брата
        if (right != null && right.keys.size() == 2) {
            borrowFromRight(node, parent, idx, right);
            return;
        }

        // 3) Иначе сливаемся с соседом
        if (left != null) {
            // node сливается в left
            left.keys.add(parent.keys.remove(idx - 1));
            left.keys.addAll(node.keys); // node пустой, но оставим для полноты

            if (!node.isLeaf()) {
                for (Node child : node.children) {
                    left.children.add(child);
                    child.parent = left;
                }
            }

            parent.children.remove(idx);
            node.parent = null;
        } else if (right != null) {
            // right сливается в node
            node.keys.add(parent.keys.remove(idx));
            node.keys.addAll(right.keys);

            if (!right.isLeaf()) {
                for (Node child : right.children) {
                    node.children.add(child);
                    child.parent = node;
                }
            }

            parent.children.remove(idx + 1);
            right.parent = null;
        }

        // Если родитель оказался пустым, поднимаем проблему выше
        if (parent == root && parent.keys.isEmpty()) {
            normalizeRoot();
        } else if (parent != root && parent.keys.isEmpty()) {
            fixUnderflow(parent);
        }
    }

    private void borrowFromLeft(Node node, Node parent, int idx, Node left) {
        // Забираем самый большой ключ у левого брата
        node.keys.add(0, parent.keys.get(idx - 1));
        parent.keys.set(idx - 1, left.keys.remove(left.keys.size() - 1));

        // Если это внутренние узлы, переносим крайнего левого ребёнка из node
        if (!left.isLeaf()) {
            Node child = left.children.remove(left.children.size() - 1);
            node.children.add(0, child);
            child.parent = node;
        }
    }

    private void borrowFromRight(Node node, Node parent, int idx, Node right) {
        // Забираем самый маленький ключ у правого брата
        node.keys.add(parent.keys.get(idx));
        parent.keys.set(idx, right.keys.remove(0));

        // Если это внутренние узлы, переносим крайнего левого ребёнка из right
        if (!right.isLeaf()) {
            Node child = right.children.remove(0);
            node.children.add(child);
            child.parent = node;
        }
    }

    // ---------- ВСПОМОГАТЕЛЬНОЕ ----------

    private void normalizeRoot() {
        if (root == null) return;

        if (root.keys.isEmpty()) {
            if (root.children.isEmpty()) {
                root = null;
            } else {
                root = root.children.get(0);
                root.parent = null;
            }
        }
    }

    // Красивый обход по возрастанию
    public List<T> toList() {
        List<T> result = new ArrayList<>();
        inorder(root, result);
        return result;
    }

    private void inorder(Node node, List<T> result) {
        if (node == null) return;

        if (node.isLeaf()) {
            result.addAll(node.keys);
            return;
        }

        if (node.keys.size() == 1) {
            inorder(node.children.get(0), result);
            result.add(node.keys.get(0));
            inorder(node.children.get(1), result);
        } else {
            inorder(node.children.get(0), result);
            result.add(node.keys.get(0));
            inorder(node.children.get(1), result);
            result.add(node.keys.get(1));
            inorder(node.children.get(2), result);
        }
    }

    @Override
    public String toString() {
        return toList().toString();
    }
}